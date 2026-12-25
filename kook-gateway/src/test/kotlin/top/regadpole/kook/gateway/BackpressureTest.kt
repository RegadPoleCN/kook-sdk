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
import top.regadpole.kook.gateway.transport.KookWsFrame
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * 背压与并发闸门。
 *
 * 这三条是 v4 踩过的坑，必须由测试钉死：
 * 1. SHED 下队列满要记账，不能静默丢；
 * 2. BLOCK 下零丢失，代价是读循环被挂起；
 * 3. 并发上限由 **消费者数量** 决定，不是由通道容量决定。
 */
internal class BackpressureTest {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var gateway: KookGateway? = null

    /**
     * 等丢失明细真的落到环形缓冲里再取。
     *
     * `lossCount` 是 LongAdder，`recordLoss` 先加计数、后写槽位，二者不是原子的；
     * 只看计数会偶尔在读到非零后 drain 到空列表。反复 drain 累计到目标记录为止。
     */
    private suspend fun awaitLosses(
        journal: EventJournal,
        timeoutMs: Long = 10_000,
        enough: (List<EventLoss>) -> Boolean,
    ): List<EventLoss> = withTimeout(timeoutMs) {
        val collected = mutableListOf<EventLoss>()
        while (!enough(collected)) {
            collected += journal.drain()
            delay(10)
        }
        collected
    }

    @AfterEach
    fun tearDown() = runBlocking {
        gateway?.stop()
        gateway?.close()
        scope.cancel()
    }

    private fun frames(count: Int): (top.regadpole.kook.gateway.transport.KookWsListener) -> Unit = { listener ->
        listener.onFrame(KookWsFrame.Text(helloFrame()))
        for (i in 1..count) {
            listener.onFrame(KookWsFrame.Text(eventFrame(i, messageBody("m" + i))))
        }
    }

    @Test
    fun `SHED 队列满时丢弃并逐条记账`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(100)
        val handled = AtomicInteger()
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 1,
                consumerCount = 1,
                overflow = OverflowPolicy.SHED,
                handlerTimeout = 30.seconds,
            ),
            transport = ws,
            onEvent = {
                handled.incrementAndGet()
                delay(50)
            },
        )
        gateway = gw
        gw.start(scope)

        // 等读循环把 100 帧全吐完。
        val losses = awaitLosses(gw.journal) { list ->
            list.count { it.reason == LossReason.QUEUE_OVERFLOW } >= 90
        }
        val overflow = losses.count { it.reason == LossReason.QUEUE_OVERFLOW }
        assertTrue(overflow >= 90, "QUEUE_OVERFLOW 应接近 99，实际 " + overflow)
        // 记账数 + 处理数 ≈ 总数，没有凭空消失的事件。
        assertTrue(handled.get() + overflow <= 100)
    }

    @Test
    fun `BLOCK 策略零丢失`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(20)
        val handled = AtomicInteger()
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 1,
                consumerCount = 1,
                overflow = OverflowPolicy.BLOCK,
                handlerTimeout = 30.seconds,
            ),
            transport = ws,
            onEvent = {
                handled.incrementAndGet()
                delay(5)
            },
        )
        gateway = gw
        gw.start(scope)

        withTimeout(15_000) {
            while (handled.get() < 20) delay(10)
        }
        assertEquals(0L, gw.journal.lossCount, "BLOCK 不应丢任何事件")
    }

    @Test
    fun `并发上限由消费者数量决定`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(40)
        val inFlight = AtomicInteger()
        val peak = AtomicInteger()
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 256,
                consumerCount = 4,
                overflow = OverflowPolicy.BLOCK,
                handlerTimeout = 30.seconds,
            ),
            transport = ws,
            onEvent = {
                val now = inFlight.incrementAndGet()
                peak.accumulateAndGet(now) { a, b -> if (a > b) a else b }
                delay(50)
                inFlight.decrementAndGet()
            },
        )
        gateway = gw
        gw.start(scope)

        withTimeout(15_000) {
            while (peak.get() == 0) delay(10)
            delay(500)
        }
        assertTrue(peak.get() <= 4, "在飞数量不得超过 consumerCount，实际 " + peak.get())
        assertEquals(4, peak.get(), "4 个消费者应当都能跑满")
    }

    @Test
    fun `handler 超时记入 HANDLER_TIMEOUT`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(1)
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 8,
                consumerCount = 1,
                overflow = OverflowPolicy.BLOCK,
                handlerTimeout = 100.milliseconds,
            ),
            transport = ws,
            onEvent = { delay(10_000) },
        )
        gateway = gw
        gw.start(scope)

        val losses = awaitLosses(gw.journal) { list ->
            list.any { it.reason == LossReason.HANDLER_TIMEOUT }
        }
        assertTrue(losses.any { it.reason == LossReason.HANDLER_TIMEOUT })
    }

    @Test
    fun `runInterruptible 能把阻塞 handler 真的打断`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(1)
        val interrupted = java.util.concurrent.atomic.AtomicBoolean(false)
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 8,
                consumerCount = 1,
                overflow = OverflowPolicy.BLOCK,
                handlerTimeout = 200.milliseconds,
                interruptibleHandlers = true,
            ),
            transport = ws,
            onEvent = {
                // Thread.sleep 不响应协程取消，只有 runInterruptible 的中断才能叫醒它。
                try {
                    Thread.sleep(10_000)
                } catch (e: InterruptedException) {
                    interrupted.set(true)
                    throw e
                }
            },
        )
        gateway = gw
        gw.start(scope)

        // 中断标志在 handler 的 catch 里先置位，HANDLER_TIMEOUT 要等 dispatchWithTimeout 的
        // 恢复路径才记账：必须分别等两件事都发生，不能任一发生就退出等待。
        withTimeout(10_000) {
            while (!interrupted.get()) delay(10)
        }
        val losses = awaitLosses(gw.journal) { list ->
            list.any { it.reason == LossReason.HANDLER_TIMEOUT }
        }
        assertTrue(interrupted.get(), "阻塞 handler 应收到 InterruptedException")
        assertTrue(losses.any { it.reason == LossReason.HANDLER_TIMEOUT })
    }

    @Test
    fun `多消费者确实并行而不是串行`() = runBlocking {
        val ws = FakeWsTransport()
        ws.script = frames(40)
        val done = AtomicInteger()
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(
                compression = false,
                eventQueueCapacity = 256,
                consumerCount = 4,
                overflow = OverflowPolicy.BLOCK,
                handlerTimeout = 30.seconds,
            ),
            transport = ws,
            onEvent = {
                delay(50)
                done.incrementAndGet()
            },
        )
        gateway = gw
        val startedAt = System.nanoTime()
        gw.start(scope)

        withTimeout(20_000) {
            while (done.get() < 40) delay(5)
        }
        // 40 条 × 50ms：串行要 2s，4 个消费者约 500ms。给足调度余量后仍应远低于串行。
        val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
        assertTrue(elapsedMs < 1_500, "40 条 50ms 应并行完成，实际耗时 " + elapsedMs + "ms")
    }
}
