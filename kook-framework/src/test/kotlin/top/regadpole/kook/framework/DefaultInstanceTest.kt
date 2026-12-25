// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * [KookBot.default] 的四条硬规则：
 *
 * JKook 的病根是库内部到处读单例：想写测试就得先污染全局状态，跑完还清不干净。
 * 所以这里刻意把规则写成可执行的断言，包括「读未注册的 default 必须抛异常且带修复代码」。
 */
internal class DefaultInstanceTest {

    private fun bot(token: String = "token-a"): KookBot = KookBot { this.token = token }

    @AfterEach
    fun tearDown() {
        KookBot.clearDefault()
    }

    @Test
    fun `未注册时读取抛异常且带修复代码`() {
        KookBot.clearDefault()
        val error = assertThrows(IllegalStateException::class.java) { KookBot.default }
        assertTrue(error.message!!.contains("KookBot.default = "), "实际 " + error.message)
    }

    @Test
    fun `赋值后可以读回同一个实例`() {
        val first = bot()
        KookBot.default = first
        assertSame(first, KookBot.default)
    }

    @Test
    fun `重复赋值抛异常`() {
        KookBot.default = bot("a")
        val error = assertThrows(IllegalStateException::class.java) { KookBot.default = bot("b") }
        assertTrue(error.message!!.contains("不允许重复赋值"), "实际 " + error.message)
    }

    @Test
    fun `clearDefault 之后可以重新赋值`() {
        KookBot.default = bot("a")
        KookBot.clearDefault()
        val second = bot("b")
        KookBot.default = second
        assertSame(second, KookBot.default)
    }

    @Test
    fun `stop 不清理 default`() {
        val instance = bot()
        KookBot.default = instance
        // 没 start 过，stop 是空操作；重点是不能顺手把 default 抹掉。
        kotlinx.coroutines.runBlocking { instance.stop() }
        assertSame(instance, KookBot.default)
        assertEquals(0L, KookBot.default.journal.lossCount)
    }
}