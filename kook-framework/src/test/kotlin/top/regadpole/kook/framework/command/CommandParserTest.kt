// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * 命令分词测试。
 *
 * 分词必须发生在 KMarkdown 转义之前：客户端发来的是带 (met)123(met) 占位符的原始 KMarkdown。
 */
class CommandParserTest {

    @Test
    fun splitsOnWhitespace() {
        assertEquals(listOf("a", "b", "c"), CommandParser.split("a b   c"))
    }

    @Test
    fun keepsQuotedToken() {
        assertEquals(listOf("ban", "u1", "very bad reason"), CommandParser.split("ban u1 \"very bad reason\""))
    }

    @Test
    fun escapedQuoteInsideQuotes() {
        assertEquals(listOf("a", "say \"hi\""), CommandParser.split("a \"say \\\"hi\\\"\""))
    }

    @Test
    fun adjacentQuoteStartsNewToken() {
        assertEquals(listOf("a", "b"), CommandParser.split("a\"b\""))
    }

    @Test
    fun mentionPlaceholderSurvivesTokenizing() {
        val tokens = CommandParser.split("ban (met)123456(met) spam")
        assertEquals(listOf("ban", "(met)123456(met)", "spam"), tokens)
    }

    @Test
    fun tokenizeStripsPrefix() {
        assertEquals(listOf("ping"), CommandParser.tokenize("/ping", listOf("/")))
    }

    @Test
    fun tokenizeTriesAllPrefixes() {
        assertEquals(listOf("ping"), CommandParser.tokenize("!ping", listOf("/", "!")))
    }

    @Test
    fun tokenizeReturnsNullWhenNoPrefixMatches() {
        assertNull(CommandParser.tokenize("ping", listOf("/")))
    }

    @Test
    fun greedyJoinsRemainder() {
        assertEquals("a b c", CommandParser.greedy(listOf("x", "a", "b", "c"), 1))
    }

    @Test
    fun greedyAtEndIsEmpty() {
        assertEquals("", CommandParser.greedy(listOf("x"), 1))
    }
}
