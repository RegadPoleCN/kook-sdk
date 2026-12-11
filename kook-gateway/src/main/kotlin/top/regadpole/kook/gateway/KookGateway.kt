package top.regadpole.kook.gateway

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import top.regadpole.kook.event.EventDecoder
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.gateway.transport.KookWsTransport
import top.regadpole.kook.gateway.transport.OkHttpWsTransport
import org.slf4j.LoggerFactory
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.LongAdder

/** 一条排队中的事件：解码后的对象 + 它的 sn（用于记账）。 */
internal class QueuedEvent(
    val sn: Int,
    val event: KookEvent,
)

/**
 * 网关：把 WebSocket 的字节流变成 [KookEvent] 流。
 *
 * 这是整个 SDK 最复杂的一个类，复杂度全部来自 DESIGN 7.1 的八步连接流程。
 * 拆成两层：
 * - [GatewaySession] 负责**一次**连接（握手、心跳、读帧、zlib），失败即返回；
 * - 本类负责**跨连接**的策略（退避序列、resume 还是重取 gateway、session 何时作废）。
 *
 * 这样分层的好处是：状态机不碰 socket，连接层不碰重试策略，两边都能单独测。
 */
public class KookGateway(
    private val client: KookClient,
    private val config: GatewayConfig = GatewayConfig(),
    private val transport: KookWsTransport = OkHttpWsTransport(),
    private val dispatchers: KookDispatchers = KookDispatchers.defaults(),
    /**
     * 事件处理器。**在读循环的协程里被调用**，因此必须只做入队这类 O(1) 操作。
     */
    private val onEvent: suspend (KookEvent) -> Unit,
    /** 丢失回调，见 [EventJournal]。 */
    private val onLoss: ((EventLoss) -> Unit)? = null,
    /**
     * 外部台账。传 null 时用默认的环形缓冲（最近 1024 条）。
     *
     * 需要落盘审计的用户从 [EventJournal.appending] 造一个传进来；
     * 此时 [GatewayConfig.lossRingCapacity] 只影响内部缓冲，不再决定对外容量。
     */
    journal: EventJournal? = null,
) : AutoCloseable {

    /**
     * 事件队列。容量来自配置；[OverflowPolicy.BLOCK] 靠挂起语义，
     * [OverflowPolicy.SHED] 靠 `trySend` 的失败结果判断是否丢弃。
     */
    private val queue = Channel<QueuedEvent>(capacity = config.eventQueueCapacity)

    /**
     * 台账是不是本类创建的。
     *
     * 只有自建的那份由 [close] 负责关闭：外部传入的可能被多个网关共享，
     * 关掉一个就让别人写不进去了。
     */
    private val ownsJournal: Boolean = journal == null

    private val journalImpl: EventJournal = CallbackEventJournal(
        journal ?: EventJournal.ringBuffer(config.lossRingCapacity),
        onLoss ?: config.onEventLoss,
    )

    private val snTracker = SnTracker(config.pendingSnLimit) { range ->
        // 空洞是"可能丢失"的信号，不是确定丢失：乱序帧稍后补到时这些 sn 会正常交付。
        // 因此记 SN_GAP 而不是 QUEUE_OVERFLOW，语义上更准确。
        journalImpl.recordLoss(
            EventLoss(
                sn = range.from,
                eventType = null,
                reason = LossReason.SN_GAP,
                detail = "sn " + range.from + ".." + range.to + " 缺失 " + range.count + " 条",
            ),
        )
    }

    /** 对外暴露的丢失台账。 */
    public val journal: EventJournal get() = journalImpl

    private val log = LoggerFactory.getLogger(KookGateway::class.java)

    /** 周期汇总协程。 */
    @Volatile
    private var summaryJob: Job? = null

    /** JVM 关闭钩子；stop()/close() 会摘掉它，避免进程退出时重复输出。 */
    @Volatile
    private var shutdownHook: Thread? = null

    private val stateFlow = MutableStateFlow<GatewayState>(GatewayState.Idle)

    /** 当前连接状态。 */
    public val state: StateFlow<GatewayState> = stateFlow.asStateFlow()

    private val started = AtomicBoolean(false)
    private val stopping = AtomicBoolean(false)

    @Volatile
    private var sessionJob: Job? = null

    @Volatile
    private var consumerJobs: List<Job> = emptyList()

    /** 当前连接会话，`stop()` 用它主动断开。 */
    @Volatile
    private var currentSession: GatewaySession? = null

    /** 最近一次握手拿到的 session_id，resume 时回传。 */
    @Volatile
    private var currentSessionId: String? = null

    /**
     * 启动网关。
     *
     * 立即返回，真正的连接流程跑在 [KookDispatchers.gateway] 上。
     * 重复调用是幂等的（第二次直接返回）。
     */
    public fun start(scope: CoroutineScope) {
        if (!started.compareAndSet(false, true)) return
        stopping.set(false)

        // 消费者先起来，它们在 handler 池上跑。
        consumerJobs = List(config.consumerCount) { index ->
            scope.launch(dispatchers.handler) { consumeLoop(index) }
        }

        sessionJob = scope.launch(dispatchers.gateway) { runLoop() }
        summaryJob = scope.launch(dispatchers.gateway) { summaryLoop() }
        installShutdownHook()
    }

    /**
     * 停止网关。
     *
     * 顺序不可换（DESIGN 15.3.4）：
     * 1. 标记 stopping 并关闭当前 socket，让读循环尽快退出；
     * 2. 关闭队列，消费者把剩下的吃完；
     * 3. 等待最多 [GatewayConfig.shutdownGrace]，超时部分计入 SHUTDOWN_DISCARD；
     * 4. 取消所有协程。
     */
    public suspend fun stop() {
        if (!started.compareAndSet(true, false)) return
        stopping.set(true)

        currentSession?.stop()
        sessionJob?.cancelAndJoin()

        queue.close()
        val drained = withTimeoutOrNull(config.shutdownGrace) {
            consumerJobs.forEach { it.join() }
            true
        }
        if (drained == null) {
            // 没排空：把通道里剩下的逐条记账，别静默丢。
            while (true) {
                val item = queue.tryReceive().getOrNull() ?: break
                journalImpl.recordLoss(
                    EventLoss(item.sn, null, LossReason.SHUTDOWN_DISCARD, "stop() 时队列未排空"),
                )
            }
        }
        consumerJobs.forEach { it.cancel() }
        summaryJob?.cancel()
        summaryJob = null
        removeShutdownHook()
        stateFlow.value = GatewayState.Stopped
    }

    override fun close() {
        // close() 不能 suspend，用 cancel 走快速路径；完整的排空走 stop()。
        stopping.set(true)
        currentSession?.stop()
        sessionJob?.cancel()
        summaryJob?.cancel()
        consumerJobs.forEach { it.cancel() }
        queue.close()
        removeShutdownHook()
        if (ownsJournal) journalImpl.close()
        dispatchers.close()
        transport.close()
    }

    // ------------------------------------------------------------ 连接状态机

    /**
     * 八步连接流程的顶层循环（`docs/websocket.md` 的连接流程图）。
     *
     * 用两层循环表达：
     * - 外层：取 gateway 地址 + 建连；
     * - 内层：连接活着的时候跑，断了以后按"能否 resume"决定回到内层还是外层。
     */
    private suspend fun runLoop() {
        var gatewayAttempt = 0
        var resumeAttempt = 0
        var canResume = false

        while (!stopping.get()) {
            // ---- 外层：取地址
            stateFlow.value = GatewayState.FetchingGateway
            val gatewayUrl = try {
                val info = client.gateway.index(if (config.compression) 1 else 0)
                info.url
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                gatewayAttempt++
                val waitMs = backoffMillis(gatewayAttempt, base = 2_000L, cap = 60_000L)
                stateFlow.value = GatewayState.Reconnecting(gatewayAttempt, "取网关地址失败: " + e.message)
                delay(waitMs)
                continue
            }
            gatewayAttempt = 0

            // 拼 URL。resume 参数只在重连时带。
            val url = buildUrl(gatewayUrl, canResume)
            stateFlow.value = GatewayState.Connecting(resumeAttempt)

            val session = GatewaySession(
                url = url,
                transport = transport,
                config = config,
                snTracker = snTracker,
                journal = journalImpl,
                compression = config.compression,
                onEvent = { sn, d -> deliver(sn, d) },
                onState = { stateFlow.value = it },
            )
            currentSession = session

            val handshake = session.handshake()
            if (handshake !is HandshakeResult.Ok) {
                session.dispose()
                currentSession = null
                when (handshake) {
                    is HandshakeResult.Rejected -> {
                        // 40101/40102 是 token 本身的问题，重试没有意义；40103 是过期，需重新取。
                        if (handshake.code == 40101 || handshake.code == 40102) {
                            stateFlow.value = GatewayState.Failed(
                                KookGatewayException("token 无效，无法连接: " + handshake.message),
                            )
                            return
                        }
                        resumeAttempt = 0
                        canResume = false
                    }
                    is HandshakeResult.Ok -> Unit
                    else -> {
                        // 握手超时/失败：退避 2/4，然后回到外层重取地址。
                        resumeAttempt++
                        if (resumeAttempt > 2) {
                            resumeAttempt = 0
                            canResume = false
                        }
                        val waitMs = backoffMillis(resumeAttempt.coerceAtLeast(1), base = 2_000L, cap = 60_000L)
                        stateFlow.value = GatewayState.Reconnecting(resumeAttempt, "握手失败")
                        delay(waitMs)
                    }
                }
                continue
            }

            currentSessionId = session.sessionId

            // ---- 内层：连接已建立，跑主循环
            resumeAttempt = 0
            val end = try {
                session.run()
            } catch (e: CancellationException) {
                session.dispose()
                throw e
            } catch (e: Throwable) {
                SessionEnd.Failed(e)
            }
            session.dispose()
            currentSession = null

            when (end) {
                is SessionEnd.Stopped -> return
                is SessionEnd.Reconnect -> {
                    // 契约：收到 RECONNECT 必须清空 sn 与队列，然后重取 gateway。
                    resetSession("RECONNECT " + end.code + " " + end.message)
                    canResume = false
                    continue
                }
                is SessionEnd.PongTimeout, is SessionEnd.Closed, is SessionEnd.Failed -> {
                    // 能 resume 就 resume：resume 保留 sn，不会丢中间的事件。
                    resumeAttempt++
                    if (canResume && resumeAttempt <= 2) {
                        val waitMs = if (resumeAttempt == 1) 8_000L else 16_000L
                        stateFlow.value = GatewayState.Reconnecting(resumeAttempt, describe(end))
                        delay(waitMs)
                        continue
                    }
                    // resume 用完两次：放弃会话，全量重连。
                    resetSession(describe(end))
                    canResume = true
                    resumeAttempt = 0
                    val waitMs = backoffMillis(1, base = 2_000L, cap = 60_000L)
                    stateFlow.value = GatewayState.Reconnecting(0, describe(end))
                    delay(waitMs)
                    continue
                }
            }
        }
    }

    /**
     * 会话作废：清空 sn 与暂存区，并逐条记账。
     *
     * DESIGN 7.1 强调：**不能静默 clear**。暂存区里那些已经收到但没交付的帧
     * 会因为 session 重建而永久丢失，必须留下痕迹。
     */
    private fun resetSession(reason: String) {
        val discarded = snTracker.reset()
        for ((sn, _) in discarded) {
            journalImpl.recordLoss(
                EventLoss(sn, null, LossReason.SESSION_RESET, reason),
            )
        }
        currentSessionId = null
    }

    /**
     * 把一帧交付到队列。
     *
     * 这是"读写分离"的关键点：解码与入队都在读循环里完成，**不碰 handler**，
     * 因此 handler 再慢也不会让心跳停摆。
     */
    private suspend fun deliver(sn: Int, d: JsonObject) {
        val event = try {
            EventDecoder.decode(d, sn)
        } catch (e: Throwable) {
            journalImpl.recordLoss(
                EventLoss(sn, null, LossReason.DECODE_FAILED, e.message),
            )
            return
        }

        val queued = QueuedEvent(sn, event)
        when (config.overflow) {
            OverflowPolicy.SHED -> {
                val result = queue.trySend(queued)
                if (result.isFailure) {
                    journalImpl.recordLoss(
                        EventLoss(sn, event::class.simpleName, LossReason.QUEUE_OVERFLOW, "队列已满"),
                    )
                }
            }
            OverflowPolicy.BLOCK -> queue.send(queued)
        }
    }

    /** 单个消费者的循环。 */
    private suspend fun consumeLoop(index: Int) {
        for (item in queue) {
            try {
                dispatchWithTimeout(item)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                journalImpl.recordLoss(
                    EventLoss(item.sn, item.event::class.simpleName, LossReason.HANDLER_ERROR, e.message),
                )
            }
        }
    }

    /**
     * 带超时的分发。
     *
     * [GatewayConfig.interruptibleHandlers] 为 true 时用 `runInterruptible`，
     * 这样 `Thread.sleep` / JDBC 这类阻塞调用也能被超时打断——
     * `withTimeout` 对它们完全无效，是协作式取消的已知盲区。
     */
    private suspend fun dispatchWithTimeout(item: QueuedEvent) {
        if (config.interruptibleHandlers) {
            try {
                withTimeout(config.handlerTimeout) {
                    runInterruptible { runBlocking { onEvent(item.event) } }
                }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                journalImpl.recordLoss(
                    EventLoss(item.sn, item.event::class.simpleName, LossReason.HANDLER_TIMEOUT),
                )
            }
        } else {
            try {
                withTimeout(config.handlerTimeout) { onEvent(item.event) }
            } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
                journalImpl.recordLoss(
                    EventLoss(item.sn, item.event::class.simpleName, LossReason.HANDLER_TIMEOUT),
                )
            }
        }
    }

    /**
     * 拼网关 URL。参数名是 `session_id`（下划线），以 gateway.md 的 PHP 示例为准；
     * 同文档的示意 URL 写成 `sessionId`，接收端两种都容忍。
     *
     * token 来自 [KookClient.http] 的 [top.regadpole.kook.http.KookHttp.token]；完整 URL
     * 含凭据，禁止写入日志或异常 message。
     */
    private fun buildUrl(baseUrl: String, resume: Boolean): String {
        val sb = StringBuilder(baseUrl)
        sb.append(if (baseUrl.contains("?")) "&" else "?")
        sb.append("compress=").append(if (config.compression) 1 else 0)
        sb.append("&token=")
            .append(URLEncoder.encode(client.http.token, StandardCharsets.UTF_8))
        if (resume) {
            sb.append("&resume=1")
            sb.append("&sn=").append(snTracker.resumeSn)
            currentSessionId?.let { sb.append("&session_id=").append(it) }
        }
        return sb.toString()
    }

    private fun describe(end: SessionEnd): String = when (end) {
        is SessionEnd.Closed -> "连接关闭 " + end.code + " " + end.reason
        is SessionEnd.Failed -> "连接失败: " + (end.cause.message ?: end.cause::class.simpleName)
        is SessionEnd.PongTimeout -> "心跳超时"
        is SessionEnd.Reconnect -> "服务端要求重连 " + end.code
        is SessionEnd.Stopped -> "主动停止"
    }

    // ------------------------------------------------------------ 丢失可见性输出

    /**
     * 周期汇总（DESIGN 15.3.4）。
     *
     * 只在**本周期有丢失**时打一条 WARN，避免空闲时刷屏。
     * 计数走 [EventJournal.losses] 热流累加，不读明细缓冲——缓冲会被覆盖，
     * 而汇总要的是"这个周期丢了多少"，两者语义不同。
     */
    private suspend fun summaryLoop() = kotlinx.coroutines.coroutineScope {
        val counters = java.util.concurrent.ConcurrentHashMap<LossReason, LongAdder>()
        launch {
            journalImpl.losses.collect { loss ->
                counters.computeIfAbsent(loss.reason) { LongAdder() }.increment()
            }
        }
        while (true) {
            delay(config.lossSummaryInterval)
            val total = counters.values.sumOf { it.sum() }
            if (total <= 0L) continue
            val detail = counters.entries
                .filter { it.value.sum() > 0 }
                .sortedByDescending { it.value.sum() }
                .joinToString(" / ") { it.key.name + " " + it.value.sum() }
            log.warn(
                "过去 {} 丢失 {} 条（{}），累计 {} 条",
                config.lossSummaryInterval.inWholeSeconds,
                total,
                detail,
                journalImpl.lossCount,
            )
            counters.clear()
        }
    }

    /**
     * JVM 关闭钩子：best-effort 把剩余明细写日志（DESIGN 15.3.4）。
     *
     * **必须说清的限制**：SIGKILL / OOM Killer / 断电时这个钩子根本不会执行，
     * 此时丢失无法输出。要覆盖只能让每条丢失同步落盘（[EventJournal.appending]）。
     */
    private fun installShutdownHook() {
        val hook = Thread({ drainAndLog("JVM 关闭") }, "kook-gateway-shutdown")
        try {
            Runtime.getRuntime().addShutdownHook(hook)
            shutdownHook = hook
        } catch (_: IllegalStateException) {
            // 已经在关闭流程里，注册不了；直接放弃钩子。
            shutdownHook = null
        }
    }

    private fun removeShutdownHook() {
        val hook = shutdownHook ?: return
        shutdownHook = null
        try {
            Runtime.getRuntime().removeShutdownHook(hook)
        } catch (_: IllegalStateException) {
            // 已经在关闭流程里，钩子正在跑或已跑完，无所谓。
        }
    }

    /** 排空并逐条 WARN。明细可能很多，最多打 50 条，其余只给计数。 */
    internal fun drainAndLog(reason: String) {
        val losses = journalImpl.drain()
        if (losses.isEmpty()) return
        log.warn("{}：本次运行累计丢失 {} 条，明细 {} 条", reason, journalImpl.lossCount, losses.size)
        losses.take(50).forEach { log.warn("  {}", it) }
        if (losses.size > 50) log.warn("  ...另有 {} 条未逐条输出", losses.size - 50)
    }

    /** 指数退避：base * 2^(attempt-1)，封顶 cap。 */
    private fun backoffMillis(attempt: Int, base: Long, cap: Long): Long {
        if (attempt <= 0) return base
        var value = base
        repeat(attempt - 1) {
            value *= 2
            if (value >= cap) return cap
        }
        return value.coerceAtMost(cap)
    }
}
