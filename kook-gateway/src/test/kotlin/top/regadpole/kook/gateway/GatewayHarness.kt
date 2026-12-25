// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import top.regadpole.kook.gateway.transport.KookWsConnection
import top.regadpole.kook.gateway.transport.KookWsFrame
import top.regadpole.kook.gateway.transport.KookWsListener
import top.regadpole.kook.gateway.transport.KookWsTransport
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.ratelimit.NoopRateLimiter
import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.KookRawResponse
import top.regadpole.kook.http.transport.KookRequest
import top.regadpole.kook.serialization.KookJson
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * 网关测试脚手架。
 *
 * 两个替身：
 * - [FakeHttpTransport] 只回一条 `/gateway/index` 的成功响应；
 * - [FakeWsTransport] 把脚本化帧灌进 [KookWsListener]。
 *
 * 用它可以把「录制帧回放」做成确定性测试，不碰真实网络。
 */
internal class FakeHttpTransport(
    private val gatewayUrl: String = "ws://fake/gateway",
) : KookHttpTransport {
    val requests: MutableList<KookRequest> = CopyOnWriteArrayList()

    override suspend fun execute(request: KookRequest): KookRawResponse {
        requests += request
        val body = "{\"code\":0,\"message\":\"\",\"data\":{\"url\":\"" + gatewayUrl + "\"}}"
        return KookRawResponse(200, emptyMap(), body.toByteArray(Charsets.UTF_8), "application/json")
    }

    override fun close() = Unit
}

internal class FakeWsTransport : KookWsTransport {

    /** 每次连接要回放的帧脚本。参数是 listener，脚本自己决定节奏。 */
    var script: ((KookWsListener) -> Unit)? = null

    val urls: MutableList<String> = CopyOnWriteArrayList()
    val sent: MutableList<String> = CopyOnWriteArrayList()
    val closes: MutableList<Int> = CopyOnWriteArrayList()

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "fake-ws").apply { isDaemon = true }
    }

    override fun connect(url: String, listener: KookWsListener): KookWsConnection {
        urls += url
        executor.execute {
            listener.onOpen()
            script?.invoke(listener)
        }
        return object : KookWsConnection {
            override fun send(text: String): Boolean {
                sent += text
                return true
            }

            override fun close(code: Int, reason: String) {
                closes += code
                listener.onClosed(code, reason)
            }
        }
    }

    override fun close() {
        executor.shutdownNow()
    }
}

/** 一条 HELLO 帧。 */
internal fun helloFrame(sessionId: String = "sess-1"): String =
    "{\"s\":1,\"d\":{\"code\":0,\"session_id\":\"" + sessionId + "\"}}"

/** 一条 EVENT 帧。`body` 是 d 里的 JSON 对象。 */
internal fun eventFrame(sn: Int, body: String): String =
    "{\"s\":0,\"sn\":" + sn + ",\"d\":" + body + "}"

/** 最简单的消息事件体。 */
internal fun messageBody(id: String): String =
    "{\"type\":1,\"target_id\":\"chan-1\",\"author_id\":\"user-1\",\"content\":\"" + id +
    "\",\"msg_id\":\"" + id + "\",\"msg_timestamp\":1,\"nonce\":\"n\",\"extra\":{}}"

/** 构造一个不碰网络的 [KookClient]。 */
internal fun fakeClient(
    transport: KookHttpTransport = FakeHttpTransport(),
    token: String = "fake-token",
): KookClient = KookClient(
    token = token,
    transport = transport,
    rateLimiter = NoopRateLimiter,
    json = KookJson,
    maxRetries = 0,
    acceptLanguage = "zh-cn",
)