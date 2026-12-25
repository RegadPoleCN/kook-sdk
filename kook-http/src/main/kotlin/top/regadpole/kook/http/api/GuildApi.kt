// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Guild
import top.regadpole.kook.model.GuildBoostPage
import top.regadpole.kook.model.GuildMuteList
import top.regadpole.kook.model.GuildUserPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/guild/`：服务器本体、成员、静音、助力历史。 */
public class GuildApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /guild/list`：机器人加入的服务器。
     *
     * 返回的 [Guild] 里 `roles`/`channels` 一定是 null——只有 [view] 才带。
     */
    public suspend fun list(query: GuildListQuery = GuildListQuery()): top.regadpole.kook.model.KookPage<Guild> =
        http.requestPage(
            http.get("/guild/list", "guild-list", http.json.queryOf(query)),
            Guild.serializer(),
        )

    /** `GET /guild/view`：服务器详情，含角色表与频道树。 */
    public suspend fun view(guildId: String): Guild =
        http.request(
            http.get("/guild/view", "guild-view", listOf("guild_id" to guildId)),
            Guild.serializer(),
        )

    /** `GET /guild/user-list`：服务器成员，返回体比标准分页多三个计数。 */
    public suspend fun userList(query: GuildUserListQuery): GuildUserPage =
        http.request(
            http.get("/guild/user-list", "guild-user-list", http.json.queryOf(query)),
            GuildUserPage.serializer(),
        )

    /** `POST /guild/kickout`：踢出成员。 */
    public suspend fun kickout(guildId: String, targetId: String) {
        http.requestUnit(
            http.post("/guild/kickout", "guild-kickout", http.json.bodyOf(TwoIdRequest(guildId, targetId)))
        )
    }

    /** `POST /guild/leave`：机器人退出服务器。 */
    public suspend fun leave(guildId: String) {
        http.requestUnit(
            http.post("/guild/leave", "guild-leave", http.json.bodyOf(GuildIdRequest(guildId)))
        )
    }

    /** `POST /guild/nickname`：改昵称。`user_id` 省略时改机器人自己。 */
    public suspend fun nickname(guildId: String, nickname: String, userId: String? = null) {
        http.requestUnit(
            http.post(
                "/guild/nickname",
                "guild-nickname",
                http.json.bodyOf(GuildNicknameRequest(guildId, nickname, userId)),
            )
        )
    }

    /** `GET /guild-mute/list`：麦克风与耳机两侧的静音名单。 */
    public suspend fun muteList(guildId: String, returnType: String? = null): GuildMuteList {
        val query = buildList {
            add("guild_id" to guildId)
            if (returnType != null) add("return_type" to returnType)
        }
        return http.request(
            http.get("/guild-mute/list", "guild-mute-list", query),
            GuildMuteList.serializer(),
        )
    }

    /** `POST /guild-mute/create`：闭麦/闭耳。`type` 1 麦克风、2 耳机。 */
    public suspend fun muteCreate(guildId: String, userId: String, type: Int) {
        http.requestUnit(
            http.post(
                "/guild-mute/create",
                "guild-mute-create",
                http.json.bodyOf(GuildMuteRequest(guildId, userId, type)),
            )
        )
    }

    /** `POST /guild-mute/delete`：解除闭麦/闭耳。 */
    public suspend fun muteDelete(guildId: String, userId: String, type: Int) {
        http.requestUnit(
            http.post(
                "/guild-mute/delete",
                "guild-mute-delete",
                http.json.bodyOf(GuildMuteRequest(guildId, userId, type)),
            )
        )
    }

    /**
     * `GET /guild-boost/history`：助力历史。
     *
     * 返回分页形状但没有 `page` 参数，只能靠 `start_time`/`end_time` 圈时间窗。
     */
    public suspend fun boostHistory(query: GuildBoostHistoryQuery): GuildBoostPage =
        http.request(
            http.get("/guild-boost/history", "guild-boost-history", http.json.queryOf(query)),
            GuildBoostPage.serializer(),
        )
}

/** `GET /guild/list` 的查询参数。`sort` 是字段名，按它升序。 */
@Serializable
public data class GuildListQuery(
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
    public val sort: String? = null,
)

/** `GET /guild/user-list` 的查询参数。 */
@Serializable
public data class GuildUserListQuery(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("channel_id") public val channelId: String? = null,
    public val search: String? = null,
    @SerialName("role_id") public val roleId: String? = null,
    @SerialName("mobile_verified")
    @Serializable(with = FlexibleIntSerializer::class)
    public val mobileVerified: Int? = null,
    @SerialName("active_time") @Serializable(with = FlexibleIntSerializer::class) public val activeTime: Int? = null,
    @SerialName("joined_at") @Serializable(with = FlexibleIntSerializer::class) public val joinedAt: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
    @SerialName("filter_user_id") public val filterUserId: String? = null,
)

/** `GET /guild-boost/history` 的查询参数。 */
@Serializable
public data class GuildBoostHistoryQuery(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("start_time") @Serializable(with = FlexibleIntSerializer::class) public val startTime: Int? = null,
    @SerialName("end_time") @Serializable(with = FlexibleIntSerializer::class) public val endTime: Int? = null,
)

/** `POST /guild/nickname` 的请求体。 */
@Serializable
internal data class GuildNicknameRequest(
    @SerialName("guild_id") public val guildId: String,
    public val nickname: String,
    @SerialName("user_id") public val userId: String? = null,
)

/** `guild-mute/create` 与 `guild-mute/delete` 的请求体。`type` 是 **integer**。 */
@Serializable
internal data class GuildMuteRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("user_id") public val userId: String,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int,
)
