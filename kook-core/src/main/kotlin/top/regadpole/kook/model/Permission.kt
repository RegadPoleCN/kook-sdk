// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

/**
 * KOOK 的 31 个权限位。
 *
 * 其中 4 个是**限制位**（[restriction] = true）：置位表示**被禁止**，而不是被允许。
 * 这是 KOOK 与 Discord 最大的语义差异，任何按位与的判断都必须先看 [restriction]。
 */
public enum class Permission(public val bit: Int, public val restriction: Boolean = false) {
    /** 管理员，拥有此权限即绕过所有频道权限检查。 */
    ADMIN(0),
    MANAGE_GUILD(1),
    VIEW_AUDIT_LOG(2),
    CREATE_INVITE(3),
    MANAGE_INVITE(4),
    MANAGE_CHANNEL(5),
    KICK_USER(6),
    BAN_USER(7),
    MANAGE_EMOJI(8),
    CHANGE_NICKNAME(9),
    MANAGE_ROLE(10),
    VIEW_CHANNEL(11),
    SEND_MESSAGE(12),
    MANAGE_MESSAGE(13),
    UPLOAD_FILE(14),
    VOICE_CONNECT(15),
    MANAGE_VOICE(16),
    MENTION_ALL(17),
    ADD_REACTION(18),
    FOLLOW_REACTION(19),

    /** 限制位：置位表示**禁止**被动加入语音频道。 */
    PASSIVE_CONNECT(20, restriction = true),

    /** 限制位：置位表示**禁止**使用按键说话。 */
    PUSH_TO_TALK(21, restriction = true),

    FREE_MIC(22),
    SPEAK(23),

    /** 限制位：置位表示**禁止**服务器静音他人。 */
    SERVER_MUTE(24, restriction = true),

    /** 限制位：置位表示**禁止**服务器闭麦他人。 */
    SERVER_DEAFEN(25, restriction = true),

    CHANGE_OTHERS_NICKNAME(26),
    PLAY_ACCOMPANIMENT(27),
    SHARE_SCREEN(28),
    REPLY_THREAD(29),
    RECORD(30),
    ;

    public companion object {
        /** 位下标 → 权限，用于把 `permissions` 位图翻译成人类可读集合。 */
        private val BY_BIT: Map<Int, Permission> = entries.associateBy { it.bit }

        public fun ofBit(bit: Int): Permission? = BY_BIT[bit]
    }
}

/**
 * 权限位图。
 *
 * 用 [Long] 而不是 [Int] 承载：`permissions` 是**无符号 32 位**，
 * 最高位（bit 31）在有符号 Int 里是负数，日志里会出现 `-2147483648` 这种无法阅读的值。
 */
@kotlin.jvm.JvmInline
public value class Permissions(public val raw: Long) {

    /** 是否拥有 [permission]。限制位同样返回「是否置位」，语义反转由调用方结合 [Permission.restriction] 判断。 */
    public fun has(permission: Permission): Boolean = (raw and (1L shl permission.bit)) != 0L

    /** 是否置位了某个限制位（即「被禁止」）。非限制位调用本方法无意义。 */
    public fun isRestricted(permission: Permission): Boolean =
        permission.restriction && has(permission)

    /** 置位集合。 */
    public fun toSet(): Set<Permission> = Permission.entries.filterTo(LinkedHashSet()) { has(it) }

    public operator fun plus(other: Permissions): Permissions = Permissions(raw or other.raw)

    public operator fun minus(other: Permissions): Permissions = Permissions(raw and other.raw.inv())

    public operator fun contains(permission: Permission): Boolean = has(permission)

    override fun toString(): String =
        "Permissions(0x" + raw.toString(16) + ")"
}

/**
 * 计算某个用户在某个频道里的最终权限。
 *
 * 规则（按 KOOK 文档与实测行为归纳）：
 * 1. 服务器级权限 [guild] 已由调用方从所有角色 OR 得到；若含 [Permission.ADMIN] 直接返回（管理员旁路）。
 * 2. 频道覆写 [overwrite]：`allow` 置位 → 授予；`deny` 置位 → 撤销。deny 优先于 allow。
 * 3. 限制位反过来：`allow` 置位 → 解除限制；`deny` 置位 → 加上限制。
 *
 * 第 3 条是最容易写错的地方——把限制位当普通位处理会让「被禁止按键说话」变成「被允许按键说话」。
 */
public fun effectivePermissions(
    guild: Permissions,
    overwrite: PermissionOverwrite?,
): Permissions {
    if (guild.has(Permission.ADMIN)) return guild
    if (overwrite == null) return guild

    var result = guild.raw
    for (permission in Permission.entries) {
        val mask = 1L shl permission.bit
        val allowed = (overwrite.allow and mask) != 0L
        val denied = (overwrite.deny and mask) != 0L
        if (!allowed && !denied) continue
        if (permission.restriction) {
            // 限制位：allow = 解除限制（清位），deny = 施加限制（置位）。
            when {
                denied -> result = result or mask
                allowed -> result = result and mask.inv()
            }
        } else {
            // 普通位：deny 优先于 allow。
            when {
                denied -> result = result and mask.inv()
                allowed -> result = result or mask
            }
        }
    }
    return Permissions(result)
}
