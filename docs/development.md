# 开发与贡献

本篇说明本仓库的工具链、构建与测试方式、示例、契约维护和发布流程。面向要修改 SDK 或补充文档的贡献者；使用 SDK 请从[安装](installation.md)开始。

[返回文档索引](README.md)

## 工具链

| 工具 | 版本/要求 | 说明 |
| --- | --- | --- |
| JDK | 21 | Gradle toolchain 固定为 21 |
| Gradle | 9.8.1（wrapper） | 不需要全局安装，使用 `./gradlew` |
| Kotlin | 2.5.0 | 由构建脚本提供 |
| Node.js | 20+ | 仅用于 `tools/` 下的代码生成与文档检查脚本，无 npm 依赖 |

首次构建需要联网下载 Gradle 发行版与 Maven 依赖。Gradle 发行版的 SHA-256 已固定在 `gradle/wrapper/gradle-wrapper.properties`。

如果本机 JDK 不在默认位置，用：

```bash
./gradlew build -Porg.gradle.java.installations.paths=/path/to/jdk-21
```

## 仓库结构

```
.
├── build.gradle.kts           # 根构建：版本、发布、签名
├── settings.gradle.kts        # 7 个模块的 include
├── gradle.properties           # group/version/JVM 参数
├── gradle/                     # wrapper
├── kook-core/                  # 零 I/O 模型层
├── kook-http/                  # HTTP 客户端与 21 组 API
├── kook-gateway/               # WebSocket 网关
├── kook-webhook/               # Webhook 处理
├── kook-framework/             # KookBot 编排层
├── kook-java/                  # Java 门面
├── kook-bom/                   # 版本 BOM
├── examples/                   # 独立复合构建的示例
├── contract/                   # 上游契约只读切片
├── tools/                      # 代码生成与文档检查脚本
├── docs/                       # 本套文档
└── README.md
```

各模块的源码布局：

```
kook-xxx/src/main/kotlin/top/regadpole/kook/xxx/
kook-xxx/src/test/kotlin/top/regadpole/kook/xxx/
```

`kook-java` 是例外：源码在 `src/main/java`，没有 Kotlin 源码。

## 构建

常用命令：

```bash
# 全量构建（编译 + 测试 + 打包）
./gradlew build

# 清理后重新构建
./gradlew clean build

# 只构建某个模块
./gradlew :kook-core:build
./gradlew :kook-http:build

# 只编译，不跑测试
./gradlew assemble

# 查看模块依赖
./gradlew :kook-framework:dependencies
```

构建产物：

- 各模块 `build/libs/*.jar`
- 源码包 `*-sources.jar`（六个代码模块）
- 六个代码模块都有 `*-javadoc.jar`（Kotlin 模块由 Dokka 生成）
- `kook-bom` 只有 POM

### 质量报告

`./gradlew check` 运行全部检查并生成质量报告：

- Detekt：各 Kotlin 模块的 `build/reports/detekt/detekt.html` 与 `detekt.xml`。Detekt 只报告问题（`ignoreFailures = true`），不会让 check 失败。
- Kover：六个代码模块的 `build/reports/kover/html/index.html` 与 `report.xml`，只生成覆盖率报告，不设阈值。

依赖验证信息位于 `gradle/verification-metadata.xml`，Gradle 解析依赖时会按其中的 SHA-256 校验。

根构建对七个模块应用 `maven-publish`；Maven Central 发布使用 NMCP，凭据与签名配置见本文「发布」一节。

## 测试

### 默认测试

`./gradlew build` 会运行各模块的单元测试，共 246 个用例：

| 模块 | 用例数 | 重点 |
| --- | --- | --- |
| kook-core | 79 | 模型序列化、事件判别、卡片校验、KMarkdown、权限 |
| kook-http | 44 | 信封解包、异常映射、重试、端点覆盖一致性 |
| kook-gateway | 41 | 握手、sn 重排、zlib、背压、状态机 |
| kook-webhook | 11 | challenge、AES、sn 去重、处理顺序 |
| kook-framework | 56 | 事件总线、命令、会话、缓存、生命周期 |
| kook-java | 15 | Java 门面与 Kotlin 行为一致性 |

只跑某个模块：

```bash
./gradlew :kook-core:test
./gradlew :kook-gateway:test
```

### slowTest

`kook-gateway` 的压力测试默认被排除（`@Tag("slow")`），单独执行：

```bash
./gradlew :kook-gateway:slowTest
```

大约需要 4 分钟，包含 1000 个 1 秒任务 × 4 并发等场景。日常提交不必每次跑，改到调度器/队列/并发相关代码时必须跑。

### integrationTest

`kook-http` 与 `kook-gateway` 有连接真实 KOOK 服务的集成测试：

```bash
export KOOK_TOKEN=你的机器人token
./gradlew :kook-http:integrationTest
./gradlew :kook-gateway:integrationTest
```

未设置 `KOOK_TOKEN` 时这些测试会全部 skip，不会失败。集成测试会消耗真实配额，不要在高频 CI 中运行。

### 契约快照测试

`kook-http` 的 `ContractSnapshotTest` 校验 `contract/MANIFEST.json` 中 22 个文件的 SHA-256。任何对 `contract/` 的修改都必须同步更新 `MANIFEST.json`，否则构建失败。

### 测试分层

| 层 | 位置 | 是否默认运行 |
| --- | --- | --- |
| 单元测试 | 各模块 `src/test` | 是 |
| 契约快照/端点覆盖 | `kook-http/src/test` | 是 |
| 集成测试 | `src/integrationTest` | 否，需 `KOOK_TOKEN` |
| 压力测试 | `kook-gateway` slow 标签 | 否，需 `slowTest` |
| Java 行为一致性 | `kook-java/src/test` | 是 |

## 示例

`examples/` 是**独立复合构建**，通过 `includeBuild("..")` 引用根项目，不会成为根构建的子模块：

```bash
./gradlew -p examples run       # KotlinDemo
./gradlew -p examples runJava   # JavaDemo
./gradlew -p examples compileKotlin compileJava
```

- `KotlinDemo.kt`：Kotlin DSL、事件订阅、命令、卡片。
- `JavaDemo.java`：Java Builder、lambda 事件订阅、命令。
- `Snippets.kt`：文档代码片段的编译校验集合，KDoc 标注对应文档页。

新增文档代码块时，优先把可编译片段放进 `Snippets.kt`，再从那里复制到文档，保证 CI 能发现 API 漂移。

## 契约与代码生成

### contract/ 只读

`contract/` 是上游 `kaiheila/api-docs` 的只读切片（上游 commit 见 `contract/NOTES.md`），**不要手改**。它包含：

- `openapi/kook-openapi.json` / `.yaml`：102 个端点的 OpenAPI 3.1 描述；
- `kook-events.json`：41 个事件；
- `index/ENDPOINTS.md`、`index/EVENTS.md`：人读索引；
- `docs/`：WebSocket、Webhook、限流、OAuth2、对象、卡片、KMarkdown 等参考。

需要更新契约时，应整体替换上游切片并重新计算 `MANIFEST.json`，而不是逐文件修补。

### 生成端点骨架

```bash
node tools/gen-endpoints.mjs
```

脚本读取 `contract/openapi/kook-openapi.json`，按 21 个 tag 检查/生成 `kook-http` 的 `*Api` 骨架，并生成：

- `kook-http/src/test/.../EndpointCoverageTest.kt`
- `kook-http/src/test/.../ApiParityTest.generated.kt`

要求每个 operation 的 `x-address` 以 `/` 开头；缺少实现时以退出码 1 结束并打印 `missing` 列表。

### 生成 Java 门面

```bash
node tools/gen-java.mjs
```

脚本解析 `kook-http` 的 Kotlin `*Api` 源码，生成：

- `kook-java/src/main/java/.../api/`：21 个 Java API 包装（内部走 `Bridge.blocking`）；
- `kook-java/src/main/java/.../request/`：36 个请求 Builder。

输出统计 `apis=`、`methods=`、`builders=`、`apiNames=`。

### 修改生成物的正确方式

| 想改什么 | 改哪里 | 然后 |
| --- | --- | --- |
| 端点签名/路径 | `kook-http` 的 Kotlin `*Api` | 跑 `node tools/gen-java.mjs` 更新 Java 门面 |
| 请求字段 | `kook-http` 的 `ApiBodies.kt` | 跑 `node tools/gen-java.mjs` 更新请求 Builder |
| 契约本身 | `contract/`（整体替换） | 更新 `MANIFEST.json`，跑 `node tools/gen-endpoints.mjs` |
| 生成测试 | 不要手改 | 由 `gen-endpoints` 重新生成 |

`EndpointCoverageTest.kt`、`ApiParityTest.generated.kt` 和 `kook-java` 的 API/请求类都是生成物，手改会在下一次生成时被覆盖。

## 发布

### 发布到本地 Maven

```bash
./gradlew publishToMavenLocal
```

产物进入 `~/.m2/repository/top/regadpole/kook/`，坐标 `top.regadpole.kook:<module>:0.1.0`。

### 发布到暂存目录

```bash
./gradlew publishAllPublicationsToStagingRepository
```

产物进入各模块的 `build/staging-repo/`，便于检查 POM、sources jar、javadoc jar 与签名文件。

### Maven Central 发布凭据与签名

Maven Central 发布使用 GradleUp NMCP 聚合上传：

```bash
./gradlew publishAggregationToCentralPortal
```

上传前必须在 Gradle property 中配置下面四项。缺任意一项时，发布任务会在执行前失败并列出缺少的属性名（不会显示任何值）：

| Gradle property | 用途 | CI 的 GitHub Environment secret |
| --- | --- | --- |
| `signingKey` | GPG ASCII-armored 私钥 | `SIGNING_KEY` |
| `signingPassword` | GPG 口令 | `SIGNING_PASSWORD` |
| `mavenCentralUsername` | Central Portal User Token 用户名 | `MAVEN_CENTRAL_USERNAME` |
| `mavenCentralPassword` | Central Portal User Token 密码 | `MAVEN_CENTRAL_PASSWORD` |

本地：把这四个键写入用户级 `%USERPROFILE%\.gradle\gradle.properties`（仓库外，不会被 Git 跟踪）。`signingKey` 要写成单行，换行用字面 `\n` 转义。CI：只在 GitHub 的 `release` environment 配置上表四个 secret，并映射成 `ORG_GRADLE_PROJECT_signingKey` 等同名环境变量。

可查看配置状态（只报「已配置/未配置」，不显示值）：

```bash
./gradlew checkPublishingCredentials
```

不要把任何值写进项目内 `gradle.properties`、`local.properties`，也不要用 `-P` 在命令行上传。普通 `./gradlew build` 不需要这些属性。

### 0.1.0 发布说明

最小发布清单：测试 → staging → Portal → tag。

1. **测试**：在干净工作区运行 `./gradlew clean build`，确认 246 个测试全部通过；运行 `./gradlew checkDocs`。
2. **staging**：运行 `./gradlew publishAllPublicationsToStagingRepository`，确认六个代码模块各有 jar、sources、javadoc，`kook-bom` 只有 POM；配置签名凭据后每个制品还应有 `.asc`。
3. **Portal**：确认 GitHub `release` environment 的四个 secret 已按上表配置。在 release commit 上创建并推送 `v0.1.0` tag 后，`.github/workflows/release.yml` 会运行 `./gradlew clean build`、`./gradlew publishAggregationToCentralPortal` 上传 Maven Central，并用 `CHANGELOG.md` 创建 GitHub Release。本地配置好凭据时也可手动运行 `./gradlew publishAggregationToCentralPortal`。
4. **tag**：`git tag -a v0.1.0 -m "kook-sdk 0.1.0"`，然后 `git push origin v0.1.0`。确认 workflow 成功、Central Portal 的 deployment 通过校验、GitHub Release notes 与 `CHANGELOG.md` 一致；tag 后不再修改已发布提交。

### 当前状态

- 当前版本为 `0.1.0`（首个公开版本，2026-12-25，见 [CHANGELOG](../CHANGELOG.md)）。
- 发布配置（POM、sources、javadoc、签名、staging、NMCP Central Portal）已就绪；由 `v*` tag 触发的 `.github/workflows/release.yml` 执行发布。
- GitHub Actions 运行跨平台 CI（`.github/workflows/ci.yml`，Ubuntu / Windows / macOS）并每晚运行 `:kook-gateway:slowTest`（`.github/workflows/nightly.yml`）；推送 `v*` tag 时运行 Release 工作流。提交前仍可在本地运行同一套检查。
- 推送 `main` 或手动触发 `.github/workflows/kdoc.yml` 时，构建并部署独立 KDoc 站点（需在仓库 Settings → Pages 将 Source 设为 GitHub Actions）。

## 文档维护

- 文档共 13 篇，入口是 `docs/README.md`；新增页面必须同时更新索引与阅读路径。
- 配置默认值只在 `docs/configuration.md` 维护，其他页面引用而不复制。
- 站内链接使用相对路径；引用契约统一写 `../contract/...`。
- 代码块必须可编译或来自 `examples/Snippets.kt`。
- 文档生成使用 Dokka：发布制品中的 Kotlin 模块 `*-javadoc.jar`，以及 `./gradlew kdocSite` 生成的独立 KDoc 站点（`build/kdoc-site/`，用 `./gradlew checkKdoc` 校验）；不做英文版。
- `examples/Snippets.kt` 的 KDoc 标注必须与文档页名一致。

## 提交前检查清单

```bash
# 1. 全量构建与测试
./gradlew clean build

# 2. 示例编译（复合构建，不包含在根 build 中）
./gradlew -p examples compileKotlin compileJava

# 3. 契约零改动
git diff -- contract

# 4. 文档链接与锚点检查
./gradlew checkDocs

# 5. 可选：压力测试
./gradlew :kook-gateway:slowTest
```

预期结果：

- 构建成功，无测试失败；
- `git diff -- contract` 无输出；
- 示例编译通过；
- 文档改动时，链接与锚点全部可解析。

## 常见问题

### Gradle 找不到 JDK 21

用 `-Porg.gradle.java.installations.paths` 指向 JDK 21，或设置 `JAVA_HOME`。

### integrationTest 全部 skipped

未设置 `KOOK_TOKEN`。这是预期行为，不是失败。

### slowTest 很慢

它本来就是压力测试，约 4 分钟；不建议放进日常循环。

### 生成脚本报 missing

说明契约里有端点尚未在 Kotlin `*Api` 中实现。按输出的 operationId 补齐实现，或确认该端点是否应排除。

### 文档代码块编译失败

把片段移入 `examples/Snippets.kt` 并修正，再同步回文档。不要在文档里保留无法编译的伪代码。

---

版本说明：本文面向 `0.1.x`，构建流程可能调整。
