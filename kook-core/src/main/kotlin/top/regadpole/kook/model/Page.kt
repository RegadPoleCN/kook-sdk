// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.SortSerializer

/**
 * KOOK 分页信封里的 `meta`。
 *
 * 四个字段都是 [Int]：契约里没有任何一页的字段超过 Int 范围，
 * 而 `total` 用 Long 只会让 Java 调用方多一次拆箱。
 */
@Serializable
public data class PageMeta(
    @Serializable(with = FlexibleIntSerializer::class)
    public val page: Int = 1,
    @SerialName("page_total")
    @Serializable(with = FlexibleIntSerializer::class)
    public val pageTotal: Int = 0,
    @SerialName("page_size")
    @Serializable(with = FlexibleIntSerializer::class)
    public val pageSize: Int = 50,
    @Serializable(with = FlexibleIntSerializer::class)
    public val total: Int = 0,
)

/**
 * 分页信封：`{ items: [...], meta: {...}, sort: {...} }`。
 *
 * `sort` 保留为 [JsonElement]：契约里它有三种形态（`{"id": -1}` / `[]` / 缺失），
 * 强类型化只会把第三种变成异常。
 */
@Serializable
public data class KookPage<T>(
    public val items: List<T> = emptyList(),
    public val meta: PageMeta = PageMeta(),
    @Serializable(with = SortSerializer::class)
    public val sort: JsonElement? = null,
)

/**
 * `/guild/user-list` 的返回：在标准分页之外多了三个计数。
 *
 * 组合而不是继承 [KookPage]：继承会让 `items`/`meta`/`sort` 变成构造参数的一部分，
 * 反序列化时的默认值处理会变得别扭，而且 Kotlin 的数据类继承本就是坑。
 */
@Serializable
public data class GuildUserPage(
    public val items: List<User> = emptyList(),
    public val meta: PageMeta = PageMeta(),
    @Serializable(with = SortSerializer::class)
    public val sort: JsonElement? = null,
    @SerialName("user_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val userCount: Int = 0,
    @SerialName("online_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val onlineCount: Int = 0,
    @SerialName("offline_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val offlineCount: Int = 0,
)

/**
 * `/invite/invitees` 的返回：在标准分页之外多了邀请统计。
 */
@Serializable
public data class InviteePage(
    public val items: List<Invitee> = emptyList(),
    public val meta: PageMeta = PageMeta(),
    @Serializable(with = SortSerializer::class)
    public val sort: JsonElement? = null,
    @Serializable(with = FlexibleIntSerializer::class)
    public val count: Int = 0,
    @SerialName("keep_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val keepCount: Int = 0,
    @SerialName("loss_count")
    @Serializable(with = FlexibleIntSerializer::class)
    public val lossCount: Int = 0,
)
