// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.gateway.GatewayState
import top.regadpole.kook.gateway.KookDispatchers
import top.regadpole.kook.gateway.KookGateway
import top.regadpole.kook.gateway.transport.KookWsConnection
import top.regadpole.kook.gateway.transport.KookWsFrame
import top.regadpole.kook.gateway.transport.KookWsListener
import top.regadpole.kook.gateway.transport.KookWsTransport
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.ratelimit.NoopRateLimiter
import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.KookRawResponse
import top.regadpole.kook.http.transport.KookRequest
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * KookBot 的依赖注入构造器：注入网关后 start() 不应再创建真实网关。
 */
class KookBotInjectionTest {

    private class FakeUserHttp : KookHttpTransport {
        val paths: MutableList<String> = CopyOnWriteArrayList()

        override suspend fun execute(request: KookRequest): KookRawResponse {
            paths += request.path
            val body = when {
                request.path.endsWith("/user/me") ->
                    "{\"code\":0,\"message\":\"\",\"data\":{\"id\":\"bot-1\",\"username\":\"bot\"}}"
                request.path.endsWith("/gateway/index") ->
                    "{\"code\":0,\"message\":\"\",\"data\":{\"url\":\"ws://fake/gateway\"}}"
                else -> "{\"code\":0,\"message\":\"\",\"data\":{}}"
            }
            return KookRawResponse(200, emptyMap(), body.toByteArray(Charsets.UTF_8), "application/json")
        }

        override fun close() = Unit
    }

    private class FakeWsTransport : KookWsTransport {
        val urls: MutableList<String> = CopyOnWriteArrayList()
        private val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "bot-fake-ws").apply { isDaemon = true }
        }

        override fun connect(url: String, listener: KookWsListener): KookWsConnection {
            urls += url
            executor.execute {
                listener.onOpen()
                listener.onFrame(KookWsFrame.Text("{\"s\":1,\"d\":{\"code\":0,\"session_id\":\"sess-1\"}}"))
            }
            return object : KookWsConnection {
                override fun send(text: String): Boolean = true

                override fun close(code: Int, reason: String) {
                    listener.onClosed(code, reason)
                }
            }
        }

        override fun close() {
            executor.shutdownNow()
        }
    }

    @Test
    fun injectedGatewayIsUsedInsteadOfCreatingOne() = runBlocking {
        val http = FakeUserHttp()
        val ws = FakeWsTransport()
        val client = KookClient(
            token = "fake-token",
            transport = http,
            rateLimiter = NoopRateLimiter,
            maxRetries = 0,
        )
        val gatewayDispatchers = KookDispatchers.defaults()
        val gateway = KookGateway(client = client, transport = ws, dispatchers = gatewayDispatchers, onEvent = {})
        val botDispatchers = KookDispatchers.defaults()
        val config = KookBotConfig(token = "fake-token", compression = false)
        val bot = KookBot(config, KookBot.Components(null, client), gateway, botDispatchers)
        try {
            bot.start()
            val state = withTimeout(5_000) { bot.lifecycle.first { it is BotState.Running } }
            assertTrue(state is BotState.Running)
            assertEquals(1, ws.urls.size)
            assertTrue(ws.urls.single().startsWith("ws://fake/gateway?"))
            assertTrue(ws.urls.single().contains("token=fake-token"))
            assertTrue(http.paths.any { it.endsWith("/user/me") })
        } finally {
            bot.stop()
            bot.close()
            gatewayDispatchers.close()
        }
    }

    @Test
    fun publicConfigConstructorsRemainCompatible() {
        val direct = KookBot(KookBotConfig(token = "fake-token"))
        val dsl = KookBot { token = "fake-token" }
        try {
            assertEquals("fake-token", direct.config.token)
            assertEquals("fake-token", dsl.config.token)
        } finally {
            direct.close()
            dsl.close()
        }
    }
}