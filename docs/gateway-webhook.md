# 网关与 Webhook

KOOK 提供两种事件接入方式：WebSocket 网关和 Webhook。二者收到的事件模型相同，差别在连接方向、部署要求与可靠性边界。本文先给选择建议，再分别说明配置与用法；协议细节见[内部实现](internals.md)。

[返回文档索引](README.md)

## 怎么选

| 维度 | 网关 | Webhook |
| --- | --- | --- |
| 连接方向 | SDK 主动连接 KOOK | KOOK 主动请求你的 HTTPS 地址 |
| 是否需要公网 | 不需要 | 需要公网 HTTPS、有效证书、固定路径 |
| 进程形态 | 长驻进程 | 任意 HTTP 服务，可无状态 |
| 断线恢复 | SDK 自动重连、resume、补 sn | 平台重试；SDK 做 sn 去重 |
| 事件顺序 | 有 sn 与重排 | 依赖平台投递，SDK 只去重 |
| 适合 | 机器人、常驻服务 | Serverless、已有 Web 后端、多实例 |

如果机器人需要长期在线并处理命令，选网关。如果已有 Web 服务、想复用现有部署与扩缩容，选 Webhook。两者可以同时接入，但同一条事件可能被重复处理，业务层要按 `msgId` 等业务键幂等。

## 网关

### 直接使用 KookGateway

大多数用户通过 `KookBot` 间接使用网关。需要自定义事件循环或嵌入其他框架时，可以直接构造 `KookGateway`：

```kotlin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import top.regadpole.kook.gateway.GatewayConfig
import top.regadpole.kook.gateway.KookGateway
import top.regadpole.kook.http.KookClient

fun startGateway(token: String): KookGateway {
    val client = KookClient(token = token)
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    val gateway = KookGateway(
        client = client,
        config = GatewayConfig(),
        onEvent = { event -> println("收到 " + event) },
    )
    gateway.start(scope)
    return gateway
}
```

构造参数：

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `client` | 无 | 用于取网关地址与 `/user/me` |
| `config` | `GatewayConfig()` | 队列、心跳、重连、台账 |
| `transport` | `OkHttpWsTransport()` | WebSocket 传输 |
| `dispatchers` | `KookDispatchers.defaults()` | 网关/IO/handler 调度器 |
| `onEvent` | 无 | 事件回调，在消费者协程中执行 |
| `onLoss` | `null` | 丢失回调 |
| `journal` | `null` | 自定义丢失台账 |

`onEvent` 在消费者协程中执行，受 `handlerTimeout`（默认 30 秒）约束；单个回调阻塞只会占用一个消费者，不会直接拖慢心跳。但消费者数量有限（默认 64），耗时任务仍应投递到自己的队列，或使用 `KookBot` 的事件总线。

`start(scope)` 立即返回，连接流程在 `dispatchers.gateway` 上运行；重复调用是幂等的。`stop()` 是挂起函数，按“关 socket → 关队列 → 等待排空 → 取消协程”的顺序停止。`close()` 是快速路径，不等待排空。

`state` 是 `StateFlow<GatewayState>`，可用于健康检查与告警：

```kotlin
import top.regadpole.kook.gateway.GatewayState

gateway.state.collect { state ->
    when (state) {
        is GatewayState.Connected -> println("已连接 session=" + state.sessionId)
        is GatewayState.Reconnecting -> println("重连第 " + state.attempt + " 次")
        is GatewayState.Failed -> println("失败: " + state.cause.message)
        else -> println(state)
    }
}
```

`GatewayState` 的完整取值：`Idle`、`FetchingGateway`、`Connecting(attempt)`、`Handshaking`、`Connected(sessionId)`、`Reconnecting(attempt, reason)`、`Failed(cause)`、`Stopped`。

### GatewayConfig

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `compression` | `Boolean` | `true` | 是否要求服务端压缩帧 |
| `eventQueueCapacity` | `Int` | `2048` | 事件队列容量 |
| `consumerCount` | `Int` | `64` | 消费者协程数，真正的并发闸门 |
| `overflow` | `OverflowPolicy` | `SHED` | 队列满时丢弃或背压 |
| `handlerTimeout` | `Duration` | `30s` | 单个 handler 超时 |
| `interruptibleHandlers` | `Boolean` | `false` | 是否允许线程中断 |
| `shutdownGrace` | `Duration` | `5s` | `stop()` 排空等待上限 |
| `handshakeTimeout` | `Duration` | `6s` | 等待 HELLO 的上限 |
| `heartbeatInterval` | `Duration` | `30s` | 心跳基准间隔 |
| `heartbeatJitterSeconds` | `Int` | `5` | 心跳抖动秒数 |
| `pongTimeout` | `Duration` | `6s` | 发出 PING 后等 PONG 的上限 |
| `pendingSnLimit` | `Int` | `512` | 乱序暂存区容量 |
| `lossRingCapacity` | `Int` | `1024` | 默认台账环形容量 |
| `lossSummaryInterval` | `Duration` | `60s` | 丢失汇总周期 |
| `onEventLoss` | `((EventLoss) -> Unit)?` | `null` | 每条丢失的回调 |

当通过 `KookBot` 使用时，`KookBotConfig.events` 会映射到这里的同名字段。默认值说明见[配置](configuration.md)。

### 连接与重连

网关状态机按以下顺序推进：

1. `Idle`：未启动；
2. `FetchingGateway`：调用 `/gateway/index` 获取 WebSocket 地址；
3. `Connecting`：建立 WebSocket；
4. `Handshaking`：等待 HELLO；
5. `Connected`：开始收帧、心跳、发事件。

断线后的策略：

- 心跳超时先尝试 `RESUME`，最多 2 次，退避固定 8 秒、16 秒；
- 两次 resume 都失败后作废旧 session，重新获取网关地址，按指数退避重连（基数 2 秒，上限 60 秒）；
- 握手失败同样按指数退避重连；
- PONG 6 秒未到会补发两次 PING（间隔 2 秒、4 秒），仍无响应则判定连接死亡。

resume 会带上 `session_id` 与 `sn`，服务端补发缺失事件。如果服务端判定 session 过期，SDK 会重建 session，并记录 `SESSION_RESET`。这些是 at-most-once 语义下无法避免的丢失，台账会记录。

### 事件与丢失

网关的事件处理链：

1. 读循环收到帧，按 sn 排序、解压、解码；
2. 投递到有界通道；
3. 消费者协程并发处理，每个事件按优先级回调；
4. 丢失写入 `EventJournal`。

队列满时：

- `SHED`：丢弃新事件，记 `QUEUE_OVERFLOW`，读循环继续跑；
- `BLOCK`：挂起读循环，等消费者腾位置。零丢失，但洪峰期可能心跳超时。

消费者数量（默认 64）决定并发上限，不是队列容量。handler 超时、异常、反序列化失败都会记账，详见[事件与命令](events-and-commands.md) 的“事件丢失台账”。

### 自定义台账

`KookGateway` 接受外部 `EventJournal`：

```kotlin
import top.regadpole.kook.gateway.EventJournal
import java.nio.file.Path

val journal = EventJournal.appending(Path.of("losses.tsv"))
val gateway = KookGateway(
    client = client,
    journal = journal,
    onEvent = { event -> println(event) },
)
```

外部传入的台账由调用方负责关闭；`KookGateway.close()` 只关闭自己创建的台账。多个网关共享同一个台账时，这一点很重要。

## Webhook

Webhook 不建立长连接，由 KOOK 把事件 POST 到你的 HTTPS 地址。SDK 负责验签、解密、解压、去重与解码，业务层只处理 `KookEvent`。

### 构造与配置

```kotlin
import top.regadpole.kook.webhook.WebhookConfig
import top.regadpole.kook.webhook.WebhookHandler

val handler = WebhookHandler(
    WebhookConfig(
        verifyToken = System.getenv("KOOK_VERIFY_TOKEN") ?: "",
        encryptKey = System.getenv("KOOK_ENCRYPT_KEY"),
        compressor = true,
    ),
)
```

`WebhookConfig` 的字段：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `verifyToken` | `String` | 无（必填） | 开发者后台的 Verify Token |
| `encryptKey` | `String?` | `null` | 启用加密时填 Encrypt Key |
| `compressor` | `Boolean` | `true` | 是否启用压缩 |

也可以直接用三个参数构造 `WebhookHandler(verifyToken, encryptKey, compressor)`。

### 处理原始请求体

`handle(body: ByteArray)` 接收**原始字节**，不是已经解析的 JSON 字符串：

```kotlin
import top.regadpole.kook.webhook.WebhookResult

fun handleBody(handler: WebhookHandler, body: ByteArray): String {
    return when (val result = handler.handle(body)) {
        is WebhookResult.Challenge -> "{\"challenge\":\"" + result.challenge + "\"}"
        is WebhookResult.Events -> {
            result.events.forEach { event -> println(event) }
            "{}"
        }
        WebhookResult.Duplicate -> "{}"
        is WebhookResult.Invalid -> "{\"error\":\"" + result.reason + "\"}"
    }
}
```

`WebhookResult` 有四种：

| 结果 | 含义 | 建议 HTTP 响应 |
| --- | --- | --- |
| `Challenge(challenge)` | 平台验证地址，需原样回显 | 200，body 为 `{"challenge":"..."}` |
| `Events(events)` | 正常事件列表 | 200，空 JSON |
| `Duplicate` | sn 重复，已处理过 | 200，空 JSON |
| `Invalid(reason)` | 验签、解密或 JSON 失败 | 400，可带错误说明 |

**不要先解析 JSON 再传给 SDK**。压缩、加密、challenge、验签的顺序是协议硬约束，提前解析会破坏原始字节。

### 处理顺序

`WebhookHandler` 内部严格按以下顺序执行，不能调换：

1. **解压**：如果启用压缩且请求体是压缩数据；
2. **解密**：如果配置了 `encryptKey`，按 AES/CBC/PKCS5Padding 解密；
3. **JSON 解析**：解析成协议对象；
4. **challenge 回显**：如果是验证请求，直接返回 challenge，**不校验 verify_token**；
5. **verify_token 校验**：比对配置值；
6. **sn 去重**：同一 sn 只处理一次；
7. **解码事件**：转成 `KookEvent`。

challenge 在 verify_token 之前，是平台验证流程的要求；如果把验签提前，首次配置会失败。sn 去重在验签之后，避免攻击者用伪造请求污染去重状态。

### sn 去重

`SnDeduplicator` 的规则：

- 正常 sn 从 1 递增，`sn <= last` 判为重复；
- sn 从 65535 回绕到 1 时重置水位；
- 非正 sn 不去重，直接处理。

Webhook 没有网关的乱序重排，SDK 只做去重，不补洞。平台重试导致的重复请求会得到 `Duplicate`，业务不会重复执行。

`handler.resetSn()` 清空去重状态，仅用于测试或人工恢复。生产环境不要调用，否则可能重复处理历史事件。

### JDK HttpServer 适配

`JdkWebhookAdapter` 把 `WebhookHandler` 接到 `com.sun.net.httpserver.HttpExchange`：

```kotlin
import com.sun.net.httpserver.HttpServer
import top.regadpole.kook.webhook.adapter.JdkWebhookAdapter
import java.net.InetSocketAddress

fun startWebhookServer(handler: top.regadpole.kook.webhook.WebhookHandler) {
    val server = HttpServer.create(InetSocketAddress(8080), 0)
    val adapter = JdkWebhookAdapter(handler)
    server.createContext("/kook/webhook") { exchange ->
        adapter.handle(exchange) { result ->
            result.events.forEach { event -> println("收到 " + event) }
        }
    }
    server.start()
}
```

适配器会自动：

- `Challenge`：200，回显 challenge；
- `Events`：先返回 200，再回调 `onEvents`；
- `Duplicate`：200；
- `Invalid`：400；
- 内部异常：500。

先回 200 再回调，是为了在平台的重试窗口内尽快确认；业务处理失败不会让平台重投。

### 部署注意

- 必须是公网可访问的 **HTTPS** 地址，证书有效；
- 路径固定，例如 `/kook/webhook`，并在开发者后台填写完整 URL；
- 反向代理要透传原始 body，不要改写或提前解压；
- 不要把 `Verify Token`、`Encrypt Key` 写进代码或日志；
- 多实例部署时，每个实例的 `SnDeduplicator` 独立，平台重试可能落到不同实例；需要全局去重时在业务层按 `msgId` 做幂等；
- 处理时间要短。耗时任务应投递到队列后立即返回。

## 同时使用两种接入

`KookBot` 内部使用网关。Webhook 是独立的 `WebhookHandler`，可以放在同一个进程的 HTTP 服务里：

```kotlin
val bot = top.regadpole.kook.framework.KookBot {
    token = System.getenv("KOOK_TOKEN")
}

// HTTP 服务的 /kook/webhook 使用 WebhookHandler
// 网关与 Webhook 的事件都进入同一套业务处理函数
```

同一条事件可能被两种通道各投递一次。业务处理必须幂等，建议以 `event.msgId` 或业务单号作为去重键。

## 常见问题

**网关一直 Reconnecting。** 检查 Token、网络出口、系统时间。心跳依赖时间戳，时钟漂移过大会握手失败。

**Webhook 返回 400。** 看 `Invalid.reason`：常见是 verify_token 不匹配、Encrypt Key 错误、代理改写了 body。

**Webhook 收不到事件。** 确认后台填写的 URL 是 HTTPS 且公网可达；用 curl 模拟平台请求，检查反向代理是否拦截。

**重复收到同一条消息。** 网关与 Webhook 同时开启，或 Webhook 多实例各自去重。业务层按 `msgId` 幂等。

**事件丢失统计不为零。** 查看 `LossReason`：`QUEUE_OVERFLOW` 需要调大容量或改 `BLOCK`；`HANDLER_TIMEOUT` 需要优化 handler；`SN_GAP` 是乱序诊断，不一定是真丢失。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。Webhook 协议细节见 [contract/docs/webhook.md](../contract/docs/webhook.md)，网关协议见 [contract/docs/gateway.md](../contract/docs/http/gateway.md)。
