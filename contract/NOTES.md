# KOOK 契约包 · 注意事项与推荐用法

> 面向对象：要基于 KOOK 开放平台写 Kotlin SDK 的人。
> 生成方式：`node scripts/export-contract.mjs`。除本文件外，其余内容都由脚本从 `dist/` 与 `official/docs/zh-cn/` 复制而来（22 个文件 + `MANIFEST.json` 清单），**不要手改**——下次导出会覆盖。
> 本文件（`NOTES.md`）是唯一手写文件，不在 `MANIFEST.json` 里，导出不会动它。
> 一致性校验：`node scripts/export-contract.mjs --check`，退出码非 0 表示契约已过期，需重新导出。

---

## 0. 一句话定位

这个目录是**上游文档 + 生成契约的只读切片**，只包含"写 SDK 时必须照着实现"的那部分，去掉了纯站点内容、旧版 OAS、中间产物。

它解决三件事：

| 问题 | 由谁回答 |
| --- | --- |
| 有哪些接口、参数叫什么、类型是什么 | `openapi/kook-openapi.yaml` |
| 有哪些事件、字段怎么判别 | `openapi/kook-events.json` |
| 协议时序、限流、权限、消息格式怎么写 | `docs/*.md` |

---

## 1. 目录地图

```
contract/
├── MANIFEST.json                  # 文件清单 + sha256 + 源 commit，用于漂移检测
├── openapi/
│   ├── kook-openapi.yaml          # 102 个 HTTP 端点（OpenAPI 3.1.0）——人读用这份
│   ├── kook-openapi.json          # 同一份的 JSON 版——机器读/代码生成用这份
│   └── kook-events.json           # 54 个事件 schema + 信令（非标准 OAS，见 §4.7）
├── index/
│   ├── ENDPOINTS.md               # 102 个端点的一页速查表
│   └── EVENTS.md                  # 41 个事件的一页速查表
└── docs/
    ├── reference.md               # 全局约定：BaseUrl / 信封 / 鉴权 / 分页（必读第一篇）
    ├── websocket.md               # WS 长连接时序、sn 语义、重连退避（必读）
    ├── webhook.md                 # Webhook 回调、Challenge 握手、加密（必读）
    ├── rate-limit.md              # 限流响应头与 429 处理
    ├── oauth2.md                  # OAuth2 authorization_code 流程与 scope
    ├── objects.md                 # User / Guild / Role / Channel / Quote / Attachments
    ├── cardmessage.md             # 卡片消息：卡片 / 模块 / 元素 / 结构体
    ├── kmarkdown.md               # KMarkdown 语法全量
    ├── kmarkdown-desc.md          # KMarkdown 转义/描述补充
    ├── event/event-introduction.md# 事件总览与订阅方式
    └── http/
        ├── gateway.md             # 取 WS 连接地址（含 compress 参数）
        ├── message.md             # 消息接口 + 消息配额规则
        ├── thread.md              # 主题帖（也含配额规则）
        ├── guild-role.md          # 角色 + 权限位表（按位与）
        ├── template.md            # 模板消息 + 消息管道
        ├── voice.md               # 语音频道加入/退出/保活
        └── asset.md               # 资源上传（multipart）
```

### 读的顺序（不要跳）

1. `docs/reference.md` —— 信封、鉴权、分页。所有接口共用。
2. `openapi/kook-openapi.yaml` 的 `info.x-conventions` —— 同一套约定的机读版。
3. `docs/websocket.md` —— 如果要做长连接机器人，这篇比任何接口都重要。
4. 其余按功能域查。

---

## 2. 三份契约的角色分工（别搞混）

| 文件 | 标准 | 能做什么 | 不能做什么 |
| --- | --- | --- | --- |
| `kook-openapi.yaml/.json` | OpenAPI 3.1.0 | 生成方法签名、参数校验、Mock | **不能**生成完整 DTO（`components.schemas` 为空） |
| `kook-events.json` | 自定义（仿 OAS 结构） | 事件判别、字段类型、oneOf 分派 | **不能**当标准 OAS 喂给工具链 |
| `docs/*.md` | 散文 | 时序、配额、权限位、卡片结构 | 不能机读 |

`kook-events.json` 是**非标准 OpenAPI 文档**：它是 `{ openapi?, info, components.schemas }` 形状的 schema 集合，用 `x-discriminator` 描述 `d` 的分派规则。任何"喂给 openapi-generator"的自动化都会失败或产出垃圾，**只能手写解析**。

---

## 3. 全局约定速查

| 项 | 值 |
| --- | --- |
| BaseUrl | `https://www.kookapp.cn/api` |
| 版本段 | `v3`（OAuth2 取 token 是例外：`/api/oauth2/token`，无 v3） |
| 鉴权头 | `Authorization: TOKEN_TYPE TOKEN`，`Bot` 或 `Bearer` |
| 语言头 | `Accept-Language`，缺省 `zh-cn` |
| 信封 | `{ code, message, data }`，`code == 0` 为成功 |
| 分页入参 | `page`、`page_size`（默认 50，常规上限 50）、`sort` |
| 分页出参 | `items` + `meta{page,page_total,page_size,total}` + `sort` |
| 排序值 | `sort` 传字段名，前缀 `-` 表示 DESC，如 `-id` |
| 限流超限 | HTTP 429，信封格式不变，限流头仍然返回 |
| 推送压缩 | 消息推送可能 zlib deflate 压缩（WS 的 `compress` 参数） |

**没有错误码总表**。官方文档没有"错误码一览"页，`code` 只能按场景判断（0 成功、401 鉴权、403 权限、404 不存在、429 限流，业务错误码散落在各接口说明里）。SDK 侧建议：只对 0 做特殊处理，其余原样透传 `code/message`，不要硬编码枚举。

---

## 4. 契约的 7 个坑（**必读，踩了要返工**）

### 4.1 `components.schemas` 是空的

`kook-openapi.json` 里 `components` 只有 `securitySchemes`，**0 个 schema**。所有对象都以 inline 形式散落在每个 `response.content['application/json'].schema` 里，同一个 `User` 在 20 个接口里重复 20 份。

后果：`openapi-typescript` 能生成，但产出的是 102 个互不相关的匿名类型，**没有可复用的 `User` / `Channel` 模型**。

对策：DTO 手写（或从 `docs/objects.md` 手抄），只把契约当"字段名与类型的权威列表"。见 §5.1。

### 4.2 响应 `data` 有 4 种形态，44 个被标记为"空数据"

生成器给每个 response 打了 `x-response-schema-source` / 返回模式标记，实测分布：

| 形态 | 数量 | 含义 |
| --- | --- | --- |
| `fields` | 50 | 有字段表，schema 可信 |
| `prose` | 26 | 文档只写了散文，schema 是猜的 |
| `empty` | 23 | 文档写"无返回参数"，schema 为空 |
| `envelope` | 3 | 只有信封 |

**44 个** response 带 `x-response-empty-data`，拆开看是三类：

| 形态 | 数量 | 端点 | 判定 |
| --- | --- | --- | --- |
| `data = {}` | 32 | 全部 POST 写操作（blacklist/create、channel/delete、friend/block、voice/leave …） | **正确**，语义上就返回空 |
| `data = []`（items 无属性） | 8 | `POST /channel/kickout`、`/channel/move-user`、`/message/add-reaction`、`/message/delete`、`/message/delete-reaction`、`/message/pin`、`/message/unpin`、`/message/update` | **正确**，示例本身就是空数组 |
| 有真实载荷但被标记 | 4 | `GET /channel/user-list`、`POST /guild-role/create`、`POST /guild-role/update`（`array[object]`）、`POST /friend/handle-request`（`boolean`） | 标记只是提示，schema 里有字段，**按 schema 用** |

也就是说：**不要因为看到 `x-response-empty-data` 就把返回类型写成 `Unit`**。判据是 `data` 的 schema 本身——`type: object` 且 `properties` 为空才是真空；`type: boolean` / 有 `items.properties` 的都是有载荷的。

### 4.3 `x-required-raw` 不能当 `required` 用

文档里"必填"列的原文混杂了 `true` / `false` / `是` / `否` 四种写法，生成器原样塞进了 `x-required-raw`。只有 JSON Schema 的 `required` 数组才是可信的（它是规范化后的结果）。

### 4.4 是 OpenAPI **3.1**，不是 3.0

- **HTTP 契约**：`const` 0 处，`type: ["null"]` **7 处**——`message/list`、`message/view`、`direct-message/list`、`direct-message/view` 的 `quote` / `mention_info` / `attachments`。这些字段"有值就是对象、无值就是 null"，Kotlin 侧用 `T?`，不要拿空对象兜底。
- **事件契约**：`const` **93 处**，全部是 `type` 判别键与信令码，是事件分派的依据。

老工具链（3.0 时代的校验器/生成器）遇到 `const` 与 `type: ["null"]` 会直接报错或静默丢字段，**别把这两份契约丢给 3.0 工具链**。

### 4.5 扩展字段是"溯源信息"，不是业务契约

每个 operation 带 `x-op-name` / `x-source-file` / `x-source-lines` / `x-source-sha256` / `x-maintenance-status` / `x-example` / `x-example-json` / `x-params-kind`；每个 response 带 `x-response-schema-source`；`info` 带 `x-generator-version` / `x-conventions`。

它们用于"这个字段是从哪篇文档哪一行来的"的追溯，**不要写进 DTO，也不要当业务字段**。

### 4.6 只有 2 个端点没有示例，2 个端点是 multipart

- 无 `x-example`：`GET /badge/guild`（返回 PNG 二进制流，不是 JSON）、`GET /message/reaction-list`。
- `multipart/form-data`：`POST /asset/create`、`POST /guild-emoji/create`。其余 100 个都是 `application/json`。

二进制响应不要走 JSON 反序列化路径，要单独一个"原始字节流"返回类型。

### 4.7 事件契约缺示例、缺描述

`kook-events.json`：54 个 schema、41 个事件（34 系统 + 7 消息）、7 条信令。但 **0 个 `example` 字段**，876 个事件字段里只有 217 个（约 25%）带 `description`。字段语义大量依赖 `docs/event/*.md` 和实测。

对策：事件模型手写，用 `x-event-type` / `x-event-kind` 做判别键，别指望从 schema 读出含义。

---

## 5. 推荐用法：Kotlin SDK 分层

不要试图"用 openapi-generator 一把梭"。契约的强项是**端点、参数、类型**，弱项是**模型、示例、时序**。推荐这套分层（每层都能独立测）：

```
┌─────────────────────────────────────────────┐
│ 高层 API（DSL / 便捷方法）                    │  sendMessage(channel, kmd { ... })
├─────────────────────────────────────────────┤
│ 领域模型（手写 data class）                    │  Message / Channel / Guild / User / Card
├─────────────────────────────────────────────┤
│ 端点层（脚本生成的骨架 + 手写实现）             │  MessageApi.create(req): Message
├─────────────────────────────────────────────┤
│ 传输层（手写）                                │  HttpEngine + 信封解包 + 限流 + 重试
├─────────────────────────────────────────────┤
│ 协议层（手写）                                │  WsSession 状态机 / WebhookReceiver
└─────────────────────────────────────────────┘
```

### 5.1 端点层：生成骨架，手写实现

可以写个小脚本读 `kook-openapi.json`，为每个 operation 生成一个 Kotlin 函数**签名**（路径、方法、参数名、类型），函数体留 `TODO()` 或委托给通用 `request()`。**不要**让生成器同时生成 DTO —— 它会产出 102 份匿名嵌套类。

生成骨架时按 `tags` 分组（21 个 tag），一个 tag 一个 `XxxApi` 类：

```
channel(13) message(11) guild(10) direct-message(8) thread(7)
friend(6) game(6) guild-role(6) user(5) guild-emoji(4)
invite(4) template(4) user-chat(4) voice(4) blacklist(3)
intimacy(2) asset(1) badge(1) channel-user(1) gateway(1) oauth(1)
```

### 5.2 传输层：信封解包放在最外层

所有响应都是 `{code, message, data}`。**在传输层统一解包**，上层只看到 `data` 或异常：

```kotlin
@Serializable
data class Envelope<T>(val code: Int, val message: String, val data: T? = null)

// 上层 API
suspend fun <T> request(...): T =
    engine.execute(...).let { env ->
        if (env.code != 0) throw KookApiException(env.code, env.message, ...)
        env.data ?: throw KookApiException(env.code, "empty data", ...)
    }
```

注意两点：
- 写操作的 `data` 可能真的是 `{}`，此时 `T` 用 `Unit`/占位类型，别让"data 为空"被当成错误。
- 二进制端点（`/badge/guild`）**不经过信封**，走独立方法。

### 5.3 限流层：读头，不猜

`docs/rate-limit.md` 定义了 5 个响应头：

| 头 | 含义 |
| --- | --- |
| `X-Rate-Limit-Limit` | 当前桶容量 |
| `X-Rate-Limit-Remaining` | 剩余可用 |
| `X-Rate-Limit-Reset` | 桶重置时间 |
| `X-Rate-Limit-Bucket` | 桶标识（不同桶独立计数） |
| `X-Rate-Limit-Global` | 全局限流标记 |

推荐实现：**按 `Bucket` 维护令牌桶状态**，`Remaining` 接近 0 时主动等待到 `Reset`；收到 429 时按 `Reset` 退避重试（带抖动），**不要**盲目指数退避——服务端已经告诉你什么时候恢复。

429 时信封仍是 `{code,message,data}`，可以正常解析出 `message`。屡次超速可能**直接禁用 bot**，所以客户端限流是硬需求，不是优化项。

### 5.4 协议层：WS 与 Webhook 二选一

**二者互斥**，一个 bot 只能选一种接收方式。

---

## 6. WebSocket 长连接（最容易被写错的部分）

全文以 `docs/websocket.md` 为准，这里只列"写代码时必须落到状态机里的规则"。

### 6.1 连接流程

```
① GET /api/v3/gateway/index?compress=1  →  { url }
② 连 url；连不上 → 指数回退（间隔 2s、4s，最多 2 次）→ 回 ①
③ 收 HELLO（s=1），拿 session_id
④ 每 30 秒 ± 5 秒发 PING（s=2），6 秒内无 PONG 判超时
⑤ 超时后先发两次 PING（间隔 2s、4s）确认
⑥ 仍失败 → 试 RESUME 两次（间隔 8s、16s）；成功则收到 RESUME ACK
⑦ 仍失败 → 回 ①，无限重试，退避上限 60 秒
⑧ 收到 RECONNECT → 清空消息队列与 sn，回 ①
```

### 6.2 sn 语义（三条铁律）

1. **按序处理**：`sn` 严格自增，跳号要缓存等待，不能跳着处理。
2. **乱序入 buffer**：收到 `sn > expected` 的事件先存，等前面的补齐。
3. **重复丢弃**：`sn <= 已处理` 直接丢。

PING 时回传**已处理的最大 sn**，服务端据此裁剪重放窗口。

### 6.3 resume 参数

```
<url>?resume=1&sn=<已处理成功的最后 sn>&session_id=<HELLO 里的 session_id>
```

从未收到过事件时 `sn=0`。`session_id` 必须来自**同一个** WS 会话，换了就 resume 不了。

### 6.4 信令码

| s | 含义 |
| --- | --- |
| 0 | EVENT（业务事件，`d` 里是内容） |
| 1 | HELLO（含 session_id） |
| 2 | PING |
| 3 | PONG |
| 4 | RESUME |
| 5 | RECONNECT（含错误码） |
| 6 | RESUME ACK |

RECONNECT 错误码：`40106` 缺参数、`40107` session 过期、`40108` sn 无效（文档示例里出现 `41008`，**以 40108 为准，两个都容错**）。

### 6.5 心跳参数化

心跳间隔 **30 秒 + rand(-5, 5)**，不是固定 30 秒。固定间隔在大量 bot 同时在线时会形成脉冲。PONG 超时阈值 6 秒。

### 6.6 压缩

`/gateway/index` 的 `compress` 默认 1（开启）。开了之后帧体是 zlib deflate，需要 `Inflater`。**如果 SDK 默认开压缩，必须处理好 `Inflater` 的复用与 reset**，否则长连接跑几小时后会出现解压错乱。

---

## 7. Webhook

见 `docs/webhook.md`。要点：

- 握手：收到 `{"s":0,"d":{"channel_type":"WEBHOOK","type":255,"challenge":"..."}}` 时，回 `{"s":0,"d":{"challenge":"..."}}`（**原样回显**）。这条也是事件契约里的 `WebhookChallengeRequest/Response`。
- 加密回调：`EncryptedPayload` 需要按文档解密后再按事件处理。
- **`sn` 到 65535 后从 1 重计**（WS 的 sn 是自增无上限）——两套 sn 语义不同，别共用同一套比较逻辑。
- Webhook 是无状态 HTTP，不存在"重连"，但需要自己去重（同一 `sn` 可能重投）。

---

## 8. 事件模型

### 8.1 判别链

```
EventEnvelope { s, d, sn }
  s == 0 → d 是业务事件
    d.type == 255            → 系统事件，再按 d.extra.type 细分（34 种）
    d.type in {1,2,3,4,9,10,12} → 消息事件（7 种）
```

消息事件按 `type` 常量分派（`kook-events.json` 里是 `const`）：

| type | schema |
| --- | --- |
| 1 | MessageEventText |
| 2 | MessageEventImage |
| 3 | MessageEventVideo |
| 4 | MessageEventFile |
| 9 | MessageEventKMarkdown |
| 10 | MessageEventCard |
| 12 | MessageEventItem |

### 8.2 34 个系统事件

`AddedReaction` `DeletedReaction` `UpdatedMessage` `DeletedMessage` `AddedChannel` `UpdatedChannel` `DeletedChannel` `PinnedMessage` `UnpinnedMessage` `UpdatedPrivateMessage` `DeletedPrivateMessage` `PrivateAddedReaction` `PrivateDeletedReaction` `JoinedGuild` `ExitedGuild` `UpdatedGuildMember` `GuildMemberOnline` `GuildMemberOffline` `AddedRole` `DeletedRole` `UpdatedRole` `UpdatedGuild` `DeletedGuild` `AddedBlockList` `DeletedBlockList` `AddedEmoji` `RemovedEmoji` `UpdatedEmoji` `JoinedChannel` `ExitedChannel` `UserUpdated` `SelfJoinedGuild` `SelfExitedGuild` `MessageBtnClick`

对应 `SystemEvent*` schema 名，`x-event-type` 是下划线小写形式（如 `added_reaction`）。

### 8.3 手写建议

事件用**密封类 + 判别键**，不要用大 oneOf 反射：

```kotlin
sealed interface KookEvent
data class MessageKMarkdown(...) : KookEvent
data class SystemAddedReaction(...) : KookEvent
// 解析：先读 type，再决定具体类
```

未知事件类型**必须能落到 `Unknown(type, rawJson)`**，否则服务端新增事件会让 SDK 崩掉。这是长期可维护性的关键。

---

## 9. 按功能域的要点

### 9.0 端点全景（21 个 tag / 102 个端点）

先看这张表定位，再翻对应小节。完整签名见 `index/ENDPOINTS.md`。

| tag | 数量 | 端点 | 要点 |
| --- | --- | --- | --- |
| `message` | 11 | create/update/delete/list/view、add-reaction、delete-reaction、reaction-list、pin、unpin、send-pipemsg | 见 §9.1；`send-pipemsg` 鉴权走 query |
| `channel` | 13 | create/update/delete/list/view、user-list、kickout、move-user、channel-role 5 个 | 频道类型 1 文字 / 2 语音；`channel-role` 管频道级权限覆盖 |
| `guild` | 10 | list/view/kickout/leave/nickname/user-list、guild-mute 3 个、guild-boost/history | `guild/list` 是 OAuth `get_user_guilds` 的唯一目标 |
| `direct-message` | 8 | 与 message 同构（create/update/delete/list/view + reaction 3 个） | 用 `chat_code` 或 `target_id` 定位会话 |
| `thread` | 7 | create/reply/delete/list/view/post + `category/list` | `create`/`reply` **计入消息配额**；见 §9.9 |
| `friend` | 6 | list、request、handle-request、delete、block、unblock | `handle-request` 返回 **boolean** 不是对象 |
| `game` | 6 | list、create、update、delete、activity、delete-activity | 游戏是"频道内小游戏"，需 `client_id` |
| `guild-role` | 6 | create/update/delete/list、grant、revoke | 权限位表见 §9.5；`grant`/`revoke` 返回 `array[object]` |
| `user` | 5 | me、view、online、offline、get-online-status | `me` 在 OAuth 下只返回基本信息 |
| `guild-emoji` | 4 | create/update/delete/list | `create` 是 multipart |
| `invite` | 4 | create/delete/list、`invitees` | `invitees` 返回 `count/keep_count/loss_count` |
| `template` | 4 | create/update/delete/list | 见 §9.7 |
| `user-chat` | 4 | create/delete/list/view | 私信"会话"层，比 direct-message 高一维 |
| `voice` | 4 | join/leave/keep-alive/list | 见 §9.8 |
| `blacklist` | 3 | create/delete/list | 用户级拉黑 |
| `intimacy` | 2 | index、update | 亲密度（好友/互动关系） |
| `asset` | 1 | create | multipart，见 §9.4 |
| `badge` | 1 | `GET /badge/guild` | **返回 PNG 二进制流**，不走 JSON |
| `channel-user` | 1 | get-joined-channel | 当前用户加入的频道 |
| `gateway` | 1 | index | 取 WS 地址，见 §6.1 |
| `oauth` | 1 | `POST /token` | **不在 v3 下**，见 §9.6 |

按域落地的建议：

- **机器人基础**：`gateway` → `message` → `channel` → `guild`。这四组做完就是一个可用的 bot。
- **管理型**：`guild-role` + `channel` 的 channel-role 子组 + `guild-mute` + `invite`。
- **社交型**：`user-chat` → `direct-message` → `friend` / `blacklist` / `intimacy`。
- **内容型**：`asset` → `cardmessage` / `kmarkdown` → `message`。
- **扩展型**：`template` + `send-pipemsg`、`game`、`voice`、`thread`、`guild-emoji`。

### 9.1 消息发送（`docs/http/message.md`）

`POST /api/v3/message/create`，`required = target_id, content`：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `type` | int | 不传默认 **9**（KMarkdown）；10=卡片 |
| `target_id` | string | 目标频道 id |
| `content` | string | 消息内容 |
| `quote` | string | 回复某条消息的 msgId |
| `nonce` | string | 服务端原样返回，客户端去重用 |
| `temp_target_id` | string | 用户 id；传了就是**临时消息**（不落库、仅该用户可见） |
| `template_id` | string | 模板 id；此时 `content` 作为模板 input |
| `reply_msg_id` | string | 回复用户 5 分钟内消息的 msg_id，用于配额折扣 |

**消息配额**（`message.md` / `thread.md` 都有）：开发者账号维度单日 **10000** 条，北京时间 **12:00** 重置。计入的接口只有 6 个：`message/create`、`message/update`、`direct-message/create`、`direct-message/update`、`thread/create`、`thread/reply`。**临时消息不计入**；对 5 分钟内用户消息的首次回复有大幅折扣。

→ SDK 建议：内置一个本地计数器 + 到点告警，别等 429。

私聊 `POST /direct-message/create`：`required = content`，用 `chat_code` 或 `target_id` 定位会话。

### 9.2 卡片消息（`docs/cardmessage.md`）

结构是 卡片(card) → 10 种模块 → 4 种元素 → 结构体。**这是 KOOK 最复杂的部分**，建议：

- 用 Kotlin DSL 构造，不要手拼 JSON 字符串。
- 卡片 JSON 里 `type` 是字符串枚举（`"card"`、`"section"`、`"image"`…），与消息 `type`（int）是**两套体系**，别混。
- 资源（图片/文件）上传后**默认不可见**，必须作为卡片的 `image`/`file` 元素发送才可见（见 `cardmessage.md` 的资源可见性段）。
- 卡片有尺寸/数量上限，构造器里做前置校验。

### 9.3 KMarkdown（`docs/kmarkdown.md` + `kmarkdown-desc.md`）

22 KB 语法全量。SDK 建议提供两件事：
1. **转义工具**：用户输入拼进 KMarkdown 前必须转义特殊字符，否则会被当成语法（这也是注入面）。
2. **构建器**：`kmd { bold { ... }; mention(userId) }`。

不要试图实现完整解析器（渲染是客户端的事），只做**生成**与**转义**。

### 9.4 资源上传（`docs/http/asset.md`）

`POST /api/v3/asset/create`，`multipart/form-data`，是**仅有的 2 个 multipart 端点**之一（另一个是 `guild-emoji/create`）。上传后拿到 `url`，再用于卡片元素。记住 §9.2 的"默认不可见"。

### 9.5 权限位（`docs/http/guild-role.md`）

权限是 **unsigned int 按位与**，判定式：`permissions & (1 shl bit) == (1 shl bit)`。完整 31 位（bit 0–30）：

| bit | 值 | 权限 | bit | 值 | 权限 |
| --- | --- | --- | --- | --- | --- |
| 0 | 1 | 管理员（危险，绕开所有限制） | 16 | 65536 | 语音管理 |
| 1 | 2 | 管理服务器 | 17 | 131072 | 提及@全体成员 |
| 2 | 4 | 查看管理日志 | 18 | 262144 | 添加反应 |
| 3 | 8 | 创建服务器邀请 | 19 | 524288 | 跟随添加反应 |
| 4 | 16 | 管理邀请 | 20 | 1048576 | 被动连接语音频道（限制位） |
| 5 | 32 | 频道管理 | 21 | 2097152 | 仅使用按键说话（限制位） |
| 6 | 64 | 踢出用户 | 22 | 4194304 | 使用自由麦 |
| 7 | 128 | 封禁用户 | 23 | 8388608 | 说话 |
| 8 | 256 | 管理自定义表情 | 24 | 16777216 | 服务器静音（限制位） |
| 9 | 512 | 修改服务器昵称 | 25 | 33554432 | 服务器闭麦（限制位） |
| 10 | 1024 | 管理角色权限 | 26 | 67108864 | 修改他人昵称 |
| 11 | 2048 | 查看文字、语音频道 | 27 | 134217728 | 播放伴奏 |
| 12 | 4096 | 发布消息 | 28 | 268435456 | 屏幕分享 |
| 13 | 8192 | 管理消息 | 29 | 536870912 | 回复帖子 |
| 14 | 16384 | 上传文件 | 30 | 1073741824 | 开启录音 |
| 15 | 32768 | 语音链接 | | | |

注意 bit 20/21/24/25 是**限制位**（"拥有此限制"= 被禁用该能力），语义与普通权限位相反，SDK 里别统一按"有就是能用"处理。

Kotlin 里用 `@JvmInline value class Permissions(val raw: Int)` + `infix fun has(bit: Int)`，别用 `BooleanArray`（bit 位不连续，会错位）。

### 9.6 OAuth2（`docs/oauth2.md`）

只支持 `authorization_code`。回调带 `code` + `state`（**state 必须校验，防 CSRF**）。拿到 token 后用 `Authorization: Bearer <token>`。

`POST /api/oauth2/token`，body 五个字段全部必填：`grant_type`（固定 `authorization_code`）、`client_id`、`client_secret`、`code`、`redirect_uri`。

**这个端点是整份契约里唯一的两个例外之一**（另一个是 `/badge/guild` 二进制）：

- `paths` 里的 key 是 `"/token"`，**不是** `"/oauth2/token"`——它靠 operation 级的 `servers: https://www.kookapp.cn/api/oauth2` 补前缀。只读 `paths` 拼 URL 会拼错。
- 响应**不套信封**，直接是 `{access_token, expires_in, token_type, scope}`（标了 `x-response-envelope: false`）。别走通用解包逻辑。
- `security: []` + `x-auth: "none"`，调用时不带 `Authorization`。

scope 目前只有两个：`get_user_info`（`/api/v3/user/me`，OAuth 访问时**仅返回基本信息**）、`get_user_guilds`（`/api/v3/guild/list`）。

### 9.7 模板消息与管道（`docs/http/template.md`）

- 模板 = input + 环境变量 + 模板体（KMarkdown 或卡片）。
- 发模板消息：`message/create` 传 `template_id`，`content` 作为 input。
- 消息管道：`POST /api/v3/message/send-pipemsg?access_token=xxx`，注意**鉴权走 query 参数**而不是头。
- 模板消息计划**不占配额**。

### 9.8 语音频道（`docs/http/voice.md`）

- 同一时间**只能加入同一个房间**，并发加入会失败。
- 异常退出后需等 **2-3 秒**再加入，否则容易报错（服务端给断线重连留了窗口）。
- 保活：`POST /voice/keep-alive` 建议**每 45 秒**调一次，否则系统会回收端口资源。
- 推流有额度，且按 IP 检查；长期不用的 IP 要主动调 `POST /voice/leave` 释放。

### 9.9 主题帖（`docs/http/thread.md`）

`thread/create`、`thread/reply` **计入消息配额**。主题帖是消息的一种组织形态，不是独立实体，注意 `thread_id` 与 `msg_id` 的映射关系。

### 9.10 服务器管理：拉黑 / 静音 / 邀请 / 表情（`blacklist` `guild-mute` `invite` `guild-emoji`）

这四组是"管理型 bot"的主力，参数都不多，但语义各有坑：

- **拉黑**（`blacklist/create|delete|list`）：`create` 必填 `guild_id, target_id`，另有 `remark`（拉黑原因）与 `del_msg_days`（**连带删除最近 N 天的消息**，最大 7，默认 0 表示不删）。`list` 只要 `guild_id`。拉黑是**服务器维度**的，不是全局。
- **静音**（`guild-mute/create|delete|list`）：`create`/`delete` 必填 `guild_id, user_id, type`——`type` 是**静音类型**：`1` = 麦克风闭麦、`2` = 耳机静音（不是"文字/语音"，也不是时长）。`list` 的 `return_type` 传 `"detail"` 才返回完整结构，否则只作兼容。
- **邀请**（`invite/create|delete|list|invitees`）：`create` 全字段可选（`guild_id` `channel_id` `duration` `setting_times`）。`duration` 单位**秒**，默认 604800（7 天），`0` 才是永不过期（可选 1800/3600/21600/43200/86400/604800）。`setting_times` 默认 `-1`（无限制），可选 1/5/10/25/50/100 次。`invitees` 可用 `id` / `invite_url` / `guild_id` 定位，`status` 是**成员是否还在**：`0` 未退出、`254` 已退出、`-1` 全部（默认），配合 `start_time`/`end_time` 过滤；返回 `count`（邀请人数）/ `keep_count`（还在服务器内）/ `loss_count`（已离开）。
- **自定义表情**（`guild-emoji/create|update|delete|list`）：`create` 是 **multipart**（唯一两个 multipart 端点之一），没有 JSON body；`update` 必填 `name, id`。

注意 `channel-role/*` 五个端点（create/update/delete/index/sync）不属于这里——它们管**频道级角色覆盖**，与 `guild-role` 是两层权限：guild 级给默认值，channel 级做覆盖（`allow`/`deny` 位掩码）。

### 9.11 关系与状态：好友 / 私聊 / 亲密度 / 在线状态（`friend` `user-chat` `intimacy` `user`）

- **好友**（`friend`）：`request` 必填 `user_code, from`（`from` 是来源标识），可选 `guild_id`；`handle-request` 必填 `id, accept`，返回 **boolean**；`list` 用 `type` 过滤：`friend` 仅好友、`request` 仅申请列表、`block` 仅屏蔽列表。`block`/`unblock`/`delete` 都只要 `user_id`。
- **私信会话**（`user-chat`）：`create` 只要 `target_id`，返回带 `chat_code` 的会话对象；后续 `direct-message/*` 用 `chat_code` 定位。**`user-chat` 是"会话"，`direct-message` 是"消息"**，两层别混。
- **亲密度**（`intimacy`）：`index` 查 `user_id`；`update` 必填 `user_id`，可写 `score` `social_info` `img_id`。
- **在线状态**（`user/online` `user/offline` `user/get-online-status`）：这三个都是**机器人自己**的在线状态，不是用户的。`online`/`offline` 无参数（POST 空 body）；`get-online-status` 也无参数，返回 `{online: boolean, online_os: Array<String>}`，用来探活。

### 9.12 用户动态与杂项（`game` `badge` `channel-user` `category`）

- **游戏**（`game`）：`list` 的 `type` 是**来源**过滤（`0` 全部 / `1` 用户创建 / `2` 系统创建），注意与返回里 `type`（`0` 游戏 / `1` VUP / `2` 进程）同名不同义；`create` 必填 `name`、可选 `icon`；`activity` 必填 `id, data_type`（`1` = 游戏、`2` = 音乐），`data_type=2` 时必传 `singer` 与 `music_name`，`software` 是播放器来源；`delete-activity` 只要 `data_type`。这组是"用户动态"（正在玩什么 / 在听什么），不是游戏 SDK。
- **徽章**（`GET /badge/guild`）：参数 `guild_id` + `style`，**返回 PNG 二进制流**，是唯一需要单独"原始字节"返回类型的端点。
- **已加入频道**（`GET /channel-user/get-joined-channel`）：分页参数 `page, page_size` + `guild_id, user_id`，返回 `array[object]`（被 `x-response-empty-data` 误标，schema 里有字段）。
- **分类**（`GET /category/list`）：`channel_id` 取该频道所属分类下的频道列表。

---

## 10. 代码生成策略

| 目标 | 工具 | 说明 |
| --- | --- | --- |
| 端点骨架 | 自写脚本读 `kook-openapi.json` | 只生成签名，函数体手写 |
| TypeScript 类型参考 | `openapi-typescript` | 已验证可用；产出仅供**交叉核对字段名**，不要直接搬进 Kotlin |
| Kotlin DTO | **手写** | `components.schemas` 为空，生成器无料可用 |
| 事件模型 | **手写** | 无 example、描述覆盖率 25% |
| 校验 | `@seriousme/openapi-schema-validator` | 已在 devDependencies，可用于 CI |

**明确不要做**：用 openapi-generator / swagger-codegen 直出 Kotlin 客户端。产物会是 102 个匿名嵌套类 + 大量重复的 `User` 定义，维护成本远高于手写。

---

## 11. 测试策略

1. **契约快照测试**：把 `MANIFEST.json` 的 `sha256` 钉进测试，契约变了测试就红，强制 review diff。
2. **信封解包单测**：`code=0`/`code!=0`/`data=null`/`data={}` 四种形态。
3. **限流单测**：给定 5 个头，验证等待时长计算；429 重试次数上限。
4. **WS 状态机单测**：用录制的帧序列回放（HELLO → EVENT sn=1,3,2 → PING/PONG → RECONNECT → resume）。这是最容易回归的地方，必须有。
5. **事件解析单测**：41 个事件的样例 + 1 个未知类型。
6. **不要**对真实 API 跑集成测试（会消耗配额、可能触发风控）。

---

## 12. 契约刷新流程

```bash
# 1. 校验当前契约是否过期（只读，退出码非 0 = 过期）
npm run contract:check

# 2. 若过期（上游文档或生成器变了）
npm run all              # 重建 dist/：gen → events → types → check → verify → patch:check
npm run contract         # 重新导出 contract/（重写 MANIFEST.json 的 sha256）
npm run contract:check   # 再确认一次

# 3. 看 diff，重点核对：
#    - openapi/kook-openapi.yaml 的 paths 增删
#    - kook-events.json 的 components.schemas 增删
#    - MANIFEST.json 的 sourceCommit 变化
```

`contract/` 已纳入版本控制（`.gitignore` 只忽略 `official/`、`dist/`、`node_modules/`、`tmp/`），所以每次刷新都是一次可 review 的提交。

---

## 13. 常见错误速查

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `data` 反序列化失败 | 该端点 `data` 是 `[]`/`{}`/裸数组，或 schema 是空 object | 见 §4.2，按 schema 判据手写类型 |
| `required` 判断错 | 用了 `x-required-raw` | 改用 JSON Schema `required` 数组 |
| 生成器报 `const` 不支持 | OpenAPI 3.1 特性，工具是 3.0 | 换 3.1 兼容工具或预处理 |
| WS 连上就断 | 没在 6 秒内回 PONG，或心跳固定 30 秒被判定异常 | 见 §6.5 |
| resume 一直失败 | `session_id` 用了旧会话的，或 `sn` 传了未处理的最大值 | `sn` 必须是**已处理成功**的最大值 |
| 事件丢失 | sn 乱序时直接处理了后面的 | 入 buffer 等待补齐 |
| 图片上传了不显示 | 资源默认不可见，没作为卡片元素发送 | 见 §9.2 |
| 突然 429 且越来越频繁 | 没读限流头，盲目重试触发风控 | 见 §5.3 |
| Webhook 去重失效 | 用了 WS 的 sn 逻辑（自增无上限） | Webhook sn 到 65535 归 1 |
| 权限判断错位 | 用了 `BooleanArray` 按下标存 | 权限是 bit 位，不连续 |

---

## 14. 明确不在这份契约里的东西

以下内容**故意排除**，需要时回 `api-docs/official/` 或站点查：

| 内容 | 为什么排除 |
| --- | --- |
| `official/oas/` 旧版 OAS | 2022-11 冻结，缺 40+ 端点与全部新字段，**不可当契约** |
| `*.d.ts` 类型声明 | TypeScript 专用，Kotlin 用不上；需要时用 `openapi-typescript` 现场生成 |
| `INDEX.md` / `VERIFICATION.json` / `MANIFEST.json`（dist 的） | 工程元数据，不是 SDK 输入 |
| `guideline.md` / `privacy.md` / `milestones.md` | 站点内容，非技术契约 |
| `changelog.md` | 变更历史，实现时不需要（但排障时可查） |
| `example/` 目录 | 站点示例，与契约重复 |

如果后续需要其中某项，改 `scripts/export-contract.mjs` 的 `GROUPS`/`EXCLUDED` 再导出即可，**不要手工往 contract/ 里拷文件**。
