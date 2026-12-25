// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.encodeToString
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.http.transport.KookAuth
import top.regadpole.kook.http.transport.KookHttpMethod
import top.regadpole.kook.http.transport.KookRequestBody
import top.regadpole.kook.http.transport.KookRequest

/**
 * 端点层的公共装配逻辑。
 *
 * 这里只做三件事：拼 [KookRequest]、把请求对象编成 JSON body、把查询对象编成 query 串。
 * 鉴权头、前缀、限流、信封解包全部在 [KookHttp] 里，端点层不碰。
 */

/** GET 请求。路径是契约里的相对路径（不含 `/api/v3`，由 [KookHttp] 补）。 */
internal fun KookHttp.get(
    path: String,
    operation: String,
    query: List<Pair<String, String>> = emptyList(),
): KookRequest = KookRequest(
    method = KookHttpMethod.GET,
    path = path,
    query = query,
    operation = operation,
)

/** POST 请求。`body` 为 null 时发空 body（KOOK 有 4 个无参 POST）。 */
internal fun KookHttp.post(
    path: String,
    operation: String,
    body: KookRequestBody? = null,
): KookRequest = KookRequest(
    method = KookHttpMethod.POST,
    path = path,
    body = body,
    operation = operation,
)

/** 不带 Bot 头的请求。目前只有 OAuth2 的 `POST /token` 用。 */
internal fun KookHttp.postAnonymous(
    path: String,
    operation: String,
    body: KookRequestBody? = null,
): KookRequest = KookRequest(
    method = KookHttpMethod.POST,
    path = path,
    body = body,
    auth = KookAuth.NONE,
    operation = operation,
)

/** 把请求对象序列化成 JSON body。 */
internal inline fun <reified T> Json.bodyOf(value: T): KookRequestBody =
    KookRequestBody.Json(encodeToString(value).toByteArray(Charsets.UTF_8))

/**
 * 把查询对象序列化成 query 参数表。
 *
 * 走 JSON 中转而不是反射，是为了让 `@SerialName` 与 `explicitNulls = false` 的语义
 * 在 body 与 query 两条路径上完全一致：值为 null 的字段自动消失，等于「不传这个参数」。
 */
internal inline fun <reified T> Json.queryOf(value: T): List<Pair<String, String>> {
    val element = encodeToJsonElement(value)
    if (element !is JsonObject) return emptyList()
    return element.entries.mapNotNull { (key, value) ->
        when (value) {
            is JsonNull -> null
            is JsonPrimitive -> key to value.content
            else -> key to value.toString()
        }
    }
}
