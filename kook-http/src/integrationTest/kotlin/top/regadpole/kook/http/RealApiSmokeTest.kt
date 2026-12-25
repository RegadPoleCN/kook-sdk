// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable

/**
 * 真实 KOOK API 冒烟测试。
 *
 * 只有设置 KOOK_TOKEN 时才运行；只做只读调用，不发送消息、不创建频道、不消耗消息配额。
 */
@EnabledIfEnvironmentVariable(named = "KOOK_TOKEN", matches = ".+")
internal class RealApiSmokeTest {

    @Test
    fun meAndGuildListAreReadable() = runBlocking {
        val token = System.getenv("KOOK_TOKEN") ?: error("KOOK_TOKEN 未设置")
        val client = KookClient(token)
        try {
            val me = client.user.me()
            assertTrue(me.id.isNotBlank(), "me.id 不应为空")
            client.guild.list()
            Unit
        } finally {
            client.close()
        }
    }
}
