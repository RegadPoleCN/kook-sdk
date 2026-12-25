# KOOK SDK

Kotlin/JVM 的 KOOK 开放平台 SDK，覆盖 HTTP API、WebSocket 网关、Webhook、事件总线、命令、会话、卡片消息与 Java 互操作。当前版本 `0.1.0`，要求 JDK 21，使用 AGPL-3.0-or-later 许可证。

[文档索引](docs/README.md) · [KDoc API 参考](https://regadpolecn.github.io/kook-sdk/kdoc/) · [快速开始](docs/quickstart.md) · [示例项目](examples/) · [更新日志](CHANGELOG.md)

## 特性

- **完整 HTTP 覆盖**：21 组 `*Api`、102 个端点，统一信封解包、分页、限流与重试。
- **可靠的网关客户端**：状态机、心跳、断线重连、sn 重排与事件丢失记账。
- **两种事件接入**：WebSocket 网关与 Webhook，共用同一套事件模型。
- **框架层能力**：事件总线、命令注册、会话等待、实体缓存、定时任务与 Java 门面。
- **可编译的示例**：Kotlin、Java 与 HTTP-only 示例随仓库构建，文档代码片段参与编译校验。

## 模块

| 模块 | 职责 |
| --- | --- |
| `kook-core` | 领域模型、事件、权限、卡片与 KMarkdown，零 I/O |
| `kook-http` | HTTP 传输、信封、分页、限流、重试与 21 组 API |
| `kook-gateway` | WebSocket 网关、状态机、sn、zlib 与事件队列 |
| `kook-webhook` | Webhook 解压、解密、校验、去重与 JDK 适配器 |
| `kook-framework` | 机器人生命周期、事件总线、命令、会话、缓存、调度 |
| `kook-java` | 面向 Java 的阻塞式门面、Builder、命令与卡片工具 |
| `kook-bom` | 上述模块的版本对齐 BOM |

依赖方向：`core` → `http` → `gateway` → `framework` → `java`；`webhook` 直接依赖 `core`，不进入框架的传递依赖；`bom` 只约束版本。

## 环境要求

- JDK 21（Gradle toolchain 会校验）
- 自带 Gradle 9.8.1 wrapper，无需预装 Gradle
- Windows、macOS、Linux 均可构建
- 可选：在 IDE 中安装 Kotlin 插件以获得补全，不影响命令行构建
- 首次构建需要网络下载依赖

## 安装

SDK 的 0.1.0 版本通过 Maven Central 发布（GradleUp NMCP 聚合上传，流程见[开发指南](docs/development.md#maven-central-发布凭据与签名)）。也可以从源码构建：

```bash
git clone https://github.com/RegadPoleCN/kook-sdk.git kook-sdk
cd kook-sdk
./gradlew build
./gradlew publishToMavenLocal
```

Windows 使用 `gradlew.bat`。发布到本地 Maven 后，在项目中启用 `mavenLocal()` 并引入 BOM：

```kotlin
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation(platform("top.regadpole.kook:kook-bom:0.1.0"))
    implementation("top.regadpole.kook:kook-framework")
}
```

使用 Java 门面时把 `kook-framework` 换成 `kook-java`；只调用 HTTP 时使用 `kook-http`；只接收 Webhook 时使用 `kook-webhook`。完整说明见[安装与构建](docs/installation.md)。

## 快速开始（Kotlin）

```kotlin
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.runBlocking
import top.regadpole.kook.event.TextMessageEvent
import top.regadpole.kook.framework.KookBot

fun main(): Unit = runBlocking {
    val bot = KookBot {
        token = System.getenv("KOOK_TOKEN") ?: error("请设置 KOOK_TOKEN")
        compression = true
    }

    bot.on<TextMessageEvent> { event ->
        println("收到消息: " + event.base.content)
    }

    bot.commands {
        command("ping") {
            description = "延迟检测"
            execute { ctx -> ctx.reply("pong") }
        }
    }

    bot.start()
    Runtime.getRuntime().addShutdownHook(Thread { bot.stop() })
    awaitCancellation()
}
```

Java 版本与运行方式见[快速开始](docs/quickstart.md)。

## 文档

| 分类 | 文档 |
| --- | --- |
| 入门 | [安装与构建](docs/installation.md)、[快速开始](docs/quickstart.md)、[配置](docs/configuration.md) |
| 使用 | [事件与命令](docs/events-and-commands.md)、[消息与卡片](docs/messages-and-cards.md) |
| 接入 | [HTTP API](docs/http-api.md)、[网关与 Webhook](docs/gateway-webhook.md)、[Java 互操作](docs/java.md) |
| 深入 | [架构](docs/architecture.md)、[内部实现](docs/internals.md)、[开发指南](docs/development.md) |
| API 参考 | [KDoc API 参考](https://regadpolecn.github.io/kook-sdk/kdoc/) |

完整索引与阅读路径见[docs/README.md](docs/README.md)。

## 示例与构建

```bash
./gradlew build                         # 编译并运行单元测试
./gradlew -p examples run               # 运行 Kotlin 示例
./gradlew -p examples runJava           # 运行 Java 示例
./gradlew -p examples compileKotlin compileJava
```

运行机器人前设置 `KOOK_TOKEN`；示例源码在 [examples/](examples/)。

## 许可证

[AGPL-3.0-or-later](LICENSE) © 2026 RegadPoleCN
