# 兼容性政策

[返回文档索引](README.md)

本文说明 kook-sdk 的公开 API 在版本升级时的兼容性规则与保障方式。

## 0.1.x 阶段

- patch 版本（如 `0.1.1`）：不删除、不修改已有公开 API，只做兼容性修复与新增。
- minor 版本（如 `0.2.0`）：可以新增公开 API。
- 1.0.0 之前允许不兼容变更：必须写入 [CHANGELOG.md](../CHANGELOG.md) 并提升 minor 版本，不得在 patch 版本中进行。

## 1.0.0 起

1.0.0 起按语义化版本（SemVer）执行：

- 主版本（MAJOR）：允许不兼容的公开 API 变更；
- 次版本（MINOR）：向后兼容地新增公开 API；
- 修订号（PATCH）：向后兼容的缺陷修复。

## 公开 API 的范围

公开 API 指发布制品中的公开类、接口、方法、属性及其签名与行为约定。

## 保障方式

五个 Kotlin 模块（kook-core、kook-http、kook-gateway、kook-webhook、kook-framework）启用了 `explicitApi()` 编译模式，公开声明必须显式标注可见性。项目没有接入 binary-compatibility-validator，也没有 `apiCheck` 或 `apiDump` 自动门禁；兼容性由代码审查与发布流程人工维护，**非自动保证**。升级前请阅读 [CHANGELOG.md](../CHANGELOG.md) 与对应版本的发布说明。
