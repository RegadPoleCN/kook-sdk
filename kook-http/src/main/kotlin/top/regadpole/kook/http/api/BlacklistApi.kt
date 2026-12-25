// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.BlacklistEntry
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/blacklist/`：服务器黑名单。 */
public class BlacklistApi internal constructor(private val http: KookHttp) {

    /** `POST /blacklist/create`：把用户拉黑。 */
    public suspend fun create(request: BlacklistCreateRequest) {
        http.requestUnit(
            http.post("/blacklist/create", "blacklist-create", http.json.bodyOf(request))
        )
    }

    /** `POST /blacklist/delete`：解除拉黑。 */
    public suspend fun delete(guildId: String, targetId: String) {
        http.requestUnit(
            http.post(
                "/blacklist/delete",
                "blacklist-delete",
                http.json.bodyOf(BlacklistDeleteRequest(guildId, targetId)),
            )
        )
    }

    /**
     * `GET /blacklist/list`：黑名单列表。
     *
     * 契约里它返回 `{items, meta, sort}` 却没有 `page` 参数——形状是分页的，但翻不了页。
     */
    public suspend fun list(guildId: String): KookPage<BlacklistEntry> =
        http.requestPage(
            http.get("/blacklist/list", "blacklist-list", listOf("guild_id" to guildId)),
            BlacklistEntry.serializer(),
        )
}

/** `POST /blacklist/create` 的请求体。 */
@Serializable
public data class BlacklistCreateRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("target_id") public val targetId: String,
    public val remark: String? = null,
    @SerialName("del_msg_days")
    @Serializable(with = FlexibleIntSerializer::class)
    public val delMsgDays: Int? = null,
)

/** `POST /blacklist/delete` 的请求体。 */
@Serializable
public data class BlacklistDeleteRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("target_id") public val targetId: String,
)
