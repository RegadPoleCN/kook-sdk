// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleStringListSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer

/**
 * 完整用户对象，对应 `/user/me`、`/user/view`、`/guild/user-list` 的条目。
 *
 * 字段比契约文档列出的多：`os`、`banner`、`is_vip`、`is_sys`、`live_info` 等只在
 * `user/me`、`user/view`、`guild/user-list` 的部分响应里出现，缺省值让它们可以安全缺省。
 */
@Serializable
public data class User(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val username: String = "",
    @SerialName("identify_num")
    public val identifyNum: String = "",
    public val nickname: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val online: Boolean = false,
    public val os: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    public val avatar: String = "",
    @SerialName("vip_avatar")
    public val vipAvatar: String = "",
    public val banner: String = "",
    @Serializable(with = FlexibleStringListSerializer::class)
    public val roles: List<String> = emptyList(),
    @SerialName("is_vip")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isVip: Boolean = false,
    @SerialName("vip_amp")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val vipAmp: Boolean = false,
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val bot: Boolean = false,
    @SerialName("bot_status")
    @Serializable(with = FlexibleIntSerializer::class)
    public val botStatus: Int = 0,
    @SerialName("mobile_verified")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mobileVerified: Boolean = false,
    @SerialName("is_sys")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isSys: Boolean = false,
    @SerialName("joined_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val joinedAt: Long = 0L,
    @SerialName("active_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val activeTime: Long = 0L,
    @SerialName("live_info")
    public val liveInfo: LiveInfo? = null,
    @SerialName("is_ai_reduce_noise")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isAiReduceNoise: Boolean = false,
    @SerialName("is_personal_card_bg")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isPersonalCardBg: Boolean = false,
    @SerialName("tag_info")
    public val tagInfo: UserTag? = null,
) : KookModel

/**
 * 精简用户对象，只出现在嵌套位置（消息作者、权限覆写里的用户、表情上传者）。
 *
 * 刻意不与 [User] 合并：合并后 [User] 的 20 多个字段在嵌套位置全部变成可空，
 * 调用方每读一个字段都要 `?.`，而服务端在这些位置**一定**给这 9 个字段。
 */
@Serializable
public data class UserBrief(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val username: String = "",
    @SerialName("identify_num")
    public val identifyNum: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val online: Boolean = false,
    public val avatar: String = "",
    @SerialName("vip_avatar")
    public val vipAvatar: String = "",
    public val nickname: String = "",
    @Serializable(with = FlexibleStringListSerializer::class)
    public val roles: List<String> = emptyList(),
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val bot: Boolean = false,
) : KookModel

/**
 * `user/me` 与消息作者里的用户标签（如「机器人」「官方认证」）。
 *
 * `color` / `bg_color` 是**十六进制颜色字符串**而不是整数：
 * 契约 `/user/me` 的 schema 明确写 `{"color":{"type":"string"}}`，
 * 文档示例是 `{"color":"#34A853","text":"机器人"}`，`bg_color` 还会带 alpha
 * （`"#0096FF33"`）。全库只有 `guild-role` 的 `color` 是整数
 * （契约里 7 处 color 字段类型冲突中，属于字符串的是这里的两个）。
 */
@Serializable
public data class UserTag(
    @Serializable(with = FlexibleStringSerializer::class)
    public val color: String = "",
    @SerialName("bg_color")
    @Serializable(with = FlexibleStringSerializer::class)
    public val bgColor: String = "",
    public val text: String = "",
) : KookModel

/** `user/view` 里 KPM 服务器的会员信息。 */
@Serializable
public data class KpmVip(
    @Serializable(with = FlexibleIntSerializer::class)
    public val exp: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val discount: Int = 0,
    public val icon: String = "",
    public val text: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val level: Int = 0,
) : KookModel

/** 用户直播状态，`guild/user-list` 的 `live_info`。 */
@Serializable
public data class LiveInfo(
    @SerialName("in_live")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val inLive: Boolean = false,
    @SerialName("audience_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val audienceCount: Int = 0,
    @SerialName("live_thumb")
    public val liveThumb: String = "",
    @SerialName("live_start_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val liveStartTime: Long = 0L,
) : KookModel

/**
 * 私信会话，对应 `/user-chat/` 系列端点。
 *
 * `code` 是字符串——这是契约里 `code` 字段 3 处 string 的来源，
 * 它是**会话码**而不是响应码，绝不能和信封的 `code` 混为一谈。
 */
@Serializable
public data class UserChat(
    @Serializable(with = FlexibleStringSerializer::class)
    public val code: String = "",
    @SerialName("last_read_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val lastReadTime: Long = 0L,
    @SerialName("latest_msg_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val latestMsgTime: Long = 0L,
    @SerialName("unread_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val unreadCount: Int = 0,
    @SerialName("is_friend")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isFriend: Boolean = false,
    @SerialName("is_blocked")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isBlocked: Boolean = false,
    @SerialName("is_target_blocked")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isTargetBlocked: Boolean = false,
    @SerialName("target_info")
    public val targetInfo: UserBrief? = null,
) : KookModel

/**
 * 好友 / 好友申请条目，`/friend` 的 `request` 与 `friend` 两个列表共用这个结构。
 *
 * `type` 区分两者：1 是好友，2 是待处理申请（契约把两个列表给了同一份 schema）。
 */
@Serializable
public data class FriendRequest(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @SerialName("friend_info")
    public val friendInfo: UserBrief? = null,
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val own: Boolean = false,
) : KookModel

/** `/user/get-online-status`。 */
@Serializable
public data class OnlineStatus(
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val online: Boolean = false,
    @SerialName("online_os")
    public val onlineOs: List<String> = emptyList(),
) : KookModel
