// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.KookRawResponse
import top.regadpole.kook.http.transport.KookRequest

/**
 * 测试用传输层：按预设队列逐次返回响应，并记录收到的请求。
 *
 * 用它替掉 OkHttp，所有 HTTP 层测试都不需要网络。
 */
class FakeTransport(
    private val responses: MutableList<KookRawResponse> = mutableListOf(),
) : KookHttpTransport {

    val requests: MutableList<KookRequest> = mutableListOf()

    fun enqueue(status: Int, body: String, headers: Map<String, List<String>> = emptyMap()) {
        responses += KookRawResponse(
            status = status,
            headers = headers,
            body = body.toByteArray(Charsets.UTF_8),
            contentType = "application/json",
        )
    }

    fun enqueueBytes(status: Int, body: ByteArray) {
        responses += KookRawResponse(status, emptyMap(), body, "image/png")
    }

    override suspend fun execute(request: KookRequest): KookRawResponse {
        requests += request
        if (responses.isEmpty()) error("FakeTransport 没有剩余响应")
        return responses.removeAt(0)
    }

    fun last(): KookRequest = requests.last()
}
