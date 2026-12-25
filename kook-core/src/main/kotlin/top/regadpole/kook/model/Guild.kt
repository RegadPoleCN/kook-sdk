// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleStringListSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer
import top.regadpole.kook.serialization.SortSerializer

/**
 * 服务器。
 *
 * `roles` 与 `channels` 只在 `/guild/view` 里出现，`/guild/list` 的条目没有这两个字段，
 * 所以它们必须是可空的——用空列表会让调用方分不清「没有角色」和「没返回角色」。
 */
@Serializable
public data class Guild(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val name: String = "",
    public val topic: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    public val icon: String = "",
    @SerialName("notify_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val notifyType: Int = 0,
    public val region: String = "",
    @SerialName("enable_open")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val enableOpen: Boolean = false,
    @SerialName("open_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val openId: String = "",
    @SerialName("default_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val defaultChannelId: String = "",
    @SerialName("welcome_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val welcomeChannelId: String = "",
    @SerialName("boost_num")
    @Serializable(with = FlexibleIntSerializer::class)
    public val boostNum: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val level: Int = 0,
    public val roles: List<GuildRole>? = null,
    public val channels: List<Channel>? = null,
) : KookModel

/**
 * 服务器角色。
 *
 * `color` 在契约里是 int（色值）但 `guild-role` 的响应示例偶尔给字符串，
 * `hoist`/`mentionable` 是 0/1 而不是 boolean——这里按契约保留 int，
 * 让调用方 `hoist == 1` 比 `hoist` 的语义更清楚。
 */
@Serializable
public data class GuildRole(
    @SerialName("role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val color: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val position: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val hoist: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val mentionable: Int = 0,
    @Serializable(with = FlexibleLongSerializer::class)
    public val permissions: Long = 0L,
) : KookModel

/**
 * 频道权限覆写：对某个角色（`role_id`）或某个用户（`user`）的 allow/deny 位。
 *
 * 两个字段都可能为空：角色覆写有 `roleId` 没有 `user`，用户覆写反过来。
 */
@Serializable
public data class PermissionOverwrite(
    @SerialName("role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    @Serializable(with = FlexibleLongSerializer::class)
    public val allow: Long = 0L,
    @Serializable(with = FlexibleLongSerializer::class)
    public val deny: Long = 0L,
    public val user: UserBrief? = null,
) : KookModel

/**
 * 频道。
 *
 * `is_category` 在 HTTP 响应里是 boolean、在 WS 事件里是 int（契约原文：
 * 「是否为分组，事件中为 int 格式」）——用 [FlexibleBooleanSerializer] 两者都能读。
 */
@Serializable
public data class Channel(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val parentId: String = "",
    public val name: String = "",
    public val topic: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val level: Int = 0,
    @SerialName("slow_mode")
    @Serializable(with = FlexibleIntSerializer::class)
    public val slowMode: Int = 0,
    @SerialName("is_category")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isCategory: Boolean = false,
    @SerialName("has_password")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val hasPassword: Boolean = false,
    @SerialName("limit_amount")
    @Serializable(with = FlexibleIntSerializer::class)
    public val limitAmount: Int = 0,
    @SerialName("permission_sync")
    @Serializable(with = FlexibleIntSerializer::class)
    public val permissionSync: Int = 0,
    @SerialName("permission_overwrites")
    public val permissionOverwrites: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_users")
    public val permissionUsers: List<PermissionOverwrite> = emptyList(),
    @SerialName("voice_quality")
    public val voiceQuality: String = "",
    @SerialName("server_url")
    public val serverUrl: String = "",
    @SerialName("is_readonly")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isReadonly: Boolean = false,
    @SerialName("is_private")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isPrivate: Boolean = false,
    @SerialName("is_master")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isMaster: Boolean = false,
    @SerialName("server_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val serverType: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val mode: Int = 0,
    /** 子频道 id 列表，只有 `/channel/view` 会返回。 */
    public val children: List<String>? = null,
) : KookModel

/** 服务器表情。 */
@Serializable
public data class GuildEmoji(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val name: String = "",
    @SerialName("user_info")
    public val userInfo: UserBrief? = null,
) : KookModel

/** `/guild/mute/list` 的单侧静音配置：`type` 1 为仅麦克风/耳机，2 为全体。 */
@Serializable
public data class GuildMute(
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @SerialName("user_ids")
    @Serializable(with = FlexibleStringListSerializer::class)
    public val userIds: List<String> = emptyList(),
) : KookModel

/** `/guild/mute/list`：麦克风与耳机两侧的静音配置。 */
@Serializable
public data class GuildMuteList(
    public val mic: GuildMute = GuildMute(),
    public val headset: GuildMute = GuildMute(),
) : KookModel

/** `/guild-boost/history` 的条目：一次助力记录。 */
@Serializable
public data class GuildBoost(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("start_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val startTime: Long = 0L,
    @SerialName("end_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val endTime: Long = 0L,
    public val user: UserBrief? = null,
) : KookModel

/** `/blacklist/list` 的条目：被拉黑的用户。 */
@Serializable
public data class BlacklistEntry(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("created_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createdTime: Long = 0L,
    public val remark: String = "",
    public val user: UserBrief? = null,
) : KookModel

/** 邀请链接，`/invite/list` 的条目。 */
@Serializable
public data class Invite(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("url_code")
    public val urlCode: String = "",
    public val url: String = "",
    public val user: UserBrief? = null,
) : KookModel

/** `/invite/invitees` 的条目：被邀请的人。 */
@Serializable
public data class Invitee(
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    @SerialName("joined_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val joinedTime: Long = 0L,
    @SerialName("active_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val activeTime: Long = 0L,
    @SerialName("show_name")
    public val showName: String = "",
) : KookModel

/** 服务器助力历史的一页（`/guild-boost/history` 没有 page 参数，但返回分页形状）。 */
@Serializable
public data class GuildBoostPage(
    public val items: List<GuildBoost> = emptyList(),
    public val meta: PageMeta = PageMeta(),
    @Serializable(with = SortSerializer::class)
    public val sort: JsonElement? = null,
)
