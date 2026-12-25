// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import top.regadpole.kook.serialization.FlexibleIntSerializer

/**
 * KOOK 的通用响应信封：`{ code: 0, message: "操作成功", data: {...} }`。
 *
 * 这是 HTTP 层内部类型，不对外暴露：`data` 保持为 [JsonElement]，由 [KookHttp]
 * 按端点声明的类型二次解析。
 */
@Serializable
internal data class RawEnvelope(
    @Serializable(with = FlexibleIntSerializer::class)
    public val code: Int = -1,
    public val message: String = "",
    public val data: JsonElement? = null,
)