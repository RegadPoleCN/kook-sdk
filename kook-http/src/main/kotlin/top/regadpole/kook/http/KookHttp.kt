package top.regadpole.kook.http

import kotlinx.coroutines.delay
import kotlinx.serialization.serializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import top.regadpole.kook.KookApiException
import top.regadpole.kook.KookConfigurationException
import top.regadpole.kook.KookHttpException
import top.regadpole.kook.KookNetworkException
import top.regadpole.kook.KookSerializationException
import top.regadpole.kook.http.ratelimit.NoopRateLimiter
import top.regadpole.kook.http.ratelimit.RateLimitHeaders
import top.regadpole.kook.http.ratelimit.RateLimiter
import top.regadpole.kook.http.transport.KookAuth
import top.regadpole.kook.http.transport.KookHttpMethod
import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.KookRawResponse
import top.regadpole.kook.http.transport.KookRequest
import top.regadpole.kook.http.transport.KookRequestBody
import top.regadpole.kook.serialization.KookJson
import top.regadpole.kook.serialization.RawEnvelope
import kotlin.coroutines.cancellation.CancellationException

/**
 * HTTP 层的门面：负责鉴权头、限流、重试、信封解包与异常映射。
 *
 * 端点层（各个 *Api）只调用这里，不直接接触 [KookHttpTransport]。
 *
 * 关于信封：KOOK 的响应永远是 `{code, message, data}`，但 `data` 有七种形态
 * （对象有字段 / 空对象 / 空数组 / 带 items 的数组 / 布尔 / 缺失 / 二进制）。
 * 所以解包只在这里做一次，用 [JsonElement] 中转，再按调用方要求二次解析。
 */
public class KookHttp(
    public val transport: KookHttpTransport,
    /**
     * Bot token。仅供鉴权头与网关拼 URL 使用，禁止写入日志、异常 message 或调试输出。
     */
    public val token: String,
    public val rateLimiter: RateLimiter = NoopRateLimiter,
    public val json: Json = KookJson,
    /** 429 的最大重试次数。默认 [MAX_RETRY]。 */
    public val maxRetries: Int = MAX_RETRY,
    /**
     * 每个请求默认带的 `Accept-Language`。
     *
     * DESIGN 13 的 v5 决策：固定 `zh-cn`，因为 KOOK 的错误 message 只有中文版
     * 是完整的，英文版缺字段。需要别的语言时在这里改。
     */
    public val acceptLanguage: String = DEFAULT_LANGUAGE,
) {

    public companion object {
        /** KOOK 的 API 版本前缀。路径在契约里不带它，由这里补。 */
        public const val API_PREFIX: String = "/api/v3"

        /** 429 的最大重试次数。超过就放弃，避免把 bot 送进封禁名单。 */
        public const val MAX_RETRY: Int = 3

        /** 服务端没给 Reset 时的兜底等待秒数。 */
        private const val DEFAULT_RESET_SECONDS: Int = 5

        /** 默认的 Accept-Language。 */
        public const val DEFAULT_LANGUAGE: String = "zh-cn"
    }

    /**
     * 执行一次调用并返回原始响应（不做信封解包）。
     *
     * 二进制端点（`/badge/guild`）与 OAuth2 的 `/token` 走这条路径。
     */
    public suspend fun execute(request: KookRequest): KookRawResponse {
        val prepared = withAuth(request)
        var attempt = 0
        while (true) {
            rateLimiter.acquire(bucketOf(prepared), isTemporary(prepared))
            val response = try {
                transport.execute(prepared)
            } catch (e: CancellationException) {
                throw e
            } catch (e: KookNetworkException) {
                throw e
            } catch (e: Exception) {
                throw KookNetworkException("请求 " + prepared.operation + " 失败：" + e.message, e)
            }
            rateLimiter.observe(RateLimitHeaders.parse(response.headers))

            if (response.status != 429) {
                ensureHttpOk(prepared, response)
                return response
            }
            attempt++
            val reset = RateLimitHeaders.parse(response.headers).reset
            val waitSeconds = if (reset > 0) reset else DEFAULT_RESET_SECONDS
            if (attempt > maxRetries || !rateLimiter.onTooManyRequests(waitSeconds)) {
                throw KookHttpException(
                    statusCode = 429,
                    url = prepared.path,
                    responseBody = response.text(),
                )
            }
            delay(waitSeconds.toLong() * 1000L + jitterMillis(attempt))
        }
    }

    /**
     * 执行一次调用并把 `data` 解析成 [T]。
     *
     * `data` 缺失或为 null 时抛 [KookSerializationException]——调用方既然要 T，
     * 就说明它期待有内容；空返回请改用 [requestUnit]。
     */
    public suspend fun <T> request(request: KookRequest, deserializer: kotlinx.serialization.DeserializationStrategy<T>): T {
        val data = executeForData(request)
        if (data == null || data is kotlinx.serialization.json.JsonNull) {
            throw KookSerializationException(
                "端点 " + request.operation + " 没有返回 data，但调用方期待 " + deserializer.descriptor.serialName
            )
        }
        return try {
            json.decodeFromJsonElement(deserializer, data)
        } catch (e: Exception) {
            throw KookSerializationException(
                "解析 " + request.operation + " 的 data 失败：" + e.message, e
            )
        }
    }

    /**
     * 执行一次调用并把 `data` 解析成 [T]，类型由 reified 参数推断。
     *
     * Kotlin 调用方优先用这个重载；需要自定义 serializer 或从 Java 调用时用
     * [request] 的显式 deserializer 重载。
     */
    public suspend inline fun <reified T> request(request: KookRequest): T =
        request(request, serializer<T>())

    /**
     * 执行一次调用，只校验 `code == 0`，忽略 `data`。
     *
     * 40 个写操作返回 `{}` 或 `[]`，把它们当错误会让一半写接口报假异常。
     */
    public suspend fun requestUnit(request: KookRequest) {
        executeForData(request)
    }

    /**
     * 把 `data` 当作分页信封解析：`{items, meta, sort}`。
     *
     * 有 5 个端点（blacklist-list、game、guild-boost-history、template-list、voice-list）
     * 返回这个形状却没有 page 参数——它们仍走这里，只是调用方无法翻页。
     */
    public suspend fun <T> requestPage(
        request: KookRequest,
        itemSerializer: kotlinx.serialization.KSerializer<T>,
    ): top.regadpole.kook.model.KookPage<T> =
        request(request, top.regadpole.kook.model.KookPage.serializer(itemSerializer))

    /**
     * 把 `data.items` 当作数组解析。
     *
     * message-list、direct-message-list、thread-list 的 `data` 只有 `items`，
     * 没有 meta 与 sort；用 KookPage 解析会得到全默认的 meta，不如直接给 List。
     */
    public suspend fun <T> requestItems(
        request: KookRequest,
        itemDeserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): List<T> {
        val data = executeForData(request)
        val array = (data as? JsonArray)?.let { return decodeList(request, it, itemDeserializer) }
        val obj = data as? JsonObject ?: return emptyList()
        val items = obj["items"] as? JsonArray ?: return emptyList()
        return decodeList(request, items, itemDeserializer)
    }

    /**
     * 把 `data[key]` 当作数组解析。
     *
     * `/category/list` 是唯一的例子：它返回 `{list: [...]}`，键名不是 `items`。
     */
    public suspend fun <T> requestItems(
        request: KookRequest,
        key: String,
        itemDeserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): List<T> {
        val data = executeForData(request)
        val obj = data as? JsonObject ?: return emptyList()
        val items = obj[key] as? JsonArray ?: return emptyList()
        return decodeList(request, items, itemDeserializer)
    }

    /**
     * 宽容的列表解析：`data` 是数组、是 `{items: [...]}`、还是单个对象，都能读。
     *
     * 只有反应列表（message-reaction-list / direct-message-reaction-list）用它：
     * 契约把它们的 data 声明成"一个用户对象"，但实际线上返回的是用户数组。
     * 两种形态都接住，比赌其中一种安全。
     */
    public suspend fun <T> requestList(
        request: KookRequest,
        itemDeserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): List<T> {
        val data = executeForData(request) ?: return emptyList()
        return when (data) {
            is JsonArray -> decodeList(request, data, itemDeserializer)
            is JsonObject -> {
                val items = data["items"] as? JsonArray
                if (items != null) decodeList(request, items, itemDeserializer)
                else listOf(json.decodeFromJsonElement(itemDeserializer, data))
            }
            else -> emptyList()
        }
    }

    /** 把 `data` 当作顶层数组解析（channel-user-list 是唯一的例子）。 */
    public suspend fun <T> requestArray(
        request: KookRequest,
        itemDeserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): List<T> {
        val data = executeForData(request) ?: return emptyList()
        val array = data as? JsonArray ?: return emptyList()
        return decodeList(request, array, itemDeserializer)
    }

    private fun <T> decodeList(
        request: KookRequest,
        array: JsonArray,
        itemDeserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): List<T> = try {
        array.map { json.decodeFromJsonElement(itemDeserializer, it) }
    } catch (e: Exception) {
        throw KookSerializationException("解析 " + request.operation + " 的列表失败：" + e.message, e)
    }

    /**
     * 不经信封，直接把响应体解析成 [T]。
     *
     * 只有 `POST /token`（OAuth2）走这条路径：它的响应是裸的
     * `{access_token, expires_in, token_type, scope}`，没有 `code/message/data`。
     */
    public suspend fun <T> requestDirect(
        request: KookRequest,
        deserializer: kotlinx.serialization.DeserializationStrategy<T>,
    ): T {
        val response = execute(request)
        return try {
            json.decodeFromString(deserializer, response.text())
        } catch (e: Exception) {
            throw KookSerializationException("解析 " + request.operation + " 的响应失败：" + e.message, e)
        }
    }

    /** 直接拿二进制响应体。只有 `GET /badge/guild` 用。 */
    public suspend fun requestBytes(request: KookRequest): ByteArray = execute(request).body

    /** 执行调用并返回未解析的 `data`，供需要自定义解析的端点使用。 */
    public suspend fun executeForData(request: KookRequest): JsonElement? {
        val response = execute(request)
        val text = response.text()
        if (text.isBlank()) return null
        val envelope = try {
            json.decodeFromString(RawEnvelope.serializer(), text)
        } catch (e: Exception) {
            throw KookSerializationException(
                "端点 " + request.operation + " 的响应不是合法信封：" + text.take(512), e
            )
        }
        if (envelope.code != 0) {
            throw KookApiException(
                code = envelope.code,
                apiMessage = envelope.message,
                httpStatus = response.status,
                operation = request.operation,
            )
        }
        return envelope.data
    }

    private fun withAuth(request: KookRequest): KookRequest {
        if (request.auth == KookAuth.NONE) return request
        if (token.isEmpty()) {
            throw KookConfigurationException("Bot token 为空，无法发起需要鉴权的请求");
        }
        val headers = LinkedHashMap(request.headers)
        headers["Authorization"] = "Bot " + token
        headers.putIfAbsent("Accept", "application/json")
        if (acceptLanguage.isNotEmpty()) headers.putIfAbsent("Accept-Language", acceptLanguage)
        return KookRequest(
            method = request.method,
            path = if (request.path.startsWith(API_PREFIX)) request.path else API_PREFIX + request.path,
            query = request.query,
            headers = headers,
            body = request.body,
            auth = request.auth,
            operation = request.operation,
        )
    }

    private fun ensureHttpOk(request: KookRequest, response: KookRawResponse) {
        if (response.status in 200..299) return
        throw KookHttpException(
            statusCode = response.status,
            url = request.path,
            responseBody = response.text().take(2048),
        )
    }

    private fun bucketOf(request: KookRequest): String =
        if (request.operation.isEmpty()) request.path else request.operation

    /**
     * 这次调用是不是临时消息。
     *
     * 临时消息不计入每日配额，所以要在发请求前判断出来。
     * 只看 JSON 体里的 `temp_target_id`，非 JSON 体一律当普通消息。
     */
    private fun isTemporary(request: KookRequest): Boolean {
        val body = request.body as? KookRequestBody.Json ?: return false
        if (request.operation != "message-create" && request.operation != "message-update") return false
        val element = try {
            json.parseToJsonElement(body.bytes.decodeToString())
        } catch (e: Exception) {
            return false
        }
        val obj = element as? JsonObject ?: return false
        val value = obj["temp_target_id"] ?: return false
        return value !is kotlinx.serialization.json.JsonNull && value.toString() != "\"\""
    }

    private fun jitterMillis(attempt: Int): Long = (attempt * 137L) % 500L
}
