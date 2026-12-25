# 快速开始

用大约十分钟创建第一个 KOOK 机器人：配置 Token、启动网关、订阅消息并注册一个 `/ping` 命令。

[返回文档索引](README.md)

## 准备工作

开始前需要：

- JDK 21；
- 已按[安装与构建](installation.md)完成源码构建；
- 一个 KOOK 开发者账号；
- 一个有管理权限的测试服务器。

## 创建机器人

1. 登录 KOOK 开发者后台，创建一个应用。
2. 在应用设置中开启机器人能力。
3. 复制机器人的 Token，妥善保存；Token 等同于机器人身份，不要提交到仓库。
4. 为应用生成邀请链接，把机器人邀请到测试服务器。
5. 确认机器人拥有读取频道、发送消息和使用命令所需的权限。

SDK 不负责创建应用或生成 Token；这些操作在 KOOK 开放平台完成。

## 设置 Token

示例从环境变量读取 Token：

```bash
export KOOK_TOKEN="你的机器人 Token"
```

Windows PowerShell：

```powershell
$env:KOOK_TOKEN = "你的机器人 Token"
```

不要把 Token 写进源码或配置文件后提交。生产环境应使用部署平台的密钥管理功能。

## Kotlin：最小机器人

下面的代码与 `examples/src/main/kotlin/demo/KotlinDemo.kt` 一致，已参与构建：

```kotlin
package demo

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import top.regadpole.kook.card.Theme
import top.regadpole.kook.card.cardMessage
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.kmarkdown.KMarkdown

fun main(): Unit = runBlocking {
    val token = System.getenv("KOOK_TOKEN")
    if (token.isNullOrBlank()) error("请先设置环境变量 KOOK_TOKEN")

    val bot = KookBot {
        this.token = token
        compression = true
        events {
            queueCapacity = 4096
            onEventLoss = { loss -> println("事件丢失: " + loss.reason + " sn=" + loss.sn) }
        }
    }

    bot.on<TextMessageEvent> { event ->
        println("收到消息 " + event.msgId + ": " + event.base.content)
    }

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
```

### 运行 Kotlin 示例

```bash
./gradlew -p examples run
```

启动成功后终端会输出类似内容：

```text
已启动，self=1234567890
```

在机器人可见的频道发送 `/ping`，机器人回复 `pong`。发送 `/hello 世界`，机器人回复“你好，世界”；发送 `/card`，机器人发送一张示例卡片。

## Java：最小机器人

Java 使用 `kook-java` 的阻塞式门面，代码与 `examples/src/main/java/demo/JavaDemo.java` 一致：

```java
package demo;

import top.regadpole.kook.event.TextMessageEvent;
import top.regadpole.kook.framework.command.CommandBuilder;
import top.regadpole.kook.java.Commands;
import top.regadpole.kook.java.Contexts;
import top.regadpole.kook.java.KookBot;

public final class JavaDemo {

    private JavaDemo() {
    }

    public static void main(String[] args) throws Exception {
        String token = System.getenv("KOOK_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("请先设置环境变量 KOOK_TOKEN");
        }

        KookBot bot = KookBot.builder()
                .token(token)
                .compression(true)
                .build();

        bot.onTextMessage((TextMessageEvent event) ->
                System.out.println("收到消息: " + event.getBase().getContent()));

        bot.commands(registry -> {
            CommandBuilder ping = Commands.command(registry, "ping");
            ping.setDescription("延迟检测");
            Commands.execute(ping, context -> Contexts.reply(context, "pong"));
        });

        bot.startBlocking();
        System.out.println("已启动");

        Runtime.getRuntime().addShutdownHook(new Thread(bot::stopBlocking));
        Thread.currentThread().join();
    }
}
```

### 运行 Java 示例

```bash
./gradlew -p examples runJava
```

Java 示例同样注册了 `/ping` 命令，发送后回复 `pong`。Java 门面的完整说明见[Java 互操作](java.md)。

## 代码做了什么

| 步骤 | 说明 |
| --- | --- |
| `KookBot { ... }` | 使用 Kotlin DSL 创建机器人，填入 Token 与配置 |
| `events { ... }` | 覆盖事件队列容量与丢失回调 |
| `bot.on<TextMessageEvent>` | 订阅文本消息；所有消息事件也都支持 |
| `bot.commands { ... }` | 注册命令、参数与执行逻辑 |
| `bot.start()` | 先调用 `/user/me` 获取自身信息，再连接网关 |
| `bot.stop()` | 停止网关、排空队列并返回本次运行的丢失报告 |
| `awaitCancellation()` | 让主协程保持运行，直到进程被停止 |

## 验证结果

启动后可以依次检查：

1. 终端出现 `已启动` 与 `self=`。
2. 在频道中能看到机器人上线。
3. 发送普通消息，终端打印消息 ID 与内容。
4. 发送 `/ping`，收到 `pong`。
5. 按 `Ctrl+C`，终端打印停止信息与丢失计数。

如果第 1 步失败，优先检查 Token、机器人是否已邀请到服务器、网络是否可访问 KOOK 网关。

## 常见问题

### 401 或鉴权失败

Token 错误、已被重置，或复制时带入了空格。重新生成 Token 并确认环境变量生效。

### 启动成功但收不到消息

机器人不在目标频道、没有读取消息权限，或消息来自机器人自身。检查服务器权限与频道设置。

### 命令没有响应

默认命令前缀是 `/`。确认消息以 `/ping` 开头，且机器人有发送消息权限。命令详细规则见[事件与命令](events-and-commands.md)。

### 进程退出后没有停止日志

JVM 被强制终止时 shutdown hook 可能来不及执行。生产环境应通过信号或管理接口调用 `stop()`，并关注 StopReport。

## 下一步

- 调整 Token、压缩、限流、事件队列：阅读[配置](configuration.md)。
- 了解事件优先级、命令参数、会话与定时任务：阅读[事件与命令](events-and-commands.md)。
- 发送卡片和富文本：阅读[消息与卡片](messages-and-cards.md)。
- 接入已有 Web 服务：阅读[网关与 Webhook](gateway-webhook.md)。

---

面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。
