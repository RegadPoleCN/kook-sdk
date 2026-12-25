// SPDX-License-Identifier: AGPL-3.0-or-later

package demo

import top.regadpole.kook.card.CardMessage
import top.regadpole.kook.card.Theme
import top.regadpole.kook.card.cardMessage
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.gateway.EventJournal
import top.regadpole.kook.gateway.OverflowPolicy
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.api.MessageCreateRequest
import top.regadpole.kook.kmarkdown.KMarkdown
import top.regadpole.kook.model.Permission
import top.regadpole.kook.webhook.WebhookConfig
import top.regadpole.kook.webhook.WebhookHandler
import top.regadpole.kook.webhook.WebhookResult
import java.nio.file.Path
import kotlin.time.Duration.Companion.seconds

/**
 * 文档里出现的代码片段，逐个编译校验，避免文档与实现漂移。
 *
 * 这些函数不会被调用（除了 [httpOnly] 需要真实 token），只要求能通过编译。
 */
@Suppress("unused")
public object Snippets {

    /** docs/configuration.md「Kotlin DSL」。 */
    public fun config(): KookBot {
        return KookBot {
            token = System.getenv("KOOK_TOKEN")
            compression = true
            acceptLanguage = "zh-cn"

            rateLimit {
                enabled = true
                maxRetries = 3
            }

            messageQuota {
                enabled = true
                dailyLimit = 10_000
                alertAt = 0.9
                onAlert = { used, limit -> println("配额 " + used + "/" + limit) }
            }

            events {
                queueCapacity = 2048
                consumerCount = 64
                overflow = OverflowPolicy.SHED
                handlerTimeout = 30.seconds
                interruptibleHandlers = false
                shutdownGrace = 5.seconds
                journalCapacity = 1024
                lossSummaryInterval = 60.seconds
                onEventLoss = { loss -> println("丢失 " + loss.reason + " sn=" + loss.sn) }
            }
        }
    }

    /** docs/events-and-commands.md「事件丢失与 EventJournal」的落盘用法。 */
    public fun journalToFile(): KookBot {
        return KookBot {
            token = System.getenv("KOOK_TOKEN")
            events { journal = EventJournal.appending(Path.of("losses.tsv")) }
        }
    }

    /** docs/events-and-commands.md「命令」的完整写法。 */
    public fun commands(bot: KookBot) {
        bot.commands {
            prefixes = listOf("/", "!")
            caseSensitive = false

            command("ban") {
                description = "封禁用户"
                aliases = listOf("封禁")
                guildOnly()
                permission(Permission.BAN_USER)
                userArgument("user")
                greedy("reason")
                execute { ctx ->
                    val userId = ctx["user"] as String
                    val reason = ctx["reason"] as String?
                    ctx.reply("已处理 " + userId + "：" + KMarkdown.escape(reason ?: ""))
                }
            }
        }
    }

    /** docs/messages-and-cards.md「卡片消息」的完整写法。 */
    public fun card(): CardMessage = cardMessage {
        card(theme = Theme.PRIMARY) {
            header("服务器状态")
            section {
                kmarkdown("**在线**: 12 人")
                accessory { button(text = "刷新", value = "refresh", theme = Theme.SUCCESS) }
            }
            divider()
            context { plainText("更新于 12:00") }
        }
    }

    /** docs/http-api.md「只使用 HTTP API」的完整写法。 */
    public suspend fun httpOnly(token: String) {
        val client = KookClient(token = token)
        try {
            val ref = client.message.create(
                MessageCreateRequest(targetId = "频道 id", content = "hello"),
            )
            println(ref.msgId)

            val page = client.guild.list()
            println(page.meta.pageTotal)
        } finally {
            client.close()
        }
    }

    /** docs/gateway-webhook.md「Webhook」的完整写法。 */
    public fun webhook(bodyBytes: ByteArray): String {
        val handler = WebhookHandler(
            WebhookConfig(
                verifyToken = System.getenv("KOOK_VERIFY_TOKEN") ?: "",
                encryptKey = System.getenv("KOOK_ENCRYPT_KEY"),
            ),
        )
        return when (val result = handler.handle(bodyBytes)) {
            is WebhookResult.Challenge -> "{\"challenge\":\"" + result.challenge + "\"}"
            is WebhookResult.Events -> {
                result.events.forEach { event -> println(event) }
                "{}"
            }
            WebhookResult.Duplicate -> "{}"
            is WebhookResult.Invalid -> "{\"error\":\"" + result.reason + "\"}"
        }
    }

    /** docs/quickstart.md「订阅事件」的写法。 */
    public fun subscribe(bot: KookBot) {
        bot.on<TextMessageEvent> { event ->
            println("收到：" + event.base.content)
        }
    }
}
