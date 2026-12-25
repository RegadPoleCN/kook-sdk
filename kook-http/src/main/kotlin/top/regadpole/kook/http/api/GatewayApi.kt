// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.GatewayInfo

/** `/gateway/index`：取 WebSocket 网关地址。 */
public class GatewayApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /gateway/index`：网关地址。
     *
     * `compress` 传 1 表示要求压缩帧（zlib），网关层会据此协商。KOOK 没有 Discord 的 intents。
     */
    public suspend fun index(compress: Int? = null): GatewayInfo {
        val query = if (compress == null) emptyList() else listOf("compress" to compress.toString())
        return http.request(http.get("/gateway/index", "gateway-index", query), GatewayInfo.serializer())
    }
}
