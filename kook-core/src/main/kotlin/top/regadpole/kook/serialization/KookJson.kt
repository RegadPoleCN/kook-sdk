// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.serialization

import kotlinx.serialization.json.Json

/**
 * SDK 内部唯一的 [Json] 实例。
 *
 * 每个选项都是针对契约的实测脏数据选的，改之前先看注释：
 * - [Json.ignoreUnknownKeys] = true：服务端经常加字段，不忽略会直接炸。
 * - [Json.explicitNulls] = false：写请求时不要输出 `"field": null`，KOOK 会把 null 当成"清空该字段"。
 * - [Json.encodeDefaults] = false：同上，缺省字段不该出现在请求体里。
 * - [Json.isLenient] = **false**：只放宽语法不放宽类型，救不了 `"id": 123` 塞进 String，
 *   却会让 `{code: 0}`（键无引号）这类非法 JSON 悄悄通过，掩盖真实的服务端问题。
 * - [Json.coerceInputValues] = true：让带默认值的非空字段在收到 `null` 时退回默认值。
 */
public val KookJson: Json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = false
    isLenient = false
    coerceInputValues = true
}

/**
 * 用于「只解析不生成」的场景（事件、响应体）。
 *
 * 与 [KookJson] 完全一致，单独暴露是为了让调用方在只读路径上表达意图，
 * 同时给未来可能的差异化配置留一个名字。
 */
public val KookJsonReadOnly: Json = KookJson
