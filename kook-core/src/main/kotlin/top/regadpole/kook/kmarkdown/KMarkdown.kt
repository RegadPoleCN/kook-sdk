// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.kmarkdown

import top.regadpole.kook.KookConfigurationException

/**
 * KMarkdown 的生成与转义工具。
 *
 * 本 SDK **只做生成和转义，不做解析**：渲染是客户端的事，服务端从不下发 AST。
 *
 * 安全约定（这是注入面，务必守住）：
 * - [escape] 只应该作用在**用户提供的纯文本片段**上；
 * - 由本类生成的标签（`(met)` / `(rol)` / `(chn)` 等）绝不能再经过 [escape]，
 *   否则标签会被转义成字面量，提及参数直接失效。
 * - 命令解析也必须在转义**之前**完成，否则 `(met)123(met)`
 *   这种占位符会被吃掉。
 */
public object KMarkdown {

    /** 需要在任何位置转义的特殊字符。 */
    private val ALWAYS_ESCAPED: CharArray = charArrayOf('\\', '`', '*', '_', '~', '(', ')', '[', ']')

    /** 只在行首有语法含义的字符。 */
    private val LINE_START_ESCAPED: CharArray = charArrayOf('>', '-', '#', '+')

    /**
     * 转义用户输入，使其按字面渲染。
     *
     * 与常见实现不同，这里**不转义** `:`（表情语法的冒号必须成对出现，单独转义会污染正常文本）
     * 和 `!`、`.` 等无语法的标点。
     */
    public fun escape(raw: String): String {
        if (raw.isEmpty()) return raw
        val out = StringBuilder(raw.length + 16)
        var atLineStart = true
        for (ch in raw) {
            if (ch == '\n') {
                out.append(ch)
                atLineStart = true
                continue
            }
            val escape = ch in ALWAYS_ESCAPED || (atLineStart && ch in LINE_START_ESCAPED)
            if (escape) out.append('\\')
            out.append(ch)
            atLineStart = false
        }
        return out.toString()
    }

    /** 提及用户。`here` 与 `all` 是保留值，分别表示在线成员与全体成员。 */
    public fun mentionUser(userId: String): String = "(met)" + requireId(userId, "userId") + "(met)"

    /** 提及在线成员。 */
    public fun mentionHere(): String = "(met)here(met)"

    /** 提及全体成员。 */
    public fun mentionAll(): String = "(met)all(met)"

    /** 提及角色。 */
    public fun mentionRole(roleId: String): String = "(rol)" + requireId(roleId, "roleId") + "(rol)"

    /** 频道跳转。 */
    public fun channel(channelId: String): String = "(chn)" + requireId(channelId, "channelId") + "(chn)"

    /** 行内表情，[name] 是表情短代码（不含两侧冒号）。 */
    public fun emoji(name: String): String {
        requireNoDelimiter(name, "emojiName")
        return ":" + name + ":"
    }

    /** 服务器自定义表情，[name] 为表情名，[id] 为表情 ID。 */
    public fun guildEmoji(name: String, id: String): String {
        requireNoDelimiter(name, "emojiName")
        return "(emj)" + name + "(emj)[" + requireId(id, "emojiId") + "]"
    }

    /** 下划线。 */
    public fun underline(text: String): String = "(ins)" + escape(text) + "(ins)"

    /** 剧透。 */
    public fun spoiler(text: String): String = "(spl)" + escape(text) + "(spl)"

    /** 字体主题，**仅在卡片消息内可用**。 */
    public fun font(text: String, theme: String): String =
        "(font)" + escape(text) + "(font)[" + theme + "]"

    /** 行内代码。内容不做转义，反引号会被替换成撇号以免破坏围栏。 */
    public fun inlineCode(code: String): String {
        return "`" + code.replace('`', '\u2019') + "`"
    }

    /** 代码块。[language] 为空时不带语言标注。 */
    public fun codeBlock(code: String, language: String = ""): String {
        val body = code.replace("```", "\u2019\u2019\u2019")
        return if (language.isEmpty()) "```\n" + body + "\n```" else "```" + language + "\n" + body + "\n```"
    }

    /** 链接。[text] 会转义；当显示文本与地址完全一致时，客户端会展示缩略图。 */
    public fun link(text: String, url: String): String {
        require(url.startsWith("http://") || url.startsWith("https://")) {
            "KMarkdown 链接只支持 http/https，收到：" + url
        }
        return "[" + escape(text) + "](" + url + ")"
    }

    internal fun requireId(value: String, name: String): String {
        if (value.isEmpty()) throw KookConfigurationException(name + " 不能为空")
        for (ch in value) {
            if (ch < '0' || ch > '9') {
                throw KookConfigurationException(name + " 必须是纯数字 ID，收到：" + value)
            }
        }
        return value
    }

    private fun requireNoDelimiter(value: String, name: String) {
        if (value.isEmpty()) throw KookConfigurationException(name + " 不能为空")
        if (value.contains('(') || value.contains(')') || value.contains('[') || value.contains(']')) {
            throw KookConfigurationException(name + " 不能包含括号或方括号，收到：" + value)
        }
    }
}
