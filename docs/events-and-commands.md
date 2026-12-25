# 事件与命令

本文覆盖机器人的生命周期、事件总线、事件丢失台账、命令系统、会话与调度器。它们都建立在 `KookBot` 之上，不需要直接操作网关。

[返回文档索引](README.md)

## 生命周期

`KookBot` 的状态是 `StateFlow<BotState>`，可以从任意协程收集：

```kotlin
bot.lifecycle.collect { state -> println("当前状态: " + state) }
```

`BotState` 有五种：

| 状态 | 含义 |
| --- | --- |
| `Stopped` | 未启动或已完全停止 |
| `Connecting` | 已取得自身信息，正在建立网关连接 |
| `Running` | 网关已连接，携带机器人自身 `selfId` |
| `Reconnecting` | 断线重连中，携带第几次尝试 |
| `Failed` | 启动失败，携带异常 |

### start()

`start()` 是挂起函数，完成以下步骤后返回：

1. 调用 `GET /user/me` 校验 Token，并保存 `bot.self`；
2. 用 `KookBotConfig.events` 生成 `GatewayConfig`；
3. 启动网关、事件消费者与丢失汇总协程。

`start()` 返回不代表网关已经 `Running`，它只保证连接流程已经启动。需要等待连接成功时，收集 `lifecycle` 直到出现 `BotState.Running`：

```kotlin
import kotlinx.coroutines.flow.first
import top.regadpole.kook.framework.BotState

suspend fun waitUntilRunning(bot: top.regadpole.kook.framework.KookBot) {
    bot.start()
    bot.lifecycle.first { it is BotState.Running }
    println("已连接，self=" + bot.self)
}
```

重复调用 `start()` 只在当前状态已经是 `Running` 时直接返回；在 `Connecting` 等中间状态再次调用会重新走启动流程，应避免并发调用。

### stop() 与 close()

`stop()` 是挂起函数，按顺序执行：

1. 关闭 WebSocket，停止读循环；
2. 关闭事件队列，让消费者处理完剩余事件；
3. 最多等待 `events.shutdownGrace`，未排空的事件计入 `SHUTDOWN_DISCARD`；
4. 清空会话，把状态置为 `Stopped`；
5. 返回 `StopReport`。

`StopReport` 包含本次运行累计的 `losses` 明细与 `lossCount`。即使没有配置任何台账，也可以从返回值拿到总数：

```kotlin
val report = bot.stop()
println("累计丢失 " + report.lossCount + " 条事件")
report.losses.forEach { println(it) }
```

`close()` 是快速路径：不等待排空，直接取消协程并关闭 HTTP 客户端。它适合进程退出或测试清理；正常停机优先用 `stop()`。

### 默认实例

`KookBot.default` 保存一个进程级默认实例，方便在工具类里取用：

```kotlin
val bot = KookBot { token = System.getenv("KOOK_TOKEN") }
KookBot.default = bot

// 之后在别处
val current = KookBot.default
current.stop()
```

属性类型是非空 `KookBot`。未赋值就读取会抛 `IllegalStateException`，重复赋值同样会抛，必须先调用 `KookBot.clearDefault()`。这个槽位只是便利设施，不参与生命周期管理：`stop()` 不会清理它，也不会自动启动或停止实例。

## 事件总线

`bot.on<T>()` 注册事件处理器，返回 `Subscription`：

```kotlin
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.Priority

val subscription = bot.on<TextMessageEvent>(Priority.NORMAL) { event ->
    println("收到: " + event.base.content)
}

subscription.close()
```

### 类型匹配

注册时的类型参数是匹配依据，使用 `isInstance`，不是精确类相等：

- `bot.on<KookEvent>` 接收所有事件；
- `bot.on<MessageEvent>` 接收 7 种消息事件：文本、图片、视频、文件、KMarkdown、卡片、项目；
- `bot.on<TextMessageEvent>` 只接收文本消息。

同一次分发中，匹配到的处理器按优先级执行，同一事件内**顺序**执行；不同事件之间由消费者并发处理。

### 优先级

`Priority` 有六级，从高到低：

| 优先级 | 用途 |
| --- | --- |
| `HIGHEST` | 必须在所有业务逻辑前执行的前置处理 |
| `HIGH` | 高优先级业务 |
| `NORMAL` | 默认 |
| `LOW` | 次要逻辑 |
| `LOWEST` | 收尾或统计 |
| `MONITOR` | 只观察，不参与业务 |

`MONITOR` 的 `Subscription.close()` 无效：它注册后始终存在，用于日志、指标等旁路观察。其余优先级的订阅可以正常关闭。

### 异常与超时

单个 handler 抛异常不会影响其他 handler，也不会中断事件循环。`EventBus` 会隔离异常并交给 `bot.onHandlerError`；该属性默认为 `null`，也就是默认静默丢弃，建议设置回调接入日志或告警：

```kotlin
bot.onHandlerError = { event, error ->
    println("handler 异常: " + event::class.simpleName + " -> " + error.message)
}
```

handler 的超时由 `events.handlerTimeout` 控制（默认 30 秒）。超时会计入 `LossReason.HANDLER_TIMEOUT`，并继续处理后续事件。阻塞式 handler 需要把 `events.interruptibleHandlers` 设为 `true`，详见[配置](configuration.md)。

### 查看与清空

`bot.events.size` 返回当前注册的处理器数量，`bot.events.clear()` 清空全部注册（包括 `MONITOR` 订阅）。`MONITOR` 的特殊性只在于单个 `Subscription.close()` 无效。

## 事件丢失台账

SDK 对网关采用 at-most-once 语义：断线、队列满、handler 超时都会丢事件。设计原则是“丢可以，但不能静默”。`EventJournal` 为每条丢失记录 sn、类型、原因和详情。

### 七种原因

| 原因 | 触发场景 |
| --- | --- |
| `QUEUE_OVERFLOW` | 队列满且策略为 `SHED` |
| `HANDLER_TIMEOUT` | handler 超过 `handlerTimeout` |
| `HANDLER_ERROR` | handler 抛异常，事件未处理成功 |
| `DECODE_FAILED` | 帧反序列化失败，契约缺口 |
| `SN_GAP` | sn 出现空洞，属于诊断记录 |
| `SESSION_RESET` | 重连或 session 重建时清空队列/暂存区 |
| `SHUTDOWN_DISCARD` | `stop()` 时队列仍有剩余 |

`SN_GAP` 只是“可能丢失”的诊断：乱序帧稍后补到时仍会正常交付，这条记录不会撤回。因此它不能当作审计结论。

### 三种实现

```kotlin
import top.regadpole.kook.gateway.EventJournal
import java.nio.file.Path

// 1. 环形缓冲：默认，保留最近 1024 条明细，计数完整
val ring = EventJournal.ringBuffer(capacity = 1024)

// 2. 落盘：独立线程追加 TSV，队列满时仅计数
val file = EventJournal.appending(Path.of("losses.tsv"), capacity = 4096)

// 3. 回调装饰器：在任意实现外面挂回调
val withCallback = top.regadpole.kook.gateway.CallbackEventJournal(ring) { loss ->
    println("丢失: " + loss)
}
```

把实例放进 `events.journal`：

```kotlin
KookBot {
    token = System.getenv("KOOK_TOKEN")
    events { journal = EventJournal.appending(Path.of("losses.tsv")) }
}
```

### 输出时机

- `journal.losses` 是热流，每条丢失立即推送；
- `events.onEventLoss` 在记账路径同步回调；
- `stop()` 时 `drain()` 并写一条 WARN 汇总，同时放进 `StopReport`；`close()` 不返回报告，只做快速关闭；
- 运行期间每 `lossSummaryInterval`（默认 60 秒）输出一次汇总；
- JVM shutdown hook 做 best-effort 输出。

进程被 `SIGKILL`、OOM 或断电时，任何代码都来不及执行。需要覆盖这些场景只能使用 `EventJournal.appending`，并接受 IO 成本。

## 命令系统

命令通过 `bot.commands { }` 注册：

```kotlin
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.kmarkdown.KMarkdown
import top.regadpole.kook.model.Permission

fun registerCommands(bot: KookBot) {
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
```

### CommandBuilder

| 成员 | 说明 |
| --- | --- |
| `description` | 命令描述，用于帮助与日志 |
| `aliases` | 别名列表，匹配时与主名等价 |
| `guildOnly` | 只允许服务器频道使用 |
| `permission(Permission)` | 要求调用者具备指定权限 |
| `argument(name, type)` | 添加自定义参数 |
| `userArgument(name = "user")` | 解析一个用户 id |
| `channelArgument(name = "channel")` | 解析一个频道 id |
| `roleArgument(name = "role")` | 解析一个角色 id |
| `greedy(name = "text")` | 捕获剩余全部文本，必须是最后一个参数 |
| `execute { ctx -> }` | 命令体 |

`CommandContext` 提供 `bot`、`author`、`channel`、`guild`、`raw` 和 `get(name)`；`reply(text)` 与 `reply(card)` 都返回 `MsgRef`。`channel` 与 `guild` 来自实体缓存，可能为 `null`，业务代码要处理。

### 解析顺序

命令处理发生在事件总线的正常分发之前，固定顺序如下：

1. 从消息事件取出原始 KMarkdown；
2. **先尝试交给会话**：如果该用户有活动会话，这条消息被会话消费，不再进入命令解析；
3. 按前缀分词，匹配命令名或别名；
4. 检查 `guildOnly`：没有 `guildId` 时静默返回；
5. 检查权限：缓存未命中时放行，由服务端最终校验；
6. 解析参数：缺必填参数时静默返回；用户/频道/角色参数读取 `(met)`、`(chn)`、`(rol)` 占位符中的 id，不额外调用接口；
7. 执行 `execute`。

参数在 KMarkdown 转义之前解析，所以 `(met)123` 这类占位符能正常识别。执行命令体时，用户输入仍是原始文本；需要回显到 KMarkdown 时必须调用 `KMarkdown.escape`。

### 前缀与大小写

`prefixes` 默认 `listOf("/")`，可以配置多个；`caseSensitive` 默认 `false`。命令名本身不要带前缀，前缀只在注册表级别配置。

### 命令里的异常

`execute` 抛出的异常会交给 `bot.onHandlerError`，不会让机器人退出。需要给用户错误提示时，在命令体内自行 `try/catch` 并 `ctx.reply`。

## 会话

会话用于“问一句、等一句”的交互，例如让用户补充参数。`SessionManager` 按 `(userId, key)` 隔离，默认 key 为 `"default"`。

```kotlin
import kotlin.time.Duration.Companion.seconds
import top.regadpole.kook.framework.Answer

suspend fun askName(bot: top.regadpole.kook.framework.KookBot, userId: String) {
    bot.sessions.session(userId)
    // 这里先给用户发一条提示，再等待
    when (val answer = bot.sessions.await(userId, 30.seconds)) {
        is Answer.Reply -> println("收到: " + answer.content)
        Answer.Timeout -> println("超时")
    }
}
```

| 方法 | 说明 |
| --- | --- |
| `session(userId, key = "default")` | 创建或替换一个会话槽 |
| `await(userId, timeout, key = "default")` | 挂起等待；返回 `Answer.Reply` 或 `Answer.Timeout` |
| `offer(userId, content, key = "default")` | 尝试把消息交给等待者，返回是否送达 |
| `size` | 当前会话数 |
| `clear()` | 清空全部会话 |

重复调用 `session` 会替换旧槽，旧等待者收到 `Answer.Timeout`。`await` 无论成功、超时还是取消，都会清理槽位，不会泄漏。

**会话优先于命令**：只要用户有活动会话，下一条 KMarkdown 消息会先被 `offer` 吃掉，不会触发命令。设计交互流程时要把这一点考虑进去，避免用户无法退出会话。

## 调度器

`bot.scheduler` 提供三种固定节奏与一种 Cron：

```kotlin
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

val tick = bot.scheduler.scheduleAtFixedRate(30.seconds) {
    println("每 30 秒执行一次")
}

val delayed = bot.scheduler.scheduleAtFixedDelay(1.minutes) {
    println("上一次结束后再等 1 分钟")
}

val once = bot.scheduler.scheduleOnce(10.seconds) {
    println("10 秒后只执行一次")
}

val cron = bot.scheduler.scheduleCron("0 9 * * 1-5") {
    println("工作日 09:00 执行")
}

tick.cancel()
```

| 方法 | 说明 |
| --- | --- |
| `scheduleAtFixedRate(period, initialDelay = period, block)` | 固定频率，按开始时间计算间隔 |
| `scheduleAtFixedDelay(delay, initialDelay = delay, block)` | 固定延迟，上一次结束后再计时 |
| `scheduleOnce(delay, block)` | 延迟执行一次 |
| `scheduleCron(expression, zone = systemDefault, block)` | 按 Cron 表达式执行 |

以上方法都返回 `Task`，提供 `active`、`cancel()` 和 `close()`。`cancel()` 幂等；任务已结束时再次取消不会报错。

`CronExpression` 只支持 5 段：`分 时 日 月 周`。支持 `*`、具体数字、逗号列表、范围和步进；不支持秒、`?`、`L`、`W`、`#`。需要秒级精度时使用 `scheduleAtFixedRate`。

调度器使用机器人自己的协程作用域，`bot.stop()` 后所有任务停止。不要在任务里做无限阻塞操作，否则会占住调度线程。

## 完整示例

`examples/src/main/kotlin/demo/KotlinDemo.kt` 展示了最小可运行的事件订阅、命令注册与优雅停机；`examples/src/main/kotlin/demo/Snippets.kt` 中的 `config()`、`journalToFile()`、`commands()` 与 `subscribe()` 覆盖本文的主要配置形态。运行方式见[快速开始](quickstart.md)。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。事件类型与字段以 [contract/index/EVENTS.md](../contract/index/EVENTS.md) 为准。
