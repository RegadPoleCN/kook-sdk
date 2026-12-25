// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import java.io.ByteArrayOutputStream
import java.util.zip.DataFormatException
import java.util.zip.Inflater

/**
 * zlib 解压器。
 *
 * 契约只说「zlib 压缩 (deflate)」，没说是否带 RFC1950 头（前两字节 0x78 0x9C）。
 * 两种实现都存在于野外，所以这里做**首帧自适应**：
 *
 * 1. 先按带头的 [Inflater] 解；
 * 2. 若在**本段流的第一个帧**上就抛 [DataFormatException]，说明对端用的是裸 deflate，
 *    换 nowrap 模式的 Inflater 重解同一帧。此刻还没有任何有效输出，重试是安全的；
 * 3. 已经成功解过帧之后再出错，说明是**流错位**，绝不重试——deflate 是有状态的流，
 *    一帧解错意味着后续所有帧的字典都对不上，单独重解某一帧没有意义，
 *    必须由状态机丢弃 session 全量重连。
 *
 * 这个类**不是线程安全的**：只允许网关单线程读写。
 */
public class ZlibDecompressor(
    /** 关掉自适应，强制按带 RFC1950 头解析（排障用）。 */
    private val allowNowrapFallback: Boolean = true,
) {

    private var inflater = Inflater()
    private var nowrap = false

    /** 自上次 [reset] 以来成功解出的帧数。> 0 之后禁止再切换模式。 */
    private var decodedSinceReset = 0

    private val buffer = ByteArray(16 * 1024)

    /** 当前是否在用裸 deflate（nowrap）模式。 */
    public val rawDeflate: Boolean get() = nowrap

    /**
     * 解压一段字节。
     *
     * @throws DataFormatException 流错位。调用方必须丢弃整个 session。
     */
    public fun inflate(input: ByteArray): ByteArray {
        try {
            return doInflate(input)
        } catch (e: DataFormatException) {
            if (!allowNowrapFallback || nowrap || decodedSinceReset > 0) throw e
            // 首帧就解不开：换裸 deflate 再试一次。
            inflater.end()
            inflater = Inflater(true)
            nowrap = true
            return doInflate(input)
        }
    }

    private fun doInflate(input: ByteArray): ByteArray {
        inflater.setInput(input)
        val out = ByteArrayOutputStream(input.size * 4)
        try {
            while (!inflater.finished()) {
                val n = inflater.inflate(buffer)
                if (n == 0) {
                    // 没有更多输出，但流没结束：输入不够或需要字典，都属于错位。
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                out.write(buffer, 0, n)
            }
            decodedSinceReset++
            return out.toByteArray()
        } finally {
            // 每次解压前必须 reset，否则上一帧的状态会污染下一帧。
            inflater.reset()
        }
    }

    /** 重新连接时必须调用：丢弃旧流的字典状态与模式判定。 */
    public fun reset() {
        inflater.reset()
        decodedSinceReset = 0
    }

    /** 释放本地资源。 */
    public fun close() {
        inflater.end()
    }
}
