package top.regadpole.kook.framework

import top.regadpole.kook.gateway.EventJournal
import top.regadpole.kook.gateway.EventLoss
import top.regadpole.kook.gateway.OverflowPolicy
import kotlin.time.Duration.Companion.milliseconds

/**
 * 配置对象的 Java 互操作桥。
 *
 * Kotlin 侧请直接用 DSL（`KookBot { events { handlerTimeout = 30.seconds } }`）。
 * 这里存在的原因只有一个：[EventConfig] 的 `Duration` 字段是 value class，
 * 在 JVM 上会把构造器改名为 `EventConfig(int, int, ..., long, ...)` 并把
 * setter 变成 `setHandlerTimeout-LRDsOJo`，Java 无法直接调用。
 *
 * 这些工厂接收毫秒数，避免 Java 用户接触 Kotlin 的 Duration 编码。
 */
public object JavaConfigs {

    /** 用毫秒构造 [EventConfig]。 */
    @JvmStatic
    public fun eventConfig(
        queueCapacity: Int = 2048,
        consumerCount: Int = 64,
        overflow: OverflowPolicy = OverflowPolicy.SHED,
        handlerTimeoutMillis: Long = 30_000L,
        interruptibleHandlers: Boolean = false,
        shutdownGraceMillis: Long = 5_000L,
        journalCapacity: Int = 1024,
        journal: EventJournal? = null,
        lossSummaryIntervalMillis: Long = 60_000L,
        onEventLoss: ((EventLoss) -> Unit)? = null,
    ): EventConfig = EventConfig(
        queueCapacity = queueCapacity,
        consumerCount = consumerCount,
        overflow = overflow,
        handlerTimeout = handlerTimeoutMillis.milliseconds,
        interruptibleHandlers = interruptibleHandlers,
        shutdownGrace = shutdownGraceMillis.milliseconds,
        journalCapacity = journalCapacity,
        journal = journal,
        lossSummaryInterval = lossSummaryIntervalMillis.milliseconds,
        onEventLoss = onEventLoss,
    )

    /** 构造 [RateLimitConfig]。 */
    @JvmStatic
    public fun rateLimitConfig(enabled: Boolean = true, maxRetries: Int = 3): RateLimitConfig =
        RateLimitConfig(enabled = enabled, maxRetries = maxRetries)

    /** 构造 [MessageQuotaConfig]。 */
    @JvmStatic
    public fun messageQuotaConfig(
        enabled: Boolean = true,
        dailyLimit: Int = 10_000,
        alertAt: Double = 0.9,
        onAlert: ((used: Int, limit: Int) -> Unit)? = null,
    ): MessageQuotaConfig = MessageQuotaConfig(
        enabled = enabled,
        dailyLimit = dailyLimit,
        alertAt = alertAt,
        onAlert = onAlert,
    )

    /** 构造 [KookBotConfig]。 */
    @JvmStatic
    public fun botConfig(
        token: String,
        compression: Boolean = true,
        rateLimit: RateLimitConfig = RateLimitConfig(),
        messageQuota: MessageQuotaConfig = MessageQuotaConfig(),
        events: EventConfig = EventConfig(),
        acceptLanguage: String = "zh-cn",
    ): KookBotConfig = KookBotConfig(
        token = token,
        compression = compression,
        rateLimit = rateLimit,
        messageQuota = messageQuota,
        events = events,
        acceptLanguage = acceptLanguage,
    )
}
