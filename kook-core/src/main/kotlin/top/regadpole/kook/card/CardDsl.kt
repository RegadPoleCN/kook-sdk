// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.card

import top.regadpole.kook.KookConfigurationException

/**
 * 卡片消息的 Kotlin DSL。
 *
 * 用法：
 * ```kotlin
 * val card = cardMessage {
 *     card(theme = Theme.PRIMARY) {
 *         header("服务器状态")
 *         section {
 *             kmarkdown("**在线**: 12 人")
 *             accessory { button(Theme.SUCCESS, "刷新", value = "refresh") }
 *         }
 *         divider()
 *         context { plainText("更新于 12:00") }
 *     }
 * }
 * ```
 *
 * DSL 只负责**组装**；所有契约限制在 [CardMessage] 的构造函数里统一校验，
 * 因此不存在「DSL 绕过了校验」这条路。
 */
public fun cardMessage(block: CardMessageBuilder.() -> Unit): CardMessage {
    val builder = CardMessageBuilder()
    builder.block()
    return CardMessage(builder.cards.toList())
}

/** [cardMessage] 的作用域。 */
public class CardMessageBuilder {
    internal val cards: MutableList<Card> = mutableListOf()

    /** 追加一张卡片。 */
    public fun card(
        theme: Theme = Theme.PRIMARY,
        size: Size = Size.LG,
        color: String? = null,
        block: CardBuilder.() -> Unit,
    ) {
        val builder = CardBuilder()
        builder.block()
        cards += Card(modules = builder.modules.toList(), theme = theme, size = size, color = color)
    }
}

/** 一张卡片的作用域。 */
public class CardBuilder {
    internal val modules: MutableList<CardModule> = mutableListOf()

    /** 标题模块，最多 100 字。 */
    public fun header(content: String, emoji: Boolean = true) {
        modules += HeaderModule(PlainTextElement(content, emoji))
    }

    /** 内容模块。先调用 plainText、kmarkdown 或 paragraph 设置正文，再可选地调用 accessory。 */
    public fun section(mode: SectionMode = SectionMode.RIGHT, block: SectionBuilder.() -> Unit) {
        val builder = SectionBuilder()
        builder.block()
        val text = builder.text
            ?: throw KookConfigurationException("section 必须设置正文：调用 plainText、kmarkdown 或 paragraph")
        modules += SectionModule(text = text, mode = mode, accessory = builder.accessory)
    }

    /** 图片组模块：1-9 张图，裁切成正方形。 */
    public fun imageGroup(vararg src: String) {
        modules += ImageGroupModule(src.map { ImageElement(it) })
    }

    /** 容器模块：1-9 张图，不裁切，纵向排列。 */
    public fun container(vararg src: String) {
        modules += ContainerModule(src.map { ImageElement(it) })
    }

    /** 交互模块，最多 4 个 button。 */
    public fun actionGroup(block: ActionGroupBuilder.() -> Unit) {
        val builder = ActionGroupBuilder()
        builder.block()
        modules += ActionGroupModule(builder.elements.toList())
    }

    /** 备注模块，最多 10 个 plain-text、kmarkdown 或 image。 */
    public fun context(block: ContextBuilder.() -> Unit) {
        val builder = ContextBuilder()
        builder.block()
        modules += ContextModule(builder.elements.toList())
    }

    /** 分割线。 */
    public fun divider() {
        modules += DividerModule
    }

    /** 文件模块。 */
    public fun file(src: String, title: String = "") {
        modules += FileModule(src, title)
    }

    /** 音频模块。cover 只有音频有效。 */
    public fun audio(src: String, title: String = "", cover: String? = null) {
        modules += AudioModule(src, title, cover)
    }

    /** 视频模块。 */
    public fun video(src: String, title: String = "") {
        modules += VideoModule(src, title)
    }

    /** 倒计时模块。startTime 只在 mode=second 时可用。 */
    public fun countdown(endTime: Long, mode: CountdownMode = CountdownMode.DAY, startTime: Long? = null) {
        modules += CountdownModule(endTime = endTime, mode = mode, startTime = startTime)
    }

    /** 邀请模块。 */
    public fun invite(code: String) {
        modules += InviteModule(code)
    }
}

/** section 的作用域：正文 + 可选的 accessory。 */
public class SectionBuilder {
    internal var text: CardElement? = null
    internal var accessory: CardElement? = null

    /** 普通文本正文。 */
    public fun plainText(content: String, emoji: Boolean = true) {
        text = PlainTextElement(content, emoji)
    }

    /** KMarkdown 正文。 */
    public fun kmarkdown(content: String) {
        text = KMarkdownElement(content)
    }

    /** 分栏正文。 */
    public fun paragraph(cols: Int = 1, block: ParagraphBuilder.() -> Unit) {
        val builder = ParagraphBuilder()
        builder.block()
        text = ParagraphElement(cols, builder.fields.toList())
    }

    /** 右侧的附属元素，只能是 image 或 button。 */
    public fun accessory(block: AccessoryBuilder.() -> Unit) {
        val builder = AccessoryBuilder()
        builder.block()
        accessory = builder.element
    }
}

/** accessory 的作用域。 */
public class AccessoryBuilder {
    internal var element: CardElement? = null

    /** 图片。 */
    public fun image(
        src: String,
        alt: String = "",
        size: Size? = null,
        circle: Boolean = false,
        fallbackUrl: String? = null,
    ) {
        element = ImageElement(src, alt, size, circle, fallbackUrl)
    }

    /** 按钮。value 在 click=return-val 时通过 message_btn_click 事件回传。 */
    public fun button(
        theme: Theme = Theme.PRIMARY,
        text: String,
        value: String = "",
        click: ButtonClick = ButtonClick.NONE,
        emoji: Boolean = true,
    ) {
        element = ButtonElement(PlainTextElement(text, emoji), value, theme, click.wire)
    }
}

/** action-group 的作用域。 */
public class ActionGroupBuilder {
    internal val elements: MutableList<CardElement> = mutableListOf()

    /** 按钮。 */
    public fun button(
        theme: Theme = Theme.PRIMARY,
        text: String,
        value: String = "",
        click: ButtonClick = ButtonClick.NONE,
        emoji: Boolean = true,
    ) {
        elements += ButtonElement(PlainTextElement(text, emoji), value, theme, click.wire)
    }
}

/** context 的作用域。 */
public class ContextBuilder {
    internal val elements: MutableList<CardElement> = mutableListOf()

    /** 普通文本。 */
    public fun plainText(content: String, emoji: Boolean = true) {
        elements += PlainTextElement(content, emoji)
    }

    /** KMarkdown。 */
    public fun kmarkdown(content: String) {
        elements += KMarkdownElement(content)
    }

    /** 图片。 */
    public fun image(
        src: String,
        alt: String = "",
        size: Size? = null,
        circle: Boolean = false,
        fallbackUrl: String? = null,
    ) {
        elements += ImageElement(src, alt, size, circle, fallbackUrl)
    }
}

/** paragraph 的作用域。 */
public class ParagraphBuilder {
    internal val fields: MutableList<CardElement> = mutableListOf()

    /** 普通文本。 */
    public fun plainText(content: String, emoji: Boolean = true) {
        fields += PlainTextElement(content, emoji)
    }

    /** KMarkdown。 */
    public fun kmarkdown(content: String) {
        fields += KMarkdownElement(content)
    }
}
