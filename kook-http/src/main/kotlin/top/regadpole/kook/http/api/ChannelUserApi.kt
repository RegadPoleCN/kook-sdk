// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Channel
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/channel-user/`：按用户查他加入过的频道。 */
public class ChannelUserApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /channel-user/get-joined-channel`：某个用户加入过的频道。
     *
     * 返回 [KookPage] 且元素是 [Channel]：名字里带 user，但 items 里装的是频道。
     * 契约给的分页信封是标准形状（items/meta/sort），没有 user_count 之类的额外计数，
     * 所以不要用 GuildUserPage。
     */
    public suspend fun getJoinedChannel(query: JoinedChannelQuery): KookPage<Channel> =
        http.requestPage(
            http.get(
                "/channel-user/get-joined-channel",
                "channel-user-get-joined-channel",
                http.json.queryOf(query),
            ),
            Channel.serializer(),
        )
}

/** `GET /channel-user/get-joined-channel` 的查询参数。 */
@Serializable
public data class JoinedChannelQuery(
    @SerialName("guild_id") public val guildId: String,
    @SerialName("user_id") public val userId: String,
    @Serializable(with = FlexibleIntSerializer::class) public val page: Int? = null,
    @SerialName("page_size")
    @Serializable(with = FlexibleIntSerializer::class)
    public val pageSize: Int? = null,
)
