// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * [ClientRegistry]。
 *
 * 这里不测 startAll 的真实启动（那要打真实网关），只测它不该做的事：
 * 不覆盖同名实例、不碰 [KookBot.default]、stopAll 对未启动实例是安全的。
 */
internal class ClientRegistryTest {

    private val registry = ClientRegistry()

    private fun config(token: String) = KookBotConfig(token = token)

    @AfterEach
    fun tearDown() {
        registry.close()
        KookBot.clearDefault()
    }

    @Test
    fun `注册后可以按名字取回`() {
        val bot = registry.register("main", config("t1"))
        assertSame(bot, registry["main"])
        assertSame(bot, registry.require("main"))
        assertEquals(setOf("main"), registry.names())
        assertEquals(1, registry.size)
    }

    @Test
    fun `重名注册抛异常而不是覆盖`() {
        registry.register("main", config("t1"))
        val error = assertThrows(IllegalStateException::class.java) {
            registry.register("main", config("t2"))
        }
        assertTrue(error.message!!.contains("main"), "实际 " + error.message)
    }

    @Test
    fun `取不存在的实例`() {
        assertNull(registry["nope"])
        assertThrows(IllegalStateException::class.java) { registry.require("nope") }
    }

    @Test
    fun `registry 不修改 KookBot default`() {
        registry.register("main", config("t1"))
        assertThrows(IllegalStateException::class.java) { KookBot.default }

        val manual = KookBot(config("t2"))
        KookBot.default = manual
        registry.register("other", config("t3"))
        assertSame(manual, KookBot.default)
    }

    @Test
    fun `unregister 之后不再可取`() = runBlocking {
        registry.register("main", config("t1"))
        assertTrue(registry.unregister("main"))
        assertNull(registry["main"])
        assertTrue(!registry.unregister("main"))
    }

    @Test
    fun `stopAll 对未启动实例是安全的`() = runBlocking {
        registry.register("a", config("t1"))
        registry.register("b", config("t2"))
        registry.stopAll()
        assertNotNull(registry["a"])
    }
}