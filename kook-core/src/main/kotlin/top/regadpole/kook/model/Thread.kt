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

/**
 * 帖子（Thread），对应 `/thread/` 系列端点。
 *
 * `medias` 是卡片消息附加图片，结构与 [Attachment] 不同（`type`/`src`/`title`），单独建模。
 */
@Serializable
public data class Thread(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    public val title: String = "",
    public val cover: String = "",
    @SerialName("post_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val postId: String = "",
    public val medias: List<ThreadMedia> = emptyList(),
    @SerialName("preview_content")
    public val previewContent: String = "",
    public val user: UserBrief? = null,
    public val category: ThreadCategory? = null,
    public val tags: List<JsonElement> = emptyList(),
    public val content: String = "",
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mention: List<String> = emptyList(),
    @SerialName("mention_all")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionAll: Boolean = false,
    @SerialName("mention_here")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionHere: Boolean = false,
    @SerialName("mention_part")
    public val mentionPart: List<JsonElement> = emptyList(),
    @SerialName("mention_role_part")
    public val mentionRolePart: List<JsonElement> = emptyList(),
    @SerialName("channel_part")
    public val channelPart: List<JsonElement> = emptyList(),
    @SerialName("item_part")
    public val itemPart: List<JsonElement> = emptyList(),
    @SerialName("latest_active_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val latestActiveTime: Long = 0L,
    @SerialName("create_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createTime: Long = 0L,
    @SerialName("is_updated")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isUpdated: Boolean = false,
    @SerialName("content_deleted")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val contentDeleted: Boolean = false,
    @SerialName("content_deleted_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val contentDeletedType: Int = 0,
    @SerialName("collect_num")
    @Serializable(with = FlexibleIntSerializer::class)
    public val collectNum: Int = 0,
    @SerialName("post_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val postCount: Int = 0,
) : KookModel

/** 帖子分区。 */
@Serializable
public data class ThreadCategory(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val name: String = "",
    @Serializable(with = FlexibleLongSerializer::class)
    public val allow: Long = 0L,
    @Serializable(with = FlexibleLongSerializer::class)
    public val deny: Long = 0L,
    public val roles: List<GuildRole>? = null,
) : KookModel

/** 帖子里的媒体（卡片消息附加图片）。 */
@Serializable
public data class ThreadMedia(
    /** 契约里是 integer（1 图片 / 2 视频），不是字符串。 */
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    public val src: String = "",
    public val title: String = "",
) : KookModel

/** 帖子回复（`/thread/reply` 与 `/thread/post` 的条目）。 */
@Serializable
public data class ThreadReply(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @SerialName("reply_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val replyId: String = "",
    @SerialName("thread_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val threadId: String = "",
    @SerialName("is_updated")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val isUpdated: Boolean = false,
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mention: List<String> = emptyList(),
    @SerialName("mention_all")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionAll: Boolean = false,
    @SerialName("mention_here")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionHere: Boolean = false,
    public val content: String = "",
    @SerialName("mention_part")
    public val mentionPart: List<JsonElement> = emptyList(),
    @SerialName("mention_role_part")
    public val mentionRolePart: List<JsonElement> = emptyList(),
    @SerialName("channel_part")
    public val channelPart: List<JsonElement> = emptyList(),
    @SerialName("item_part")
    public val itemPart: List<JsonElement> = emptyList(),
    @SerialName("belong_to_post_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val belongToPostId: String = "",
    @SerialName("create_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createTime: Long = 0L,
    public val user: UserBrief? = null,
    public val replies: List<ThreadReply> = emptyList(),
) : KookModel

/** 游戏 / VUP 活动，对应 `/game/` 系列端点。 */
@Serializable
public data class Game(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    public val options: String = "",
    @SerialName("kmhook_admin")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val kmhookAdmin: Boolean = false,
    @SerialName("process_name")
    public val processName: List<JsonElement> = emptyList(),
    @SerialName("product_name")
    public val productName: List<JsonElement> = emptyList(),
    public val icon: String = "",
) : KookModel

/** 亲密度，对应 `/intimacy/` 系列端点。 */
@Serializable
public data class Intimacy(
    @SerialName("img_url")
    public val imgUrl: String = "",
    @SerialName("social_info")
    public val socialInfo: String = "",
    @SerialName("last_modify")
    @Serializable(with = FlexibleLongSerializer::class)
    public val lastModify: Long = 0L,
    @SerialName("last_read")
    @Serializable(with = FlexibleLongSerializer::class)
    public val lastRead: Long = 0L,
    @Serializable(with = FlexibleIntSerializer::class)
    public val score: Int = 0,
    @SerialName("img_list")
    public val imgList: List<IntimacyImage> = emptyList(),
) : KookModel

/** 亲密度形象图片。 */
@Serializable
public data class IntimacyImage(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val url: String = "",
) : KookModel

/** 消息模板，对应 `/template/` 系列端点。 */
@Serializable
public data class Template(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val title: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val msgtype: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    @SerialName("test_data")
    public val testData: String = "",
    @SerialName("test_channel")
    public val testChannel: String = "",
    public val content: String = "",
) : KookModel

/**
 * 语音频道连接信息，`/voice/join` 的返回。
 *
 * `port` / `rtcp_port` / `audio_ssrc` / `audio_pt` 在契约里是 string，
 * 不要顺手改成 Int——它们是「推流地址片段」而不是数值。
 */
@Serializable
public data class VoiceChannelInfo(
    public val ip: String = "",
    public val port: String = "",
    @SerialName("rtcp_port")
    public val rtcpPort: String = "",
    @SerialName("rtcp_mux")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val rtcpMux: Boolean = false,
    @Serializable(with = FlexibleIntSerializer::class)
    public val bitrate: Int = 0,
    @SerialName("audio_ssrc")
    public val audioSsrc: String = "",
    @SerialName("audio_pt")
    public val audioPt: String = "",
) : KookModel

/** 网关地址，`/gateway/index` 的返回。 */
@Serializable
public data class GatewayInfo(
    public val url: String = "",
) : KookModel

/** 资源上传结果，`/asset/create` 的返回。 */
@Serializable
public data class AssetInfo(
    public val url: String = "",
) : KookModel

/**
 * OAuth2 令牌，`POST /oauth2/token` 的返回。
 *
 * 这个端点**不进信封**：响应体直接是 `{access_token, expires_in, token_type, scope}`。
 *
 * **注意**：本类含凭据字段（accessToken），请勿整体打印或写入日志。
 */
@Serializable
public data class OAuthToken(
    @SerialName("access_token")
    public val accessToken: String = "",
    @SerialName("expires_in")
    @Serializable(with = FlexibleLongSerializer::class)
    public val expiresIn: Long = 0L,
    @SerialName("token_type")
    public val tokenType: String = "",
    public val scope: String = "",
) : KookModel
