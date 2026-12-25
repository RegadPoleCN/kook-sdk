// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.ratelimit

import kotlinx.coroutines.delay
import java.util.concurrent.ConcurrentHashMap

/**
 * 默认限流器：按 `X-Rate-Limit-Bucket` 分桶的令牌桶。
 *
 * 设计取舍：
 * - **不猜限额**。KOOK 的限额只出现在响应头里，第一次请求之前无从得知，所以桶初始是
 *   「未知」状态，第一次调用直接放行，靠 [observe] 学到的 `remaining/reset` 才开始节流。
 * - **服务端是唯一真相**。本地计数只用于提前等，不用于放行判定：即使本地算错，
 *   最坏结果是多等一会儿或撞一次 429，而 429 由 [KookHttp] 兜底重试。
 * - **按 bucket 而不是按 operation**。KOOK 的桶是接口级别的（比如所有 message/create 共用一个桶），
 *   用 operation 做 key 会把同一个桶拆成很多份，等于没限流。
 */
public class TokenBucketRateLimiter(
    private val clock: () -> Long = System::currentTimeMillis,
) : RateLimiter {

    private class Bucket {
        @Volatile
        var limit: Int = -1

        @Volatile
        var remaining: Int = -1

        @Volatile
        var resetAt: Long = 0L
    }

    private val buckets: ConcurrentHashMap<String, Bucket> = ConcurrentHashMap()

    private fun bucket(name: String): Bucket = buckets.computeIfAbsent(name) { Bucket() }

    override suspend fun acquire(bucket: String) {
        val b = bucket(bucket)
        val now = clock()
        val waitMs: Long = synchronized(b) {
            if (b.limit <= 0) return@synchronized 0L
            if (b.remaining > 0) {
                b.remaining -= 1
                return@synchronized 0L
            }
            val untilReset = b.resetAt - now
            if (untilReset <= 0L) {
                // 窗口已经翻篇，服务端会给新配额，先乐观放行一个。
                b.remaining = 0
                0L
            } else {
                untilReset
            }
        }
        if (waitMs > 0L) delay(waitMs)
    }

    override fun observe(headers: RateLimitHeaders) {
        if (headers.limit < 0 && headers.remaining < 0) return
        val name = headers.bucket ?: return
        val b = bucket(name)
        synchronized(b) {
            if (headers.limit >= 0) b.limit = headers.limit
            if (headers.remaining >= 0) b.remaining = headers.remaining
            if (headers.reset >= 0) b.resetAt = clock() + headers.reset.toLong() * 1000L
        }
    }

    override suspend fun onTooManyRequests(reset: Int): Boolean {
        // 服务端说「等这么久」就等；等得太久（超过 1 分钟）说明不是瞬时限流，交给调用方失败。
        if (reset > 60) return false
        if (reset > 0) delay(reset.toLong() * 1000L)
        return true
    }
}
