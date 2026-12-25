// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.kmarkdown

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import top.regadpole.kook.KookConfigurationException

/**
 * KMarkdown 生成与转义测试。
 *
 * 核心不变量：由本类生成的标签绝不能再被转义。命令解析必须在转义之前，
 * 否则 (met)123(met) 会被吃掉——这是设计里最容易回归的一条。
 */
class KMarkdownTest {

    @Test
    fun escapeHandlesAlwaysEscaped() {
        assertEquals("\\*\\*bold\\*\\*", KMarkdown.escape("**bold**"))
        assertEquals("\\`code\\`", KMarkdown.escape("`code`"))
        assertEquals("\\[link\\]", KMarkdown.escape("[link]"))
    }

    @Test
    fun escapeDoesNotTouchColon() {
        // 冒号是表情语法的一部分，单独转义会污染正常文本。
        assertEquals(":smile:", KMarkdown.escape(":smile:"))
    }

    @Test
    fun escapeLineStartOnly() {
        assertEquals("\\> quote", KMarkdown.escape("> quote"))
        assertEquals("a > b", KMarkdown.escape("a > b"))
        assertEquals("line1\n\\- item", KMarkdown.escape("line1\n- item"))
    }

    @Test
    fun mentionUserBuildsTag() {
        assertEquals("(met)123456(met)", KMarkdown.mentionUser("123456"))
    }

    @Test
    fun mentionReservedValues() {
        assertEquals("(met)here(met)", KMarkdown.mentionHere())
        assertEquals("(met)all(met)", KMarkdown.mentionAll())
    }

    @Test
    fun mentionRejectsNonNumericId() {
        assertThrows(KookConfigurationException::class.java) { KMarkdown.mentionUser("abc") }
    }

    @Test
    fun mentionRoleAndChannel() {
        assertEquals("(rol)42(rol)", KMarkdown.mentionRole("42"))
        assertEquals("(chn)99(chn)", KMarkdown.channel("99"))
    }

    @Test
    fun underlineEscapesInnerText() {
        assertEquals("(ins)a\\*b(ins)", KMarkdown.underline("a*b"))
    }

    @Test
    fun linkRejectsNonHttp() {
        assertThrows(IllegalArgumentException::class.java) {
            KMarkdown.link("x", "javascript:alert(1)")
        }
    }

    @Test
    fun linkEscapesText() {
        assertEquals("[a\\_b](https://x.y)", KMarkdown.link("a_b", "https://x.y"))
    }

    @Test
    fun inlineCodeReplacesBacktick() {
        val out = KMarkdown.inlineCode("a`b")
        assertFalse(out.substring(1, out.length - 1).contains('`'))
    }

    @Test
    fun codeBlockReplacesFence() {
        val out = KMarkdown.codeBlock("a```b")
        assertEquals(2, out.split("```").size - 1)
    }
}
