// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer

/**
 * 只被单个端点使用的返回模型。
 *
 * 它们不放进 Guild.kt / Message.kt 那些文件，是因为它们是「某个接口的返回形状」
 * 而不是「KOOK 的领域概念」——混在一起会让领域文件变成杂物箱。
 */

/**
 * 频道权限覆写的写入/读取结果（`channel-role/create`、`channel-role/update`）。
 *
 * 契约里这个对象同时带 `user_id` 与 `user_id/role_id` 两个键，后者是脏字段名：
 * 按 `type` 不同，它装的是用户 id 或角色 id。这里保留原名映射到 [targetId]，
 * 并额外把 `user_id` 也映射到 [userId]——两个字段都可能为空，取决于 type。
 */
@Serializable
public data class ChannelRoleOverwrite(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleLongSerializer::class)
    public val allow: Long = 0L,
    @Serializable(with = FlexibleLongSerializer::class)
    public val deny: Long = 0L,
    @SerialName("user_id/role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
) : KookModel

/** `channel-role/index` 的返回：角色覆写 + 用户覆写 + 同步标志。 */
@Serializable
public data class ChannelRoleIndex(
    @SerialName("permission_overwrites")
    public val permissionOverwrites: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_users")
    public val permissionUsers: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_sync")
    @Serializable(with = FlexibleIntSerializer::class)
    public val permissionSync: Int = 0,
) : KookModel

/** `channel-role/sync` 的返回：只有两组覆写，没有同步标志。 */
@Serializable
public data class ChannelRoleSync(
    @SerialName("permission_overwrites")
    public val permissionOverwrites: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_users")
    public val permissionUsers: List<PermissionOverwrite> = emptyList(),
) : KookModel

/**
 * 反应的用户条目（`message/reaction-list`、`direct-message/reaction-list`）。
 *
 * 两个端点的字段不完全一样：私聊版多一个 `vip_avatar`，且 `reaction_time` 是**字符串**。
 * 用一个超集模型承载两者，多出来的字段在私聊场景下就是空值。
 */
@Serializable
public data class ReactionUser(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val username: String = "",
    public val nickname: String = "",
    @SerialName("identify_num")
    public val identifyNum: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val online: Boolean = false,
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    public val avatar: String = "",
    @SerialName("vip_avatar")
    public val vipAvatar: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val bot: Boolean = false,
    @SerialName("reaction_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val reactionTime: Long = 0L,
) : KookModel

/** `GET /friend` 的返回：四类关系各自一个数组。 */
@Serializable
public data class FriendList(
    public val request: List<FriendRequest> = emptyList(),
    public val friend: List<FriendRequest> = emptyList(),
    public val blocked: List<FriendRequest> = emptyList(),
    public val block: List<FriendRequest> = emptyList(),
) : KookModel

/** `guild-role/grant` 与 `guild-role/revoke` 的返回：用户 + 服务器 + 变更后的角色 id 列表。 */
@Serializable
public data class UserRoleResult(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    public val roles: List<String> = emptyList(),
) : KookModel

/** `POST /invite/create` 的返回。 */
@Serializable
public data class InviteInfo(
    public val url: String = "",
) : KookModel

/**
 * `message/send-pipemsg` 的返回：消息引用 + 无权限提及的列表。
 *
 * [notPermissionsMention] 保持为 JsonElement 列表：契约里 items 是空对象，
 * 没有任何字段可以建模。
 */
@Serializable
public data class PipeMsgRef(
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("msg_timestamp")
    @Serializable(with = FlexibleLongSerializer::class)
    public val msgTimestamp: Long = 0L,
    public val nonce: String = "",
    @SerialName("not_permissions_mention")
    public val notPermissionsMention: List<kotlinx.serialization.json.JsonElement> = emptyList(),
) : KookModel

/**
 * `GET /voice/list` 的条目。
 *
 * 只有四个字段，和 [Channel] 不是一回事——不要为了省一个类而复用 Channel，
 * 那会让调用方以为 `topic`、`slow_mode` 在这里可用。
 */
@Serializable
public data class VoiceChannel(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("parent_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val parentId: String = "",
    public val name: String = "",
) : KookModel
