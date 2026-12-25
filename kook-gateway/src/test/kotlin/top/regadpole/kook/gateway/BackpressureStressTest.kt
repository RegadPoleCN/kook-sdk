// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Tag
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.Timeout
import top.regadpole.kook.gateway.transport.KookWsFrame
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds

/**
 * 设计尺度的背压压力测试：1000 条事件 × 1 秒 handler × 4 个消费者。
 *
 * 默认 test 任务通过 @Tag("slow") 排除；需要显式运行 ./gradlew :kook-gateway:slowTest。
 */
@Tag("slow")
@Timeout(300)
internal class BackpressureStressTest {

    @Test
    fun stress1000EventsWithOneSecondHandlerAndFourConsumers() = runBlocking {
        val total = 1000
        val ws = FakeWsTransport()
        ws.script = { listener ->
            listener.onFrame(KookWsFrame.Text(helloFrame()))
            for (i in 1..total) {
                listener.onFrame(KookWsFrame.Text(eventFrame(i, messageBody("m" + i))))
            }
        }

        val inFlight = AtomicInteger()
        val peak = AtomicInteger()
        val done = AtomicInteger()
        val gateway = KookGateway(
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
                delay(1.seconds)
                inFlight.decrementAndGet()
                done.incrementAndGet()
            },
        )
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val startedAt = System.nanoTime()
        gateway.start(scope)
        try {
            withTimeout(300_000) {
                while (done.get() < total) delay(100)
            }
            val elapsedMs = (System.nanoTime() - startedAt) / 1_000_000
            assertEquals(4, peak.get(), "最大在飞数量应等于 consumerCount，实际 " + peak.get())
            assertTrue(elapsedMs < 300_000, "1000 条 1 秒 handler 应远低于串行 1000 秒，实际 " + elapsedMs + "ms")
            assertEquals(0L, gateway.journal.lossCount, "BLOCK 策略不应丢事件")
        } finally {
            gateway.stop()
            gateway.close()
            scope.cancel()
        }
    }
}
