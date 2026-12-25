// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.event.MessageEvent
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue

/**
 * WS 状态机回放（录制帧回放）。
 *
 * 用一个脚本化的假传输层灌帧，验证三件在生产里最容易错的事：
 * 1. 顺序交付；
 * 2. 乱序重排（snTracker 的 pending 区）；
 * 3. RECONNECT 之后会话必须被作废（sn 清零、pending 记账）。
 */
internal class GatewayReplayTest {

    private var gateway: KookGateway? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @AfterEach
    fun tearDown() = runBlocking {
        gateway?.stop()
        gateway?.close()
        scope.cancel()
    }

    private fun start(
        ws: FakeWsTransport,
        // consumerCount 必须是 1：SDK 明确不保证事件处理顺序（多个消费者并发跑），
        // 但 SnTracker 保证的是「入队顺序」。这里要验证的是后者，所以把消费侧钉成单线程。
        config: GatewayConfig = GatewayConfig(
            compression = false,
            consumerCount = 1,
            handlerTimeout = kotlin.time.Duration.parse("5s"),
        ),
        received: MutableList<KookEvent>,
    ): KookGateway {
        val gw = KookGateway(
            client = fakeClient(),
            config = config,
            transport = ws,
            onEvent = { received += it },
        )
        gateway = gw
        gw.start(scope)
        return gw
    }

    @Test
    fun `顺序事件按 sn 交付`() = runBlocking {
        val ws = FakeWsTransport()
        val received = java.util.Collections.synchronizedList(mutableListOf<KookEvent>())
        ws.script = { listener ->
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(helloFrame()))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(1, messageBody("m1"))))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(2, messageBody("m2"))))
        }
        start(ws, received = received)

        withTimeout(5_000) {
            while (received.size < 2) delay(10)
        }
        assertEquals(listOf("m1", "m2"), received.map { (it as MessageEvent).msgId })
    }

    @Test
    fun `乱序事件被重排后才交付`() = runBlocking {
        val ws = FakeWsTransport()
        val received = java.util.Collections.synchronizedList(mutableListOf<KookEvent>())
        ws.script = { listener ->
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(helloFrame()))
            // 先到 1，再跳号到 3，然后补 2：必须先交付 1、2、3。
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(1, messageBody("m1"))))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(3, messageBody("m3"))))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(2, messageBody("m2"))))
        }
        start(ws, received = received)

        withTimeout(5_000) {
            while (received.size < 3) delay(10)
        }
        assertEquals(listOf("m1", "m2", "m3"), received.map { (it as MessageEvent).msgId })
    }

    @Test
    fun `RECONNECT 之后会话作废且丢失被记账`() = runBlocking {
        val ws = FakeWsTransport()
        val received = java.util.Collections.synchronizedList(mutableListOf<KookEvent>())
        ws.script = { listener ->
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(helloFrame()))
            // sn=1 先挂起（等 2 没等到），接着服务端要求重连。
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(2, messageBody("m2"))))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text("{\"s\":5,\"d\":{\"code\":40108,\"err\":\"sn invalid\"}}"))
        }
        val gw = start(ws, received = received)

        // 等它真的收到 RECONNECT 并记账。注意先到的 sn=2 会先记一条 SN_GAP，
        // 不能只等 lossCount 非零（那会被 SN_GAP 提前解锁），要等到 SESSION_RESET。
        val losses = withTimeout(5_000) {
            val collected = mutableListOf<EventLoss>()
            while (collected.none { it.reason == LossReason.SESSION_RESET }) {
                collected += gw.journal.drain()
                delay(10)
            }
            collected
        }
        assertTrue(losses.any { it.reason == LossReason.SESSION_RESET })
        // 挂起的 sn=2 没有被交付。
        assertTrue(received.none { it is MessageEvent && it.msgId == "m2" })
    }

    @Test
    fun `心跳帧是 PING 且带已收到的最大 sn`() = runBlocking {
        val ws = FakeWsTransport()
        val received = java.util.Collections.synchronizedList(mutableListOf<KookEvent>())
        ws.script = { listener ->
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(helloFrame()))
            listener.onFrame(top.regadpole.kook.gateway.transport.KookWsFrame.Text(eventFrame(1, messageBody("m1"))))
        }
        // 心跳间隔压到 100ms 以内，否则测试要等 30 秒。
        val config = GatewayConfig(
            compression = false,
            heartbeatInterval = kotlin.time.Duration.parse("100ms"),
            heartbeatJitterSeconds = 0,
            pongTimeout = kotlin.time.Duration.parse("30s"),
        )
        start(ws, config = config, received = received)

        withTimeout(5_000) {
            while (ws.sent.none { it.startsWith("{\"s\":2") }) delay(10)
        }
        val ping = ws.sent.first { it.startsWith("{\"s\":2") }
        assertEquals("{\"s\":2,\"sn\":1}", ping)
    }
}
