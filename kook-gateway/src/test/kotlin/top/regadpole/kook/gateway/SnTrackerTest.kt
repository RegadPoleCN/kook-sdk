// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * sn 追踪测试。
 *
 * 语义是 at-most-once：resumeSn 回的是「已收到的最大 sn」，
 * 不是「已处理的最大 sn」。重复执行 /ban 比丢一次更难排查。
 */
class SnTrackerTest {

    private fun d(n: Int): JsonObject = buildJsonObject { put("n", n) }

    @Test
    fun sequentialFramesAreDeliveredInOrder() {
        val tracker = SnTracker()
        assertEquals(listOf(1, 2, 3), (1..3).flatMap { tracker.offer(it, d(it)) }.map { it.first })
        assertEquals(3, tracker.resumeSn)
    }

    @Test
    fun duplicateIsDropped() {
        val tracker = SnTracker()
        tracker.offer(1, d(1))
        assertTrue(tracker.offer(1, d(1)).isEmpty())
        assertTrue(tracker.offer(0, d(0)).isNotEmpty(), "sn=0 不过滤")
    }

    @Test
    fun outOfOrderIsHeldThenFlushed() {
        val tracker = SnTracker()
        assertTrue(tracker.offer(3, d(3)).isEmpty())
        assertTrue(tracker.offer(2, d(2)).isEmpty())
        // 3 与 2 都在水位之上，两条都挂在 pending 里等 1。",
        assertEquals(2, tracker.pendingSize)
        val ready = tracker.offer(1, d(1))
        assertEquals(listOf(1, 2, 3), ready.map { it.first })
        assertEquals(0, tracker.pendingSize)
        assertEquals(3, tracker.resumeSn)
    }

    @Test
    fun gapIsReported() {
        val gaps = mutableListOf<LostRange>()
        val tracker = SnTracker(onGap = { gaps += it })
        tracker.offer(1, d(1))
        tracker.offer(5, d(5))
        assertEquals(1, gaps.size)
        assertEquals(LostRange(2, 4), gaps[0])
        assertEquals(3, gaps[0].count)
    }

    @Test
    fun pendingOverflowDropsOldest() {
        val tracker = SnTracker(pendingLimit = 2)
        tracker.offer(10, d(10))
        tracker.offer(11, d(11))
        tracker.offer(12, d(12))
        assertEquals(2, tracker.pendingSize)
    }

    @Test
    fun resetClearsWatermark() {
        val tracker = SnTracker()
        tracker.offer(1, d(1))
        tracker.offer(3, d(3))
        val dropped = tracker.reset()
        assertEquals(listOf(3), dropped.map { it.first })
        assertEquals(0, tracker.resumeSn)
        assertEquals(0, tracker.pendingSize)
    }
}
