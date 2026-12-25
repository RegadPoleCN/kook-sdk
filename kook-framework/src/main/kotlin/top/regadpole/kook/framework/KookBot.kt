// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.framework.command.CommandRegistry
import top.regadpole.kook.gateway.EventJournal
import top.regadpole.kook.gateway.EventLoss
import top.regadpole.kook.gateway.GatewayConfig
import top.regadpole.kook.gateway.GatewayState
import top.regadpole.kook.gateway.KookDispatchers
import top.regadpole.kook.gateway.KookGateway
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.ratelimit.MessageQuota
import top.regadpole.kook.http.ratelimit.QuotaAwareRateLimiter
import top.regadpole.kook.http.ratelimit.RateLimiter
import top.regadpole.kook.http.ratelimit.TokenBucketRateLimiter

/**
 * 框架入口。
 *
 * 职责只有编排：把 HTTP 客户端、网关、事件总线、命令系统、缓存拼在一起，
 * 并把生命周期状态暴露成 [lifecycle]。所有真正的逻辑都在被编排的组件里。
 *
 * ```
 * val bot = KookBot {
 *     token = System.getenv("KOOK_TOKEN")
 * }
 * bot.on<TextMessageEvent> { println(it.base.content) }
 * bot.start()
 * ```
 *
 * 注意：一个 [KookBot] 实例对应一个 bot token，不能复用。
 */
public class KookBot internal constructor(
    public val config: KookBotConfig,
    private val components: Components,
    private val injectedGateway: KookGateway?,
    private val dispatchers: KookDispatchers,
) : AutoCloseable {

    public constructor(config: KookBotConfig) : this(
        config = config,
        components = Components.create(config),
        injectedGateway = null,
        dispatchers = KookDispatchers.defaults(),
    )

    /**
     * 可注入的组件包：配额计数器与 HTTP 客户端必须共用同一个实例。
     *
     * 不是公共 API；测试与框架内部用它替换真实网络。
     */
    internal class Components internal constructor(
        public val quota: MessageQuota?,
        public val client: KookClient,
    ) {
        internal companion object {
            internal fun create(config: KookBotConfig): Components {
                val quota = if (config.messageQuota.enabled) {
                    MessageQuota(
                        dailyLimit = config.messageQuota.dailyLimit,
                        alertAt = config.messageQuota.alertAt,
                        onAlert = config.messageQuota.onAlert,
                    )
                } else {
                    null
                }
                val client = KookClient(
                    token = config.token,
                    rateLimiter = buildRateLimiter(config.rateLimit.enabled, quota),
                    maxRetries = config.rateLimit.maxRetries,
                    acceptLanguage = config.acceptLanguage,
                )
                return Components(quota, client)
            }

            private fun buildRateLimiter(enabled: Boolean, quota: MessageQuota?): RateLimiter {
                val base: RateLimiter = if (enabled) {
                    TokenBucketRateLimiter()
                } else {
                    top.regadpole.kook.http.ratelimit.NoopRateLimiter
                }
                return if (quota != null) QuotaAwareRateLimiter(base, quota) else base
            }
        }
    }

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Default + job)

    private val stateFlow = MutableStateFlow<BotState>(BotState.Stopped)

    /** 生命周期状态。 */
    public val lifecycle: StateFlow<BotState> = stateFlow.asStateFlow()

    /**
     * 消息配额计数器。
     *
     * 契约事实：配额超限**不报错**，服务端静默丢消息。所以它不能靠限流兜底，
     * 必须自己数并在打满时主动抛异常——否则用户只会看到"消息发了但没出现"。
     */
    public val quota: MessageQuota? get() = components.quota

    private val client: KookClient get() = components.client

    /** HTTP 客户端。需要用未封装的接口时从这里拿。 */
    public val http: KookClient get() = client

    /** 事件总线。 */
    public val events: EventBus = EventBus { event, error ->
        // handler 异常只记录，绝不断开网关。
        onHandlerError?.invoke(event, error)
    }

    /** 实体缓存。 */
    public val cache: EntityCache = EntityCache(client)

    /** 会话管理。 */
    public val sessions: SessionManager = SessionManager()

    /** 命令注册表。 */
    public val commands: CommandRegistry = CommandRegistry()

    /** 调度器。任务随 bot 的 scope 一起取消。 */
    public val scheduler: Scheduler = Scheduler(scope)

    private var gateway: KookGateway? = null

    private var selfId: String? = null

    /** 当前 bot 自身的 id，启动后可用。 */
    public val self: String? get() = selfId

    /** handler 异常回调。 */
    public var onHandlerError: ((KookEvent, Throwable) -> Unit)? = null

    /**
     * 丢失台账。
     *
     * 配置了 [EventConfig.journal] 时返回它（哪怕还没启动），否则返回网关自建的那份，
     * 未启动时给空实现。这样用户可以在 `start()` 之前就把 `journal.losses` 订阅上，
     * 不会漏掉最早那批丢失。
     */
    public val journal: EventJournal
        get() = gateway?.journal ?: config.events.journal ?: EmptyJournal

    /**
     * 启动。
     *
     * 顺序：先 `/user/me` 拿 selfId（失败就直接抛，因为后续命令系统依赖它），
     * 再建网关并启动。返回时网关已经开始连接，但**不保证已连上**——
     * 连上与否看 [lifecycle]。
     */
    public suspend fun start() {
        if (stateFlow.value is BotState.Running) return
        stateFlow.value = BotState.Connecting

        val me = try {
            client.user.me()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            stateFlow.value = BotState.Failed(e)
            throw e
        }
        selfId = me.id

        val config = GatewayConfig(
            compression = this.config.compression,
            eventQueueCapacity = this.config.events.queueCapacity,
            consumerCount = this.config.events.consumerCount,
            overflow = this.config.events.overflow,
            handlerTimeout = this.config.events.handlerTimeout,
            interruptibleHandlers = this.config.events.interruptibleHandlers,
            shutdownGrace = this.config.events.shutdownGrace,
            lossRingCapacity = this.config.events.journalCapacity,
            lossSummaryInterval = this.config.events.lossSummaryInterval,
            onEventLoss = this.config.events.onEventLoss,
        )

        val gw = injectedGateway ?: KookGateway(
            client = client,
            config = config,
            dispatchers = dispatchers,
            onEvent = { event -> handleEvent(event) },
            journal = this.config.events.journal,
        )
        gateway = gw

        // 网关状态映射到 Bot 状态。Running 需要 selfId，所以在这里补上。
        scope.launch {
            gw.state.collect { gs ->
                stateFlow.value = when (gs) {
                    is GatewayState.Idle, is GatewayState.Stopped -> {
                        if (stateFlow.value is BotState.Failed) stateFlow.value else BotState.Stopped
                    }
                    is GatewayState.FetchingGateway, is GatewayState.Connecting, is GatewayState.Handshaking ->
                        BotState.Connecting
                    is GatewayState.Connected -> BotState.Running(me.id)
                    is GatewayState.Reconnecting -> BotState.Reconnecting(gs.attempt)
                    is GatewayState.Failed -> BotState.Failed(gs.cause)
                }
            }
        }

        gw.start(scope)
    }

    /**
     * 停止。
     *
     * 返回本次运行的丢失汇总。注意 [StopReport.lossCount] 是**总数**，
     * 而 [StopReport.losses] 受环形缓冲容量限制。
     */
    public suspend fun stop(): StopReport {
        val gw = gateway
        if (gw != null) {
            gw.stop()
            gateway = null
        }
        sessions.clear()
        stateFlow.value = BotState.Stopped
        return StopReport(
            losses = gw?.journal?.drain() ?: emptyList(),
            lossCount = gw?.journal?.lossCount ?: 0L,
        )
    }

    /** 非挂起快速关闭，用于 shutdown hook。 */
    override fun close() {
        gateway?.close()
        gateway = null
        client.close()
        job.cancel()
        dispatchers.close()
        stateFlow.value = BotState.Stopped
    }

    /**
     * 事件总入口。
     *
     * 顺序固定：先更新缓存（廉价，且命令系统会读缓存），再交给命令系统，
     * 最后广播给订阅者。命令系统优先是因为用户注册的命令应当先于通用监听器执行。
     */
    private suspend fun handleEvent(event: KookEvent) {
        cache.onEvent(event)
        try {
            commands.handle(event, this)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            onHandlerError?.invoke(event, e)
        }
        events.dispatch(event)
    }

    /**
     * 注册事件处理器。
     *
     * ```
     * bot.on<KMarkdownMessageEvent>(Priority.HIGH) { event -> ... }
     * ```
     */
    public inline fun <reified T : KookEvent> on(
        priority: Priority = Priority.NORMAL,
        noinline handler: suspend (T) -> Unit,
    ): Subscription = events.on<T>(priority, handler)

    /**
     * 注册命令。
     *
     * ```
     * bot.commands {
     *     command("ping") { execute { it.reply("pong") } }
     * }
     * ```
     */
    public fun commands(block: CommandRegistry.() -> Unit) {
        commands.block()
    }

    public companion object {
        /**
         * 便利引用。**只供用户代码使用**，库内部一律通过构造注入。
         *
         * - 重复赋值抛 [IllegalStateException]
         * - 未赋值就读取抛 [IllegalStateException]，消息里带修复代码
         * - 只持有引用，**不承担** `stop()` 生命周期职责：`stop()` 不会清理它
         *
         * 用 [java.util.concurrent.atomic.AtomicReference] 而不是 `synchronized`：
         * CAS 天然保证「只写一次」语义，读路径无锁。Kotlin 的自定义 getter/setter
         * 不能带 `@Volatile` 后备字段，所以必须用 AtomicReference 承载状态。
         */
        private val ref = java.util.concurrent.atomic.AtomicReference<KookBot?>(null)

        public var default: KookBot
            get() = ref.get() ?: error(
                "KookBot.default 未注册。先执行：KookBot.default = bot",
            )
            set(value) {
                if (!ref.compareAndSet(null, value)) {
                    error("KookBot.default 已注册为 " + ref.get() + "，不允许重复赋值")
                }
            }

        /** 仅供测试重置；生产代码不应调用。 */
        public fun clearDefault(): Unit = ref.set(null)
    }
}

/** 未启动时的空台账。 */
private object EmptyJournal : EventJournal {
    override fun recordLoss(loss: EventLoss) = Unit
    override val losses = kotlinx.coroutines.flow.MutableSharedFlow<EventLoss>()
    override val lossCount: Long = 0L
    override fun drain(): List<EventLoss> = emptyList()
}

/** DSL 工厂。 */
public fun KookBot(block: KookBotConfigBuilder.() -> Unit): KookBot {
    val builder = KookBotConfigBuilder()
    builder.block()
    return KookBot(builder.build())
}
