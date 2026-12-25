# Changelog

该文件记录 kook-sdk 的所有重要变更。

格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循 [语义化版本](https://semver.org/lang/zh-CN/)；0.1.x 阶段的兼容性约定见 [docs/compatibility.md](docs/compatibility.md)。

## [Unreleased]

### Added

- 独立 KDoc API 参考站点（<https://regadpolecn.github.io/kook-sdk/kdoc/>），由 GitHub Actions 构建并部署到 GitHub Pages，覆盖 5 个 Kotlin 模块。

## [0.1.0] - 2026-12-25

### Added

- 首个公开版本：Kotlin/JVM 的 KOOK 开放平台 SDK。
- `kook-core`：领域模型、事件、权限、卡片与 KMarkdown。
- `kook-http`：HTTP 传输、信封、分页、限流、重试与 21 组 `*Api`（102 个端点）。
- `kook-gateway`：WebSocket 网关、状态机、心跳、断线重连、sn 重排与 zlib。
- `kook-webhook`：Webhook 解压、解密、校验、去重与 JDK `HttpExchange` 适配器。
- `kook-framework`：事件总线、命令注册、会话等待、实体缓存、调度与机器人生命周期。
- `kook-java`：面向 Java 的阻塞式门面、Builder、命令与卡片工具。
- `kook-bom`：六个库模块的版本对齐。
- 完整文档（13 篇）、可编译的 Kotlin / Java / HTTP 示例，以及 Maven Central 发布配置。

[Unreleased]: https://github.com/RegadPoleCN/kook-sdk/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/RegadPoleCN/kook-sdk/releases/tag/v0.1.0
