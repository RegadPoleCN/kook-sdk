// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.Thread
import top.regadpole.kook.model.ThreadCategory
import top.regadpole.kook.model.ThreadReply
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/thread/` 与 `/category/list`：帖子（Thread）与分区。 */
public class ThreadApi internal constructor(private val http: KookHttp) {

    /** `GET /category/list`：频道下的帖子分区。 */
    public suspend fun categories(channelId: String): List<ThreadCategory> =
        http.requestItems(
            http.get("/category/list", "category-list", listOf("channel_id" to channelId)),
            "list",
            ThreadCategory.serializer(),
        )

    /** `GET /thread/list`：帖子列表。`data` 只有 `items`，没有 meta。 */
    public suspend fun list(query: ThreadListQuery): List<Thread> =
        http.requestItems(
            http.get("/thread/list", "thread-list", http.json.queryOf(query)),
            Thread.serializer(),
        )

    /** `GET /thread/view`：帖子详情。 */
    public suspend fun view(query: ThreadViewQuery): Thread =
        http.request(
            http.get("/thread/view", "thread-view", http.json.queryOf(query)),
            Thread.serializer(),
        )

    /** `POST /thread/create`：发帖。 */
    public suspend fun create(request: ThreadCreateRequest): Thread =
        http.request(
            http.post("/thread/create", "thread-create", http.json.bodyOf(request)),
            Thread.serializer(),
        )

    /** `POST /thread/reply`：回帖。返回新建的楼层。 */
    public suspend fun reply(request: ThreadReplyRequest): ThreadReply =
        http.request(
            http.post("/thread/reply", "thread-reply", http.json.bodyOf(request)),
            ThreadReply.serializer(),
        )

    /** `POST /thread/delete`：删帖或删楼层。 */
    public suspend fun delete(request: ThreadDeleteRequest) {
        http.requestUnit(http.post("/thread/delete", "thread-delete", http.json.bodyOf(request)))
    }

    /**
     * `GET /thread/post`：帖子下的楼层。
     *
     * `order`、`page`、`page_size`、`time` 在契约里全是 **string**——
     * 传 Int 会被服务端当成非法值。
     */
    public suspend fun posts(query: ThreadPostQuery): KookPage<ThreadReply> =
        http.requestPage(
            http.get("/thread/post", "thread-post", http.json.queryOf(query)),
            ThreadReply.serializer(),
        )
}

/** `GET /thread/list` 的查询参数。 */
@Serializable
public data class ThreadListQuery(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("category_id") public val categoryId: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val sort: Int? = null,
    @SerialName("page_size") @Serializable(with = FlexibleIntSerializer::class) public val pageSize: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val time: Int? = null,
)

/** `GET /thread/view` 的查询参数。 */
@Serializable
public data class ThreadViewQuery(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("thread_id") public val threadId: String? = null,
)

/** `POST /thread/create` 的请求体。 */
@Serializable
public data class ThreadCreateRequest(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("guild_id") public val guildId: String? = null,
    @SerialName("category_id") public val categoryId: String? = null,
    public val title: String,
    public val cover: String? = null,
    public val content: String,
)

/** `POST /thread/reply` 的请求体。 */
@Serializable
public data class ThreadReplyRequest(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("thread_id") public val threadId: String? = null,
    @SerialName("reply_id") public val replyId: String? = null,
    public val content: String,
)

/** `POST /thread/delete` 的请求体：`thread_id` 删主题，`post_id` 删楼层。 */
@Serializable
public data class ThreadDeleteRequest(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("thread_id") public val threadId: String? = null,
    @SerialName("post_id") public val postId: String? = null,
)

/** `GET /thread/post` 的查询参数。除 `order` 外全部是 string。 */
@Serializable
public data class ThreadPostQuery(
    @SerialName("channel_id") public val channelId: String? = null,
    @SerialName("post_id") public val postId: String? = null,
    @SerialName("thread_id") public val threadId: String? = null,
    public val time: String? = null,
    @SerialName("page_size") public val pageSize: String? = null,
    public val order: String,
    public val page: String? = null,
)
