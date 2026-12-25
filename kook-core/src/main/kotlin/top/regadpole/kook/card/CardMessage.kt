// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.card

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import top.regadpole.kook.KookConfigurationException
import top.regadpole.kook.serialization.KookJson

/**
 * 一条卡片消息。
 *
 * 序列化后的形态是一个 JSON **数组**（`[{...card}, {...card}]`），不是对象。
 * 发消息时这个数组的 JSON 文本要塞进 `content` 字段，所以 [toString] 直接给出该文本，
 * 而 [toJson] 给出可复用的 [kotlinx.serialization.json.JsonObject]/[kotlinx.serialization.json.JsonArray]。
 *
 * 构造时就校验全部本地可判定的契约限制（卡片数、模块总数、各模块的子元素数量与类型、
 * 文本长度、paragraph 的 cols 范围）。校验失败抛 [KookConfigurationException]。
 */
@Serializable(with = CardMessageSerializer::class)
public class CardMessage(
    public val cards: List<Card>,
) {
    init {
        CardValidator.validate(cards)
    }

    /** 模块总数（所有卡片求和）。 */
    public val moduleCount: Int get() = cards.sumOf { it.modules.size }

    /** 序列化为契约要求的 JSON 数组文本，可直接作为消息 content 发送。 */
    override fun toString(): String = KookJson.encodeToString(serializer(), this)

    override fun equals(other: Any?): Boolean = this === other || (other is CardMessage && other.cards == cards)

    override fun hashCode(): Int = cards.hashCode()
}

/** [CardMessage] 的序列化器：把对象包成 JSON 数组。 */
public object CardMessageSerializer : KSerializer<CardMessage> {
    private val delegate = ListSerializer(Card.serializer())

    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun serialize(encoder: Encoder, value: CardMessage) {
        delegate.serialize(encoder, value.cards)
    }

    override fun deserialize(decoder: Decoder): CardMessage =
        CardMessage(delegate.deserialize(decoder))
}

/**
 * 契约限制的本地校验。
 *
 * 只校验「不看服务端状态就能判定」的规则：数量、类型、长度、取值域。
 * 不校验 countdown 的时间戳（依赖服务端时钟）与图片 MimeType（依赖远端资源）。
 */
internal object CardValidator {
    private const val MAX_CARDS = 5
    private const val MAX_MODULES = 50
    private const val MAX_HEADER_LENGTH = 100
    private const val MAX_PLAIN_TEXT = 2000
    private const val MAX_KMARKDOWN = 5000
    private const val MAX_IMAGES = 9
    private const val MAX_BUTTONS = 4
    private const val MAX_CONTEXT_ELEMENTS = 10
    private const val MAX_PARAGRAPH_FIELDS = 50

    fun validate(cards: List<Card>) {
        if (cards.isEmpty()) fail("卡片消息至少需要 1 张卡片")
        if (cards.size > MAX_CARDS) fail("卡片消息最多 " + MAX_CARDS + " 张卡片，当前 " + cards.size)
        val total = cards.sumOf { it.modules.size }
        if (total > MAX_MODULES) fail("卡片消息的模块总数最多 " + MAX_MODULES + "，当前 " + total)
        cards.forEachIndexed { index, card -> validateCard(index, card) }
    }

    private fun validateCard(index: Int, card: Card) {
        val where = "第 " + (index + 1) + " 张卡片"
        if (card.size != Size.SM && card.size != Size.LG) {
            fail(where + "的 size 只能是 sm 或 lg，当前 " + card.size.name.lowercase())
        }
        if (card.color != null && !HEX_COLOR.matches(card.color)) {
            fail(where + "的 color 必须是 #RRGGBB 或 #RGB 形式的十六进制色值，当前 " + card.color)
        }
        val invisible = card.theme == Theme.INVISIBLE
        card.modules.forEach { module -> validateModule(where, module, invisible) }
    }

    private fun validateModule(where: String, module: CardModule, invisible: Boolean) {
        if (invisible && module !is InvisibleAllowedModules) {
            fail(where + "使用 invisible 主题时不允许出现 " + moduleTypeName(module) + " 模块")
        }
        when (module) {
            is HeaderModule -> {
                if (module.text.content.length > MAX_HEADER_LENGTH) {
                    fail(where + "的 header 文本最多 " + MAX_HEADER_LENGTH + " 字，当前 " + module.text.content.length)
                }
            }
            is SectionModule -> {
                requireTextElement(where, "section.text", module.text)
                module.accessory?.let {
                    if (it !is ImageElement && it !is ButtonElement) {
                        fail(where + "的 section.accessory 只能是 image 或 button")
                    }
                    if (it is ButtonElement && module.mode == SectionMode.LEFT) {
                        fail(where + "的 button 不能放在 section 左侧")
                    }
                    validateElement(where, it)
                }
                if (invisible && module.accessory != null) {
                    fail(where + "使用 invisible 主题时 section 不允许带 accessory")
                }
            }
            is ImageGroupModule -> validateImages(where, "image-group", module.elements)
            is ContainerModule -> validateImages(where, "container", module.elements)
            is ActionGroupModule -> {
                if (module.elements.size > MAX_BUTTONS) {
                    fail(where + "的 action-group 最多 " + MAX_BUTTONS + " 个 button，当前 " + module.elements.size)
                }
                module.elements.forEach {
                    if (it !is ButtonElement) fail(where + "的 action-group 只能包含 button")
                    validateElement(where, it)
                }
            }
            is ContextModule -> {
                if (module.elements.size > MAX_CONTEXT_ELEMENTS) {
                    fail(where + "的 context 最多 " + MAX_CONTEXT_ELEMENTS + " 个元素，当前 " + module.elements.size)
                }
                module.elements.forEach {
                    if (it !is PlainTextElement && it !is KMarkdownElement && it !is ImageElement) {
                        fail(where + "的 context 只能包含 plain-text、kmarkdown 或 image")
                    }
                    validateElement(where, it)
                }
            }
            is DividerModule, is FileModule, is AudioModule, is VideoModule, is InviteModule -> Unit
            is CountdownModule -> {
                val start = module.startTime
                if (start != null && start > module.endTime) {
                    fail(where + "的 countdown.startTime 不能晚于 endTime")
                }
                if (module.mode != CountdownMode.SECOND && start != null) {
                    fail(where + "的 countdown.startTime 只在 mode=second 时可用")
                }
            }
        }
    }

    private fun validateImages(where: String, kind: String, elements: List<CardElement>) {
        if (elements.isEmpty()) fail(where + "的 " + kind + " 至少需要 1 张图片")
        if (elements.size > MAX_IMAGES) {
            fail(where + "的 " + kind + " 最多 " + MAX_IMAGES + " 张图片，当前 " + elements.size)
        }
        elements.forEach {
            if (it !is ImageElement) fail(where + "的 " + kind + " 只能包含 image")
            validateElement(where, it)
        }
    }

    private fun validateElement(where: String, element: CardElement) {
        when (element) {
            is PlainTextElement -> {
                if (element.content.length > MAX_PLAIN_TEXT) {
                    fail(where + "的 plain-text 最多 " + MAX_PLAIN_TEXT + " 字，当前 " + element.content.length)
                }
            }
            is KMarkdownElement -> {
                if (element.content.length > MAX_KMARKDOWN) {
                    fail(where + "的 kmarkdown 最多 " + MAX_KMARKDOWN + " 字，当前 " + element.content.length)
                }
            }
            is ImageElement -> {
                if (element.src.isBlank()) fail(where + "的 image.src 不能为空")
            }
            is ButtonElement -> {
                if (element.click != "" && element.click != ButtonClick.LINK.wire &&
                    element.click != ButtonClick.RETURN_VAL.wire
                ) {
                    fail(where + "的 button.click 只能是空字符串、link 或 return-val，当前 " + element.click)
                }
                if (element.click == ButtonClick.LINK.wire && element.value.isBlank()) {
                    fail(where + "的 button.click=link 时 value 必须是跳转地址")
                }
                requireTextElement(where, "button.text", element.text)
            }
            is ParagraphElement -> {
                if (element.cols !in 1..3) fail(where + "的 paragraph.cols 只能是 1-3，当前 " + element.cols)
                if (element.fields.size > MAX_PARAGRAPH_FIELDS) {
                    fail(where + "的 paragraph.fields 最多 " + MAX_PARAGRAPH_FIELDS + " 个元素，当前 " + element.fields.size)
                }
                element.fields.forEach { requireTextElement(where, "paragraph.fields", it) }
            }
        }
    }

    private fun requireTextElement(where: String, slot: String, element: CardElement) {
        if (element !is PlainTextElement && element !is KMarkdownElement && element !is ParagraphElement) {
            fail(where + "的 " + slot + " 只能是 plain-text、kmarkdown 或 paragraph")
        }
    }

    private fun moduleTypeName(module: CardModule): String = when (module) {
        is HeaderModule -> "header"
        is SectionModule -> "section"
        is ImageGroupModule -> "image-group"
        is ContainerModule -> "container"
        is ActionGroupModule -> "action-group"
        is ContextModule -> "context"
        is DividerModule -> "divider"
        is FileModule -> "file"
        is AudioModule -> "audio"
        is VideoModule -> "video"
        is CountdownModule -> "countdown"
        is InviteModule -> "invite"
    }

    private val HEX_COLOR = Regex("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$")

    private fun fail(message: String): Nothing = throw KookConfigurationException(message)
}

/**
 * 标记：invisible 主题下允许出现的模块。
 *
 * 用标记接口而不是 `when` 里的白名单，是为了让「哪些模块能在 invisible 下用」这件事
 * 和模块声明放在一起——新增模块时编译器会强制你想清楚要不要加这个标记。
 */
public sealed interface InvisibleAllowedModules : CardModule
