package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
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

    /** `POST /guild-emoji/create`：上传表情。`emoji` 是 `/asset/create` 拿到的 URL。 */
    public suspend fun create(guildId: String, emoji: String, name: String? = null): GuildEmoji =
        http.request(
            http.post(
                "/guild-emoji/create",
                "guild-emoji-create",
                http.json.bodyOf(GuildEmojiCreateRequest(guildId, emoji, name)),
            ),
            GuildEmoji.serializer(),
        )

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

/** `POST /guild-emoji/create` 的请求体。 */
@Serializable
public data class GuildEmojiCreateRequest(
    @SerialName("guild_id") public val guildId: String,
    public val emoji: String,
    public val name: String? = null,
)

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
