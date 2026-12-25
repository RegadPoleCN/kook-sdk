// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.serialization.json.JsonObject
import java.util.TreeMap

/** 一段连续丢失的 sn 区间。`[from]` 与 `[to]` 都包含在内。 */
public data class LostRange(public val from: Int, public val to: Int) {
    public val count: Int get() = to - from + 1

    override fun toString(): String = "LostRange(" + from + ".." + to + ", count=" + count + ")"
}

/**
 * sn 追踪：乱序重排 + 空洞检测。
 *
 * 语义是 **at-most-once**：
 * [lastReceived] 表示「已收到的最大 sn」，不是「已处理」。PING 回传的就是它。
 *
 * 这样做的代价是崩溃时在途事件确定丢失（服务端不会重放），收益是**没有停滞风险**：
 * handler 卡死不会让水位停住，因此不会引发服务端无限重放。
 *
 * 注意 [lastReceived] 在**入队时**推进，与 handler 完全解耦——这正是读写分离的基础。
 */
public class SnTracker(
    /** 暂存区容量上限，防止恶意/异常跳变把内存吃光。 */
    private val pendingLimit: Int = 512,
    /** 检测到空洞时的回调。在 `offer` 内部同步调用，必须快速返回。 */
    private val onGap: ((LostRange) -> Unit)? = null,
) {

    /** 已收到的最大 sn。初始 0 表示「一条都没收到」。 */
    public var lastReceived: Int = 0
        private set

    private val pending = TreeMap<Int, JsonObject>()

    /** resume 时传给服务端的 sn。 */
    public val resumeSn: Int get() = lastReceived

    /** 暂存区当前大小，用于诊断。 */
    public val pendingSize: Int get() = pending.size

    /**
     * 送入一帧。
     *
     * 返回**可以按序交付**的帧列表：可能是空（重复帧或乱序帧）、
     * 也可能是一段（乱序帧补齐了空洞，连带把暂存区里连续的部分一起吐出）。
     */
    public fun offer(sn: Int, d: JsonObject): List<Pair<Int, JsonObject>> {
        // sn <= 0 的帧（理论上不存在）不参与重排，直接交付，不推进水位。
        if (sn <= 0) return listOf(sn to d)

        // 重复帧：服务端在 resume 后可能重发，直接丢。
        if (sn <= lastReceived) return emptyList()

        if (sn == lastReceived + 1) {
            val ready = ArrayList<Pair<Int, JsonObject>>(4)
            ready.add(sn to d)
            lastReceived = sn
            // 连带消费暂存区里连续的一段。
            while (true) {
                val next = lastReceived + 1
                val buffered = pending.remove(next) ?: break
                ready.add(next to buffered)
                lastReceived = next
            }
            return ready
        }

        // sn > lastReceived + 1：出现空洞，先暂存。
        onGap?.invoke(LostRange(lastReceived + 1, sn - 1))
        pending[sn] = d
        if (pending.size > pendingLimit) {
            // 暂存区爆了：丢掉最旧的一条，水位跳到它的前一位，让后续能继续推进。
            val oldest = pending.firstKey()
            pending.remove(oldest)
            if (oldest > lastReceived + 1) lastReceived = oldest - 1
        }
        return emptyList()
    }

    /** 清空（RECONNECT / session 重建）。返回被丢弃的帧，供调用方逐条记账。 */
    public fun reset(): List<Pair<Int, JsonObject>> {
        val discarded = ArrayList<Pair<Int, JsonObject>>(pending.size)
        for ((sn, d) in pending) discarded.add(sn to d)
        pending.clear()
        lastReceived = 0
        return discarded
    }

    /** 只清空暂存区，保留水位。用于「暂存区积压过多」的降级。 */
    public fun clearPending(): List<Pair<Int, JsonObject>> {
        val discarded = ArrayList<Pair<Int, JsonObject>>(pending.size)
        for ((sn, d) in pending) discarded.add(sn to d)
        pending.clear()
        return discarded
    }
}
