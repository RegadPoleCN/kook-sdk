# 参与贡献

感谢你愿意改进 KOOK SDK。本文件说明如何报告问题、提交代码与改进文档。构建、测试和发布的技术细节见[开发指南](docs/development.md)。

## 开始之前

- 需要 JDK 21。Gradle 9.8.1 由仓库的 wrapper 提供，不需要单独安装。
- Node.js 20+ 仅用于 `tools/` 下的代码生成脚本，不参与 SDK 运行时。
- 提问前先搜索已有的 issue；报告缺陷时请使用仓库的 issue 模板并填写完整。

## 报告问题与提出建议

- Bug 报告：说明使用的模块与版本、JDK 和操作系统、最小复现步骤、实际行为与预期行为，并附上完整堆栈或日志。
- 功能建议：说明使用场景和期望的 API 形态；如果涉及公开 API 变更，请先阅读[版本与兼容性说明](docs/README.md#版本与兼容性)。
- 文档问题：指明页面与小节。文档链接可用 `./gradlew checkDocs` 检查。

## 开发流程

1. 在 GitHub 上 fork 本仓库并克隆你的 fork。
2. 从 `main` 创建主题分支，例如 `fix/webhook-retry` 或 `docs/installation-clarity`。一个分支只处理一件事。
3. 修改代码、测试或文档。新增或变更的公开行为需要测试；修 bug 时先写一个能复现的测试。
4. 在本地完成下面的检查，然后提交 pull request 并填写模板。

```bash
# 全量构建（编译 + 测试 + 打包），提交前必须通过
./gradlew clean build

# 独立的示例复合构建：编译 Kotlin 与 Java 示例
./gradlew -p examples compileKotlin compileJava

# 文档链接检查（改了 README 或 docs/ 时）
./gradlew checkDocs
```

在 Windows 上把 `./gradlew` 换成 `gradlew.bat`。只跑一个模块用 `./gradlew :kook-core:test` 之类的命令。默认测试与分层测试的说明见[开发指南的测试一节](docs/development.md)，提交前检查清单见[提交前检查清单](docs/development.md#提交前检查清单)。

修改调度器、队列或并发相关代码时，请另外运行约 4 分钟的慢速压力测试：

```bash
./gradlew :kook-gateway:slowTest
```

`kook-http` 与 `kook-gateway` 的 `integrationTest` 需要 `KOOK_TOKEN`，未设置时自动跳过；不要把它加入日常循环。

## 提交规范

- 提交信息使用 Conventional Commits 风格：`feat:`、`fix:`、`docs:`、`build:`、`ci:`、`refactor:`、`test:`、`chore:`。标题说明改了什么，正文说明为什么。
- 一个提交只做一件事；不要混入格式化无关内容，不要把 `build/`、IDE 配置或本地凭据提交进仓库。
- 提交前用 `git diff --check` 检查空白；文档改动请保证新增相对链接和锚点可解析。
- 公开 API 的兼容性规则见[版本与兼容性说明](docs/README.md#版本与兼容性)。Kotlin 模块启用了 explicit API 模式，新增公开声明必须显式写出可见性与返回类型。

## 契约与生成代码

`contract/` 是上游接口与事件的只读契约切片，不要直接修改；其校验与生成流程见[契约只读](docs/development.md#contract-只读)。`kook-http` 的端点列表和 Java 门面由脚本生成，修改生成物的正确方式见[修改生成物的正确方式](docs/development.md#修改生成物的正确方式)。

## 行为准则

参与本项目即表示你同意遵守[行为准则](CODE_OF_CONDUCT.md)。举报渠道见该文件。

## 许可证

提交贡献表示你同意按 [AGPL-3.0-or-later](LICENSE) 许可发布这些贡献。
