// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import kotlinx.coroutines.CancellationException
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.event.MessageEvent
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.framework.SessionKey
import top.regadpole.kook.model.Permission
import top.regadpole.kook.model.Permissions
import top.regadpole.kook.model.User
import java.util.concurrent.ConcurrentHashMap

/**
 * 命令注册表。
 *
 * 解析顺序：
 * 1. 取消息内容（原始 KMarkdown，**未转义**）；
 * 2. 先喂给 [SessionManager]，如果这个用户正在等回复，这条消息被会话吃掉，不再当命令；
 * 3. 前缀匹配 + 分词；
 * 4. 查命令（含别名）；
 * 5. 检查 guildOnly / 权限；
 * 6. 逐个参数解析；
 * 7. 执行。
 *
 * 第 2 步必须在第 3 步之前：否则用户在多轮会话里回复 `/nickname` 这种内容
 * 会被误当成命令。
 */
public class CommandRegistry {

    private val commands = ConcurrentHashMap<String, CommandSpec>()

    /** 命令前缀。默认 `/`，可以有多个。 */
    public var prefixes: List<String> = listOf("/")

    /** 命令名前缀（如 `!`）不需要时置空列表。 */
    public var caseSensitive: Boolean = false

    /** 注册一个命令。 */
    public fun command(name: String, block: CommandBuilder.() -> Unit) {
        val builder = CommandBuilder(name)
        builder.block()
        val spec = builder.build()
        commands[spec.name] = spec
        spec.aliases.forEach { alias -> commands[alias] = spec }
    }

    /** 已注册的命令数（不含别名）。 */
    public val size: Int get() = commands.values.toSet().size

    /** 全部命令名。 */
    public val names: Set<String> get() = commands.values.map { it.name }.toSet()

    /**
     * 处理一个事件。只对消息事件做任何事，其他事件直接返回。
     */
    public suspend fun handle(event: KookEvent, bot: KookBot) {
        if (event !is MessageEvent) return

        val content = event.base.content
        if (content.isBlank()) return

        val authorId = event.base.authorId
        if (authorId.isEmpty()) return

        // ② 会话优先：正在等回复的用户，其消息不进命令系统。
        if (bot.sessions.offer(authorId, content)) return

        // ③ 分词
        val tokens = CommandParser.tokenize(content, prefixes) ?: return
        if (tokens.isEmpty()) return

        val head = tokens[0]
        val spec = lookup(head) ?: return

        // ⑤ 前置条件
        val channelId = event.base.targetId
        val extra = event.extra
        if (spec.guildOnly && extra.guildId.isNullOrEmpty()) return

        val author = extra.author ?: User(id = authorId, username = "")
        if (!checkPermission(spec, author, bot, extra.guildId)) return

        // ⑥ 参数
        val argContext = ArgumentContext(
            client = bot.http,
            raw = content,
            author = author,
            channelId = channelId,
            guildId = extra.guildId,
        )
        val args = LinkedHashMap<String, Any?>()
        val tail = tokens.subList(1, tokens.size)
        var cursor = 0
        for (argument in spec.arguments) {
            if (argument is GreedyString) {
                args[argument.name] = CommandParser.greedy(tail, cursor)
                cursor = tail.size
                continue
            }
            if (cursor >= tail.size) {
                if (argument.required) {
                    // 参数不足：静默返回，避免被"参数错误"刷屏。
                    return
                }
                args[argument.name] = null
                continue
            }
            val value = argument.parse(tail[cursor], argContext)
            if (value == null && argument.required) return
            args[argument.name] = value
            cursor++
        }

        // ⑦ 执行
        val context = MessageCommandContext(
            bot = bot,
            author = author,
            channel = bot.cache.channel(channelId),
            guild = extra.guildId?.let { bot.cache.guild(it) },
            raw = content,
            channelId = channelId,
            arguments = args,
        )
        try {
            spec.execute(context)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            bot.onHandlerError?.invoke(event, e)
        }
    }

    private fun lookup(name: String): CommandSpec? {
        val key = if (caseSensitive) name else name.lowercase()
        return commands[key]
    }

    /**
     * 权限检查。
     *
     * 只做最粗的一层：如果命令声明了权限，就用缓存里的 guild 角色位图判断。
     * 缓存没命中时**放行**——宁可让命令自己再检查一次，也不要因为缓存冷而拒绝合法请求。
     */
    private fun checkPermission(
        spec: CommandSpec,
        author: User,
        bot: KookBot,
        guildId: String?,
    ): Boolean {
        val required = spec.permission ?: return true
        val guild = guildId?.let { bot.cache.guild(it) } ?: return true
        val roleIds = author.roles.toSet()
        var accumulated = 0L
        for (role in guild.roles.orEmpty()) {
            if (role.roleId in roleIds) accumulated = accumulated or role.permissions
        }
        return Permissions(accumulated).has(required)
    }

    /** 清空全部命令。 */
    public fun clear(): Unit = commands.clear()
}
