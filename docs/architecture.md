# 架构总览

本篇说明 SDK 的模块边界、分层职责、运行时对象图和关键设计取舍。协议细节见[协议内幕](internals.md)，构建与测试见[开发与贡献](development.md)。

[返回文档索引](README.md)

## 目标与非目标

### 目标

- 用 Kotlin/JVM 完整覆盖 KOOK 开放平台的 HTTP API、WebSocket 网关与 Webhook 三种接入方式。
- 对外提供类型安全、可发现、可测试的 API；对内允许替换传输层、序列化器和执行器。
- 事件丢失必须可见：不静默丢、不假装 at-least-once。
- Java 用户不写 Kotlin 也能完成常见机器人开发。
- 仓库自包含：契约、端点覆盖测试、代码生成脚本和示例都在同一个 Gradle 构建里。

### 非目标

- 不是机器人框架的“全家桶”：没有插件系统、热加载、依赖注入容器或持久化层。
- 不做多账号分片调度。一个 `KookBot` 对应一个 token，多实例由调用方或 `ClientRegistry` 管理。
- 不封装业务逻辑（签到、抽奖、权限后台等）。
- 不把 `contract/` 当作可修改的上游文档；它是只读切片。

## 模块与依赖

| 模块 | 职责 | 关键内容 |
| --- | --- | --- |
| `kook-core` | 零 I/O 的模型与纯逻辑 | 领域模型、事件模型与解码、卡片 DSL、KMarkdown、权限、容错序列化 |
| `kook-http` | HTTP 传输与 21 组端点 | `KookClient`、`KookHttp`、`KookHttpTransport`、限流、消息配额、102 个端点方法 |
| `kook-gateway` | WebSocket 长连接 | 连接状态机、`SnTracker`、zlib 解压、有界队列、`EventJournal` |
| `kook-webhook` | Webhook 回调 | 解压、AES 解密、challenge、verify_token、sn 去重、JDK 适配器 |
| `kook-framework` | 编排层 | `KookBot`、生命周期、`EventBus`、命令、会话、缓存、调度器、`ClientRegistry` |
| `kook-java` | Java 门面 | Builder、阻塞/异步桥、21 个 API 包装、36 个请求 Builder、Java 卡片与 KMarkdown 门面 |
| `kook-bom` | 版本对齐 | `java-platform`，只约束六个制品版本 |

依赖方向是单向的：

```
kook-core
   ├── kook-http ── kook-gateway ── kook-framework ── kook-java
   ├── kook-webhook
   └── (直接被上述模块依赖)

kook-bom 只约束版本，不参与运行时依赖
```

关键事实：

- `kook-core` **零 I/O、零网络依赖**，只依赖 kotlinx.serialization。
- `kook-webhook` 只依赖 `kook-core`，是独立分支，不会因为引入 `kook-framework` 被传递依赖。
- `kook-java` 是纯 Java 模块，编译期依赖 `kook-framework` 与 Kotlin 标准库，不依赖 Kotlin 编译器插件。
- `kook-bom` 不发布代码，只发布依赖约束。

## 分层职责

### 1. 模型层（kook-core）

模型层只回答“KOOK 的数据长什么样、事件怎么判别、卡片/KMarkdown 怎么构造”：

- `model/`：`Guild`、`Channel`、`User`、`Message`、`Role`、`Page` 等 25 个领域实体与 4 个信封类型。
- `event/`：`KookEvent` 基类、41 个事件类、`EventDecoder` 的判别逻辑。
- `card/`：卡片 DSL、`CardMessage` 与全部模块/元素模型、构造期校验。
- `kmarkdown/`：转义与标签生成。
- `serialization/`：宽松的 `FlexibleString` / `FlexibleInt` / `FlexibleBoolean` / `FlexibleLong` 序列化器。
- `Permission`：31 位权限与 `effectivePermissions` 位运算。

模型层不做请求、不做重试、不持有连接。

### 2. HTTP 层（kook-http）

HTTP 层围绕三个抽象：

```
*Api  ──>  KookHttp  ──>  KookHttpTransport
             │                  └── OkHttpTransport
             ├── 鉴权头 / Accept-Language
             ├── 限流 / 429 重试
             ├── 信封解包 / 异常映射
             └── RateLimiter + MessageQuota
```

- `KookHttpTransport` 只负责发一个 `KookRequest`、返回 `KookRawResponse`，不碰 JSON 与信封。
- `KookHttp` 负责鉴权、限流、重试、解包和异常映射；所有 `*Api` 只调用它。
- `KookClient` 是 21 个 `*Api` 的唯一入口；构造函数允许注入 `transport`、`rateLimiter`、`json` 和语言。
- 102 个端点方法的请求对象集中在 `ApiBodies.kt`，共享的路径/查询拼装逻辑在 `ApiSupport.kt`。

### 3. 协议适配层（kook-gateway / kook-webhook）

两者都把 KOOK 的线上协议转换成统一的 `KookEvent`：

- 网关：WebSocket 字节 → zlib → JSON → 信令 → sn 重排 → 事件对象 → 有界队列。
- Webhook：HTTP body → zlib → AES → JSON → challenge/校验/去重 → 事件对象。

区别是网关是长连接、自带重连与心跳；Webhook 是无状态短请求，由外部 HTTP 服务器驱动。两者最终都调用同一个 `EventDecoder`。

### 4. 编排层（kook-framework）

`KookBot` 只做编排，不实现协议：

```
KookGateway ──(事件队列/消费者)──> KookBot.handleEvent
                                      ├── EntityCache.onEvent
                                      ├── CommandRegistry.handle
                                      └── EventBus.dispatch
```

它持有一组组件：

| 组件 | 作用 |
| --- | --- |
| `http: KookClient` | HTTP API 与网关取地址 |
| `events: EventBus` | 类型化事件订阅 |
| `cache: EntityCache` | 服务器/频道实体缓存 |
| `sessions: SessionManager` | 等待用户下一条消息 |
| `commands: CommandRegistry` | 命令解析与执行 |
| `scheduler: Scheduler` | 延迟、周期、cron 任务 |
| `quota: MessageQuota?` | 消息配额计数与告警 |
| `journal: EventJournal` | 事件丢失台账 |

`KookBot.start()` 先调用 `/user/me` 获取 `selfId`，再创建并启动网关。这个顺序不能反：命令系统和部分 API 需要自身 id。

### 5. Java 门面（kook-java）

Java 门面不复制业务逻辑，只做三件事：

1. 把 Kotlin 挂起函数包装成阻塞调用或 `CompletableFuture`；
2. 用 Builder 消除 Kotlin 默认参数；
3. 用静态工厂替代 Kotlin DSL（卡片、KMarkdown、命令）。

所有真实校验仍在 Kotlin 侧，避免两套规则漂移。

## 运行时对象图

一个典型机器人启动后的对象关系：

```
KookBot
├── KookBotConfig
├── KookClient
│   └── KookHttp
│       ├── OkHttpTransport
│       ├── TokenBucketRateLimiter + QuotaAwareRateLimiter
│       └── KookJson
├── KookGateway
│   ├── GatewaySession（每次连接一个，不复用）
│   ├── SnTracker
│   ├── EventJournal
│   └── Channel<QueuedEvent> + consumerCount 个消费者
├── EventBus
├── EntityCache
├── SessionManager
├── CommandRegistry
└── Scheduler
```

几个容易忽略的约束：

- `MessageQuota` 与 `KookClient` 必须共用同一个实例，否则配额计数和请求路径会对不上。`KookBot` 内部保证这一点。
- `KookGateway` 的一次连接对应一个 `GatewaySession`；zlib 的 `Inflater` 有状态，不能跨连接复用。
- `EventJournal` 如果由外部传入，网关关闭时**不**关闭它，因为可能被多个网关共享。

## 生命周期与多实例

`KookBot.lifecycle` 是 `StateFlow<BotState>`：

```
Stopped ──start()──> Connecting ──网关 Connected──> Running(selfId)
                          │                            │
                          ├── 失败 ──> Failed(cause)     ├── 重连 ──> Reconnecting(attempt)
                          └── stop() ──> Stopped        └── stop() ──> Stopped
```

- 同一个 `KookBot` 不能复用一个 token 启动两次；重复 `start()` 在 `Running` 状态直接返回。
- 多实例就是多个 `KookBot`。`ClientRegistry` 只是命名容器：重名注册抛异常、`startAll()` 失败回滚、`stopAll()` 汇总异常。
- `KookBot.default` 是可选的全局引用，只供用户代码取用；`stop()` 不会清理它。测试可用 `clearDefault()` 重置。
- `close()` 是快速路径，不保证排空事件；需要完整排空和 `StopReport` 时用 `stop()`。

## 并发模型

三层执行器，职责不重叠：

| 执行器 | 线程模型 | 用途 |
| --- | --- | --- |
| `KookDispatchers.gateway` | 单线程 | 连接状态机、心跳、读帧、zlib、sn 重排 |
| `KookDispatchers.io` | `limitedParallelism(64)` | HTTP 请求、网关取地址等 I/O |
| `KookDispatchers.handler` | 虚拟线程 | 事件消费者与用户 handler |

关键设计：

- 网关读循环**不调用用户 handler**，只做解码与入队，保证心跳不被慢 handler 拖死。
- 有界 `Channel`（默认 2048）+ 固定数量消费者（默认 64）是唯一的并发闸门。
- `SHED` 用 `trySend` 丢弃并记 `QUEUE_OVERFLOW`；`BLOCK` 用 `send` 背压。
- handler 默认 30 秒超时；`interruptibleHandlers=true` 时用 `runInterruptible`，可打断阻塞调用。
- 事件总线同一事件内按优先级串行，不同事件并发。handler 之间没有串行保证。

## 序列化策略

KOOK 契约的类型冲突必须在模型层消化，不能散落到调用方：

- `FlexibleString` / `FlexibleInt` / `FlexibleBoolean` / `FlexibleLong` 容忍数字/字符串/布尔互转。
- `FlexibleList` 容忍单对象与数组两种形态。
- `SortSerializer` 容忍 `sort` 字段为对象或字符串。
- `KookPage<T>` 表达标准分页信封；`GuildUserPage`、`InviteePage` 补充分页附加字段。
- 所有解析失败统一抛 `KookSerializationException`，不把底层异常直接暴露给用户。

契约里 20 处字段类型冲突、4 种 `data` 形态、x-required-raw 不可信等细节，全部在 `kook-core` 的序列化器与 `kook-http` 的解包逻辑里处理，业务代码看不到。

## 契约与代码生成边界

`contract/` 是上游文档的只读切片，不手改。SDK 对它的使用分三类：

1. **端点签名与路径**：`tools/gen-endpoints.mjs` 读取 `kook-openapi.json`，生成/校验 21 个 `*Api` 的骨架与端点覆盖测试。
2. **事件判别**：事件类与 `EventDecoder` 手写，因为 `kook-events.json` 是非标准 OAS、没有示例、描述覆盖率低。
3. **Java 门面**：`tools/gen-java.mjs` 从 Kotlin `*Api` 反射式解析方法签名，生成 Java API 包装与 36 个请求 Builder。

不采用“一把梭”代码生成的原因：契约的 `components.schemas` 为空，所有对象都是 inline 重复定义，直接生成会产出 102 份互不相关的匿名类型。因此模型手写，生成器只负责签名骨架和一致性测试。

## 关键设计取舍

| 取舍 | 选择 | 原因 |
| --- | --- | --- |
| 事件语义 | at-most-once + 丢失台账 | at-least-once 需要服务端重放窗口与幂等契约，KOOK 不提供；与其假装可靠，不如把丢失说清楚 |
| 背压 | 有界队列 + SHED/BLOCK 可选 | 无界队列会把 OOM 变成更难排查的故障；SHED 保证读循环永不停滞 |
| 传输层 | 接口 + OkHttp 默认实现 | 方便测试替换，也为未来换 Ktor/JDK HttpClient 留口 |
| 模型 | 手写 data class | 契约 schema 不可复用；手写才能表达 20 处类型冲突与可空性 |
| Java 互操作 | 独立 `kook-java` 制品 | 不给 core/http/gateway 加 `@JvmStatic`/`@JvmOverloads` 污染 Kotlin API |
| 命令解析 | 自研轻量解析器 | 只需要前缀、别名、引号、mention 占位和贪婪尾部，引入第三方解析器反而增加依赖与行为差异 |
| 插件系统 | 不做 | 目标用户是“写自己的 bot”，不是“装别人的插件”；事件总线 + 命令注册已足够组合 |

## 已知限制

- 事件可能丢失：队列溢出、handler 超时/异常、解码失败、sn 空洞、session 重建、停机未排空都会进台账，但不会重放。
- `EntityCache` 只缓存服务器与频道，不是完整数据库；缓存未命中时命令的 `channel`/`guild` 可能为 `null`。
- 会话、调度器、缓存都是进程内状态；重启即丢失，不做持久化。
- Webhook 只提供 JDK `HttpExchange` 适配器，其他框架需自行接 `WebhookHandler.handle`。
- Maven Central 发布链路（NMCP）已配置，0.1.0 为首个发布版本，由 `.github/workflows/release.yml` 在推送 `v*` tag 时发布。
- 六个代码模块都提供 javadoc jar：Kotlin 模块由 Dokka 生成，`kook-java` 由 Javadoc 生成。

---

版本说明：本文面向 `0.1.x`，架构可能调整。
