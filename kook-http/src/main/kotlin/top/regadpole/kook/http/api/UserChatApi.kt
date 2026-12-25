// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.UserChat
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/user-chat/`：私信会话（不是消息本身，是「和谁的会话」）。 */
public class UserChatApi internal constructor(private val http: KookHttp) {

    /** `GET /user-chat/list`：会话列表。 */
    public suspend fun list(page: Int? = null, pageSize: Int? = null): KookPage<UserChat> {
        val query = buildList {
            if (page != null) add("page" to page.toString())
            if (pageSize != null) add("page_size" to pageSize.toString())
        }
        return http.requestPage(http.get("/user-chat/list", "user-chat-list", query), UserChat.serializer())
    }

    /** `GET /user-chat/view`：单个会话详情。 */
    public suspend fun view(chatCode: String): UserChat =
        http.request(
            http.get("/user-chat/view", "user-chat-view", listOf("chat_code" to chatCode)),
            UserChat.serializer(),
        )

    /**
     * `POST /user-chat/create`：和目标用户开会话。
     *
     * 返回的 `code` 就是 `chat_code`——后续发私信要用它。
     */
    public suspend fun create(targetId: String): UserChat =
        http.request(
            http.post(
                "/user-chat/create",
                "user-chat-create",
                http.json.bodyOf(UserChatCreateRequest(targetId)),
            ),
            UserChat.serializer(),
        )

    /** `POST /user-chat/delete`：删会话。 */
    public suspend fun delete(chatCode: String) {
        http.requestUnit(
            http.post(
                "/user-chat/delete",
                "user-chat-delete",
                http.json.bodyOf(UserChatDeleteRequest(chatCode)),
            )
        )
    }
}

/** `POST /user-chat/create` 的请求体。 */
@Serializable
internal data class UserChatCreateRequest(
    @SerialName("target_id") public val targetId: String,
)

/** `POST /user-chat/delete` 的请求体。 */
@Serializable
internal data class UserChatDeleteRequest(
    @SerialName("chat_code") public val chatCode: String,
)
