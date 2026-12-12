# kook-sdk

基于 Kotlin/JVM 的 KOOK（开黑啦）机器人 SDK。HTTP、WebSocket、Webhook、事件模型、命令框架、Java 门面一次给全。

- 许可证：AGPL-3.0
- 运行时：JDK 21+（虚拟线程参与事件分发）
- 依赖：OkHttp 5（唯一传输栈）、kotlinx-coroutines、kotlinx-serialization

## 目录

- [特性](#特性)
- [模块](#模块)
- [快速开始（Kotlin）](#快速开始kotlin)
- [快速开始（Java）](#快速开始java)
- [只用 HTTP API](#只用-http-api)
- [配置项](#配置项)
- [命令系统](#命令系统)
- [卡片消息](#卡片消息)
- [Webhook](#webhook)
- [事件丢失可见性](#事件丢失可见性)
- [构建与测试](#构建与测试)
- [发布](#发布)
- [契约与代码生成](#契约与代码生成)
- [许可证](#许可证)

## 特性

- **102 个端点全覆盖**：21 组 `*Api`，请求对象与响应实体手写建模（契约里 `components.schemas` 是空的，全部由响应示例反推）。
- **容错序列化**：KOOK 契约有 20 处字段类型冲突（`id` 有 string 也有 number、`permissions` 会溢出 32 位、`attachments` 可能是 `false` 或 `null`）。所有实体用 `Flexible*Serializer` 吃住，不让一个脏字段炸掉整条消息。
- **网关状态机**：HELLO 握手、30s±5 心跳、PONG 超时补发、RESUME 退避（8s/16s）、RECONNECT 清会话，退避上限 60s。zlib 压缩流带 RFC1950 头与裸 deflate 两种都支持（首帧自适应）。
- **`sn` 乱序重排**：`at-most-once` 语义，`SnTracker` 保证按 sn 顺序入队，重复帧丢弃，空洞显式记账。
- **丢失绝不静默**：背压溢出、handler 超时、解码失败、会话重置、停机丢弃全部进 `EventJournal`，可订阅、可落盘、可周期汇总。
- **框架层**：生命周期、事件总线（6 级优先级）、命令 DSL（自研解析器，支持 `(met)`/`(chn)`/`(rol)` 占位符）、会话、实体缓存、调度器（固定延迟/固定频率/cron）。
- **Java 互操作**：独立 `kook-java` 制品做阻塞式门面 + CompletableFuture + Builder，**主模块零 `@JvmOverloads`/`@JvmStatic`**，Kotlin 补全列表保持干净。

## 模块

| 模块 | 内容 | 依赖 |
| --- | --- | --- |
| `kook-core` | 模型、异常、权限位运算、卡片、KMarkdown、事件模型、容错序列化（**零 I/O**） | — |
| `kook-http` | OkHttp 传输、信封解包、限流令牌桶、消息配额、21 组端点 | core |
| `kook-gateway` | WS 状态机、sn 追踪、zlib、有界通道、丢失台账 | http |
| `kook-webhook` | Webhook 解压/解密/challenge/去重 + JDK 适配器 | core |
| `kook-framework` | `KookBot` 生命周期、事件总线、命令、会话、缓存、调度 | gateway |
| `kook-java` | Java 门面（纯 Java 模块） | framework |
| `kook-bom` | 版本对齐 | — |

依赖方向严格单向，`kook-core` 不依赖任何 IO 库——想把模型层嵌进别的框架也不会拖进 OkHttp。

## 快速开始（Kotlin）

```kotlin
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.KookBot

fun main(): Unit = runBlocking {
    val bot = KookBot {
        token = System.getenv("KOOK_TOKEN")
    }

    bot.on<TextMessageEvent> { event ->
        println("收到：" + event.base.content)
    }

    bot.commands {
        command("ping") {
            description = "延迟检测"
            execute { ctx -> ctx.reply("pong") }
        }
    }

    bot.start()
    awaitCancellation()
}
```

依赖：

```kotlin
dependencies {
    implementation("top.regadpole.kook:kook-framework:0.1.0")
}
```

完整可运行示例见 `examples/`：

```bash
export KOOK_TOKEN=你的机器人token
./gradlew -p examples run       # Kotlin 示例
./gradlew -p examples runJava   # Java 示例
```

## 快速开始（Java）

```java
import top.regadpole.kook.event.TextMessageEvent;
import top.regadpole.kook.java.KookBot;

public final class Demo {
    public static void main(String[] args) {
        KookBot bot = KookBot.builder()
                .token(System.getenv("KOOK_TOKEN"))
                .build();

        bot.onTextMessage((TextMessageEvent event) ->
                System.out.println("收到：" + event.getBase().getContent()));

        bot.startBlocking();
        Thread.currentThread().join();
    }
}
```

Java 侧要点：

- 所有 `suspend` 方法在门面里都是**阻塞调用**；需要异步用 `startAsync()` / `stopAsync()`（返回 `CompletableFuture`）。
- 42 个事件各有一个 `onXxx(EventCallback<T>)` 重载，另有带 `Priority` 的版本。
- 需要原始 Kotlin 对象时调 `delegate()` 逃生口。
- `KookBot.builder().build()` 直接给 `KookBot`，`.buildConfig()` 只给配置对象。

## 只用 HTTP API

不需要网关时只依赖 `kook-core` + `kook-http`：

```kotlin
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.api.MessageCreateRequest

val client = KookClient(token = System.getenv("KOOK_TOKEN"))

// 返回 MsgRef(msgId, msgTimestamp, nonce)
val ref = client.message.create(
    MessageCreateRequest(targetId = "频道 id", content = "hello"),
)

// 分页
val page = client.guild.list()          // KookPage<Guild>
println(page.meta.pageTotal)

client.close()
```

返回类型按契约的 `data` 形态决定：对象给实体，`{}`/`[]` 给 `Unit`（但**仍然校验 `code == 0`**），分页给 `KookPage<T>`，少数裸数组给 `List<T>`。

## 配置项

```kotlin
val bot = KookBot {
    token = System.getenv("KOOK_TOKEN")
    compression = true                  // 必须与 /gateway/index 的 compress 一致
    acceptLanguage = "zh-cn"            // KOOK 的错误文案只有中文版完整

    rateLimit {
        enabled = true
        maxRetries = 3                  // 429 重试上限
    }

    messageQuota {
        enabled = true
        dailyLimit = 10_000             // 开发者维度单日上限，北京时间 12:00 重置
        alertAt = 0.9                   // 90% 时告警
        onAlert = { used, limit -> println("配额 $used/$limit") }
    }

    events {
        queueCapacity = 2048            // 有界通道容量
        consumerCount = 64              // 并发消费者数 = 真正的并发闸门
        overflow = OverflowPolicy.SHED  // SHED 丢并记账 / BLOCK 反压零丢失
        handlerTimeout = 30.seconds
        interruptibleHandlers = false   // true 时超时用线程中断（对阻塞调用有效）
        shutdownGrace = 5.seconds
        journalCapacity = 1024
        lossSummaryInterval = 60.seconds
        onEventLoss = { loss -> println("丢失 ${loss.reason} sn=${loss.sn}") }
    }
}
```

注意：**消息配额打满后服务端是静默丢消息，不返回错误**。所以 SDK 自己计数并在打满时主动抛 `KookApiException`，`alertAt` 的告警也因此必须提前而不是打满才发。

## 命令系统

```kotlin
bot.commands {
    prefixes = listOf("/", "!")     // 默认 ["/"]
    caseSensitive = false

    command("ban") {
        description = "封禁用户"
        aliases = listOf("封禁")
        guildOnly()
        permission(Permission.BAN_USER)
        userArgument("user")         // 从 (met)123(met) 里取 id，不额外调接口
        greedy("reason")
        execute { ctx ->
            val userId = ctx["user"] as String
            val reason = ctx["reason"] as String?
            ctx.reply("已处理 " + KMarkdown.escape(reason ?: ""))
        }
    }
}
```

几个刻意的设计：

- **命令解析发生在 KMarkdown 转义之前**。客户端发来的是原始 KMarkdown（带 `(met)123456(met)` 占位符），先转义就把提及参数废了。
- **参数解析只取 id 不查接口**。`userArgument` / `channelArgument` / `roleArgument` 直接从占位符里抠 id，省掉一次 `/user/view` 的限流配额。
- **会话优先于命令**：`SessionManager.await()` 挂着的用户下一条消息会被会话吃掉，不会误触发同名命令。
- **用户输入必须自己 `KMarkdown.escape()`**。SDK 不会替你转义命令体，因为那样会连 `(met)` 一起废掉。

## 卡片消息

```kotlin
import top.regadpole.kook.card.*

val card = cardMessage {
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

ctx.reply(card)
```

契约限制在 `CardMessage` 构造时统一校验（≤5 卡片、≤50 模块、header ≤100 字、图片 ≤9 张、按钮 ≤4 个等），DSL 绕不过去。

Java 侧用 `Cards` 静态工厂：

```java
Card card = Cards.message(
    Cards.card()
        .header("服务器状态")
        .section(Cards.kmarkdown("**在线**: 12 人"))
        .build());
```

## Webhook

```kotlin
import top.regadpole.kook.webhook.WebhookConfig
import top.regadpole.kook.webhook.WebhookHandler

val handler = WebhookHandler(
    WebhookConfig(
        verifyToken = System.getenv("KOOK_VERIFY_TOKEN"),
        encryptKey = System.getenv("KOOK_ENCRYPT_KEY"), // 未启用加密时传 null
    ),
)

when (val result = handler.handle(bodyBytes)) {
    is WebhookResult.Challenge -> respond(200, """{"challenge":"${result.challenge}"}""")
    is WebhookResult.Events -> { respond(200, "{}"); result.events.forEach(::dispatch) }
    WebhookResult.Duplicate -> respond(200, "{}")
    is WebhookResult.Invalid -> respond(400, """{"error":"${result.reason}"}""")
}
```

处理顺序是硬约束：**解压 → 解密 → 解析 → challenge 回显 → 校验 token → sn 去重 → 解码**。challenge 必须 1 秒内原样回显且先于 token 校验，否则 KOOK 侧验证永远不过。

Webhook 的 `sn` 到 65535 后归 1（与 WebSocket 不同），去重器已按此实现。

`kook-webhook` 是独立模块：`kook-framework` 不再传递依赖它，只需要 Webhook 入站的部署要自己显式引入 `top.regadpole.kook:kook-webhook`。

`JdkWebhookAdapter` 是现成的 `HttpExchange` 薄封装；Ktor / Spring 适配器需要各自的服务端依赖，按需自己写三行转发即可。

## 事件丢失可见性

KOOK 不保证投递，SDK 也不假装保证。任何一条事件没被处理，都会落进 `EventJournal`：

| 原因 | 含义 |
| --- | --- |
| `QUEUE_OVERFLOW` | 有界通道满，按 `SHED` 丢弃 |
| `HANDLER_TIMEOUT` | 单次 handler 超过 `handlerTimeout` |
| `HANDLER_ERROR` | handler 抛异常（**不会断开网关**） |
| `DECODE_FAILED` | 帧解不开（zlib 错位 / JSON 非法） |
| `SN_GAP` | sn 空洞，中间帧从未到达 |
| `SESSION_RESET` | RECONNECT / 会话重置时被丢弃 |
| `SHUTDOWN_DISCARD` | `stop()` 时队列没排空 |

```kotlin
// 实时订阅
bot.journal.losses.collect { loss -> log.warn("丢失 {}", loss) }

// 停机时拿汇总
val report: StopReport = bot.stop()
println("累计丢失 ${report.lossCount} 条")

// 需要覆盖 SIGKILL/OOM：落盘
val bot = KookBot {
    token = System.getenv("KOOK_TOKEN")
    events { journal = EventJournal.appending(Path.of("losses.tsv")) }
}
```

`journalCapacity` 只限制**明细**保留量，`lossCount` 是单调递增的总数，不会被环形覆盖吃掉。

## 构建与测试

```bash
./gradlew build           # 编译 + 全部单测
./gradlew test            # 只跑测试
./gradlew integrationTest # 真实 API 冒烟（需 KOOK_TOKEN，未设置时全部 skip）
./gradlew :kook-gateway:slowTest  # 背压压力测试（设计尺度 1000×1s×4，约 4 分钟）
```

当前 245 个用例全绿（core 79 / http 44 / gateway 41 / webhook 11 / framework 55 / java 15）。

测试不碰真实 API：网关用录制帧回放，HTTP 用 `FakeTransport`，Webhook 用离线构造的密文。覆盖范围包括信封 4 种 data 形态、限流 5 个响应头、sn 乱序重排、背压溢出记账、handler 超时与线程中断、虚拟线程执行器、卡片边界、命令解析 8 类语法、契约 MANIFEST sha256 校验。

工具链要求：JDK 21。Gradle 会自动探测本机已安装的 JDK 21；若探测失败，用 `-Porg.gradle.java.installations.paths=/path/to/jdk21` 显式指定，不要把本机路径写进 `gradle.properties`。

示例工程是复合构建，不需要先装到本地仓库：

```bash
export KOOK_TOKEN=你的机器人令牌
./gradlew -p examples run       # Kotlin demo
./gradlew -p examples runJava   # Java demo
```

## 发布

```bash
# 产物落到各模块 build/staging-repo，可直接检查或手工上传 Central Portal
./gradlew publishAllPublicationsToStagingRepository

# 带签名（不传这两个参数就不签名，本地构建不受影响）
./gradlew publish -PsigningKey="$(cat secret.pgp)" -PsigningPassword=...
```


> `secret.pgp` 是签名私钥，绝不入库（已在 `.gitignore` 中）。

`gradle.properties` 里的 `version` 当前是 `0.1.0-SNAPSHOT`；正式发版前改成 `0.1.0` 并去掉 SNAPSHOT 时间戳。Maven Central 账号、GPG 密钥、Portal token 需要自行准备。

## 契约与代码生成

`contract/` 是从官方 OpenAPI 与文档导出的快照，**只读**。修改前先看 `contract/NOTES.md`——里面写了哪些是自动导出、哪些是手工补的。

`tools/gen-endpoints.mjs` 生成三件产物：

- `ENDPOINTS.generated.md`：102 端点 × 21 组的覆盖矩阵
- `kook-http/src/test/.../EndpointCoverageTest.kt`：operationId 覆盖率断言（少一个就红）
- `tools/gen-java.mjs`：扫 `*Api.kt` 生成 Java 门面与 36 个请求 Builder

```bash
node tools/gen-endpoints.mjs
node tools/gen-java.mjs
```

Java 门面靠 `ApiParityTest` 反射比对强制对齐：Kotlin 侧每个 `suspend` 方法必须在 Java 门面里存在，多一个少一个都失败。

## 许可证

Copyright (C) 2026 RegadPoleCN

AGPL-3.0，见 [LICENSE](LICENSE)。
