// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.json.JsonObject

/**
 * 7 种消息事件。契约给每种各写了一份 `extra`，字段高度重叠，
 * 这里共用 [MessageExtra] 超集模型，差异字段可空。
 *
 * type 8（音频）在 `x-envelope` 里有声明但没有 schema，落到 [UnknownEvent]。
 */
public class TextMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 1
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/** 图片消息，`d.type = 2`。 */
public class ImageMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 2
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/** 视频消息，`d.type = 3`。 */
public class VideoMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 3
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/** 文件消息，`d.type = 4`。 */
public class FileMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 4
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/** KMarkdown 消息，`d.type = 9`。服务端已把提及解析进 `extra.kmarkdown`。 */
public class KMarkdownMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 9
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/** 卡片消息，`d.type = 10`。`d.content` 是卡片 JSON 字符串。 */
public class CardMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 10
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}

/**
 * 道具/表情消息，`d.type = 12`。
 *
 * 这个事件的 `d.content` 是**对象**而不是字符串
 * （`{type, data: {user_id, target_id, item_id}}`），是全套消息事件里唯一的例外。
 */
public class ItemMessageEvent internal constructor(
    override val base: MessageEventBase,
    override val extra: MessageExtra,
    public val content: JsonObject?,
    raw: JsonObject,
) : KookEventBase(), MessageEvent {
    override val type: Int get() = 12
    override val msgId: String get() = base.msgId
    override val channelType: String get() = base.channelType

    init {
        this.raw = raw
    }
}
