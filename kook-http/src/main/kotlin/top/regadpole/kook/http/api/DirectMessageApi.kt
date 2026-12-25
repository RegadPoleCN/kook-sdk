// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.DirectMessage
import top.regadpole.kook.model.MsgRef
import top.regadpole.kook.model.ReactionUser
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/direct-message/`：私聊消息。 */
public class DirectMessageApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /direct-message/list`：私聊消息历史。
     *
     * 它的 `data` 只有 `items`，没有 meta/sort，所以返回 [List] 而不是分页信封。
     */
    public suspend fun list(query: DirectMessageListQuery): List<DirectMessage> =
        http.requestItems(
            http.get("/direct-message/list", "direct-message-list", http.json.queryOf(query)),
            DirectMessage.serializer(),
        )

    /** `GET /direct-message/view`：单条私聊消息。 */
    public suspend fun view(chatCode: String, msgId: String): DirectMessage =
        http.request(
            http.get(
                "/direct-message/view",
                "direct-message-view",
                listOf("chat_code" to chatCode, "msg_id" to msgId),
            ),
            DirectMessage.serializer(),
        )

    /** `POST /direct-message/create`：发私信。返回消息引用。 */
    public suspend fun create(request: DirectMessageCreateRequest): MsgRef =
        http.request(
            http.post("/direct-message/create", "direct-message-create", http.json.bodyOf(request)),
            MsgRef.serializer(),
        )

    /** `POST /direct-message/update`：改私信内容。 */
    public suspend fun update(request: DirectMessageUpdateRequest) {
        http.requestUnit(
            http.post("/direct-message/update", "direct-message-update", http.json.bodyOf(request))
        )
    }

    /** `POST /direct-message/delete`：撤回私信。 */
    public suspend fun delete(msgId: String) {
        http.requestUnit(
            http.post("/direct-message/delete", "direct-message-delete", http.json.bodyOf(MsgIdRequest(msgId)))
        )
    }

    /** `POST /direct-message/add-reaction`：给私信加表情。 */
    public suspend fun addReaction(msgId: String, emoji: String) {
        http.requestUnit(
            http.post(
                "/direct-message/add-reaction",
                "direct-message-add-reaction",
                http.json.bodyOf(ReactionRequest(msgId, emoji)),
            )
        )
    }

    /** `POST /direct-message/delete-reaction`：撤掉私信表情。 */
    public suspend fun deleteReaction(msgId: String, emoji: String, userId: String? = null) {
        http.requestUnit(
            http.post(
                "/direct-message/delete-reaction",
                "direct-message-delete-reaction",
                http.json.bodyOf(ReactionDeleteRequest(msgId, emoji, userId)),
            )
        )
    }

    /**
     * `GET /direct-message/reaction-list`：某条私信上某个表情的点击者。
     *
     * 契约把 `data` 声明成单个用户对象，但线上给的是数组——用 [KookHttp.requestList]
     * 两种都接。注意这里的 `reaction_time` 是 **integer**，比文字频道版多一个 `vip_avatar`。
     */
    public suspend fun reactionList(msgId: String, emoji: String? = null): List<ReactionUser> {
        val query = buildList {
            add("msg_id" to msgId)
            if (emoji != null) add("emoji" to emoji)
        }
        return http.requestList(
            http.get("/direct-message/reaction-list", "direct-message-reaction-list", query),
            ReactionUser.serializer(),
        )
    }
}

/** `GET /direct-message/list` 的查询参数：`chat_code` 与 `target_id` 二选一。 */
@Serializable
public data class DirectMessageListQuery(
    @SerialName("chat_code") public val chatCode: String? = null,
    @SerialName("target_id") public val targetId: String? = null,
    @SerialName("msg_id") public val msgId: String? = null,
    public val flag: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
)

/** `POST /direct-message/create` 的请求体：`target_id` 与 `chat_code` 二选一。 */
@Serializable
public data class DirectMessageCreateRequest(
    public val content: String,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("target_id") public val targetId: String? = null,
    @SerialName("chat_code") public val chatCode: String? = null,
    public val quote: String? = null,
    public val nonce: String? = null,
    @SerialName("template_id") public val templateId: String? = null,
    @SerialName("reply_msg_id") public val replyMsgId: String? = null,
)

/** `POST /direct-message/update` 的请求体。 */
@Serializable
public data class DirectMessageUpdateRequest(
    @SerialName("msg_id") public val msgId: String? = null,
    public val content: String,
    public val quote: String? = null,
    @SerialName("template_id") public val templateId: String? = null,
    @SerialName("reply_msg_id") public val replyMsgId: String? = null,
)
