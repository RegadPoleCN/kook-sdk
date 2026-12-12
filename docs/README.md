# KOOK SDK 文档

本文档面向 `0.1.x`，API 可能仍有调整。SDK 是 Kotlin/JVM 的 KOOK 开放平台客户端，覆盖 HTTP API、WebSocket 网关、Webhook、事件总线、命令、会话、卡片消息与 Java 互操作。

[返回项目 README](../README.md)

## 文档地图

| 文档 | 说明 |
| --- | --- |
| [安装与构建](installation.md) | 从源码构建、发布到本地 Maven、选择模块与 BOM |
| [快速开始](quickstart.md) | 创建机器人、获取 Token、发送第一条消息 |
| [配置](configuration.md) | `KookBotConfig` 全字段、默认值与校验规则 |
| [事件与命令](events-and-commands.md) | 生命周期、事件总线、EventJournal、命令与会话 |
| [消息与卡片](messages-and-cards.md) | 发送/回复/更新消息、卡片 DSL、KMarkdown |
| [HTTP API](http-api.md) | `KookClient`、21 组 API、分页、异常、限流 |
| [网关与 Webhook](gateway-webhook.md) | 两种事件接入方式、网关配置、Webhook 处理 |
| [Java 互操作](java.md) | `kook-java` 门面、Builder、命令与卡片 |
| [架构](architecture.md) | 模块职责、分层、生命周期、并发模型 |
| [内部实现](internals.md) | 网关状态机、sn、zlib、Webhook 协议、背压 |
| [开发指南](development.md) | 构建、测试、示例、契约与发布流程 |

## 按任务阅读

### 第一次使用 SDK

1. [安装与构建](installation.md)
2. [快速开始](quickstart.md)
3. [配置](configuration.md)
4. [事件与命令](events-and-commands.md)

### 只调用 HTTP API

1. [安装与构建](installation.md)
2. [HTTP API](http-api.md)

### 接入网关或 Webhook

1. [安装与构建](installation.md)
2. [网关与 Webhook](gateway-webhook.md)
3. [配置](configuration.md)（按需）

### 使用 Java

1. [安装与构建](installation.md)
2. [快速开始](quickstart.md) 的 Java 一节
3. [Java 互操作](java.md)

### 参与开发

1. [架构](architecture.md)
2. [内部实现](internals.md)
3. [开发指南](development.md)

## 权威来源

- 仓库内的 `contract/` 是 KOOK 开放平台接口与事件的只读契约切片，不随本文档重复维护。
- 端点速查表：[contract/index/ENDPOINTS.md](../contract/index/ENDPOINTS.md)。
- 事件速查表：[contract/index/EVENTS.md](../contract/index/EVENTS.md)。
- 契约使用说明与已知差异：[contract/NOTES.md](../contract/NOTES.md)。
- 本文档描述 SDK 的公开用法；当文档与实现不一致时，以源码 KDoc 和契约文件为准，并欢迎提交 issue。

## 文档约定

- 正文使用中文，类名、方法名、配置键、路径保持英文原文。
- 代码块来自 `examples/` 中参与编译的示例，或来自 `examples/src/main/kotlin/demo/Snippets.kt` 的编译校验片段。
- 配置默认值只在[配置](configuration.md)中维护，其他页面链接到该页。
- 所有页面都可以从本页到达；页面顶部提供返回本页的链接。
- 版本说明统一为：面向 `0.1.x`，API 可能调整。

## 版本与兼容性

当前版本为 `0.1.0-SNAPSHOT`，尚未发布到 Maven Central。安装方式见[安装与构建](installation.md)。SDK 要求 JDK 21，使用 Gradle 9.8.1 的 wrapper 构建。

`0.1.x` 期间，公开 API 可能根据 KOOK 平台契约调整；升级前请阅读仓库提交记录与 `contract/NOTES.md` 中的差异说明。

## 获取帮助

- 先查对应页面的“常见问题”或“排障”小节。
- HTTP 返回码与限流问题见[HTTP API](http-api.md)。
- 网关断线与事件丢失见[网关与 Webhook](gateway-webhook.md)和[内部实现](internals.md)。
- 构建失败与测试问题见[开发指南](development.md)。
