// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.transport

/** HTTP 方法。KOOK 只用到 GET 与 POST。 */
public enum class KookHttpMethod { GET, POST }

/** 请求体的三种形态。 */
public sealed interface KookRequestBody {

    /** JSON 体。字节已经在编码阶段确定，传输层不再碰序列化。 */
    public class Json(public val bytes: ByteArray) : KookRequestBody {
        public val contentType: String get() = "application/json; charset=utf-8"
    }

    /** multipart/form-data。只有 asset-create 与 guild-emoji-create 用。 */
    public class Multipart(public val parts: List<KookPart>) : KookRequestBody

    /** 原样二进制。 */
    public class Binary(public val bytes: ByteArray, public val contentType: String) : KookRequestBody
}

/** multipart 的一个分段。[fileName] 非空时按文件段处理。 */
public class KookPart(
    public val name: String,
    public val bytes: ByteArray,
    public val fileName: String? = null,
    public val contentType: String = "application/octet-stream",
)

/** 鉴权方式。OAuth2 的 /token 端点必须用 [NONE]。 */
public enum class KookAuth { BOT, NONE }

/** 一次 HTTP 调用的完整描述，与具体传输实现无关。 */
public class KookRequest(
    public val method: KookHttpMethod,
    /** 以 / 开头的完整路径，例如 /api/v3/message/create。 */
    public val path: String,
    public val query: List<Pair<String, String>> = emptyList(),
    public val headers: Map<String, String> = emptyMap(),
    public val body: KookRequestBody? = null,
    public val auth: KookAuth = KookAuth.BOT,
    /** 用于日志与错误信息的可读名称，通常是 operationId。 */
    public val operation: String = "",
)

/** 传输层的原始响应。信封解包不在这里做。 */
public class KookRawResponse(
    public val status: Int,
    public val headers: Map<String, List<String>>,
    public val body: ByteArray,
    public val contentType: String?,
) {
    public fun header(name: String): String? =
        headers.entries.firstOrNull { it.key.equals(name, ignoreCase = true) }?.value?.firstOrNull()

    public fun text(): String = body.toString(Charsets.UTF_8)
}

/**
 * 传输层抽象。
 *
 * 抽出来是为了对冲：默认实现是 OkHttp，日后要换 Ktor 或 JDK HttpClient
 * 只需要再提供一个实现，上层一行不用改。
 */
public interface KookHttpTransport {
    public suspend fun execute(request: KookRequest): KookRawResponse

    /** 释放底层资源。可重复调用。 */
    public fun close() {}
}
