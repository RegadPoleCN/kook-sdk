// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.ratelimit

/** 服务端在每次响应里回传的限流头。 */
public class RateLimitHeaders(
    /** X-Rate-Limit-Limit：当前桶的容量。 */
    public val limit: Int = -1,
    /** X-Rate-Limit-Remaining：剩余可用次数。 */
    public val remaining: Int = -1,
    /** X-Rate-Limit-Reset：重置时间，单位秒（相对值）。 */
    public val reset: Int = -1,
    /** X-Rate-Limit-Bucket：桶名，不同桶互不影响。 */
    public val bucket: String? = null,
    /** X-Rate-Limit-Global：全局桶标记。 */
    public val global: Boolean = false,
) {
    public companion object {
        public val EMPTY: RateLimitHeaders = RateLimitHeaders()

        public fun parse(headers: Map<String, List<String>>): RateLimitHeaders {
            fun read(name: String): String? =
                headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

            fun int(name: String): Int = read(name)?.toIntOrNull() ?: -1

            return RateLimitHeaders(
                limit = int("X-Rate-Limit-Limit"),
                remaining = int("X-Rate-Limit-Remaining"),
                reset = int("X-Rate-Limit-Reset"),
                bucket = read("X-Rate-Limit-Bucket"),
                global = read("X-Rate-Limit-Global") != null,
            )
        }
    }
}

/**
 * 限流器。
 *
 * 服务端已经把「什么时候可以再发」写在响应头里了，盲目指数退避只会白等。
 * 屡次超速会导致 bot 被禁用，所以限流是硬需求，不是优化项。
 */
public interface RateLimiter {
    /** 在发起请求前调用，必要时挂起等待。 */
    public suspend fun acquire(bucket: String)

    /**
     * 带临时消息标记的版本。
     *
     * 临时消息（`temp_target_id`）不计入消息配额，所以配额计数器需要知道这一点。
     * 默认实现忽略该标记并转调 [acquire]。
     */
    public suspend fun acquire(bucket: String, temporary: Boolean) {
        acquire(bucket)
    }

    /** 每次响应后调用，把服务端的真实额度记下来。 */
    public fun observe(headers: RateLimitHeaders)

    /** 收到 429 时调用。[reset] 是服务端给出的重置秒数。返回 true 表示值得重试。 */
    public suspend fun onTooManyRequests(reset: Int): Boolean
}

/** 不限流的实现，给测试和「我自己管」的场景用。 */
public object NoopRateLimiter : RateLimiter {
    override suspend fun acquire(bucket: String): Unit = Unit

    override fun observe(headers: RateLimitHeaders): Unit = Unit

    // 不管理额度不等于放弃重试：429 重试是 [KookHttp] 的职责，
    // 这里没有意见，所以放行。否决重试会让「不限流」变成「一遇 429 就失败」。
    override suspend fun onTooManyRequests(reset: Int): Boolean = true
}
