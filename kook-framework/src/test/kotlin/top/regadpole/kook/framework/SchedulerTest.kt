// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

/** 调度器与 cron 解析。 */
class SchedulerTest {

    @Test
    fun fixedDelayRunsRepeatedly() = runBlocking {
        val scheduler = Scheduler(this)
        var count = 0
        val task = scheduler.scheduleAtFixedDelay(10.milliseconds) {
            count++
        }
        kotlinx.coroutines.delay(200)
        task.cancel()
        assertTrue(count >= 3, "实际跑了 " + count + " 次")
        assertFalse(task.active)
    }

    @Test
    fun onceRunsAfterDelay() = runBlocking {
        val scheduler = Scheduler(this)
        var done = false
        scheduler.scheduleOnce(20.milliseconds) { done = true }
        kotlinx.coroutines.delay(200)
        assertTrue(done)
    }

    @Test
    fun cancelStopsFutureRuns() = runBlocking {
        val scheduler = Scheduler(this)
        var count = 0
        val task = scheduler.scheduleAtFixedDelay(10.milliseconds) { count++ }
        kotlinx.coroutines.delay(80)
        task.cancel()
        val frozen = count
        kotlinx.coroutines.delay(120)
        assertEquals(frozen, count)
    }

    @Test
    fun nonPositiveIntervalRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            Scheduler(kotlinx.coroutines.GlobalScope).scheduleAtFixedDelay(0.minutes) {}
        }
    }

    @Test
    fun cronEveryFiveMinutes() {
        val cron = CronExpression("*/5 * * * *")
        assertTrue(cron.matches(at("2026-01-01T10:05")))
        assertTrue(cron.matches(at("2026-01-01T10:00")))
        assertFalse(cron.matches(at("2026-01-01T10:03")))
    }

    @Test
    fun cronDailyAtNine() {
        val cron = CronExpression("0 9 * * *")
        assertTrue(cron.matches(at("2026-01-01T09:00")))
        assertFalse(cron.matches(at("2026-01-01T09:01")))
        assertFalse(cron.matches(at("2026-01-01T21:00")))
    }

    @Test
    fun cronWeekdayRange() {
        // 周一到周五 10:00。2026-01-05 是周一。
        val cron = CronExpression("0 10 * * 1-5")
        assertTrue(cron.matches(at("2026-01-05T10:00")))
        assertFalse(cron.matches(at("2026-01-04T10:00")))
    }

    @Test
    fun cronSundayIsZero() {
        val cron = CronExpression("0 10 * * 0")
        // 2026-01-04 是周日，java.time 的 dayOfWeek 是 7，cron 里要按 0 处理。
        assertTrue(cron.matches(at("2026-01-04T10:00")))
    }

    @Test
    fun cronNextIsStrictlyAfter() {
        val cron = CronExpression("0 9 * * *")
        val next = cron.next(at("2026-01-01T09:00"))
        assertEquals(at("2026-01-02T09:00"), next)
    }

    @Test
    fun cronImpossibleReturnsNull() {
        // 2 月 30 日永远不存在。
        val cron = CronExpression("0 0 30 2 *")
        assertNull(cron.next(at("2026-01-01T00:00")))
    }

    @Test
    fun cronRejectsWrongFieldCount() {
        assertThrows(IllegalArgumentException::class.java) { CronExpression("* * *") }
    }

    @Test
    fun cronRejectsOutOfRange() {
        assertThrows(IllegalArgumentException::class.java) { CronExpression("99 * * * *") }
    }

    @Test
    fun cronListAndStep() {
        val cron = CronExpression("0,30 8-10 * * *")
        assertTrue(cron.matches(at("2026-01-01T08:00")))
        assertTrue(cron.matches(at("2026-01-01T10:30")))
        assertFalse(cron.matches(at("2026-01-01T09:15")))
    }

    private fun at(iso: String): ZonedDateTime =
        ZonedDateTime.of(java.time.LocalDateTime.parse(iso), ZoneId.of("Asia/Shanghai"))
}
