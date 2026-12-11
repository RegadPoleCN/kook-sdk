package top.regadpole.kook.serialization

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * KOOK 的通用响应信封：`{ code: 0, message: "操作成功", data: {...} }`。
 *
 * `data` 保持为 [JsonElement]：102 个端点里它可能是 object（88）、array（11）、
 * boolean（1）或者干脆缺失（2）。先解成 JsonElement 再按端点声明的类型二次解析，
 * 是唯一不需要为每个端点写一个信封类型的做法。
 *
 * 公开是因为 `kook-http` 与 `kook-webhook` 都要用它解包；但**用户不应该直接用**，
 * 端点层已经把信封吃掉了。
 */
@Serializable
public data class RawEnvelope(
    @Serializable(with = FlexibleIntSerializer::class)
    public val code: Int = -1,
    public val message: String = "",
    public val data: JsonElement? = null,
)
