# 安装与构建

本文说明如何从源码构建 KOOK SDK、运行示例，以及把构建产物发布到本地 Maven 仓库或 Maven Central。

[返回文档索引](README.md)

## 环境要求

| 项目 | 要求 |
| --- | --- |
| JDK | 21 |
| 构建工具 | 仓库自带的 Gradle 9.8.1 wrapper |
| 操作系统 | Windows、macOS、Linux |
| 网络 | 首次构建需要下载 Gradle 依赖 |

不需要预先安装 Gradle。执行 `./gradlew`（Windows 为 `gradlew.bat`）即可使用仓库内的 wrapper。Gradle 会通过 Java toolchain 检查 JDK 21；如果当前 `JAVA_HOME` 指向其他版本，可以在命令前显式指定：

```bash
JAVA_HOME=/path/to/jdk-21 ./gradlew build
```

如果机器上安装了多个 JDK，也可以让 Gradle 在指定目录中查找：

```bash
./gradlew build -Porg.gradle.java.installations.paths=/path/to/jdk-21
```

## 获取源码

```bash
git clone https://github.com/RegadPoleCN/kook-sdk.git kook-sdk
cd kook-sdk
```

仓库包含 7 个模块：

| 模块 | 说明 |
| --- | --- |
| `kook-core` | 领域模型、事件、权限、卡片、KMarkdown，零 I/O |
| `kook-http` | HTTP 传输、信封、分页、限流、重试、21 组 API |
| `kook-gateway` | WebSocket 网关、状态机、sn、zlib、事件队列 |
| `kook-webhook` | Webhook 解压、解密、校验、去重与 JDK 适配器 |
| `kook-framework` | 机器人生命周期、事件总线、命令、会话、缓存、调度 |
| `kook-java` | Java 阻塞式门面与 Builder |
| `kook-bom` | 版本对齐 BOM |

## 构建

编译所有模块并运行单元测试：

```bash
./gradlew build
```

只编译、不测试：

```bash
./gradlew assemble
```

清理构建产物：

```bash
./gradlew clean
```

构建产物位于各模块的 `build/libs/` 目录。若只想验证某个模块：

```bash
./gradlew :kook-core:build
./gradlew :kook-http:build
./gradlew :kook-framework:build
```

### 构建示例

`examples` 是通过复合构建引用根项目的独立工程，依赖 `kook-framework`、`kook-java` 与 `kook-webhook`：

```bash
./gradlew -p examples compileKotlin compileJava
./gradlew -p examples run       # Kotlin 示例
./gradlew -p examples runJava   # Java 示例
```

`run` 与 `runJava` 需要设置环境变量 `KOOK_TOKEN`。示例源码见 [examples/](../examples/)。

## 发布到本地 Maven

在仓库根目录执行：

```bash
./gradlew publishToMavenLocal
```

该任务会把六个库模块与 `kook-bom` 安装到本机的 Maven 本地仓库（通常是 `~/.m2/repository`）。版本号为 `0.1.0`。

发布后可以检查坐标是否存在：

```bash
ls ~/.m2/repository/top/regadpole/kook/
```

如果只需要发布某一个模块，可以使用对应的子项目任务：

```bash
./gradlew :kook-framework:publishToMavenLocal
```

发布到暂存目录（不写入本地 Maven 仓库）：

```bash
./gradlew publishAllPublicationsToStagingRepository
```

产物位于各模块的 `build/staging-repo/`。Maven Central 发布使用 GradleUp NMCP 聚合上传：`./gradlew publishAggregationToCentralPortal`；签名与 Central Portal 凭据使用四种 Gradle property，说明见[开发指南](development.md#maven-central-发布凭据与签名)。本地开发通常不需要这些凭据。

## 在 Gradle 项目中使用

### Kotlin DSL

从 Maven Central 使用 `0.1.0` 时，在 `settings.gradle.kts` 或根项目的仓库配置中加入 `mavenCentral()`；使用本地构建的产物时再加入 `mavenLocal()`：

```kotlin
repositories {
    mavenLocal()
    mavenCentral()
}
```

然后引入 BOM 和所需模块：

```kotlin
dependencies {
    implementation(platform("top.regadpole.kook:kook-bom:0.1.0"))
    implementation("top.regadpole.kook:kook-framework")
}
```

BOM 只负责版本对齐，不会自动引入任何模块。使用 Java 门面时改引 `kook-java`：

```kotlin
dependencies {
    implementation(platform("top.regadpole.kook:kook-bom:0.1.0"))
    implementation("top.regadpole.kook:kook-java")
}
```

### Groovy DSL

```groovy
dependencies {
    implementation platform('top.regadpole.kook:kook-bom:0.1.0')
    implementation 'top.regadpole.kook:kook-framework'
}
```

### Maven

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>top.regadpole.kook</groupId>
      <artifactId>kook-bom</artifactId>
      <version>0.1.0</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>
    <groupId>top.regadpole.kook</groupId>
    <artifactId>kook-framework</artifactId>
  </dependency>
</dependencies>
```

Maven 项目同样需要让本地仓库可见；默认的 `~/.m2/repository` 会被自动读取。

## 选择模块

| 使用场景 | 推荐依赖 |
| --- | --- |
| 完整机器人（网关 + 事件 + 命令） | `kook-framework` |
| Java 应用 | `kook-java` |
| 只调用 HTTP API | `kook-http` |
| 只实现 Webhook 接收端 | `kook-webhook` |
| 只使用模型、卡片、KMarkdown | `kook-core` |
| 需要单独控制网关 | `kook-gateway` + `kook-http` |

`kook-framework` 会通过 `api` 依赖传递 `kook-gateway`、`kook-http` 与 `kook-core`。`kook-webhook` 是独立分支，不会因为引入框架而自动出现；需要 Webhook 时显式添加。

## JDK toolchain

所有模块统一使用 Java 21 toolchain。若 CI 机器没有把 JDK 21 设为默认版本，可以选择：

- 设置 `JAVA_HOME` 指向 JDK 21；
- 用 `-Porg.gradle.java.installations.paths` 提供 JDK 安装目录；
- 在 CI 中先安装 JDK 21，再运行 wrapper。

Gradle 不会自动下载 JDK；toolchain 找不到匹配版本时会直接失败并列出已探测的安装。

## 常见问题

### `Unsupported class file major version`

说明 Gradle 使用了过低或过高的 JDK 启动。确认 `java -version` 为 21，或通过 `JAVA_HOME` 指定 JDK 21。

### 依赖解析失败

首次构建需要访问 Maven Central。检查网络、代理与仓库镜像配置；企业环境可以在 `init.gradle.kts` 中配置镜像。

### `publishToMavenLocal` 后其他项目找不到依赖

确认目标项目仓库列表包含对应仓库（Maven Central 或 `mavenLocal()`），并确认版本号是 `0.1.0`。如果仍解析到旧文件，可使用 `--refresh-dependencies` 刷新依赖缓存。

### 示例启动时报“请先设置环境变量 KOOK_TOKEN”

示例不会内置 Token。先在 KOOK 开发者后台创建机器人并取得 Token，再设置环境变量后重新运行。

## 下一步

- 第一次使用：阅读[快速开始](quickstart.md)。
- 需要调整行为：阅读[配置](configuration.md)。
- 只调用 HTTP：阅读[HTTP API](http-api.md)。

---

面向 `0.1.x`。兼容性规则见[兼容性政策](compatibility.md)。
