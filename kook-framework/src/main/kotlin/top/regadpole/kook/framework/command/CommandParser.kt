// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

/**
 * 命令解析器。
 *
 * 只做一件事：把一行 KMarkdown 原文切成"命令名 + 参数列表"。
 *
 * **必须在 KMarkdown 转义之前调用**。KOOK 客户端发来的原文里，
 * 提及是 `(met)123456(met)` 这种占位符；如果先转义，占位符会变成纯文本，
 * 用户参数就永远解析不出 User 了。这是本项目最容易踩的一个坑。
 *
 * 分词规则：
 * - 空白分隔，连续空白算一个；
 * - 双引号包裹的部分整体作为一个 token（引号内的空白不切）；
 * - `(met)...(met)` / `(chn)...(chn)` / `(rol)...(rol)` 因为不含空白，天然是一个 token；
 * - 引号内支持 `\\"` 转义。
 */
public object CommandParser {

    /**
     * 切分。
     *
     * @param raw 原始消息内容（未经转义）。
     * @param prefixes 可用前缀。空列表表示不需要前缀。
     * @return 前缀匹配成功时返回 token 列表；否则 null。
     */
    public fun tokenize(raw: String, prefixes: List<String>): List<String>? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null

        var body = trimmed
        var matched = false
        if (prefixes.isNotEmpty()) {
            for (prefix in prefixes) {
                if (body.startsWith(prefix)) {
                    body = body.substring(prefix.length).trimStart()
                    matched = true
                    break
                }
            }
            if (!matched) return null
        }
        if (body.isEmpty()) return null

        return split(body)
    }

    /** 纯分词，不处理前缀。 */
    public fun split(input: String): List<String> {
        val tokens = ArrayList<String>(8)
        val current = StringBuilder()
        var inQuote = false
        var i = 0
        while (i < input.length) {
            val c = input[i]
            when {
                c == '"' -> {
                    if (inQuote) {
                        // 收引号：把当前缓冲作为一个 token 推出去。
                        tokens.add(current.toString())
                        current.setLength(0)
                        inQuote = false
                    } else {
                        // 开引号：如果前面已经攒了内容（如 a"b"），先推出去。
                        if (current.isNotEmpty()) {
                            tokens.add(current.toString())
                            current.setLength(0)
                        }
                        inQuote = true
                    }
                }
                c == '\\' && inQuote && i + 1 < input.length -> {
                    current.append(input[i + 1])
                    i++
                }
                c.isWhitespace() && !inQuote -> {
                    if (current.isNotEmpty()) {
                        tokens.add(current.toString())
                        current.setLength(0)
                    }
                }
                else -> current.append(c)
            }
            i++
        }
        if (current.isNotEmpty()) tokens.add(current.toString())
        return tokens
    }

    /**
     * 取出贪婪尾部。
     *
     * 前 `head` 个 token 原样保留，其余用空格拼回一个字符串——
     * 用于 `GreedyString`（如封禁理由，里面可能有空格）。
     */
    public fun greedy(tokens: List<String>, head: Int): String =
        if (tokens.size <= head) "" else tokens.subList(head, tokens.size).joinToString(" ")
}
