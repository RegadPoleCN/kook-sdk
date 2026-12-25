// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.transport

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import top.regadpole.kook.KookNetworkException
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * 默认传输实现：OkHttp 5。
 *
 * 全 SDK 只用这一套传输栈——网关的 WebSocket 也走 OkHttp（见 kook-gateway），
 * 这样可以共用连接池、代理配置和 TLS 配置，用户只调一处。
 *
 * [client] 允许外部注入：需要自定义代理、DNS、拦截器或证书时，用户自己造一个传进来。
 */
public class OkHttpTransport(
    public val client: OkHttpClient = defaultClient(),
    private val baseUrl: String = DEFAULT_BASE_URL,
) : KookHttpTransport {

    public companion object {
        /** KOOK 开放平台的 API 根地址。 */
        public const val DEFAULT_BASE_URL: String = "https://www.kookapp.cn"

        /** 给用户一个合理的起点：超时宽松，但别无限等。 */
        public fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .callTimeout(60, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    override suspend fun execute(request: KookRequest): KookRawResponse {
        val url = buildUrl(request)
        val builder = Request.Builder().url(url)
        for ((k, v) in request.headers) builder.header(k, v)
        builder.method(request.method.name, buildBody(request))
        val call = client.newCall(builder.build())
        return try {
            call.await().use { it.toRawResponse() }
        } catch (e: IOException) {
            throw KookNetworkException("请求 " + request.operation + " 失败：" + e.message, e)
        }
    }

    override fun close() {
        client.dispatcher.executorService.shutdown()
        client.connectionPool.evictAll()
    }

    private fun buildUrl(request: KookRequest): HttpUrl {
        val parsed = (baseUrl + request.path).toHttpUrlOrNull()
            ?: throw IllegalArgumentException("非法请求路径：" + baseUrl + request.path)
        if (request.query.isEmpty()) return parsed
        val b = parsed.newBuilder()
        for ((k, v) in request.query) b.addQueryParameter(k, v)
        return b.build()
    }

    private fun buildBody(request: KookRequest): RequestBody? = when (val body = request.body) {
        null -> if (request.method == KookHttpMethod.POST) "".toRequestBody(null) else null
        is KookRequestBody.Json -> body.bytes.toRequestBody(body.contentType.toMediaTypeOrNull())
        is KookRequestBody.Binary -> body.bytes.toRequestBody(body.contentType.toMediaTypeOrNull())
        is KookRequestBody.Multipart -> {
            val b = MultipartBody.Builder().setType(MultipartBody.FORM)
            for (part in body.parts) {
                val media = part.contentType.toMediaTypeOrNull()
                if (part.fileName == null) {
                    b.addFormDataPart(part.name, part.bytes.toString(Charsets.UTF_8))
                } else {
                    b.addFormDataPart(part.name, part.fileName, part.bytes.toRequestBody(media))
                }
            }
            b.build()
        }
    };

    private fun Response.toRawResponse(): KookRawResponse {
        val bytes = body.bytes()
        val map = LinkedHashMap<String, List<String>>()
        for (name in headers.names()) map[name] = headers.values(name)
        return KookRawResponse(
            status = code,
            headers = map,
            body = bytes,
            contentType = header("Content-Type"),
        )
    }
}

/** 把 OkHttp 的回调式调用桥接成挂起函数，并保证协程取消时真正取消请求。 */
internal suspend fun Call.await(): Response = suspendCancellableCoroutine { cont ->
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) {
            cont.resume(response)
        }

        override fun onFailure(call: Call, e: IOException) {
            if (cont.isCancelled) return
            cont.resumeWithException(e)
        }
    })
    cont.invokeOnCancellation { runCatching { cancel() } }
}
