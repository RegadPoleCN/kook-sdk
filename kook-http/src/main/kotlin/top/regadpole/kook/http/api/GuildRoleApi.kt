// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.GuildRole
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.UserRoleResult
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer

/** `/guild-role/`：服务器角色。 */
public class GuildRoleApi internal constructor(private val http: KookHttp) {

    /** `GET /guild-role/list`：角色列表。 */
    public suspend fun list(guildId: String, page: Int? = null, pageSize: Int? = null): KookPage<GuildRole> {
        val query = buildList {
            add("guild_id" to guildId)
            if (page != null) add("page" to page.toString())
            if (pageSize != null) add("page_size" to pageSize.toString())
        }
        return http.requestPage(http.get("/guild-role/list", "guild-role-list", query), GuildRole.serializer())
    }

    /**
     * `POST /guild-role/create`：建角色。
     *
     * 契约的 `data` 是**角色数组**（虽然叫 create），所以返回 [List]。
     */
    public suspend fun create(request: GuildRoleCreateRequest): List<GuildRole> =
        http.requestArray(
            http.post("/guild-role/create", "guild-role-create", http.json.bodyOf(request)),
            GuildRole.serializer(),
        )

    /** `POST /guild-role/update`：改角色。同样返回角色数组。 */
    public suspend fun update(request: GuildRoleUpdateRequest): List<GuildRole> =
        http.requestArray(
            http.post("/guild-role/update", "guild-role-update", http.json.bodyOf(request)),
            GuildRole.serializer(),
        )

    /** `POST /guild-role/delete`：删角色。 */
    public suspend fun delete(guildId: String, roleId: String) {
        http.requestUnit(
            http.post(
                "/guild-role/delete",
                "guild-role-delete",
                http.json.bodyOf(GuildRoleIdRequest(guildId, roleId)),
            )
        )
    }

    /** `POST /guild-role/grant`：给用户加角色，返回变更后的角色 id 列表。 */
    public suspend fun grant(guildId: String, userId: String, roleId: String): UserRoleResult =
        http.request(
            http.post(
                "/guild-role/grant",
                "guild-role-grant",
                http.json.bodyOf(GuildRoleGrantRequest(guildId, userId, roleId)),
            ),
            UserRoleResult.serializer(),
        )

    /** `POST /guild-role/revoke`：移除用户的角色，返回变更后的角色 id 列表。 */
    public suspend fun revoke(guildId: String, userId: String, roleId: String): UserRoleResult =
        http.request(
            http.post(
                "/guild-role/revoke",
                "guild-role-revoke",
                http.json.bodyOf(GuildRoleGrantRequest(guildId, userId, roleId)),
            ),
            UserRoleResult.serializer(),
        )
}

/** `POST /guild-role/create` 的请求体。 */
@Serializable
public data class GuildRoleCreateRequest(
    @SerialName("guild_id") public val guildId: String,
    public val name: String? = null,
)

/**
 * `POST /guild-role/update` 的请求体。
 *
 * `color`/`hoist`/`mentionable`/`permissions` 在契约里都是 **integer**，
 * 不是 string 也不是 boolean——照抄文档会踩坑。
 */
@Serializable
public data class GuildRoleUpdateRequest(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("role_id") public val roleId: String,
    public val name: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val color: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val hoist: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val mentionable: Int? = null,
    @Serializable(with = FlexibleLongSerializer::class) public val permissions: Long? = null,
)
