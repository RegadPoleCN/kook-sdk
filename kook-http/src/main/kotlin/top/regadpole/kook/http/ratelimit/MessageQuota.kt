// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.ratelimit

import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.atomic.AtomicInteger

/**
 * 开发者维度的消息配额计数器。
 *
 * 契约事实（contract/docs/message-quota.md）：单个开发者每天 10000 条，
 * 北京时间 12:00 重置，只有 6 个接口计入：
 * message/create、message/update、direct-message/create、direct-message/update、
 * thread/create、thread/reply。临时消息（temp_target_id）不计。
 *
 * 配额超限不会报错，只会静默丢消息——这是它必须被单独计数、而不是靠限流兜底的原因。
 *
 * 计数窗口按北京时间切分，所以这里显式用 [RESET_ZONE]，不要用系统默认时区。
 */
public class MessageQuota(
    /** 每日上限。默认 10000。 */
    public val dailyLimit: Int = 10_000,
    /** 告警阈值（0..1）。达到时回调一次，每天一次。默认 0.9。 */
    public val alertAt: Double = 0.9,
    /**
     * 时间源。默认系统时钟；测试注入固定时钟，避免「窗口边界」这类断言
     * 只能靠真实时间碰运气。
     *
     * 放在 [onAlert] **之前**：回调必须是最后一个参数，否则尾随 lambda
     * 会绑到 clock 上，写成 `MessageQuota(...) { _, _ -> ... }` 就编译不过。
     */
    private val clock: () -> Instant = Instant::now,
    /** 达到阈值时的回调。 */
    private val onAlert: ((used: Int, limit: Int) -> Unit)? = null,
) {

    public companion object {
        /** 配额按北京时间 12:00 重置。 */
        public val RESET_ZONE: ZoneId = ZoneId.of("Asia/Shanghai")

        /** 计入配额的 6 个 operationId。 */
        public val COUNTED_OPERATIONS: Set<String> = setOf(
            "message-create",
            "message-update",
            "direct-message-create",
            "direct-message-update",
            "thread-create",
            "thread-reply",
        )

        /** 临时消息的字段名。带它的请求不计配额。 */
        public const val TEMP_FIELD: String = "temp_target_id"
    }

    private val used = AtomicInteger(0)
    private var windowStart: ZonedDateTime = currentWindow(clock())
    private var alerted = false

    /** 当前窗口已用条数。 */
    public val usedToday: Int get() = used.get()

    /** 剩余条数。 */
    public val remaining: Int get() = (dailyLimit - used.get()).coerceAtLeast(0)

    /** 配额是否已满。 */
    public val exhausted: Boolean get() = used.get() >= dailyLimit

    /**
     * 记一条消息。
     *
     * @param operation 端点 operationId
     * @param temporary 是否为临时消息（temp_target_id 非空）
     * @return true 表示这次可以发；false 表示配额已满，调用方应当放弃。
     */
    public fun record(operation: String, temporary: Boolean = false): Boolean {
        rollIfNeeded(clock())
        if (temporary || operation !in COUNTED_OPERATIONS) return true
        val now = used.incrementAndGet()
        if (!alerted && dailyLimit > 0 && now >= dailyLimit * alertAt) {
            alerted = true
            onAlert?.invoke(now, dailyLimit)
        }
        return now <= dailyLimit
    }

    /** 手动推进窗口（测试用；正常运行由 [record] 自动触发）。 */
    public fun rollIfNeeded(now: Instant = clock()) {
        val window = currentWindow(now)
        synchronized(this) {
            if (window.isAfter(windowStart)) {
                windowStart = window
                used.set(0)
                alerted = false
            }
        }
    }

    /** 距离下次重置还有多久。 */
    public fun timeUntilReset(now: Instant = clock()): Duration {
        val zoned = now.atZone(RESET_ZONE)
        var next = zoned.withHour(12).withMinute(0).withSecond(0).withNano(0)
        if (!next.isAfter(zoned)) next = next.plusDays(1)
        return Duration.between(zoned, next)
    }

    private fun currentWindow(now: Instant): ZonedDateTime {
        val zoned = now.atZone(RESET_ZONE)
        // 12:00 之前属于前一天的那个窗口。
        val day = if (zoned.hour < 12) zoned.minusDays(1) else zoned
        return day.withHour(12).withMinute(0).withSecond(0).withNano(0)
    }
}

/**
 * 把 [MessageQuota] 挂到限流器上。
 *
 * 调用方什么都不用改：acquire(bucket) 的 bucket 就是 operationId，
 * 计数器因此能知道这次是哪个端点。
 */
public class QuotaAwareRateLimiter(
    private val delegate: RateLimiter,
    public val quota: MessageQuota,
) : RateLimiter {

    override suspend fun acquire(bucket: String): Unit = acquire(bucket, temporary = false)

    override suspend fun acquire(bucket: String, temporary: Boolean) {
        if (!quota.record(bucket, temporary)) {
            throw top.regadpole.kook.KookApiException(
                code = 0,
                apiMessage = "消息配额已用尽（每日 " + quota.dailyLimit + " 条，北京时间 12:00 重置）",
                operation = bucket,
            )
        }
        delegate.acquire(bucket, temporary)
    }

    override fun observe(headers: RateLimitHeaders): Unit = delegate.observe(headers)

    override suspend fun onTooManyRequests(reset: Int): Boolean = delegate.onTooManyRequests(reset)
}
