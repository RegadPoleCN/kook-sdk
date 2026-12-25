// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.serialization.FlexibleIntSerializer

/**
 * 多个端点共用的极小请求体。
 *
 * 它们都是 internal：字段太少（1~3 个且全必填），不值得各开一个公开类型，
 * 但写 6 遍 `mapOf("msg_id" to msgId)` 更糟——所以集中在这里。
 */

/** 只有 `msg_id`：`message/delete`、`direct-message/delete`。 */
@Serializable
internal data class MsgIdRequest(
    @SerialName("msg_id") public val msgId: String,
)

/** `message/add-reaction`、`direct-message/add-reaction`。 */
@Serializable
internal data class ReactionRequest(
    @SerialName("msg_id") public val msgId: String,
    public val emoji: String,
)

/** `message/delete-reaction`、`direct-message/delete-reaction`。 */
@Serializable
internal data class ReactionDeleteRequest(
    @SerialName("msg_id") public val msgId: String,
    public val emoji: String,
    @SerialName("user_id") public val userId: String? = null,
)

/** `message/pin`、`message/unpin`。 */
@Serializable
internal data class PinRequest(
    @SerialName("msg_id") public val msgId: String,
    @SerialName("target_id") public val targetId: String,
)

/** 只有 `user_id`：`friend/block`、`friend/unblock`、`friend/delete`。 */
@Serializable
internal data class UserIdRequest(
    @SerialName("user_id") public val userId: String,
)

/** `guild/leave`、`guild/kickout` 之类的双 id 请求体。 */
@Serializable
internal data class TwoIdRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("target_id") public val targetId: String,
)

/** `guild-role/delete`：服务器 + 角色。 */
@Serializable
internal data class GuildRoleIdRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("role_id") public val roleId: String,
)

/** `guild-role/grant`、`guild-role/revoke`：服务器 + 用户 + 角色。 */
@Serializable
internal data class GuildRoleGrantRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("user_id") public val userId: String,
    @SerialName("role_id") public val roleId: String,
)

/** `game/delete`：游戏 id 是 **integer**。 */
@Serializable
internal data class GameIdRequest(
    @Serializable(with = FlexibleIntSerializer::class) public val id: Int,
)

/** `template/delete`：模板 id 是 string。 */
@Serializable
internal data class TemplateIdRequest(
    public val id: String,
)
