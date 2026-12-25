// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 权限位运算测试。
 *
 * 重点在限制位（bit 20/21/24/25）：它们的 allow/deny 语义与普通位相反，
 * 写反了就是「允许」变「禁止」，而且线上不会报错，只会静默放行或误拦。
 */
class PermissionTest {

    private fun bits(vararg permissions: Permission): Long {
        var raw = 0L
        for (p in permissions) raw = raw or (1L shl p.bit)
        return raw
    }

    @Test
    fun adminBypassesOverwrite() {
        val guild = Permissions(bits(Permission.ADMIN))
        val overwrite = PermissionOverwrite(
            roleId = "1",
            allow = 0L,
            deny = bits(Permission.SEND_MESSAGE),
            user = null,
        )
        val result = effectivePermissions(guild, overwrite)
        // 管理员旁路 = 直接返回服务器级权限，频道覆写里的 deny 不生效。
        // 注意返回的是「服务器级位图」，不会凭空长出 SEND_MESSAGE。
        assertEquals(guild, result)
        assertTrue(result.has(Permission.ADMIN))
        assertFalse(result.has(Permission.SEND_MESSAGE))
    }

    @Test
    fun denyWinsOverAllowForNormalBit() {
        val guild = Permissions(bits(Permission.SEND_MESSAGE))
        val overwrite = PermissionOverwrite(
            roleId = "1",
            allow = bits(Permission.SEND_MESSAGE),
            deny = bits(Permission.SEND_MESSAGE),
            user = null,
        )
        assertFalse(effectivePermissions(guild, overwrite).has(Permission.SEND_MESSAGE))
    }

    @Test
    fun allowGrantsWhenGuildLacks() {
        val overwrite = PermissionOverwrite(
            roleId = "1",
            allow = bits(Permission.SEND_MESSAGE),
            deny = 0L,
            user = null,
        )
        assertTrue(effectivePermissions(Permissions(0L), overwrite).has(Permission.SEND_MESSAGE))
    }

    @Test
    fun restrictionDenyMeansRestricted() {
        // deny 置位 = 施加限制 = 被禁止按键说话。
        val overwrite = PermissionOverwrite(
            roleId = "1",
            allow = 0L,
            deny = bits(Permission.PUSH_TO_TALK),
            user = null,
        )
        val result = effectivePermissions(Permissions(0L), overwrite)
        assertTrue(result.has(Permission.PUSH_TO_TALK))
        assertTrue(result.isRestricted(Permission.PUSH_TO_TALK))
    }

    @Test
    fun restrictionAllowMeansUnrestricted() {
        // allow 置位 = 解除限制 = 清位。这是最容易写反的一处。
        val guild = Permissions(bits(Permission.PUSH_TO_TALK))
        val overwrite = PermissionOverwrite(
            roleId = "1",
            allow = bits(Permission.PUSH_TO_TALK),
            deny = 0L,
            user = null,
        )
        val result = effectivePermissions(guild, overwrite)
        assertFalse(result.has(Permission.PUSH_TO_TALK), "allow 应当清掉限制位")
    }

    @Test
    fun nullOverwriteReturnsGuild() {
        val guild = Permissions(bits(Permission.SEND_MESSAGE))
        assertEquals(guild, effectivePermissions(guild, null))
    }

    @Test
    fun bit31SurvivesAsUnsigned() {
        // permissions 是无符号 32 位，bit 31 在 Long 里必须是正的 2147483648，
        // 而不是有符号 Int 的 -2147483648。31 个权限位只用到 bit 0..30，
        // bit 31 是服务端可能置位但契约未命名的位，必须能原样带住。
        val result = Permissions(1L shl 31)
        assertEquals(2147483648L, result.raw)
        assertTrue(result.raw > 0)
        assertEquals(0, result.toSet().size)
    }

    @Test
    fun plusAndMinusCombine() {
        val a = Permissions(bits(Permission.SEND_MESSAGE))
        val b = Permissions(bits(Permission.BAN_USER))
        val both = a + b
        assertTrue(both.has(Permission.SEND_MESSAGE))
        assertTrue(both.has(Permission.BAN_USER))
        assertFalse((both - b).has(Permission.BAN_USER))
    }

    @Test
    fun everyBitIsDistinct() {
        assertEquals(31, Permission.entries.map { it.bit }.toSet().size)
        assertEquals(4, Permission.entries.count { it.restriction })
    }
}
