// SPDX-License-Identifier: AGPL-3.0-or-later

package demo

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import top.regadpole.kook.card.Theme
import top.regadpole.kook.card.cardMessage
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.kmarkdown.KMarkdown

/**
 * 最小可运行的 Kotlin bot。
 *
 * 运行前设置环境变量 KOOK_TOKEN，然后：
 *   ./gradlew -p examples run
 */
public fun main(): Unit = runBlocking {
    val token = System.getenv("KOOK_TOKEN")
    if (token.isNullOrBlank()) error("请先设置环境变量 KOOK_TOKEN")

    val bot = KookBot {
        this.token = token
        compression = true
        events {
            queueCapacity = 4096
            // 丢失必须可见：默认只记环形缓冲，这里额外打到日志。
            onEventLoss = { loss -> println("事件丢失: " + loss.reason + " sn=" + loss.sn) }
        }
    }

    // 1. 最简事件订阅。
    bot.on<TextMessageEvent> { event ->
        println("收到消息 " + event.msgId + ": " + event.base.content)
    }

    // 2. 命令注册。参数在 KMarkdown 转义之前解析，所以 (met) 占位符可用。
    bot.commands {
        command("ping") {
            description = "延迟检测"
            execute { ctx -> ctx.reply("pong") }
        }

        command("hello") {
            description = "打个招呼"
            greedy("name")
            execute { ctx ->
                val name = ctx["name"] as? String ?: "陌生人"
                // 用户输入必须转义，否则会被当成 KMarkdown 语法。
                ctx.reply("你好，" + KMarkdown.escape(name))
            }
        }

        command("card") {
            description = "发一张卡片"
            execute { ctx ->
                ctx.reply(
                    cardMessage {
                        card(theme = Theme.PRIMARY) {
                            header("KOOK SDK")
                            section {
                                kmarkdown("**状态**: 在线")
                                accessory {
                                    button(text = "刷新", value = "refresh", theme = Theme.SUCCESS)
                                }
                            }
                            divider()
                            context { plainText("来自 kook-framework 示例") }
                        }
                    },
                )
            }
        }
    }

    bot.start()
    println("已启动，self=" + bot.self)

    Runtime.getRuntime().addShutdownHook(
        Thread {
            runBlocking {
                val report = bot.stop()
                println("已停止，累计丢失 " + report.lossCount + " 条事件")
            }
        },
    )

    awaitCancellation()
}
