// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.event.EventDecoder

/** 事件总线测试：优先级、类型匹配、异常隔离、取消。 */
class EventBusTest {

    /** 用一个未识别的 type 造事件：UnknownEvent 的构造器是 internal，测试只能走解码器。 */
    private fun unknown(type: Int = 99): KookEvent =
        EventDecoder.decode(buildJsonObject { put("type", type) })

    @Test
    fun handlersReceiveMatchingType() = runBlocking {
        val bus = EventBus()
        var count = 0
        bus.on<KookEvent> { count++ }
        bus.dispatch(unknown())
        assertEquals(1, count)
    }

    @Test
    fun priorityOrderIsRespected() = runBlocking {
        val bus = EventBus()
        val order = mutableListOf<String>()
        bus.on<KookEvent>(Priority.LOW) { order += "low" }
        bus.on<KookEvent>(Priority.HIGHEST) { order += "highest" }
        bus.on<KookEvent>(Priority.NORMAL) { order += "normal" }
        bus.dispatch(unknown())
        assertEquals(listOf("highest", "normal", "low"), order)
    }

    @Test
    fun exceptionDoesNotStopOtherHandlers() = runBlocking {
        val errors = mutableListOf<Throwable>()
        val bus = EventBus(onHandlerError = { _, e -> errors += e })
        var second = false
        bus.on<KookEvent>(Priority.HIGH) { error("boom") }
        bus.on<KookEvent>(Priority.LOW) { second = true }
        bus.dispatch(unknown())
        assertTrue(second)
        assertEquals(1, errors.size)
    }

    @Test
    fun closeRemovesHandler() = runBlocking {
        val bus = EventBus()
        var count = 0
        val sub = bus.on<KookEvent> { count++ }
        bus.dispatch(unknown())
        sub.close()
        bus.dispatch(unknown())
        assertEquals(1, count)
        assertEquals(0, bus.size)
    }

    @Test
    fun monitorCannotBeRemoved() = runBlocking {
        val bus = EventBus()
        var count = 0
        val sub = bus.on<KookEvent>(Priority.MONITOR) { count++ }
        sub.close()
        bus.dispatch(unknown())
        assertEquals(1, count, "MONITOR 只观察，关不掉")
    }

    @Test
    fun clearRemovesEverything() = runBlocking {
        val bus = EventBus()
        bus.on<KookEvent> { }
        bus.on<KookEvent> { }
        assertEquals(2, bus.size)
        bus.clear()
        assertEquals(0, bus.size)
    }

    @Test
    fun noHandlerMeansNoError() = runBlocking {
        EventBus().dispatch(unknown())
    }
}
