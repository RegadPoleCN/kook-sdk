// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Channel
import top.regadpole.kook.model.ChannelRoleIndex
import top.regadpole.kook.model.ChannelRoleOverwrite
import top.regadpole.kook.model.ChannelRoleSync
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.User
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer

/** `/channel/` 与 `/channel-role/`：频道的增删改查与权限覆写。 */
public class ChannelApi internal constructor(private val http: KookHttp) {

    /** `GET /channel/list`：服务器下的频道列表。 */
    public suspend fun list(query: ChannelListQuery): KookPage<Channel> =
        http.requestPage(
            http.get("/channel/list", "channel-list", http.json.queryOf(query)),
            Channel.serializer(),
        )

    /** `GET /channel/view`：单个频道详情。`targetId` 是频道 id，不是 `channel_id`。 */
    public suspend fun view(targetId: String, needChildren: Boolean? = null): Channel {
        val query = buildList {
            add("target_id" to targetId)
            if (needChildren != null) add("need_children" to needChildren.toString())
        }
        return http.request(http.get("/channel/view", "channel-view", query), Channel.serializer())
    }

    /** `POST /channel/create`：新建频道或分组。 */
    public suspend fun create(request: ChannelCreateRequest): Channel =
        http.request(
            http.post("/channel/create", "channel-create", http.json.bodyOf(request)),
            Channel.serializer(),
        )

    /** `POST /channel/update`：修改频道。只传要改的字段。 */
    public suspend fun update(request: ChannelUpdateRequest): Channel =
        http.request(
            http.post("/channel/update", "channel-update", http.json.bodyOf(request)),
            Channel.serializer(),
        )

    /** `POST /channel/delete`：删除频道。 */
    public suspend fun delete(channelId: String) {
        http.requestUnit(http.post("/channel/delete", "channel-delete", http.json.bodyOf(ChannelIdRequest(channelId))))
    }

    /** `GET /channel/user-list`：频道内的用户。这是全库唯一返回顶层数组的端点。 */
    public suspend fun users(channelId: String): List<User> =
        http.requestArray(
            http.get("/channel/user-list", "channel-user-list", listOf("channel_id" to channelId)),
            User.serializer(),
        )

    /** `POST /channel/kickout`：把用户踢出频道。 */
    public suspend fun kickout(channelId: String, userId: String) {
        http.requestUnit(
            http.post("/channel/kickout", "channel-kickout", http.json.bodyOf(ChannelUserRequest(channelId, userId)))
        )
    }

    /** `POST /channel/move-user`：把用户移到另一个语音频道。 */
    public suspend fun moveUser(targetId: String, userIds: List<String>) {
        http.requestUnit(
            http.post("/channel/move-user", "channel-move-user", http.json.bodyOf(ChannelMoveUserRequest(targetId, userIds)))
        )
    }

    /** `GET /channel-role/index`：频道的角色/用户权限覆写。 */
    public suspend fun roleIndex(channelId: String): ChannelRoleIndex =
        http.request(
            http.get("/channel-role/index", "channel-role-index", listOf("channel_id" to channelId)),
            ChannelRoleIndex.serializer(),
        )

    /** `POST /channel-role/create`：新增一条权限覆写。 */
    public suspend fun roleCreate(request: ChannelRoleCreateRequest): ChannelRoleOverwrite =
        http.request(
            http.post("/channel-role/create", "channel-role-create", http.json.bodyOf(request)),
            ChannelRoleOverwrite.serializer(),
        )

    /** `POST /channel-role/update`：修改一条权限覆写的 allow/deny 位。 */
    public suspend fun roleUpdate(request: ChannelRoleUpdateRequest): ChannelRoleOverwrite =
        http.request(
            http.post("/channel-role/update", "channel-role-update", http.json.bodyOf(request)),
            ChannelRoleOverwrite.serializer(),
        )

    /** `POST /channel-role/delete`：删除一条权限覆写。契约的 `data` 为空对象，仍需校验 `code == 0`。 */
    public suspend fun roleDelete(request: ChannelRoleCreateRequest) {
        http.requestUnit(
            http.post("/channel-role/delete", "channel-role-delete", http.json.bodyOf(request))
        )
    }

    /** `POST /channel-role/sync`：把频道的权限覆写同步为与分组一致。 */
    public suspend fun roleSync(channelId: String): ChannelRoleSync =
        http.request(
            http.post("/channel-role/sync", "channel-role-sync", http.json.bodyOf(ChannelIdRequest(channelId))),
            ChannelRoleSync.serializer(),
        )
}

/** `GET /channel/list` 的查询参数。 */
@Serializable
public data class ChannelListQuery(
    @SerialName("guild_id") public val guildId: String,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("parent_id") public val parentId: String? = null,
)

/** `POST /channel/create` 的请求体。 */
@Serializable
public data class ChannelCreateRequest(
    @SerialName("guild_id") public val guildId: String,
    public val name: String,
    @SerialName("parent_id") public val parentId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("limit_amount") @Serializable(with = FlexibleIntSerializer::class) public val limitAmount: Int? = null,
    @SerialName("voice_quality") public val voiceQuality: String? = null,
    @SerialName("is_category") @Serializable(with = FlexibleIntSerializer::class) public val isCategory: Int? = null,
)

/**
 * `POST /channel/update` 的请求体：全部可选，只传要改的。
 *
 * **注意**：本类含凭据字段（password），请勿整体打印或写入日志。
 */
@Serializable
public data class ChannelUpdateRequest(
    @SerialName("channel_id") public val channelId: String,
    public val name: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val level: Int? = null,
    @SerialName("parent_id") public val parentId: String? = null,
    public val topic: String? = null,
    @SerialName("slow_mode") @Serializable(with = FlexibleIntSerializer::class) public val slowMode: Int? = null,
    @SerialName("limit_amount") @Serializable(with = FlexibleIntSerializer::class) public val limitAmount: Int? = null,
    @SerialName("voice_quality") public val voiceQuality: String? = null,
    public val password: String? = null,
)

/** `POST /channel-role/create` 与 `/delete` 的请求体：`type` 决定 `value` 是角色 id 还是用户 id。 */
@Serializable
public data class ChannelRoleCreateRequest(
    @SerialName("channel_id") public val channelId: String,
    public val type: String,
    public val value: String,
)

/** `POST /channel-role/update` 的请求体。 */
@Serializable
public data class ChannelRoleUpdateRequest(
    @SerialName("channel_id") public val channelId: String,
    public val type: String,
    public val value: String,
    @Serializable(with = FlexibleLongSerializer::class) public val allow: Long,
    @Serializable(with = FlexibleLongSerializer::class) public val deny: Long,
)

/** 只有 `channel_id` 的请求体（`/channel/delete`、`/channel-role/sync`）。 */
@Serializable
internal data class ChannelIdRequest(
    @SerialName("channel_id") public val channelId: String,
)

/** `/channel/kickout` 的请求体。 */
@Serializable
internal data class ChannelUserRequest(
    @SerialName("channel_id") public val channelId: String,
    @SerialName("user_id") public val userId: String,
)

/** `/channel/move-user` 的请求体。 */
@Serializable
internal data class ChannelMoveUserRequest(
    @SerialName("target_id") public val targetId: String,
    @SerialName("user_ids") public val userIds: List<String>,
)
