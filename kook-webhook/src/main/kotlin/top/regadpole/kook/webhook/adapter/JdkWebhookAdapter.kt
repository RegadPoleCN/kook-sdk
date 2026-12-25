// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook.adapter

import com.sun.net.httpserver.HttpExchange
import top.regadpole.kook.webhook.WebhookHandler
import top.regadpole.kook.webhook.WebhookResult
import java.nio.charset.StandardCharsets

/**
 * JDK 内置 [HttpExchange] 的适配器。
 *
 * 存在的意义只有两个：把 [WebhookResult] 翻成 HTTP 响应，以及**保证 1 秒内应答**。
 * 业务处理（事件分发）应该在 [onEvents] 里丢给别的线程，
 * 因为 KOOK 只等 1 秒，超时就会重投。
 *
 * 用法：
 * ```
 * val handler = WebhookHandler(verifyToken, encryptKey)
 * server.createContext("/kook") { ex -> JdkWebhookAdapter(handler).handle(ex) { events -> ... } }
 * ```
 */
public class JdkWebhookAdapter(
    private val handler: WebhookHandler,
) {

    /**
     * 处理一次请求。返回前已经写完了响应。
     *
     * @param onEvents 事件回调。**必须快速返回**（入队即可），否则会拖慢应答。
     */
    public fun handle(exchange: HttpExchange, onEvents: (WebhookResult.Events) -> Unit = {}) {
        try {
            val body = exchange.requestBody.use { it.readBytes() }
            when (val result = handler.handle(body)) {
                is WebhookResult.Challenge -> respond(exchange, 200, challengeJson(result.challenge))
                is WebhookResult.Events -> {
                    // 先回 200 再分发：反过来的话处理一慢就会被重投。
                    respond(exchange, 200, EMPTY_JSON)
                    onEvents(result)
                }
                is WebhookResult.Duplicate -> respond(exchange, 200, EMPTY_JSON)
                is WebhookResult.Invalid -> respond(exchange, 400, errorJson(result.reason))
            }
        } catch (e: Throwable) {
            runCatching { respond(exchange, 500, errorJson("internal error")) }
        }
    }

    private fun respond(exchange: HttpExchange, status: Int, json: String) {
        val bytes = json.toByteArray(StandardCharsets.UTF_8)
        exchange.responseHeaders.add("Content-Type", "application/json; charset=utf-8")
        exchange.sendResponseHeaders(status, bytes.size.toLong())
        exchange.responseBody.use { it.write(bytes) }
    }

    private fun challengeJson(challenge: String): String =
        "{\"challenge\":\"" + escape(challenge) + "\"}"

    private fun errorJson(reason: String): String =
        "{\"error\":\"" + escape(reason) + "\"}"

    /** 最小 JSON 转义，只处理 challenge 这种短字符串。 */
    private fun escape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (c in value) {
            when (c) {
                '"' -> sb.append("\\\"")
                '\\' -> sb.append("\\\\")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                else -> if (c < ' ') sb.append("\\u").append(String.format("%04x", c.code)) else sb.append(c)
            }
        }
        return sb.toString()
    }

    private companion object {
        const val EMPTY_JSON = "{}"
    }
}
