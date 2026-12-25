// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.http.transport.KookPart
import top.regadpole.kook.http.transport.KookRequestBody
import top.regadpole.kook.model.GuildEmoji
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/guild-emoji/`：服务器自定义表情。 */
public class GuildEmojiApi internal constructor(private val http: KookHttp) {

    /** `GET /guild-emoji/list`：表情列表。 */
    public suspend fun list(guildId: String, page: Int? = null, pageSize: Int? = null): KookPage<GuildEmoji> {
        val query = buildList {
            add("guild_id" to guildId)
            if (page != null) add("page" to page.toString())
            if (pageSize != null) add("page_size" to pageSize.toString())
        }
        return http.requestPage(http.get("/guild-emoji/list", "guild-emoji-list", query), GuildEmoji.serializer())
    }

    /**
     * `POST /guild-emoji/create`：上传 PNG 表情。
     *
     * `emoji` 是 PNG 字节，服务端按 multipart binary 解析；超过 256 KB 会在客户端提前拒绝。
     */
    public suspend fun create(guildId: String, emoji: ByteArray, name: String? = null): GuildEmoji {
        require(emoji.isNotEmpty()) { "emoji 不能为空" }
        require(emoji.size <= 256 * 1024) { "emoji 不能超过 256 KB" }
        val parts = buildList {
            add(KookPart("guild_id", guildId.toByteArray(Charsets.UTF_8)))
            add(KookPart("emoji", emoji, fileName = "emoji.png", contentType = "image/png"))
            if (name != null) add(KookPart("name", name.toByteArray(Charsets.UTF_8)))
        }
        return http.request(
            http.post(
                "/guild-emoji/create",
                "guild-emoji-create",
                KookRequestBody.Multipart(parts),
            ),
            GuildEmoji.serializer(),
        )
    }

    /** `POST /guild-emoji/update`：重命名表情。 */
    public suspend fun update(id: String, name: String) {
        http.requestUnit(
            http.post(
                "/guild-emoji/update",
                "guild-emoji-update",
                http.json.bodyOf(GuildEmojiUpdateRequest(id, name)),
            )
        )
    }

    /** `POST /guild-emoji/delete`：删除表情。`id` 是 string。 */
    public suspend fun delete(id: String) {
        http.requestUnit(
            http.post("/guild-emoji/delete", "guild-emoji-delete", http.json.bodyOf(GuildEmojiDeleteRequest(id)))
        )
    }
}

/** `POST /guild-emoji/update` 的请求体。 */
@Serializable
internal data class GuildEmojiUpdateRequest(
    public val id: String,
    public val name: String,
)

/** `POST /guild-emoji/delete` 的请求体。 */
@Serializable
internal data class GuildEmojiDeleteRequest(
    public val id: String,
)
