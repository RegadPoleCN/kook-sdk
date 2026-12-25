// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

/**
 * 网关连接的生命周期状态。
 *
 * 状态机的形状来自 `docs/websocket.md` 的连接流程图：
 *
 * ```
 * Idle -> FetchingGateway -> Connecting -> Handshaking -> Connected
 *                  ^                                        |
 *                  +-------- Reconnecting <---- 心跳超时/握手失败 +
 * ```
 *
 * 与流程图唯一的差别：心跳超时后先尝试 RESUME（复用同一个 gateway URL），
 * 两次都失败才回到 [FetchingGateway]。
 */
public sealed interface GatewayState {

    /** 尚未启动。 */
    public data object Idle : GatewayState

    /** 正在调用 `/gateway/index` 取网关地址。 */
    public data object FetchingGateway : GatewayState

    /** 正在建立 WebSocket 连接。[attempt] 从 0 开始（0 是首次，1/2 是重试）。 */
    public data class Connecting(public val attempt: Int) : GatewayState

    /** 连接已建立，等待 HELLO。 */
    public data object Handshaking : GatewayState

    /** 已连接并开始接收事件。[sessionId] 来自 HELLO 的 `d.session_id`。 */
    public data class Connected(public val sessionId: String) : GatewayState

    /** 连接已断开，正在退避重连。[attempt] 是第几次 resume 尝试。 */
    public data class Reconnecting(public val attempt: Int, public val reason: String) : GatewayState

    /** 不可恢复的失败（例如 token 无效且无法重试）。 */
    public data class Failed(public val cause: Throwable) : GatewayState

    /** 已停止。 */
    public data object Stopped : GatewayState
}
