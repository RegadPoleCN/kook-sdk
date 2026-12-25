// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.coroutines.runBlocking
import top.regadpole.kook.KookHttpException
import top.regadpole.kook.http.ratelimit.RateLimitHeaders
import top.regadpole.kook.http.ratelimit.TokenBucketRateLimiter
import top.regadpole.kook.http.transport.KookRequest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.atomic.AtomicLong

/**
 * 限流。
 *
 * 服务端把「什么时候可以再发」写在响应头里，所以这里测的是**我们有没有听**：
 * 学到 remaining=0 + reset=N 之后，下一次 acquire 必须真的等到 reset 之后。
 */
internal class RateLimitTest {

    private fun headers(
        limit: Int = 5,
        remaining: Int = 5,
        reset: Int = 10,
        bucket: String = "message/create",
    ): Map<String, List<String>> = mapOf(
        "X-Rate-Limit-Limit" to listOf(limit.toString()),
        "X-Rate-Limit-Remaining" to listOf(remaining.toString()),
        "X-Rate-Limit-Reset" to listOf(reset.toString()),
        "X-Rate-Limit-Bucket" to listOf(bucket),
    )

    @Test
    fun `五个限流头都被解析`() {
        val parsed = RateLimitHeaders.parse(headers(limit = 5, remaining = 0, reset = 12))
        assertEquals(5, parsed.limit)
        assertEquals(0, parsed.remaining)
        assertEquals(12, parsed.reset)
        assertEquals("message/create", parsed.bucket)
    }

    @Test
    fun `头名大小写不敏感`() {
        val parsed = RateLimitHeaders.parse(
            mapOf(
                "x-rate-limit-limit" to listOf("3"),
                "X-RATE-LIMIT-REMAINING" to listOf("1"),
                "X-Rate-Limit-Reset" to listOf("7"),
                "X-Rate-Limit-Bucket" to listOf("b"),
            ),
        )
        assertEquals(3, parsed.limit)
        assertEquals(1, parsed.remaining)
        assertEquals(7, parsed.reset)
    }

    @Test
    fun `缺失的头落到 -1 而不是 0`() {
        val parsed = RateLimitHeaders.parse(emptyMap())
        assertEquals(-1, parsed.limit)
        assertEquals(-1, parsed.remaining)
        assertEquals(-1, parsed.reset)
        assertEquals(null, parsed.bucket)
    }

    @Test
    fun `未知桶首次放行不猜限额`() = runBlocking {
        val clock = AtomicLong(0)
        val limiter = TokenBucketRateLimiter { clock.get() }
        // 从没 observe 过，limit 是 -1：必须立即放行，不能凭空等待。
        val start = System.currentTimeMillis()
        limiter.acquire("message/create")
        assertTrue(System.currentTimeMillis() - start < 500)
    }

    @Test
    fun `remaining 归零后等到 reset 才放行`() = runBlocking {
        val clock = AtomicLong(0)
        val limiter = TokenBucketRateLimiter { clock.get() }
        limiter.observe(RateLimitHeaders.parse(headers(limit = 5, remaining = 0, reset = 1)))

        val start = System.currentTimeMillis()
        limiter.acquire("message/create")
        val waited = System.currentTimeMillis() - start
        // reset=1 秒，允许调度误差但不允许「完全不等待」。
        assertTrue(waited >= 900, "应等待约 1 秒，实际 " + waited)
    }

    @Test
    fun `不同桶互不影响`() = runBlocking {
        val clock = AtomicLong(0)
        val limiter = TokenBucketRateLimiter { clock.get() }
        limiter.observe(
            RateLimitHeaders.parse(headers(limit = 5, remaining = 0, reset = 30, bucket = "message/create")),
        )
        // 另一个桶没有额度记录，必须立刻放行。
        val start = System.currentTimeMillis()
        limiter.acquire("channel/list")
        assertTrue(System.currentTimeMillis() - start < 500)
    }

    @Test
    fun `reset 过大视为非瞬时限流不重试`() = runBlocking {
        val limiter = TokenBucketRateLimiter { 0L }
        assertFalse(limiter.onTooManyRequests(300))
        assertTrue(limiter.onTooManyRequests(0))
    }

    @Test
    fun `429 超过上限后抛 KookHttpException`() = runBlocking {
        val transport = FakeTransport()
        repeat(5) {
            transport.enqueue(429, "{\"code\":0}", headers(remaining = 0, reset = 1))
        }
        val http = KookHttp(transport, "token", top.regadpole.kook.http.ratelimit.NoopRateLimiter, maxRetries = 2)
        val request = KookRequest(top.regadpole.kook.http.transport.KookHttpMethod.GET, "/user/me", operation = "user-me")
        val error = runCatching { http.execute(request) }.exceptionOrNull()
        assertTrue(error is KookHttpException, "实际 " + error)
        // 首次 + 2 次重试 = 3 次请求。
        assertEquals(3, transport.requests.size)
    }
}