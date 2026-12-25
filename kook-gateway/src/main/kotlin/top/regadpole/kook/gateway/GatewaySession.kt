// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import top.regadpole.kook.serialization.KookJson
import top.regadpole.kook.gateway.transport.KookWsConnection
import top.regadpole.kook.gateway.transport.KookWsFrame
import top.regadpole.kook.gateway.transport.KookWsListener
import top.regadpole.kook.gateway.transport.KookWsTransport
import java.util.zip.DataFormatException

/** 握手结果。 */
internal sealed interface HandshakeResult {
    /** 握手成功，拿到 session_id。 */
    data class Ok(val sessionId: String) : HandshakeResult

    /** 服务端明确拒绝（HELLO 的 code != 0）。40101/40102 换 token 也没用，40103 过期需重取。 */
    data class Rejected(val code: Int, val message: String) : HandshakeResult

    /** 6 秒内没等到 HELLO。 */
    data object Timeout : HandshakeResult

    /** 传输层失败或对端关闭。 */
    data class Failed(val cause: Throwable?) : HandshakeResult
}

/** 一次连接的结束原因。 */
internal sealed interface SessionEnd {
    /** 对端正常关闭。 */
    data class Closed(val code: Int, val reason: String) : SessionEnd

    /** 传输层失败。 */
    data class Failed(val cause: Throwable) : SessionEnd

    /** 心跳超时，连接已死。 */
    data object PongTimeout : SessionEnd

    /** 服务端下发 RECONNECT，要求重建会话。 */
    data class Reconnect(val code: Int, val message: String) : SessionEnd

    /** 本地主动停止。 */
    data object Stopped : SessionEnd
}

/** 等待一条信令的结果。 */
internal sealed interface SignalWait {
    data class Got(val signal: GatewaySignal) : SignalWait
    data class Closed(val code: Int, val reason: String) : SignalWait
    data class Failed(val cause: Throwable) : SignalWait
    data object Timeout : SignalWait
}

/** 从 WebSocket 回调线程送进协程世界的入站事件。 */
private sealed interface Inbound {
    data object Open : Inbound
    data class Frame(val frame: KookWsFrame) : Inbound
    data class Closed(val code: Int, val reason: String) : Inbound
    data class Failed(val cause: Throwable) : Inbound
}

/**
 * 一次网关连接的完整生命周期：建连 → 握手 → 心跳 + 收事件 → 结束。
 *
 * 一个实例只服务一次连接，**不复用**。zlib 的 [java.util.zip.Inflater] 是有状态的流，
 * 换连接必须换实例；否则上一段流的字典会让新流全部解压失败。
 *
 * 这个类假定所有 suspend 方法都在**同一个单线程 dispatcher** 上被调用
 * （[KookDispatchers.gateway]），因此内部字段大多不是线程安全的。
 * 唯一的跨线程入口是 OkHttp 的回调，它只做 [Channel.trySend]，不碰其它状态。
 */
internal class GatewaySession(
    private val url: String,
    private val transport: KookWsTransport,
    private val config: GatewayConfig,
    private val snTracker: SnTracker,
    private val journal: EventJournal,
    private val compression: Boolean,
    /**
     * 就绪的事件：(sn, d)。
     *
     * 它是 suspend 的，因为 `OverflowPolicy.BLOCK` 需要在读循环里挂起等待队列空位。
     * SHED 策略下实现方必须立即返回。
     */
    private val onEvent: suspend (Int, JsonObject) -> Unit,
    private val onState: (GatewayState) -> Unit,
) {

    private val inbound = Channel<Inbound>(capacity = 1024)
    private val decompressor = ZlibDecompressor()

    @Volatile
    private var socket: KookWsConnection? = null

    @Volatile
    private var lastPongAt: Long = 0L

    @Volatile
    private var lastPingAt: Long = 0L

    @Volatile
    private var stopRequested: Boolean = false

    /** 看门狗判定连接已死时置位，用来把 Closed 归因为 [SessionEnd.PongTimeout]。 */
    @Volatile
    private var pongTimedOut: Boolean = false

    /** 握手成功后的 session_id，resume 时回传。 */
    public var sessionId: String? = null
        private set

    private val listener = object : KookWsListener {
        override fun onOpen() {
            inbound.trySend(Inbound.Open)
        }

        override fun onFrame(frame: KookWsFrame) {
            // trySend 失败说明读循环 1024 帧都没跟上，连接已经没意义了，直接关掉。
            val sent = inbound.trySend(Inbound.Frame(frame))
            if (sent.isFailure) {
                journal.recordLoss(
                    EventLoss(
                        sn = -1,
                        eventType = null,
                        reason = LossReason.DECODE_FAILED,
                        detail = "inbound 缓冲溢出，主动断开连接",
                    ),
                )
                socket?.close(1001, "backpressure")
            }
        }

        override fun onClosed(code: Int, reason: String) {
            inbound.trySend(Inbound.Closed(code, reason))
        }

        override fun onFailure(cause: Throwable) {
            inbound.trySend(Inbound.Failed(cause))
        }
    }

    /**
     * 建立连接并完成握手。
     *
     * 流程：connect → 等 open → 等 HELLO（6 秒内必达）。
     * 任何一步失败都返回对应结果，由 [KookGateway] 决定重试策略。
     */
    public suspend fun handshake(): HandshakeResult {
        val connection = try {
            transport.connect(url, listener)
        } catch (e: Throwable) {
            return HandshakeResult.Failed(e)
        }
        socket = connection

        // ① 等 open。连接建立本身也要有超时，否则 DNS 卡住会挂死整个状态机。
        val opened = withTimeoutOrNull(config.handshakeTimeout.inWholeMilliseconds) {
            var ok = false
            var done = false
            while (!done) {
                when (inbound.receive()) {
                    is Inbound.Open -> {
                        ok = true
                        done = true
                    }
                    is Inbound.Closed -> done = true
                    is Inbound.Failed -> done = true
                    is Inbound.Frame -> Unit
                }
            }
            ok
        }
        if (opened != true) {
            closeSocket()
            return HandshakeResult.Timeout
        }

        // ② 等 HELLO。
        return when (val wait = awaitSignal(config.handshakeTimeout.inWholeMilliseconds)) {
            is SignalWait.Timeout -> {
                closeSocket()
                HandshakeResult.Timeout
            }
            is SignalWait.Closed -> {
                closeSocket()
                HandshakeResult.Failed(KookGatewayException("握手期间连接关闭: " + wait.code + " " + wait.reason))
            }
            is SignalWait.Failed -> {
                closeSocket()
                HandshakeResult.Failed(wait.cause)
            }
            is SignalWait.Got -> {
                val signal = wait.signal
                if (signal.code != GatewaySignalCode.HELLO) {
                    closeSocket()
                    HandshakeResult.Failed(
                        KookGatewayException("握手期间收到非 HELLO 信令: " + signal.code),
                    )
                } else {
                    val code = signal.resultCode ?: 0
                    val sid = signal.sessionId
                    if (code != 0 || sid == null) {
                        closeSocket()
                        HandshakeResult.Rejected(code, "HELLO 失败: code=" + code)
                    } else {
                        sessionId = sid
                        lastPongAt = now()
                        onState(GatewayState.Connected(sid))
                        HandshakeResult.Ok(sid)
                    }
                }
            }
        }
    }

    /**
     * 握手成功后跑主循环：心跳 + 收事件，直到连接结束。
     *
     * 返回即代表这次连接不再可用，[KookGateway] 会据此决定重连方式。
     */
    public suspend fun run(): SessionEnd = coroutineScope {
        lastPongAt = now()
        val heartbeat = launch { heartbeatLoop() }
        val watchdog = launch { pongWatchdog() }
        try {
            pumpLoop()
        } finally {
            heartbeat.cancel()
            watchdog.cancel()
            closeSocket()
        }
    }

    /** 主动停止：关闭 socket，让 [run] 尽快返回 [SessionEnd.Stopped]。 */
    public fun stop() {
        stopRequested = true
        closeSocket()
    }

    /** 释放 zlib 资源。连接结束后必须调用一次。 */
    public fun dispose() {
        decompressor.close()
        inbound.close()
    }

    // ---------------------------------------------------------------- 内部

    private suspend fun pumpLoop(): SessionEnd {
        while (true) {
            if (stopRequested) return SessionEnd.Stopped
            when (val wait = awaitSignal(Long.MAX_VALUE)) {
                is SignalWait.Timeout -> return SessionEnd.PongTimeout
                is SignalWait.Closed ->
                    return when {
                        stopRequested -> SessionEnd.Stopped
                        pongTimedOut -> SessionEnd.PongTimeout
                        else -> SessionEnd.Closed(wait.code, wait.reason)
                    }
                is SignalWait.Failed -> return SessionEnd.Failed(wait.cause)
                is SignalWait.Got -> {
                    when (wait.signal.code) {
                        GatewaySignalCode.PONG -> lastPongAt = now()
                        GatewaySignalCode.RESUME_ACK -> {
                            wait.signal.sessionId?.let { sessionId = it }
                            lastPongAt = now()
                        }
                        GatewaySignalCode.RECONNECT -> {
                            val code = wait.signal.resultCode ?: 0
                            val err = wait.signal.d["err"]?.toString() ?: ""
                            return SessionEnd.Reconnect(code, err)
                        }
                        GatewaySignalCode.EVENT -> {
                            // sn 只在该信令上有；缺失说明帧畸形，直接丢。
                            val sn = wait.signal.sn
                            if (sn == null) {
                                journal.recordLoss(
                                    EventLoss(-1, null, LossReason.DECODE_FAILED, "EVENT 帧缺少 sn"),
                                )
                            } else {
                                for ((readySn, d) in snTracker.offer(sn, wait.signal.d)) {
                                    onEvent(readySn, d)
                                }
                            }
                        }
                        // HELLO 重复下发、PING（服务端不会发）都忽略。
                        else -> Unit
                    }
                }
            }
        }
    }

    private suspend fun heartbeatLoop() {
        while (true) {
            val jitter = if (config.heartbeatJitterSeconds <= 0) {
                0L
            } else {
                (Math.random() * config.heartbeatJitterSeconds * 2 - config.heartbeatJitterSeconds).toLong()
            }
            delay(config.heartbeatInterval.inWholeMilliseconds + jitter * 1000L)
            sendRaw(GatewaySignalWriter.ping(snTracker.lastReceived))
            lastPingAt = now()
        }
    }

    /**
     * 心跳超时看门狗。
     *
     * 契约的处置顺序：6 秒无 pong → **先补发两次 ping（间隔 2、4）**，仍无响应才判定连接死亡。
     * 直接断开会浪费掉大量"只是抖了一下"的连接。
     */
    private suspend fun pongWatchdog() {
        val timeoutMs = config.pongTimeout.inWholeMilliseconds
        while (true) {
            delay(1000)
            val sent = lastPingAt
            if (sent == 0L) continue
            val nowMs = now()
            if (nowMs - sent <= timeoutMs) continue
            if (lastPongAt >= sent) continue

            // 补发第一轮。
            val escalateAt = nowMs
            sendRaw(GatewaySignalWriter.ping(snTracker.lastReceived))
            lastPingAt = now()
            delay(2000)
            if (lastPongAt >= escalateAt) continue

            // 补发第二轮。
            sendRaw(GatewaySignalWriter.ping(snTracker.lastReceived))
            lastPingAt = now()
            delay(4000)
            if (lastPongAt >= escalateAt) continue

            // 两轮都无响应：连接已死。关闭 socket，让 pumpLoop 返回 PongTimeout。
            pongTimedOut = true
            closeSocket()
            return
        }
    }

    private suspend fun awaitSignal(timeoutMillis: Long): SignalWait {
        if (timeoutMillis == Long.MAX_VALUE) return receiveUntilSignal()
        val outcome = withTimeoutOrNull(timeoutMillis) { receiveUntilSignal() }
        return outcome ?: SignalWait.Timeout
    }

    private suspend fun receiveUntilSignal(): SignalWait {
        while (true) {
            when (val item = inbound.receive()) {
                is Inbound.Open -> Unit
                is Inbound.Closed -> return SignalWait.Closed(item.code, item.reason)
                is Inbound.Failed -> return SignalWait.Failed(item.cause)
                is Inbound.Frame -> {
                    val obj = decode(item.frame) ?: continue
                    val signal = GatewaySignal.parse(obj) ?: continue
                    return SignalWait.Got(signal)
                }
            }
        }
    }

    /**
     * 把一帧变成 JSON 对象。失败返回 null 并记账，**绝不抛异常**。
     *
     * zlib 解压失败意味着流错位：单帧重试没有意义（deflate 是有状态的），
     * 因此这里只记一条 DECODE_FAILED，让上层按"连接已死"处理。
     */
    private fun decode(frame: KookWsFrame): JsonObject? {
        val text = when (frame) {
            is KookWsFrame.Text -> frame.text
            is KookWsFrame.Binary -> {
                if (!compression) {
                    frame.bytes.toString(Charsets.UTF_8)
                } else {
                    try {
                        decompressor.inflate(frame.bytes).toString(Charsets.UTF_8)
                    } catch (e: DataFormatException) {
                        journal.recordLoss(
                            EventLoss(-1, null, LossReason.DECODE_FAILED, "zlib 解压失败: " + e.message),
                        )
                        return null
                    }
                }
            }
        }
        return try {
            KookJson.parseToJsonElement(text) as? JsonObject
        } catch (e: Throwable) {
            journal.recordLoss(
                EventLoss(-1, null, LossReason.DECODE_FAILED, "JSON 解析失败: " + e.message),
            )
            null
        }
    }

    private fun sendRaw(text: String) {
        socket?.send(text)
    }

    private fun closeSocket() {
        socket?.close(1000, "")
        socket = null
    }

    private fun now(): Long = System.nanoTime() / 1_000_000L
}
