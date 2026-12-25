// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.coroutines.runBlocking
import top.regadpole.kook.KookApiException
import top.regadpole.kook.http.ratelimit.MessageQuota
import top.regadpole.kook.http.ratelimit.NoopRateLimiter
import top.regadpole.kook.http.ratelimit.QuotaAwareRateLimiter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * 消息配额。
 *
 * 这是全库唯一「服务端不报错但会静默丢消息」的限制，所以测试重点不是计数对不对，
 * 而是**它有没有在正确的时机叫停**。
 */
internal class MessageQuotaTest {

    @Test
    fun `只有六个接口计入配额`() {
        val quota = MessageQuota(dailyLimit = 100)
        val counted = listOf(
            "message-create",
            "message-update",
            "direct-message-create",
            "direct-message-update",
            "thread-create",
            "thread-reply",
        )
        counted.forEach { assertTrue(quota.record(it), it) }
        assertEquals(6, quota.usedToday)

        // 不在名单里的端点不计数。
        repeat(10) { assertTrue(quota.record("message-list")) }
        assertEquals(6, quota.usedToday)
    }

    @Test
    fun `临时消息不计配额`() {
        val quota = MessageQuota(dailyLimit = 5)
        repeat(20) { assertTrue(quota.record("message-create", temporary = true)) }
        assertEquals(0, quota.usedToday)
    }

    @Test
    fun `打满后 record 返回 false`() {
        val quota = MessageQuota(dailyLimit = 3)
        repeat(3) { assertTrue(quota.record("message-create")) }
        assertFalse(quota.record("message-create"))
        assertTrue(quota.exhausted)
        assertEquals(0, quota.remaining)
    }

    @Test
    fun `告警只在跨过阈值时回调一次`() {
        var alerts = 0
        val quota = MessageQuota(dailyLimit = 10, alertAt = 0.5) { _, _ -> alerts++ }
        repeat(4) { quota.record("message-create") }
        assertEquals(0, alerts)
        quota.record("message-create")
        assertEquals(1, alerts)
        repeat(4) { quota.record("message-create") }
        assertEquals(1, alerts, "同一天只告警一次")
    }

    @Test
    fun `窗口按北京时间 12 点切分`() {
        val zone = ZoneId.of("Asia/Shanghai")
        // 11:59 属于「前一天 12:00 起」的窗口；12:00 属于新窗口。
        val before = ZonedDateTime.of(2026, 12, 10, 11, 59, 0, 0, zone).toInstant()
        val after = ZonedDateTime.of(2026, 12, 10, 12, 0, 0, 0, zone).toInstant()

        val now = AtomicReference(before)
        val quota = MessageQuota(dailyLimit = 10, clock = { now.get() })
        repeat(5) { quota.record("message-create") }
        assertEquals(5, quota.usedToday)

        // 同一窗口内继续累加，不归零。
        now.set(before.plusSeconds(1))
        quota.rollIfNeeded()
        assertEquals(5, quota.usedToday, "11:59 还在同一窗口")

        now.set(after)
        quota.rollIfNeeded()
        assertEquals(0, quota.usedToday, "12:00 应当归零")
    }

    @Test
    fun `距离重置的时间不超过一天`() {
        val quota = MessageQuota()
        val until = quota.timeUntilReset(Instant.parse("2026-12-10T05:00:00Z"))
        assertTrue(until.toMinutes() in 1..(24 * 60), "实际 " + until)
    }

    @Test
    fun `配额打满时限流器抛 KookApiException`() {
        val quota = MessageQuota(dailyLimit = 1)
        val limiter = QuotaAwareRateLimiter(NoopRateLimiter, quota)
        runBlocking { limiter.acquire("message-create") }
        val error = assertThrows(KookApiException::class.java) {
            runBlocking { limiter.acquire("message-create") }
        }
        assertTrue(error.message!!.contains("配额"), "实际 " + error.message)
    }
}
