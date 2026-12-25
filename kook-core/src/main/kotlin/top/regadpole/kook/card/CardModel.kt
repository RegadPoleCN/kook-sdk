// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.card

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * 卡片主题色。
 *
 * 服务端默认 [PRIMARY]。除 [INVISIBLE] 外都可以用在 button、card、font 上；
 * [INVISIBLE] 只对 card 有效，且会限制可用的模块种类（见 [Card] 的文档）。
 */
@Serializable
public enum class Theme {
    @SerialName("primary")
    PRIMARY,

    @SerialName("success")
    SUCCESS,

    @SerialName("danger")
    DANGER,

    @SerialName("warning")
    WARNING,

    @SerialName("info")
    INFO,

    @SerialName("secondary")
    SECONDARY,

    @SerialName("none")
    NONE,

    @SerialName("invisible")
    INVISIBLE,
}

/** 尺寸。card 只接受 [SM] 与 [LG]，且移动端一律按 [SM] 渲染。 */
@Serializable
public enum class Size {
    @SerialName("xs")
    XS,

    @SerialName("sm")
    SM,

    @SerialName("md")
    MD,

    @SerialName("lg")
    LG,
}

/** section 里 accessory 的位置。button 不允许放在左侧。 */
@Serializable
public enum class SectionMode {
    @SerialName("left")
    LEFT,

    @SerialName("right")
    RIGHT,
}

/** 按钮点击后的行为。[NONE] 序列化为空字符串，表示不触发任何事件。 */
public enum class ButtonClick(public val wire: String) {
    NONE(""),
    LINK("link"),
    RETURN_VAL("return-val"),
}

/** 倒计时样式。 */
@Serializable
public enum class CountdownMode {
    @SerialName("day")
    DAY,

    @SerialName("hour")
    HOUR,

    @SerialName("second")
    SECOND,
}

/** `(font)` 标签支持的主题，只在卡片里生效，和 [Theme] 是两套取值。 */
public enum class FontTheme(public val wire: String) {
    PRIMARY("primary"),
    SUCCESS("success"),
    DANGER("danger"),
    WARNING("warning"),
    INFO("info"),
    SECONDARY("secondary"),
    BODY("body"),
    TIPS("tips"),
    PINK("pink"),
    PURPLE("purple"),
}

/**
 * 卡片消息里的一个模块。
 *
 * 十种模块都实现这个接口；`file`、`audio`、`video` 结构相同但 `type` 不同，
 * 因此拆成三个子类而不是加一个枚举字段——序列化时 `type` 由 `@SerialName` 决定，
 * 调用方不可能把 `type` 写错。
 */
@Serializable
public sealed interface CardModule

/**
 * 卡片消息里的一个元素。
 *
 * `paragraph` 既是元素又是容器（它的 `fields` 是文本元素），所以这里也放在一起。
 */
@Serializable
public sealed interface CardElement

/** 标题模块。content 最多 100 字。 */
@Serializable
@SerialName("header")
public data class HeaderModule(
    public val text: PlainTextElement,
) : InvisibleAllowedModules

/**
 * 内容模块。
 *
 * [text] 只能是 plain-text、kmarkdown 或 paragraph；[accessory] 只能是 image 或 button。
 * 这两条约束由 DSL 的 builder 在编译期保证，这里的类型是它们的并集。
 */
@Serializable
@SerialName("section")
public data class SectionModule(
    public val text: CardElement,
    public val mode: SectionMode = SectionMode.RIGHT,
    public val accessory: CardElement? = null,
) : InvisibleAllowedModules

/** 图片组模块：1-9 张图，裁切成正方形。 */
@Serializable
@SerialName("image-group")
public data class ImageGroupModule(
    public val elements: List<CardElement>,
) : InvisibleAllowedModules

/** 容器模块：1-9 张图，不裁切，纵向排列。 */
@Serializable
@SerialName("container")
public data class ContainerModule(
    public val elements: List<CardElement>,
) : InvisibleAllowedModules

/** 交互模块：最多 4 个 button。 */
@Serializable
@SerialName("action-group")
public data class ActionGroupModule(
    public val elements: List<CardElement>,
) : InvisibleAllowedModules

/** 备注模块：最多 10 个 plain-text、kmarkdown 或 image。 */
@Serializable
@SerialName("context")
public data class ContextModule(
    public val elements: List<CardElement>,
) : InvisibleAllowedModules

/** 分割线模块。 */
@Serializable
@SerialName("divider")
public data object DividerModule : InvisibleAllowedModules

/** 文件模块。 */
@Serializable
@SerialName("file")
public data class FileModule(
    public val src: String,
    public val title: String = "",
) : InvisibleAllowedModules

/** 音频模块。[cover] 只有音频模块有效。 */
@Serializable
@SerialName("audio")
public data class AudioModule(
    public val src: String,
    public val title: String = "",
    public val cover: String? = null,
) : InvisibleAllowedModules

/** 视频模块。 */
@Serializable
@SerialName("video")
public data class VideoModule(
    public val src: String,
    public val title: String = "",
) : CardModule

/**
 * 倒计时模块。
 *
 * 契约要求 startTime 与 endTime 都不早于服务端当前时间，这一条**不在本地校验**：
 * 本地时钟不可信，且跨时区部署时提前校验只会产生假阳性。构造时只校验 endTime 不早于 startTime。
 */
@Serializable
@SerialName("countdown")
public data class CountdownModule(
    public val endTime: Long,
    public val mode: CountdownMode = CountdownMode.DAY,
    public val startTime: Long? = null,
) : CardModule

/** 邀请模块。code 是邀请码或完整邀请链接。 */
@Serializable
@SerialName("invite")
public data class InviteModule(
    public val code: String,
) : CardModule

/** 普通文本元素。最多 2000 字。 */
@Serializable
@SerialName("plain-text")
public data class PlainTextElement(
    public val content: String,
    public val emoji: Boolean = true,
) : CardElement

/** KMarkdown 元素。最多 5000 字。 */
@Serializable
@SerialName("kmarkdown")
public data class KMarkdownElement(
    public val content: String,
) : CardElement

/** 图片元素。size 只在图文混排（section 的 accessory）里生效，图片组大小固定。 */
@Serializable
@SerialName("image")
public data class ImageElement(
    public val src: String,
    public val alt: String = "",
    public val size: Size? = null,
    public val circle: Boolean = false,
    public val fallbackUrl: String? = null,
) : CardElement

/** 按钮元素。value 只能是字符串；click 为 return-val 时通过 message_btn_click 事件回传。 */
@Serializable
@SerialName("button")
public data class ButtonElement(
    public val text: CardElement,
    public val value: String = "",
    public val theme: Theme = Theme.PRIMARY,
    public val click: String = "",
) : CardElement

/** 区域文本（分栏）。cols 取值 1-3，fields 最多 50 个文本元素。 */
@Serializable
@SerialName("paragraph")
public data class ParagraphElement(
    public val cols: Int = 1,
    public val fields: List<CardElement>,
) : CardElement

/** 一张卡片。[modules] 的数量不限，但一条消息里所有卡片的模块总数不能超过 50。 */
@Serializable
public data class Card(
    public val modules: List<CardModule>,
    public val theme: Theme = Theme.PRIMARY,
    public val size: Size = Size.LG,
    public val color: String? = null,
)
