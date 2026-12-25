// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

/** Bot 的生命周期状态。 */
public sealed interface BotState {

    /** 未启动或已完全停止。 */
    public data object Stopped : BotState

    /** 正在取网关地址 / 建连 / 握手。 */
    public data object Connecting : BotState

    /** 已连上并开始分发。 */
    public data class Running(public val selfId: String) : BotState

    /** 连接断了，正在按退避策略重连。 */
    public data class Reconnecting(public val attempt: Int) : BotState

    /** 不可恢复的失败（例如 token 无效）。 */
    public data class Failed(public val cause: Throwable) : BotState
}
