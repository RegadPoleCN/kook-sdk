# 配置

本文说明 `KookBotConfig` 的字段、默认值、校验规则，以及 Kotlin DSL 与 Java Builder 两种写法。所有配置在创建 `KookBot` 时确定，运行期间不再变化；需要调整时请停止机器人后重新创建。

[返回文档索引](README.md)

## 配置从哪里来

`KookBot` 只接受一个 `KookBotConfig`。Kotlin 有两种等价写法：

- 直接构造 `KookBotConfig(...)`，适合从配置文件或环境变量组装；
- 使用顶层 `KookBot { }` DSL，适合在代码里静态声明。

Java 使用 `KookBot.builder()` 返回的 `BotConfigBuilder`，字段与方法一一对应。

```kotlin
import top.regadpole.kook.framework.KookBot
import java.nio.file.Path

fun main() {
    val bot = KookBot {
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
        }

        events {
            queueCapacity = 2048
            consumerCount = 64
            handlerTimeout = kotlin.time.Duration.parse("30s")
        }
    }
}
```

`token` 是唯一必填字段。它对应开发者后台“机器人”页的 Token，不是应用 Client ID 或 Client Secret。不要把 Token 写进源码或提交到仓库；示例统一从环境变量读取。

## 顶层字段

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `token` | `String` | 无（必填） | 机器人 Token，不能为空字符串 |
| `compression` | `Boolean` | `true` | 是否要求网关压缩帧；Webhook 侧的压缩在 `WebhookConfig` 单独设置 |
| `rateLimit` | `RateLimitConfig` | 见下文 | HTTP 限流与 429 重试 |
| `messageQuota` | `MessageQuotaConfig` | 见下文 | 本地消息配额统计与预警 |
| `events` | `EventConfig` | 见下文 | 事件队列、消费者、超时与丢失台账 |
| `acceptLanguage` | `String` | `"zh-cn"` | 请求的 `Accept-Language` 头 |

### token

`token` 必填且不能为空白。创建 `KookBot` 时只做格式校验，真正的身份确认发生在 `start()`：SDK 会先调用 `GET /user/me`，成功后把机器人自身信息放进 `bot.self`，再启动网关。Token 无效时 `start()` 抛出 `KookApiException`，不会进入 `Running` 状态。

### compression

网关的 `compress` 查询参数。默认 `true`，服务端会发送 zlib 压缩帧，SDK 自动解压。只有在排查网关协议或使用自建代理时才建议关闭；关闭后带宽明显增加。

Webhook 的压缩是另一个开关，见[网关与 Webhook](gateway-webhook.md) 的 `WebhookConfig.compressor`。

### acceptLanguage

HTTP 请求的 `Accept-Language`，默认 `"zh-cn"`。它影响服务端返回的文案语言，不影响数据结构。一般不需要修改。

## rateLimit：HTTP 限流

`RateLimitConfig` 控制客户端侧的令牌桶与 429 重试。默认值偏保守，适合大多数机器人。

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `enabled` | `Boolean` | `true` | 是否启用客户端限流 |
| `maxRetries` | `Int` | `3` | 遇到 429 时最多重试次数 |

```kotlin
KookBot {
    token = System.getenv("KOOK_TOKEN")
    rateLimit {
        enabled = true
        maxRetries = 3
    }
}
```

限流是针对每个 `KookHttp` 实例的，不是全局共享。多个 `KookClient` 各自持有一个限流器，合计速率仍可能超过平台限制。需要严格控制时，复用同一个 `KookClient` 或自行在业务层排队。

429 的等待时间优先使用响应头 `X-Rate-Limit-Reset`；缺失时按 5 秒加随机抖动等待。重试耗尽后抛出 `KookHttpException`，`statusCode` 为 429。

## messageQuota：消息配额

KOOK 对每个开发者账号有每日消息配额。配额按北京时间 12:00 重置，只统计以下六个写接口：

- `message/create`
- `message/update`
- `direct-message/create`
- `direct-message/update`
- `thread/create`
- `thread/reply`

服务端的每日配额打满后会**静默丢弃**消息，不一定返回错误。SDK 默认启用本地配额统计：在发出请求前计数，达到 `dailyLimit` 后直接抛出 `KookApiException`（`code = 0`，`operation` 是接口名），避免请求到达服务端后被无声吞掉。如果关闭本地统计，超限时就只能依赖服务端行为，消息可能静默丢失。

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `enabled` | `Boolean` | `true` | 是否启用本地配额统计 |
| `dailyLimit` | `Int` | `10000` | 每日上限（不做强制校验，建议大于 0） |
| `alertAt` | `Double` | `0.9` | 使用率达到该比例时触发回调，取值 `0.0..1.0` |
| `onAlert` | `((used: Int, limit: Int) -> Unit)?` | `null` | 预警回调，在发起请求的线程上同步执行 |

```kotlin
KookBot {
    token = System.getenv("KOOK_TOKEN")
    messageQuota {
        enabled = true
        dailyLimit = 10_000
        alertAt = 0.9
        onAlert = { used, limit -> println("配额 " + used + "/" + limit) }
    }
}
```

运行时可以通过 `bot.quota` 查询 `usedToday`、`remaining`、`exhausted`，或用 `timeUntilReset()` 得到距离重置的时间。`onAlert` 在同一配额窗口内只触发一次，不会在每次请求后重复轰炸。

`dailyLimit` 是本地预估上限，不是服务端返回的权威值。多实例部署时每个实例各自计数，实际总消耗可能超过单个实例的 `dailyLimit`；这种场景应把配额统计放到外部共享存储。

## events：事件处理

`EventConfig` 同时影响网关队列与 `KookBot` 的事件分发。默认值针对中小型机器人：2048 容量、64 个消费者、单个 handler 30 秒超时。

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `queueCapacity` | `Int` | `2048` | 事件通道容量，必须大于 0 |
| `consumerCount` | `Int` | `64` | 并发消费者数量，必须大于 0；这才是并发闸门 |
| `overflow` | `OverflowPolicy` | `SHED` | 队列满时丢弃（`SHED`）或背压（`BLOCK`） |
| `handlerTimeout` | `Duration` | `30s` | 单个 handler 的超时 |
| `interruptibleHandlers` | `Boolean` | `false` | handler 是否允许被线程中断打断 |
| `shutdownGrace` | `Duration` | `5s` | `stop()` 等待队列排空的上限 |
| `journalCapacity` | `Int` | `1024` | 默认环形丢失台账的容量，必须大于 0 |
| `journal` | `EventJournal?` | `null` | 自定义丢失台账；为 `null` 时使用环形缓冲 |
| `lossSummaryInterval` | `Duration` | `60s` | 丢失汇总日志的周期 |
| `onEventLoss` | `((EventLoss) -> Unit)?` | `null` | 每条丢失的回调；必须快速返回 |

```kotlin
KookBot {
    token = System.getenv("KOOK_TOKEN")
    events {
        queueCapacity = 4096
        consumerCount = 64
        overflow = top.regadpole.kook.gateway.OverflowPolicy.SHED
        handlerTimeout = kotlin.time.Duration.parse("30s")
        interruptibleHandlers = false
        shutdownGrace = kotlin.time.Duration.parse("5s")
        journalCapacity = 1024
        lossSummaryInterval = kotlin.time.Duration.parse("60s")
        onEventLoss = { loss -> println("事件丢失: " + loss.reason + " sn=" + loss.sn) }
    }
}
```

### overflow 怎么选

- `SHED`（默认）：队列满时直接丢弃新事件并记账。读循环永远不会阻塞，心跳优先，适合消息类机器人。
- `BLOCK`：队列满时挂起读循环，等消费者腾出位置。零丢失，但洪峰期可能拖慢心跳，极端情况下触发服务端断线。

选择 `BLOCK` 前先确认 handler 足够快，且能接受心跳延迟。无论选哪种，丢失都会进入 `EventJournal`，不会静默消失。

### handlerTimeout 与 interruptibleHandlers

`withTimeout` 是协作式取消，只能打断挂起点（`delay`、网络请求等），打不断 `Thread.sleep`、JDBC 或阻塞 IO。如果 handler 里有这类阻塞调用：

1. 把 `interruptibleHandlers` 设为 `true`，SDK 会改用 `runInterruptible`，超时通过线程中断打断；
2. 或者把阻塞逻辑移到独立的 IO 线程池/协程调度器，handler 只负责投递。

超时的 handler 会计入 `LossReason.HANDLER_TIMEOUT`，并继续处理后续事件。

### journal 与 onEventLoss

`journal` 为 `null` 时，SDK 使用容量为 `journalCapacity` 的环形缓冲：保留最近若干条明细，`lossCount` 单调递增，不受覆盖影响。

需要长期审计时，用 `EventJournal.appending(Path.of("losses.tsv"))` 落盘。它是独立单线程加有界队列，队列满时退化为只计数，不会阻塞事件路径。落盘格式为制表符分隔，包含时间、sn、事件类型、原因和详情。

`onEventLoss` 在记账线程上同步执行，**不能阻塞、不能抛异常**。只做日志、指标累加这类 O(1) 操作。

```kotlin
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.gateway.EventJournal
import java.nio.file.Path

fun journalBot(): KookBot = KookBot {
    token = System.getenv("KOOK_TOKEN")
    events {
        journal = EventJournal.appending(Path.of("losses.tsv"))
        onEventLoss = { loss -> println(loss) }
    }
}
```

## Java Builder

Java 没有 Kotlin DSL，使用 `BotConfigBuilder`。所有方法返回 `this`，最后调用 `build()` 得到 `KookBot`，或调用 `buildConfig()` 只得到配置对象。

```java
import top.regadpole.kook.java.KookBot;
import top.regadpole.kook.gateway.OverflowPolicy;

KookBot bot = KookBot.builder()
        .token(System.getenv("KOOK_TOKEN"))
        .compression(true)
        .acceptLanguage("zh-cn")
        .rateLimit(true, 3)
        .messageQuota(true, 10_000, 0.9)
        .onQuotaAlert((used, limit) -> System.out.println("配额 " + used + "/" + limit))
        .queueCapacity(2048)
        .consumerCount(64)
        .overflow(OverflowPolicy.SHED)
        .handlerTimeoutMillis(30_000)
        .interruptibleHandlers(false)
        .shutdownGraceMillis(5_000)
        .journalCapacity(1024)
        .lossSummaryIntervalMillis(60_000)
        .build();
```

`BotConfigBuilder` 的时间字段以毫秒为单位，命名带 `Millis` 后缀；Kotlin 侧使用 `kotlin.time.Duration`。两者最终生成同一个 `EventConfig`。

## 校验规则

创建 `KookBotConfig` 时立即校验，失败抛出 `IllegalArgumentException`：

- `token` 不能为空白；
- `events.queueCapacity`、`events.consumerCount`、`events.journalCapacity` 必须大于 0；
- `messageQuota.alertAt` 必须在 `0.0..1.0` 之间。

单独构造 `GatewayConfig` 时还有一组网关校验：队列、消费者、待重排帧和台账容量必须为正，`heartbeatJitterSeconds` 不能为负，见[网关与 Webhook](gateway-webhook.md)。`dailyLimit` 不做强制校验；设为 0 会让所有消息被本地判定为超限，通常不是想要的结果。

校验只覆盖明显无效的值，不做业务合理性判断。例如 `consumerCount = 10_000` 能通过校验，但会创建一万个协程，应该避免。

## 常见问题

**启动时报 token 不能为空。** `System.getenv("KOOK_TOKEN")` 返回了 `null`。检查环境变量是否在当前 shell、IDE 运行配置或容器中设置。

**改了配置但行为没变。** 配置在 `KookBot` 构造时固化。修改后需要重新创建实例；正在运行的机器人不会热更新。

**消息发送成功但对方没收到。** 先查 `bot.quota.exhausted`。默认配置下配额用尽会在发送前抛出 `KookApiException`；如果关闭了本地统计，服务端可能静默丢弃，HTTP 层不会报错。

**日志里出现大量 HANDLER_TIMEOUT。** handler 执行超过 `handlerTimeout`。缩短单个 handler 的工作量，或把耗时任务交给独立线程池；阻塞式 handler 同时把 `interruptibleHandlers` 设为 `true`。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。默认值以源码 `KookBotConfig` 为准。
