// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import top.regadpole.kook.event.EventDecoder
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.serialization.KookJson
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.DataFormatException
import java.util.zip.Inflater

/**
 * Webhook 请求处理器。
 *
 * 不绑定任何 HTTP 框架：调用方拿到原始 body 字节丢进 [handle]，
 * 再按 [WebhookResult] 决定回什么。适配器见 `webhook/adapter` 包。
 *
 * **处理顺序不能换**：
 * 1. 压缩 → zlib 解压
 * 2. `{"encrypt": ...}` → AES 解密
 * 3. 解析 JSON
 * 4. `channel_type == "WEBHOOK_CHALLENGE"` → 原样回显 challenge
 * 5. 校验 `verify_token`
 * 6. sn 去重（65535 归 1）
 * 7. 解码为事件
 *
 * 第 1、2 步顺序反了就直接解不出东西：加密是**压在压缩之后**的，
 * 所以解密前必须先解压。
 *
 * 本类是线程安全的（sn 水位加锁）。
 */
public class WebhookHandler(
    private val config: WebhookConfig,
) {

    public constructor(
        verifyToken: String,
        encryptKey: String? = null,
        compressor: Boolean = true,
    ) : this(WebhookConfig(verifyToken, encryptKey, compressor))

    private val lock = Any()
    private val dedup = SnDeduplicator()

    /**
     * 处理一次回调请求。
     *
     * @param body 原始请求体字节（**不要**先按字符串解码，压缩数据不是文本）。
     */
    public fun handle(body: ByteArray): WebhookResult {
        // ① 解压
        val plain = if (config.compressor) {
            val inflated = inflate(body)
            inflated ?: return WebhookResult.Invalid("zlib 解压失败")
        } else {
            body
        }

        // ② 解密（如果启用）
        var text = String(plain, StandardCharsets.UTF_8)
        val encrypted = runCatching {
            KookJson.parseToJsonElement(text).jsonObject["encrypt"]?.jsonPrimitive?.content
        }.getOrNull()

        if (encrypted != null) {
            val key = config.encryptKey
                ?: return WebhookResult.Invalid("收到加密消息但未配置 encryptKey")
            val decrypted = WebhookDecryptor.decrypt(encrypted, key)
                ?: return WebhookResult.Invalid("AES 解密失败")
            text = decrypted
        }

        // ③ 解析 JSON
        val root = try {
            KookJson.parseToJsonElement(text) as? JsonObject
        } catch (e: Throwable) {
            null
        } ?: return WebhookResult.Invalid("JSON 解析失败")

        val d = root["d"] as? JsonObject
            ?: return WebhookResult.Invalid("缺少 d 字段")

        // ④ Challenge：必须在 1 秒内原样回显，先于一切校验处理。
        val channelType = (d["channel_type"] as? JsonPrimitive)?.content
        if (channelType == CHALLENGE_TYPE) {
            val challenge = (d["challenge"] as? JsonPrimitive)?.content
                ?: return WebhookResult.Invalid("challenge 请求缺少 challenge 字段")
            return WebhookResult.Challenge(challenge)
        }

        // ⑤ 校验来源
        val token = (d["verify_token"] as? JsonPrimitive)?.content
        if (token != config.verifyToken) {
            return WebhookResult.Invalid("verify_token 不匹配")
        }

        // ⑥ sn 去重
        val sn = (root["sn"] as? JsonPrimitive)?.content?.toIntOrNull() ?: -1
        synchronized(lock) {
            if (!dedup.accept(sn)) return WebhookResult.Duplicate
        }

        // ⑦ 解码
        val event = EventDecoder.decode(d, sn)
        return WebhookResult.Events(listOf(event))
    }

    /** 重置 sn 水位。机器人重新上线时调用。 */
    public fun resetSn() {
        synchronized(lock) { dedup.reset() }
    }

    /** zlib 解压。失败返回 null（数据不是合法 deflate 流）。 */
    private fun inflate(input: ByteArray): ByteArray? {
        val inflater = Inflater()
        return try {
            inflater.setInput(input)
            val out = ByteArrayOutputStream(input.size * 4)
            val buffer = ByteArray(16 * 1024)
            while (!inflater.finished()) {
                val n = inflater.inflate(buffer)
                if (n == 0) {
                    // 需要更多输入但已耗尽，或需要字典：都当失败。
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                }
                out.write(buffer, 0, n)
            }
            out.toByteArray()
        } catch (e: DataFormatException) {
            null
        } finally {
            inflater.end()
        }
    }

    private companion object {
        const val CHALLENGE_TYPE = "WEBHOOK_CHALLENGE"
    }
}
