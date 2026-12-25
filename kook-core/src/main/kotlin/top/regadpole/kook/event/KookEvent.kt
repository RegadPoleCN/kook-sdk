// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import top.regadpole.kook.model.KookModel
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleStringListSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer

/**
 * 一切来自网关或 Webhook 的事件的根类型。
 *
 * [raw] 保留原始 \`d\` 字段，是刻意设计：契约有 20 处字段类型冲突、1 处事件缺口
 * （\`x-envelope\` 声明 type 8 是音频但没有对应 schema），任何"完美"的强类型模型
 * 都会在某些帧上丢信息。把原始帧留给调用方，才能在 SDK 没跟上服务端时自救。
 */
public sealed interface KookEvent {
    /** 原始 \`d\` 字段 JSON。 */
    public val raw: JsonObject
}

/**
 * 事件基类：只负责承载 [raw]。
 *
 * \`raw\` 用可变属性而不是构造参数，是为了让反序列化产出的对象能被派发器回填原始帧——
 * 如果放进 data class 的构造参数，每个事件都得多一个 \`copy(raw = ...)\` 分支。
 */
public abstract class KookEventBase : KookEvent {
    final override var raw: JsonObject = JsonObject(emptyMap())
        internal set
}

/**
 * 消息事件：\`d.type\` 是整数常量（1/2/3/4/9/10/12）。
 *
 * 契约的 \`EventD.oneOf\` 只列了 7 个 MessageEvent，但 \`x-envelope\` 声明
 * type 8 是音频——这是契约缺口，落到 [UnknownEvent]。
 */
public sealed interface MessageEvent : KookEvent {
    public val type: Int
    public val msgId: String
    public val channelType: String
    public val base: MessageEventBase
    public val extra: MessageExtra
}

/**
 * 系统事件：\`d.type == 255\`，真正的事件名在 \`d.extra.type\`（字符串）。
 */
public sealed interface SystemEvent : KookEvent {
    /** \`d.extra.type\` 的字符串值，如 \`added_reaction\`。 */
    public val eventType: String
    public val base: SystemEventBase
}

/**
 * 无法识别的事件。**不是可选项**：契约自己就漏了 type 8，
 * 服务端新增事件时 SDK 不能让进程崩掉。
 */
public data class UnknownEvent(
    /** 网关帧的 `s` 字段或 Webhook 的 sn；无 sn 的调用为 -1。 */
    public val signal: Int,
    public val type: Int?,
    public val extraType: String?,
    override val raw: JsonObject,
) : KookEvent

/**
 * 消息事件的公共外层字段（\`d\` 除去 \`extra\`）。
 *
 * **注意**：本类含凭据字段（verifyToken），请勿整体打印或写入日志。
 */
@Serializable
public data class MessageEventBase(
    @SerialName("channel_type")
    public val channelType: String = "",
    @SerialName("target_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    public val content: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("msg_timestamp")
    @Serializable(with = FlexibleLongSerializer::class)
    public val msgTimestamp: Long = 0L,
    public val nonce: String = "",
    @SerialName("verify_token")
    public val verifyToken: String = "",
) : KookModel

/**
 * 系统事件的公共外层字段（\`d\` 除去 \`extra\`）。
 *
 * **注意**：本类含凭据字段（verifyToken），请勿整体打印或写入日志。
 */
@Serializable
public data class SystemEventBase(
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 255,
    @SerialName("channel_type")
    public val channelType: String = "",
    @SerialName("target_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    public val content: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("msg_timestamp")
    @Serializable(with = FlexibleLongSerializer::class)
    public val msgTimestamp: Long = 0L,
    public val nonce: String = "",
    @SerialName("verify_token")
    public val verifyToken: String = "",
) : KookModel

/**
 * 消息事件的 \`d.extra\`。
 *
 * 契约给 7 个 MessageEvent 各写了一份 \`extra\`，字段高度重叠但有差异
 * （\`image\` 只有 attachments、\`kmarkdown\` 多 kmarkdown/nav_channels、\`item\` 的
 * \`content\` 是对象）。这里用一份超集模型承载，避免 7 个近重复类——
 * 差异字段全部可空，缺失时调用方看到 null 而不是默认值。
 */
@Serializable
public data class MessageExtra(
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("channel_name")
    public val channelName: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
    public val code: String = "",
    public val author: top.regadpole.kook.model.User? = null,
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
    @SerialName("nav_channels")
    @Serializable(with = FlexibleStringListSerializer::class)
    public val navChannels: List<String> = emptyList(),
    public val attachments: top.regadpole.kook.model.Attachment? = null,
    public val kmarkdown: MessageKMarkdown? = null,
) : KookModel

/** 消息事件里的 KMarkdown 解析结果（服务端已经解析好提及，不必自己再扫一遍）。 */
@Serializable
public data class MessageKMarkdown(
    @SerialName("raw_content")
    public val rawContent: String = "",
    @SerialName("mention_part")
    public val mentionPart: List<MentionPart> = emptyList(),
    @SerialName("mention_role_part")
    public val mentionRolePart: List<MentionRolePart> = emptyList(),
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mention: List<String> = emptyList(),
    @SerialName("item_part")
    public val itemPart: List<kotlinx.serialization.json.JsonElement> = emptyList(),
) : KookModel

/** KMarkdown 里被提及的用户。 */
@Serializable
public data class MentionPart(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    public val username: String = "",
    @SerialName("full_name")
    public val fullName: String = "",
    public val avatar: String = "",
) : KookModel

/** KMarkdown 里被提及的角色。 */
@Serializable
public data class MentionRolePart(
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val color: Int = 0,
) : KookModel
