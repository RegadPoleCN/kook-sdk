# HTTP API

`kook-http` 封装 KOOK 开放平台的 102 个 HTTP 端点，按资源分成 21 组。本文说明客户端构造、请求与响应形态、分页、异常、限流，以及不启动网关时的独立用法。端点清单以 [contract/index/ENDPOINTS.md](../contract/index/ENDPOINTS.md) 为准。

[返回文档索引](README.md)

## KookClient 与 KookHttp

分两层：

- `KookHttp` 负责单次请求：拼 URL、鉴权、限流、429 重试、信封解包；
- `KookClient` 把 21 组 API 挂在属性上，并持有默认的 `KookHttp`。

```kotlin
import top.regadpole.kook.http.KookClient

val client = KookClient(token = System.getenv("KOOK_TOKEN"))
try {
    val me = client.user.me()
    println(me.username)
} finally {
    client.close()
}
```

`KookClient` 的构造参数：

| 参数 | 默认值 | 说明 |
| --- | --- | --- |
| `token` | 无（必填） | 机器人 Token |
| `transport` | `OkHttpTransport()` | HTTP 传输实现，可替换为测试替身 |
| `rateLimiter` | `TokenBucketRateLimiter()` | 客户端限流器 |
| `json` | `KookJson` | 序列化配置 |
| `maxRetries` | `KookHttp.MAX_RETRY`（3） | 429 最大重试次数 |
| `acceptLanguage` | `KookHttp.DEFAULT_LANGUAGE`（`"zh-cn"`） | `Accept-Language` |

也可以先构造 `KookHttp` 再包成客户端：`KookClient(http)`。`close()` 会关闭底层 transport，即使 `KookHttp` 是外部传入的也是如此；需要共享 transport 时由调用方自行协调生命周期。

`KookHttp` 的默认值略有不同：默认 `NoopRateLimiter`，需要限流时显式传入 `TokenBucketRateLimiter()`。`KookBot` 内部创建的是带限流的组合，所以机器人用户不需要额外配置。

## 鉴权与请求头

`KookHttp` 自动添加：

- `Authorization: Bot <token>`
- `Accept-Language: <acceptLanguage>`
- `Content-Type: application/json`（JSON 请求）

API 前缀固定为 `/api/v3`，契约文件里的路径不带前缀，SDK 拼接时补上。

不要把 Token 放进 URL、日志或异常消息。`KookApiException` 与 `KookHttpException` 不会回显 Token，但自定义 transport 需要自己注意。

## 21 组 API

| 属性 | 类 | 覆盖范围 |
| --- | --- | --- |
| `asset` | `AssetApi` | 上传附件，返回 `AssetInfo` |
| `badge` | `BadgeApi` | 服务器徽章图片，返回 `ByteArray` |
| `blacklist` | `BlacklistApi` | 黑名单增删查 |
| `channel` | `ChannelApi` | 频道创建、查询、更新、删除、用户列表 |
| `channelUser` | `ChannelUserApi` | 频道成员管理 |
| `directMessage` | `DirectMessageApi` | 私聊消息 |
| `friend` | `FriendApi` | 好友申请与列表 |
| `game` | `GameApi` | 游戏活动 |
| `gateway` | `GatewayApi` | 获取网关地址 |
| `guild` | `GuildApi` | 服务器、成员、频道、角色、表情等 |
| `guildEmoji` | `GuildEmojiApi` | 服务器表情管理 |
| `guildRole` | `GuildRoleApi` | 角色管理 |
| `intimacy` | `IntimacyApi` | 亲密度 |
| `invite` | `InviteApi` | 邀请链接与邀请统计 |
| `message` | `MessageApi` | 频道消息、反应、置顶、管道消息 |
| `oauth` | `OAuthApi` | OAuth2 Token |
| `template` | `TemplateApi` | 消息模板 |
| `thread` | `ThreadApi` | 帖子与回复 |
| `user` | `UserApi` | 当前用户、用户信息、私聊会话 |
| `userChat` | `UserChatApi` | 私聊会话管理 |
| `voice` | `VoiceApi` | 语音房间 |

每个类的公开方法、请求体与返回类型见源码 KDoc；端点与字段的权威定义见契约文件的 `contract/docs/` 与 `contract/openapi/kook-openapi.yaml`。

### 常用调用

```kotlin
import top.regadpole.kook.http.api.MessageCreateRequest

// 当前用户
val me = client.user.me()

// 服务器列表（分页）
val guilds = client.guild.list()
println("共 " + guilds.meta.total + " 个服务器")

// 发消息
val ref = client.message.create(
    MessageCreateRequest(targetId = channelId, content = "hello"),
)
println(ref.msgId)
```

## 响应信封

KOOK 的 HTTP 响应不是统一形态。SDK 按端点选择解包方式，业务代码不需要手写 `JsonElement`。

### 四种 data 形态

| 形态 | 典型示意 | SDK 方法 |
| --- | --- | --- |
| 单个对象 | `data: { ... }` | `request<T>` |
| 空对象 | `data: {}` | `requestUnit` |
| 数组 | `data: [ ... ]` | `requestList` / `requestArray` |
| 缺失 | 没有 `data` 字段 | `requestUnit` |

`request` 在 `data` 缺失或为 `null` 时抛 `KookSerializationException`，因为调用方明确期待一个对象。空返回的端点请用 `requestUnit`，它容忍 `{}`、`[]` 和 `null`。

### 错误信封

业务错误仍然是 HTTP 200，信封为 `{ "code": 非0, "message": "..." }`。`KookHttp` 检测到非零 `code` 后抛 `KookApiException`：

```kotlin
import top.regadpole.kook.KookApiException

try {
    client.message.create(MessageCreateRequest(targetId = channelId, content = "hello"))
} catch (e: KookApiException) {
    println("业务错误 " + e.code + ": " + e.apiMessage)
}
```

`KookApiException` 的字段：`code`（业务码）、`apiMessage`、`httpStatus`（默认 200）、`operation`（端点标识）。`operation` 便于日志定位，不包含敏感参数。

### 非信封端点

少数端点不返回统一信封：

- `/badge/guild` 返回图片字节，用 `requestBytes`；
- `/oauth2/token` 直接返回 token JSON，且**不携带 Bot 鉴权头**，用 `requestDirect`；
- `/message/reaction-list` 契约声明为单对象，线上可能是数组，SDK 用 `requestList` 兼容两种形态。

这些差异记录在 [contract/NOTES.md](../contract/NOTES.md)，不要在业务层再写兼容分支。

## 分页

标准分页信封是 `{ items, meta, sort }`，对应 `KookPage<T>`：

```kotlin
import top.regadpole.kook.http.api.GuildUserListQuery

val page = client.guild.userList(
    GuildUserListQuery(guildId = guildId, page = 1, pageSize = 50),
)
println(page.meta.page + "/" + page.meta.pageTotal)
println(page.meta.total)
page.items.forEach { user -> println(user.username) }
```

`PageMeta` 的字段：

| 字段 | 类型 | 默认值 | 说明 |
| --- | --- | --- | --- |
| `page` | `Int` | 1 | 当前页，从 1 开始 |
| `pageTotal` | `Int` | 0 | 总页数 |
| `pageSize` | `Int` | 50 | 每页条数 |
| `total` | `Int` | 0 | 总条数 |

两个特殊分页：

- `GuildUserPage` 额外有 `userCount`、`onlineCount`、`offlineCount`；
- `InviteePage` 额外有 `count`、`keepCount`、`lossCount`。

`sort` 保留为 `JsonElement?`，因为契约里有对象、数组、缺失三种形态。业务代码通常不需要读取它。

### 手动翻页

SDK 不提供自动翻页，避免一次拉取过多数据。按 `meta.pageTotal` 循环即可：

```kotlin
import top.regadpole.kook.http.api.GuildUserListQuery

var page = 1
val all = mutableListOf<top.regadpole.kook.model.User>()
while (true) {
    val result = client.guild.userList(
        GuildUserListQuery(guildId = guildId, page = page, pageSize = 50),
    )
    all += result.items
    if (page >= result.meta.pageTotal || result.items.isEmpty()) break
    page++
}
```

注意每页之间可能有新增或删除，跨页结果不保证强一致。需要快照时按 `id` 去重。

## 上传与二进制

`AssetApi.create(file: ByteArray, fileName: String)` 使用 multipart 上传，返回 `AssetInfo`，其中的 URL 可直接用于卡片图片、音频、视频。

```kotlin
import java.nio.file.Files
import java.nio.file.Path

val bytes = Files.readAllBytes(Path.of("logo.png"))
val asset = client.asset.create(bytes, "logo.png")
println(asset.url)
```

`BadgeApi.guild(guildId, style)` 返回 `ByteArray`，适合直接写文件或交给图片库：

```kotlin
val png = client.badge.guild(guildId)
Files.write(Path.of("badge.png"), png)
```

大文件不要一次性读进内存。`AssetApi` 当前接受 `ByteArray`；超大文件请在业务层分片或使用对象存储，再把 URL 填进消息。

## 异常体系

所有异常都继承 `KookException`（`RuntimeException`）：

| 异常 | 触发场景 | 关键字段 |
| --- | --- | --- |
| `KookApiException` | 信封 `code != 0` | `code`、`apiMessage`、`httpStatus`、`operation` |
| `KookHttpException` | HTTP 非 2xx（含 429 重试耗尽） | `statusCode`、`url`、`responseBody` |
| `KookSerializationException` | JSON 解析失败、缺少 data | `message`、`cause` |
| `KookNetworkException` | 连接失败、超时、TLS 错误 | `message`、`cause` |
| `KookConfigurationException` | 参数或配置非法 | `message` |

`KookNetworkException` 是**可重试**的；`KookApiException` 通常不可重试，除非业务码明确表示限流或临时故障。SDK 只自动重试 429，其他错误交给调用方。

## 限流与重试

客户端限流是令牌桶，按接口（operation）分桶，并把 `temp_target_id` 临时消息标记传给限流器。桶的初始额度未知，第一次请求直接放行，之后靠响应头里的 `X-Rate-Limit-*` 学习真实额度。`KookHttp` 的 429 处理：

1. 读取 `X-Rate-Limit-Reset`；
2. 有 Reset 就按它等待，没有就等 5 秒；
3. 加随机抖动，避免多实例同时重试；
4. 最多重试 `maxRetries` 次（默认 3）；
5. 仍失败则抛 `KookHttpException(statusCode = 429)`。

服务端还有每日消息配额，打满后会静默丢弃消息。`KookBot` 默认启用 `MessageQuota` 本地计数，配额用尽时会在发送前抛出 `KookApiException`；直接使用 `KookClient` 或关闭本地统计时没有这层保护，详见[配置](configuration.md)。

## 只使用 HTTP

不启动网关、不创建 `KookBot` 时，`KookClient` 完全独立：

```kotlin
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.api.MessageCreateRequest

fun main() = kotlinx.coroutines.runBlocking {
    val client = KookClient(token = System.getenv("KOOK_TOKEN") ?: error("缺少 KOOK_TOKEN"))
    try {
        val page = client.guild.list()
        println("服务器数: " + page.meta.total)

        client.message.create(
            MessageCreateRequest(targetId = "频道 id", content = "来自 HTTP API"),
        )
    } finally {
        client.close()
    }
}
```

这种方式适合定时任务、Web 后端和无长连接的场景。它不会收到任何事件；需要事件时使用网关或 Webhook，见[网关与 Webhook](gateway-webhook.md)。

## 常见问题

**401 / 鉴权失败。** Token 无效或带了 `Bot ` 前缀重复。`KookClient` 只接受原始 Token，前缀由 SDK 添加。

**业务码非 0 但 HTTP 200。** 这是 KOOK 的正常错误形态，捕获 `KookApiException` 并读 `code`/`apiMessage`。

**分页只拿到一页。** `guild.list()` 等默认只请求第一页。按 `meta.pageTotal` 手动翻页。

**上传返回 413。** 文件超过平台限制。压缩图片或改用对象存储。

**429 频繁出现。** 检查是否每个请求都新建了 `KookClient`，导致限流器不共享；复用同一个客户端。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。端点与字段以 [contract/index/ENDPOINTS.md](../contract/index/ENDPOINTS.md) 和 [contract/NOTES.md](../contract/NOTES.md) 为准。
