// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import top.regadpole.kook.model.Permission

/**
 * 命令定义。
 *
 * 用可变构建器 + `build()` 冻结：DSL 里允许任意顺序写 `description` /
 * `argument` / `execute`，比构造器参数顺序敏感的方案好用得多。
 */
public class CommandBuilder internal constructor(private val name: String) {

    /** 命令说明。 */
    public var description: String = ""

    /** 别名。 */
    public var aliases: List<String> = emptyList()

    /** 是否只能在服务器（频道）里使用。 */
    public var guildOnly: Boolean = false

    /** 需要的权限；null 表示不检查。 */
    public var permission: Permission? = null

    internal val arguments: MutableList<CommandArgument> = ArrayList()

    internal var executor: (suspend (CommandContext) -> Unit)? = null

    /** 声明一个参数，按调用顺序绑定。 */
    public fun argument(name: String, type: CommandArgument) {
        arguments.add(typed(name, type))
    }

    /** 语法糖：用户参数。 */
    public fun userArgument(name: String = "user") {
        arguments.add(UserArgument)
    }

    /** 语法糖：频道参数。 */
    public fun channelArgument(name: String = "channel") {
        arguments.add(ChannelArgument)
    }

    /** 语法糖：角色参数。 */
    public fun roleArgument(name: String = "role") {
        arguments.add(RoleArgument)
    }

    /** 语法糖：贪婪尾部。必须是最后一个参数。 */
    public fun greedy(name: String = "text") {
        arguments.add(GreedyString(name))
    }

    /** 执行体。 */
    public fun execute(block: suspend (CommandContext) -> Unit) {
        executor = block
    }

    /** 语法糖：`permission = Permission.X`。 */
    public fun permission(permission: Permission) {
        this.permission = permission
    }

    /** 语法糖：`guildOnly = true`。 */
    public fun guildOnly() {
        guildOnly = true
    }

    internal fun build(): CommandSpec = CommandSpec(
        name = name,
        description = description,
        aliases = aliases,
        guildOnly = guildOnly,
        permission = permission,
        arguments = arguments.toList(),
        execute = executor ?: { },
    )

    /** 把 DSL 里传入的参数换成带名字的实例。 */
    private fun typed(name: String, type: CommandArgument): CommandArgument = when (type) {
        is UserArgument -> NamedArgument(name, type)
        is ChannelArgument -> NamedArgument(name, type)
        is RoleArgument -> NamedArgument(name, type)
        is GreedyString -> GreedyString(name)
        is StringArgument -> StringArgument(name)
        is IntArgument -> IntArgument(name)
        else -> NamedArgument(name, type)
    }
}

/** 冻结后的命令定义。 */
public class CommandSpec internal constructor(
    public val name: String,
    public val description: String,
    public val aliases: List<String>,
    public val guildOnly: Boolean,
    public val permission: Permission?,
    public val arguments: List<CommandArgument>,
    public val execute: suspend (CommandContext) -> Unit,
)

/** 给无状态的单例参数套一个名字，避免共用实例时 name 冲突。 */
internal class NamedArgument(
    override val name: String,
    private val delegate: CommandArgument,
) : CommandArgument {
    override val required: Boolean get() = delegate.required
    override suspend fun parse(token: String, context: ArgumentContext): Any? =
        delegate.parse(token, context)
}
