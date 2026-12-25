// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Invite
import top.regadpole.kook.model.InviteInfo
import top.regadpole.kook.model.InviteePage
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/invite/`：邀请链接与受邀名单。 */
public class InviteApi internal constructor(private val http: KookHttp) {

    /** `GET /invite/list`：服务器/频道的邀请链接。 */
    public suspend fun list(query: InviteListQuery = InviteListQuery()): KookPage<Invite> =
        http.requestPage(http.get("/invite/list", "invite-list", http.json.queryOf(query)), Invite.serializer())

    /**
     * `GET /invite/invitees`：某个邀请链接带来的人。
     *
     * 这个端点的 `page` 与 `page_size` 是**必填**（契约里带 `!`），
     * 和其余分页端点不同——不传会被服务端拒绝。
     */
    public suspend fun invitees(query: InviteeQuery): InviteePage =
        http.request(
            http.get("/invite/invitees", "invite-invitees", http.json.queryOf(query)),
            InviteePage.serializer(),
        )

    /** `POST /invite/create`：创建邀请链接，返回 URL。 */
    public suspend fun create(request: InviteCreateRequest = InviteCreateRequest()): InviteInfo =
        http.request(
            http.post("/invite/create", "invite-create", http.json.bodyOf(request)),
            InviteInfo.serializer(),
        )

    /**
     * `POST /invite/delete`：删除邀请链接。
     *
     * 三个参数都可选但至少要给一个（`url_code` 优先）；服务端不会替你兜底。
     */
    public suspend fun delete(request: InviteDeleteRequest) {
        http.requestUnit(http.post("/invite/delete", "invite-delete", http.json.bodyOf(request)))
    }
}

/** `GET /invite/list` 的查询参数。 */
@Serializable
public data class InviteListQuery(
    @SerialName("guild_id") public val guildId: String? = null,
    @SerialName("channel_id") public val channelId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
)

/** `GET /invite/invitees` 的查询参数：`page` 与 `page_size` 必填。 */
@Serializable
public data class InviteeQuery(
    public val id: String? = null,
    @SerialName("invite_url") public val inviteUrl: String? = null,
    @SerialName("guild_id") public val guildId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val status: Int? = null,
    @SerialName("start_time") public val startTime: String? = null,
    @SerialName("end_time") public val endTime: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int,
)

/** `POST /invite/create` 的请求体。`duration` 是有效秒数，`setting_times` 是可使用次数。 */
@Serializable
public data class InviteCreateRequest(
    @SerialName("guild_id") public val guildId: String? = null,
    @SerialName("channel_id") public val channelId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val duration: Int? = null,
    @SerialName("setting_times") @Serializable(with = FlexibleIntSerializer::class) public val settingTimes: Int? = null,
)

/** `POST /invite/delete` 的请求体：三个键至少要有一个。 */
@Serializable
public data class InviteDeleteRequest(
    @SerialName("url_code") public val urlCode: String? = null,
    @SerialName("guild_id") public val guildId: String? = null,
    @SerialName("channel_id") public val channelId: String? = null,
)
