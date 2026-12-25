// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * 队列满时的行为。
 *
 * 这是本配置里唯一需要用户显式选择的语义分歧：
 * 心跳优先还是零丢失优先。
 */
public enum class OverflowPolicy {
    /** 默认：丢弃事件并记账。读循环永不阻塞，心跳优先。 */
    SHED,

    /** 挂起读循环直到有空位。零丢失，但洪峰期可能心跳超时。 */
    BLOCK,
}

/**
 * 网关层配置。
 *
 * 所有默认值都对齐上文的并发与重连约定：容量 2048、64 个消费者、handler 超时 30s。
 */
public data class GatewayConfig(
    /** 是否要求服务端压缩帧。对应 `/gateway/index?compress=`，默认开启。 */
    public val compression: Boolean = true,

    /** 事件通道容量。满了按 [overflow] 处理。 */
    public val eventQueueCapacity: Int = 2048,

    /** 并发消费者数量。**这才是真正的并发闸门**，不是通道容量。 */
    public val consumerCount: Int = 64,

    /** 队列满时的行为。 */
    public val overflow: OverflowPolicy = OverflowPolicy.SHED,

    /** 单个 handler 的超时。超时计入 `HANDLER_TIMEOUT`。 */
    public val handlerTimeout: Duration = 30.seconds,

    /**
     * handler 是否是阻塞式的。
     *
     * `withTimeout` 是协作式的，打不断 `Thread.sleep` / JDBC 这类阻塞调用。
     * 置 true 后改用 `runInterruptible` 包裹，取消时用中断打断线程。
     */
    public val interruptibleHandlers: Boolean = false,

    /** `stop()` 时等待消费者排空的上限，超时部分计入 `SHUTDOWN_DISCARD`。 */
    public val shutdownGrace: Duration = 5.seconds,

    /** HELLO 必须在这个时间内到达，否则视为握手失败。 */
    public val handshakeTimeout: Duration = 6.seconds,

    /** 心跳基准间隔。实际间隔是 `heartbeatInterval + rand(-jitter, +jitter)`。 */
    public val heartbeatInterval: Duration = 30.seconds,

    /** 心跳抖动的秒数上限。协议要求 30s + rand(-5, 5)。 */
    public val heartbeatJitterSeconds: Int = 5,

    /** 发出 PING 后等待 PONG 的超时。 */
    public val pongTimeout: Duration = 6.seconds,

    /** sn 暂存区（乱序重排）的容量上限，超出按最旧的丢并记账。 */
    public val pendingSnLimit: Int = 512,

    /** 丢失明细环形缓冲的容量。计数不受此限制。 */
    public val lossRingCapacity: Int = 1024,

    /** 周期汇总的间隔。 */
    public val lossSummaryInterval: Duration = 60.seconds,

    /** 每条丢失的回调。跑在记账路径上，必须快速返回，不得阻塞。 */
    public val onEventLoss: ((EventLoss) -> Unit)? = null,
) {
    init {
        require(eventQueueCapacity > 0) { "eventQueueCapacity 必须为正数" }
        require(consumerCount > 0) { "consumerCount 必须为正数" }
        require(heartbeatJitterSeconds >= 0) { "heartbeatJitterSeconds 不能为负" }
        require(pendingSnLimit > 0) { "pendingSnLimit 必须为正数" }
        require(lossRingCapacity > 0) { "lossRingCapacity 必须为正数" }
    }
}
