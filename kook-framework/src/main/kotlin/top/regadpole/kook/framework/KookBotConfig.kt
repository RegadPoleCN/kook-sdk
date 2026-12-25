// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import top.regadpole.kook.gateway.EventJournal
import top.regadpole.kook.gateway.EventLoss
import top.regadpole.kook.gateway.OverflowPolicy
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

/**
 * 事件相关配置。
 *
 * 这里的每一项都直接对应下文的并发模型，改任何一项都会改变丢失形态。
 */
public data class EventConfig(
    /** 有界通道容量。满了以后按 [overflow] 处理。 */
    public val queueCapacity: Int = 2048,
    /** 消费者数量 = 真正的并发闸门。**不是**每事件一个协程。 */
    public val consumerCount: Int = 64,
    /** 满了怎么办：丢并记账，还是反压。 */
    public val overflow: OverflowPolicy = OverflowPolicy.SHED,
    /** 单次 handler 超时。超时计入 HANDLER_TIMEOUT。 */
    public val handlerTimeout: Duration = 30.seconds,
    /** 超时时是否用线程中断（对阻塞调用有效，对纯协程无效）。 */
    public val interruptibleHandlers: Boolean = false,
    /** 停止时等待消费者排空的上限。 */
    public val shutdownGrace: Duration = 5.seconds,
    /** 丢失台账的环形缓冲容量。 */
    public val journalCapacity: Int = 1024,
    /**
     * 自定义丢失台账。null 表示用默认环形缓冲（容量 [journalCapacity]）。
     *
     * 需要完整审计时传 `EventJournal.appending(Path)`——那是唯一能覆盖
     * SIGKILL / OOM / 断电的实现，代价是 IO 进入记账路径。
     */
    public val journal: EventJournal? = null,
    /** 周期汇总的间隔。 */
    public val lossSummaryInterval: Duration = 60.seconds,
    /** 丢失回调。同步执行，务必只做记账/打日志。 */
    public val onEventLoss: ((EventLoss) -> Unit)? = null,
) {
    /**
     * 用毫秒构造 [EventConfig]，供 Java 门面调用。
     *
     * Java 不能直接调用带 value class 字段和多默认参数的 Kotlin 构造器，
     * 统一走这个工厂；主模块保持零 JvmStatic / JvmOverloads 注解。
     */
    public companion object {
        public fun fromMillis(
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
    }
}

/** 限流配置。 */
public data class RateLimitConfig(
    public val enabled: Boolean = true,
    /** 429 的最大重试次数。 */
    public val maxRetries: Int = 3,
)

/**
 * 消息配额配置。
 *
 * KOOK 对开发者维度有单日 10000 条的限制（北京时间 12:00 重置），
 * 只有 6 个接口计入：message/create、message/update、direct-message/create、
 * direct-message/update、thread/create、thread/reply。
 */
public data class MessageQuotaConfig(
    public val enabled: Boolean = true,
    public val dailyLimit: Int = 10_000,
    /** 用到多少比例时告警。 */
    public val alertAt: Double = 0.9,
    /**
     * 达到 [alertAt] 时的回调，参数是 `(used, limit)`。
     *
     * 契约事实：配额打满后服务端**静默丢消息**，不返回错误。所以告警不能只在
     * 打满时发——那时已经晚了，必须按比例提前告警。
     */
    public val onAlert: ((used: Int, limit: Int) -> Unit)? = null,
)

/**
 * Bot 的完整配置。
 *
 * 用 DSL 构造（见 [KookBot] 的工厂函数），不用命名参数堆砌：
 * ```
 * val bot = KookBot {
 *     token = System.getenv("KOOK_TOKEN")
 *     compression = true
 *     events { queueCapacity = 4096 }
 * }
 * ```
 *
 * **注意**：本类含凭据字段（token），请勿整体打印或写入日志。
 */
public data class KookBotConfig(
    public val token: String,
    /** 对应 `/gateway/index?compress`，必须与网关 URL 的 compress 一致。 */
    public val compression: Boolean = true,
    public val rateLimit: RateLimitConfig = RateLimitConfig(),
    public val messageQuota: MessageQuotaConfig = MessageQuotaConfig(),
    public val events: EventConfig = EventConfig(),
    /**
     * 每个 HTTP 请求默认带的 `Accept-Language`。
     *
     * 默认 `zh-cn`：KOOK 的错误 message 只有中文版是完整的，英文版缺字段。
     */
    public val acceptLanguage: String = "zh-cn",
) {
    init {
        require(token.isNotBlank()) { "token 不能为空" }
        require(events.queueCapacity > 0) { "queueCapacity 必须为正" }
        require(events.consumerCount > 0) { "consumerCount 必须为正" }
        require(events.journalCapacity > 0) { "journalCapacity 必须为正" }
        require(messageQuota.alertAt in 0.0..1.0) { "alertAt 必须在 0..1 之间" }
    }
}

/**
 * 停止报告。
 *
 * [losses] 是本次运行期间记录到的全部丢失（环形缓冲可能已经覆盖掉更早的），
 * [lossCount] 是**总数**，不会因为环形覆盖而变小。
 */
public data class StopReport(
    public val losses: List<EventLoss>,
    public val lossCount: Long,
)

// ---------------------------------------------------------------- DSL

/** 事件配置 DSL 作用域。 */
public class EventConfigBuilder internal constructor() {
    public var queueCapacity: Int = 2048
    public var consumerCount: Int = 64
    public var overflow: OverflowPolicy = OverflowPolicy.SHED
    public var handlerTimeout: Duration = 30.seconds
    public var interruptibleHandlers: Boolean = false
    public var shutdownGrace: Duration = 5.seconds
    public var journalCapacity: Int = 1024
    public var journal: EventJournal? = null
    public var lossSummaryInterval: Duration = 60.seconds
    public var onEventLoss: ((EventLoss) -> Unit)? = null

    internal fun build(): EventConfig = EventConfig(
        queueCapacity = queueCapacity,
        consumerCount = consumerCount,
        overflow = overflow,
        handlerTimeout = handlerTimeout,
        interruptibleHandlers = interruptibleHandlers,
        shutdownGrace = shutdownGrace,
        journalCapacity = journalCapacity,
        journal = journal,
        lossSummaryInterval = lossSummaryInterval,
        onEventLoss = onEventLoss,
    )
}

/** 限流配置 DSL 作用域。 */
public class RateLimitConfigBuilder internal constructor() {
    public var enabled: Boolean = true
    public var maxRetries: Int = 3

    internal fun build(): RateLimitConfig = RateLimitConfig(enabled, maxRetries)
}

/** 消息配额配置 DSL 作用域。 */
public class MessageQuotaConfigBuilder internal constructor() {
    public var enabled: Boolean = true
    public var dailyLimit: Int = 10_000
    public var alertAt: Double = 0.9
    public var onAlert: ((used: Int, limit: Int) -> Unit)? = null

    internal fun build(): MessageQuotaConfig = MessageQuotaConfig(enabled, dailyLimit, alertAt, onAlert)
}

/** Bot 配置 DSL 作用域。 */
public class KookBotConfigBuilder internal constructor() {
    public var token: String = ""
    public var compression: Boolean = true
    public var acceptLanguage: String = "zh-cn"

    private var rateLimitBuilder: RateLimitConfigBuilder? = null
    private var messageQuotaBuilder: MessageQuotaConfigBuilder? = null
    private var eventBuilder: EventConfigBuilder? = null

    public fun rateLimit(block: RateLimitConfigBuilder.() -> Unit) {
        val builder = rateLimitBuilder ?: RateLimitConfigBuilder().also { rateLimitBuilder = it }
        builder.block()
    }

    public fun messageQuota(block: MessageQuotaConfigBuilder.() -> Unit) {
        val builder = messageQuotaBuilder ?: MessageQuotaConfigBuilder().also { messageQuotaBuilder = it }
        builder.block()
    }

    public fun events(block: EventConfigBuilder.() -> Unit) {
        val builder = eventBuilder ?: EventConfigBuilder().also { eventBuilder = it }
        builder.block()
    }

    internal fun build(): KookBotConfig = KookBotConfig(
        token = token,
        compression = compression,
        rateLimit = rateLimitBuilder?.build() ?: RateLimitConfig(),
        messageQuota = messageQuotaBuilder?.build() ?: MessageQuotaConfig(),
        events = eventBuilder?.build() ?: EventConfig(),
        acceptLanguage = acceptLanguage,
    )
}
