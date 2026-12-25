// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.gateway.transport.KookWsFrame
import java.util.concurrent.atomic.AtomicInteger

/** P0-01：网关建连 URL 必须带 token，且 resume 时同时带 token 与 resume=1。 */
internal class GatewayUrlTest {

    private var gateway: KookGateway? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterEach
    fun tearDown() = runBlocking {
        gateway?.stop()
        gateway?.close()
        scope.cancel()
    }

    private fun start(ws: FakeWsTransport, token: String = "fake-token"): KookGateway {
        val gw = KookGateway(
            client = fakeClient(token = token),
            config = GatewayConfig(
                compression = false,
                consumerCount = 1,
                handlerTimeout = kotlin.time.Duration.parse("5s"),
            ),
            transport = ws,
            onEvent = { },
        )
        gateway = gw
        gw.start(scope)
        return gw
    }

    @Test
    fun `首次建连 URL 携带 token`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = { listener -> listener.onFrame(KookWsFrame.Text(helloFrame())) }
        start(ws)

        withTimeout(5_000) {
            while (ws.urls.isEmpty()) delay(10)
        }
        assertTrue(ws.urls.first().contains("token=fake-token"), ws.urls.first())
    }

    @Test
    fun `resume URL 同时携带 token 与 resume 参数`() = runBlocking {
        val ws = FakeWsTransport()
        val connections = AtomicInteger()
        ws.script = { listener ->
            listener.onFrame(KookWsFrame.Text(helloFrame()))
            if (connections.incrementAndGet() == 1) {
                listener.onClosed(1006, "drop")
            }
        }
        start(ws)

        withTimeout(10_000) {
            while (ws.urls.size < 2) delay(10)
        }
        val resumeUrl = ws.urls[1]
        assertTrue(resumeUrl.contains("token=fake-token"), resumeUrl)
        assertTrue(resumeUrl.contains("resume=1"), resumeUrl)
    }

    @Test
    fun `token 中的特殊字符被 URL 编码`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = { listener -> listener.onFrame(KookWsFrame.Text(helloFrame())) }
        start(ws, token = "a+b/c=")

        withTimeout(5_000) {
            while (ws.urls.isEmpty()) delay(10)
        }
        val url = ws.urls.first()
        assertTrue(url.contains("token=a%2Bb%2Fc%3D"), url)
        assertFalse(url.contains("token=a+b/c="), url)
        assertEquals(-1, url.indexOf("token=a+b/c="))
    }
}
