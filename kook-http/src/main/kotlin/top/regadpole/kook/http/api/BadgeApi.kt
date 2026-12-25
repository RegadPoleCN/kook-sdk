// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import top.regadpole.kook.http.KookHttp

/** `/badge/`：服务器徽章图片。 */
public class BadgeApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /badge/guild`：返回 PNG 原始字节。
     *
     * 这是全库唯一一个不返回信封的二进制端点，所以不走 [KookHttp.request]。
     * 拿到的字节可以直接写文件或塞进 HTTP 响应。
     */
    public suspend fun guild(guildId: String, style: Int? = null): ByteArray {
        val query = buildList {
            add("guild_id" to guildId)
            if (style != null) add("style" to style.toString())
        }
        return http.requestBytes(http.get("/badge/guild", "badge-guild", query))
    }
}
