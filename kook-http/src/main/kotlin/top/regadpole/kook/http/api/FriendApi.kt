// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.FriendList
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/friend/`：好友与黑名单。 */
public class FriendApi internal constructor(private val http: KookHttp) {

    /** `GET /friend`：好友、申请、已拉黑、被拉黑四个列表。 */
    public suspend fun list(type: String? = null): FriendList {
        val query = if (type == null) emptyList() else listOf("type" to type)
        return http.request(http.get("/friend", "friend", query), FriendList.serializer())
    }

    /** `POST /friend/request`：发好友申请。 */
    public suspend fun request(request: FriendRequestBody) {
        http.requestUnit(http.post("/friend/request", "friend-request", http.json.bodyOf(request)))
    }

    /**
     * `POST /friend/handle-request`：同意或拒绝好友申请。
     *
     * 返回 boolean——全库唯一的布尔 data。`id` 是 **integer**，不是 string。
     */
    public suspend fun handleRequest(id: Int, accept: Boolean): Boolean =
        http.request(
            http.post(
                "/friend/handle-request",
                "friend-handle-request",
                http.json.bodyOf(HandleRequest(id, accept)),
            ),
            Boolean.serializer(),
        )

    /** `POST /friend/block`：拉黑。 */
    public suspend fun block(userId: String) {
        http.requestUnit(http.post("/friend/block", "friend-block", http.json.bodyOf(UserIdRequest(userId))))
    }

    /** `POST /friend/unblock`：解除拉黑。 */
    public suspend fun unblock(userId: String) {
        http.requestUnit(http.post("/friend/unblock", "friend-unblock", http.json.bodyOf(UserIdRequest(userId))))
    }

    /** `POST /friend/delete`：删好友。 */
    public suspend fun delete(userId: String) {
        http.requestUnit(http.post("/friend/delete", "friend-delete", http.json.bodyOf(UserIdRequest(userId))))
    }
}

/** `POST /friend/request` 的请求体。`from` 是来源：1 搜索、2 服务器、3 名片。 */
@Serializable
public data class FriendRequestBody(
    @SerialName("user_code") public val userCode: String,
    @Serializable(with = FlexibleIntSerializer::class) public val from: Int? = null,
    @SerialName("guild_id") public val guildId: String? = null,
)

/** `POST /friend/handle-request` 的请求体。 */
@Serializable
internal data class HandleRequest(
    @Serializable(with = FlexibleIntSerializer::class) public val id: Int,
    @Serializable(with = FlexibleBooleanSerializer::class) public val accept: Boolean,
)
