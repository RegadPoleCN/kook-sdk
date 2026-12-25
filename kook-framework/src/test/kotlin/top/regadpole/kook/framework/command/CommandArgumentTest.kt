// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** 命令参数解析测试：提及占位符必须能取回 id，且不调网络。 */
class CommandArgumentTest {

    @Test
    fun extractMentionFindsId() {
        assertEquals("123456", extractMention("(met)123456(met)", "met"))
    }

    @Test
    fun extractMentionToleratesMissingClose() {
        assertEquals("123456", extractMention("(met)123456", "met"))
    }

    @Test
    fun extractMentionRejectsWrongTag() {
        assertNull(extractMention("(rol)123(rol)", "met"))
    }

    @Test
    fun extractMentionRejectsPlainText() {
        assertNull(extractMention("123456", "met"))
    }

    @Test
    fun intArgumentParses() {
        assertEquals(42, runBlockingParse(IntArgument("n"), "42"))
    }

    @Test
    fun intArgumentReturnsNullOnGarbage() {
        assertNull(runBlockingParse(IntArgument("n"), "abc"))
    }

    @Test
    fun stringArgumentPassesThrough() {
        assertEquals("hello", runBlockingParse(StringArgument("s"), "hello"))
    }

    private fun runBlockingParse(argument: CommandArgument, token: String): Any? =
        kotlinx.coroutines.runBlocking {
            argument.parse(
                token,
                ArgumentContext(
                    client = top.regadpole.kook.http.KookClient("token"),
                    raw = token,
                    author = top.regadpole.kook.model.User(),
                    channelId = null,
                    guildId = null,
                ),
            )
        }
}
