// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import top.regadpole.kook.card.CardMessage
import top.regadpole.kook.card.CardMessageSerializer
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.http.api.MessageCreateRequest
import top.regadpole.kook.model.Channel
import top.regadpole.kook.model.Guild
import top.regadpole.kook.model.MsgRef
import top.regadpole.kook.model.User
import top.regadpole.kook.serialization.KookJson

/**
 * 命令执行上下文。
 *
 * 用 sealed interface 而不是带 `type: Int` 的类：KookyBot 那套 Int 位掩码
 * 在类型层面什么也保证不了，`when` 也不会提示遗漏分支。
 */
public sealed interface CommandContext {

    public val bot: KookBot
    public val author: User
    public val channel: Channel?
    public val guild: Guild?
    public val raw: String

    /** 按参数名取值。类型由命令自己的参数声明决定。 */
    public operator fun get(name: String): Any?

    /** 回到来源位置（频道消息回到频道，私聊回到私聊）。 */
    public suspend fun reply(text: String): MsgRef

    /** 发卡片。 */
    public suspend fun reply(card: CardMessage): MsgRef
}

/**
 * 频道消息触发的命令上下文。
 *
 * [channel] / [guild] 来自缓存，**可能为 null**（缓存未命中且命令没要求拉取）。
 * 需要时用 `bot.cache.channelOrFetch(id)` 显式拉。
 */
public class MessageCommandContext(
    override val bot: KookBot,
    override val author: User,
    override val channel: Channel?,
    override val guild: Guild?,
    override val raw: String,
    private val channelId: String,
    private val arguments: Map<String, Any?>,
) : CommandContext {

    override fun get(name: String): Any? = arguments[name]

    override suspend fun reply(text: String): MsgRef =
        bot.http.message.create(
            MessageCreateRequest(targetId = channelId, content = text),
        )

    override suspend fun reply(card: CardMessage): MsgRef =
        bot.http.message.create(
            MessageCreateRequest(
                targetId = channelId,
                content = KookJson.encodeToString(CardMessageSerializer, card),
                type = 10,
            ),
        )
}
