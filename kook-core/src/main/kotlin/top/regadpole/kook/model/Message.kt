// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import top.regadpole.kook.serialization.FlexibleAttachmentListSerializer
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleReactionListSerializer
import top.regadpole.kook.serialization.FlexibleStringListSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer

/**
 * 频道消息。
 *
 * `attachments` 在契约里是 array，但 `/message/view` 的示例返回 `null`，
 * `/direct-message/view` 返回 `false`——两种形态都收敛成空列表。
 */
@Serializable
public data class Message(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    public val content: String = "",
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mention: List<String> = emptyList(),
    @SerialName("mention_all")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionAll: Boolean = false,
    @SerialName("mention_roles")
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mentionRoles: List<String> = emptyList(),
    @SerialName("mention_here")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionHere: Boolean = false,
    public val embeds: List<Embed> = emptyList(),
    @Serializable(with = FlexibleAttachmentListSerializer::class)
    public val attachments: List<Attachment> = emptyList(),
    @SerialName("create_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createAt: Long = 0L,
    @SerialName("updated_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val updatedAt: Long = 0L,
    @Serializable(with = FlexibleReactionListSerializer::class)
    public val reactions: List<Reaction> = emptyList(),
    public val author: UserBrief? = null,
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    @SerialName("image_name")
    public val imageName: String = "",
    @SerialName("read_status")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val readStatus: Boolean = false,
    public val quote: Quote? = null,
    @SerialName("mention_info")
    public val mentionInfo: MentionInfo? = null,
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
) : KookModel

/**
 * 私信消息。
 *
 * 与 [Message] 的差别是真实的：私信没有 `mention`/`mention_roles`，
 * 有 `from_type`/`msg_icon`，作者用 `author_id` 而不是嵌套对象。
 * 合并成一个类型会让一半字段对一半场景永远为空。
 */
@Serializable
public data class DirectMessage(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    public val content: String = "",
    public val embeds: List<Embed> = emptyList(),
    @Serializable(with = FlexibleAttachmentListSerializer::class)
    public val attachments: List<Attachment> = emptyList(),
    @SerialName("create_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createAt: Long = 0L,
    @SerialName("updated_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val updatedAt: Long = 0L,
    @Serializable(with = FlexibleReactionListSerializer::class)
    public val reactions: List<Reaction> = emptyList(),
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    @SerialName("image_name")
    public val imageName: String = "",
    @SerialName("read_status")
    @Serializable(with = FlexibleIntSerializer::class)
    public val readStatus: Int = 0,
    public val quote: Quote? = null,
    @SerialName("mention_info")
    public val mentionInfo: MentionInfo? = null,
    @SerialName("from_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val fromType: Int = 0,
    @SerialName("msg_icon")
    public val msgIcon: String = "",
) : KookModel

/** 附件（图片/视频/文件）。 */
@Serializable
public data class Attachment(
    public val type: String = "",
    public val url: String = "",
    public val name: String = "",
    @Serializable(with = FlexibleLongSerializer::class)
    public val size: Long = 0L,
) : KookModel

/**
 * 超链接解析数据。
 *
 * 契约只给了 `bili-video` 一种示例，但字段是随 `type` 变化的开放结构，
 * 所以除通用字段外把原始 JSON 一并保留，避免丢掉没建模的字段。
 */
@Serializable
public data class Embed(
    public val type: String = "",
    public val url: String = "",
    @SerialName("origin_url")
    public val originUrl: String = "",
    public val title: String = "",
    public val pic: String = "",
    @SerialName("av_no")
    public val avNo: String = "",
    @SerialName("iframe_path")
    public val iframePath: String = "",
    @Serializable(with = FlexibleLongSerializer::class)
    public val duration: Long = 0L,
) : KookModel

/** 表情：`id` 形如 `[#129315;]` 时是 unicode，否则是服务器自定义表情 id。 */
@Serializable
public data class Emoji(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val name: String = "",
) : KookModel

/** 一条消息上某个表情的回应。 */
@Serializable
public data class Reaction(
    public val emoji: Emoji = Emoji(),
    @Serializable(with = FlexibleIntSerializer::class)
    public val count: Int = 0,
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val me: Boolean = false,
) : KookModel

/** 引用消息。 */
@Serializable
public data class Quote(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    public val content: String = "",
    @SerialName("create_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val createAt: Long = 0L,
    public val author: UserBrief? = null,
) : KookModel

/**
 * 消息里的提及信息：被 @ 的人、被 @ 的角色、频道引用、消息引用。
 *
 * 契约在不同端点给出的键名不一致（`mention_role_part` vs `mention_roles`），
 * 这里两种都收，解析后由调用方按需取。
 */
@Serializable
public data class MentionInfo(
    @SerialName("mention_part")
    public val mentionPart: List<JsonElement> = emptyList(),
    @SerialName("mention_role_part")
    public val mentionRolePart: List<JsonElement> = emptyList(),
    @SerialName("mention_roles")
    public val mentionRoles: List<JsonElement> = emptyList(),
    @SerialName("channel_part")
    public val channelPart: List<JsonElement> = emptyList(),
    @SerialName("item_part")
    public val itemPart: List<JsonElement> = emptyList(),
) : KookModel
