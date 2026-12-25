// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Message
import top.regadpole.kook.model.MsgRef
import top.regadpole.kook.model.PipeMsgRef
import top.regadpole.kook.model.ReactionUser
import top.regadpole.kook.serialization.FlexibleIntSerializer

/**
 * `/message/`：频道消息。
 *
 * 注意写操作里有一半返回 `[]`（add-reaction / delete / pin / unpin / update），
 * 它们的 `data` 是空数组而不是空对象——[KookHttp.requestUnit] 两者都吃。
 */
public class MessageApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /message/list`：频道消息历史。
     *
     * `data` 只有 `items`，没有 meta/sort——分页靠 `msg_id` 游标而不是页码。
     */
    public suspend fun list(query: MessageListQuery): List<Message> =
        http.requestItems(
            http.get("/message/list", "message-list", http.json.queryOf(query)),
            Message.serializer(),
        )

    /** `GET /message/view`：单条消息。 */
    public suspend fun view(msgId: String): Message =
        http.request(
            http.get("/message/view", "message-view", listOf("msg_id" to msgId)),
            Message.serializer(),
        )

    /** `POST /message/create`：发消息。返回消息引用。 */
    public suspend fun create(request: MessageCreateRequest): MsgRef =
        http.request(
            http.post("/message/create", "message-create", http.json.bodyOf(request)),
            MsgRef.serializer(),
        )

    /** `POST /message/update`：改消息内容。 */
    public suspend fun update(request: MessageUpdateRequest) {
        http.requestUnit(
            http.post("/message/update", "message-update", http.json.bodyOf(request))
        )
    }

    /** `POST /message/delete`：撤回消息。 */
    public suspend fun delete(msgId: String) {
        http.requestUnit(
            http.post("/message/delete", "message-delete", http.json.bodyOf(MsgIdRequest(msgId)))
        )
    }

    /** `POST /message/add-reaction`：加表情回应。 */
    public suspend fun addReaction(msgId: String, emoji: String) {
        http.requestUnit(
            http.post(
                "/message/add-reaction",
                "message-add-reaction",
                http.json.bodyOf(ReactionRequest(msgId, emoji)),
            )
        )
    }

    /** `POST /message/delete-reaction`：撤掉表情回应。 */
    public suspend fun deleteReaction(msgId: String, emoji: String, userId: String? = null) {
        http.requestUnit(
            http.post(
                "/message/delete-reaction",
                "message-delete-reaction",
                http.json.bodyOf(ReactionDeleteRequest(msgId, emoji, userId)),
            )
        )
    }

    /** `POST /message/pin`：置顶消息。 */
    public suspend fun pin(msgId: String, targetId: String) {
        http.requestUnit(
            http.post("/message/pin", "message-pin", http.json.bodyOf(PinRequest(msgId, targetId)))
        )
    }

    /** `POST /message/unpin`：取消置顶。 */
    public suspend fun unpin(msgId: String, targetId: String) {
        http.requestUnit(
            http.post("/message/unpin", "message-unpin", http.json.bodyOf(PinRequest(msgId, targetId)))
        )
    }

    /**
     * `GET /message/reaction-list`：某条消息上某个表情的点击者。
     *
     * 契约把 `data` 声明成单个用户对象，线上给的是数组；`reaction_time` 是 **string**，
     * 且比私聊版少一个 `vip_avatar`。共用的 [ReactionUser] 把时间统一成 Long。
     */
    public suspend fun reactionList(msgId: String, emoji: String? = null): List<ReactionUser> {
        val query = buildList {
            add("msg_id" to msgId)
            if (emoji != null) add("emoji" to emoji)
        }
        return http.requestList(
            http.get("/message/reaction-list", "message-reaction-list", query),
            ReactionUser.serializer(),
        )
    }

    /**
     * `POST /message/send-pipemsg`：用 OAuth2 的 access_token 发画中画消息。
     *
     * 这个端点的鉴权是 body 里的 `access_token`，不是 Bot 头——但它仍然需要 Bot 头，
     * 契约里 security 没标空。
     */
    public suspend fun sendPipeMsg(request: PipeMsgRequest): PipeMsgRef =
        http.request(
            http.post("/message/send-pipemsg", "message-send-pipemsg", http.json.bodyOf(request)),
            PipeMsgRef.serializer(),
        )
}

/** `GET /message/list` 的查询参数。 */
@Serializable
public data class MessageListQuery(
    @SerialName("target_id") public val targetId: String,
    @SerialName("msg_id") public val msgId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val pin: Int? = null,
    public val flag: String? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
)

/** `POST /message/create` 的请求体。 */
@Serializable
public data class MessageCreateRequest(
    @SerialName("target_id") public val targetId: String,
    public val content: String,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    public val quote: String? = null,
    public val nonce: String? = null,
    @SerialName("temp_target_id") public val tempTargetId: String? = null,
    @SerialName("template_id") public val templateId: String? = null,
    @SerialName("reply_msg_id") public val replyMsgId: String? = null,
)

/** `POST /message/update` 的请求体。 */
@Serializable
public data class MessageUpdateRequest(
    @SerialName("msg_id") public val msgId: String,
    public val content: String,
    public val quote: String? = null,
    @SerialName("temp_target_id") public val tempTargetId: String? = null,
    @SerialName("template_id") public val templateId: String? = null,
    @SerialName("reply_msg_id") public val replyMsgId: String? = null,
)

/**
 * `POST /message/send-pipemsg` 的请求体。
 *
 * **注意**：本类含凭据字段（accessToken），请勿整体打印或写入日志。
 */
@Serializable
public data class PipeMsgRequest(
    @SerialName("access_token") public val accessToken: String,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("target_id") public val targetId: String? = null,
)
