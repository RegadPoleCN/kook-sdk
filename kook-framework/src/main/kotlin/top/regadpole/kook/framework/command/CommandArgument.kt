// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import top.regadpole.kook.http.KookClient
import top.regadpole.kook.model.Channel
import top.regadpole.kook.model.GuildRole
import top.regadpole.kook.model.User

/**
 * 命令参数的解析上下文。
 *
 * 参数解析可能需要访问网络（例如把 `(met)123(met)` 解析成 [User] 要先有 id，
 * 而 id 本身已经够用；但 `UserArgument` 允许额外拉一次详情）。
 */
public class ArgumentContext(
    public val client: KookClient,
    public val raw: String,
    public val author: User,
    public val channelId: String?,
    public val guildId: String?,
)

/**
 * 一个命令参数。
 *
 * 用接口而不是枚举：用户需要自定义参数类型时可以直接实现，
 * 不必改框架代码（这是 LiteCommands 那类注解方案最难做到的事）。
 */
public interface CommandArgument {

    /** 参数名，用于 `ctx["name"]` 取值。 */
    public val name: String

    /** 是否必填。 */
    public val required: Boolean get() = true

    /**
     * 解析一个 token。
     *
     * @return 解析结果；null 表示这个 token 不合法，命令应当报用法错误。
     */
    public suspend fun parse(token: String, context: ArgumentContext): Any?
}

/**
 * 用户参数。接受 `(met)id(met)` 或裸 id。
 *
 * 注意**不**调用 `/user/view`：提及占位符里已经带了 id，而命令处理器
 * 通常只需要 id 就能干活（发消息、踢人、加角色）。多打一次网络请求
 * 既慢又消耗限流配额。需要完整 User 时由命令自己调 `ctx.bot.http.user.view`。
 */
public object UserArgument : CommandArgument {
    override val name: String get() = "user"

    override suspend fun parse(token: String, context: ArgumentContext): Any? {
        val id = extractMention(token, "met") ?: token.takeIf { it.isNotEmpty() }
        return id
    }
}

/** 频道参数。接受 `(chn)id(chn)` 或裸 id。 */
public object ChannelArgument : CommandArgument {
    override val name: String get() = "channel"

    override suspend fun parse(token: String, context: ArgumentContext): Any? {
        val id = extractMention(token, "chn") ?: token.takeIf { it.isNotEmpty() }
        return id
    }
}

/** 角色参数。接受 `(rol)id(rol)` 或裸 id。 */
public object RoleArgument : CommandArgument {
    override val name: String get() = "role"

    override suspend fun parse(token: String, context: ArgumentContext): Any? {
        val id = extractMention(token, "rol") ?: token.takeIf { it.isNotEmpty() }
        return id
    }
}

/** 字符串参数，原样返回。 */
public class StringArgument(override val name: String) : CommandArgument {
    override suspend fun parse(token: String, context: ArgumentContext): Any = token
}

/** 整数参数。 */
public class IntArgument(override val name: String) : CommandArgument {
    override suspend fun parse(token: String, context: ArgumentContext): Any? = token.toIntOrNull()
}

/**
 * 贪婪字符串：吃掉剩余全部 token。
 *
 * 解析器特判（见 [CommandRegistry]），不会走到 [parse]。
 */
public class GreedyString(override val name: String) : CommandArgument {
    override suspend fun parse(token: String, context: ArgumentContext): Any = token
}

/**
 * 从 `(met)123456(met)` / `(chn)123456(chn)` / `(rol)123456(rol)` 里取 id。
 *
 * 频道和角色的闭合标记常常被省略（客户端发的是 `(chn)123456`），所以两种都收。
 */
public fun extractMention(token: String, tag: String): String? {
    val open = "(" + tag + ")"
    if (!token.startsWith(open)) return null
    val rest = token.substring(open.length)
    val close = "(" + tag + ")"
    val value = if (rest.endsWith(close)) rest.dropLast(close.length) else rest
    return value.takeIf { it.isNotEmpty() }
}
