// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Game
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/game/`：游戏与 VUP 活动上报。 */
public class GameApi internal constructor(private val http: KookHttp) {

    /** `GET /game`：已上报的游戏/活动。返回分页形状但没有 `page` 参数。 */
    public suspend fun list(type: String? = null): KookPage<Game> {
        val query = if (type == null) emptyList() else listOf("type" to type)
        return http.requestPage(http.get("/game", "game", query), Game.serializer())
    }

    /** `POST /game/create`：新增游戏。返回创建后的 [Game]。 */
    public suspend fun create(name: String, icon: String? = null): Game = http.request(
        http.post("/game/create", "game-create", http.json.bodyOf(GameCreateRequest(name, icon))),
        Game.serializer(),
    )

    /** `POST /game/update`：改游戏。`id` 是 **integer**。返回更新后的 [Game]。 */
    public suspend fun update(id: Int, name: String? = null, icon: String? = null): Game = http.request(
        http.post("/game/update", "game-update", http.json.bodyOf(GameUpdateRequest(id, name, icon))),
        Game.serializer(),
    )

    /** `POST /game/delete`：删游戏。`id` 是 **integer**。 */
    public suspend fun delete(id: Int) {
        http.requestUnit(
            http.post("/game/delete", "game-delete", http.json.bodyOf(GameIdRequest(id)))
        )
    }

    /**
     * `POST /game/activity`：上报正在进行的活动。
     *
     * `id` 与 `data_type` 都是 **integer**，`software`/`singer`/`music_name` 是可选的补充信息。
     */
    public suspend fun activity(request: GameActivityRequest) {
        http.requestUnit(
            http.post("/game/activity", "game-activity", http.json.bodyOf(request))
        )
    }

    /** `POST /game/delete-activity`：停止上报。`data_type` 是 **integer**。 */
    public suspend fun deleteActivity(dataType: Int) {
        http.requestUnit(
            http.post(
                "/game/delete-activity",
                "game-delete-activity",
                http.json.bodyOf(GameDeleteActivityRequest(dataType)),
            )
        )
    }
}

/** `POST /game/create` 的请求体。 */
@Serializable
internal data class GameCreateRequest(
    public val name: String,
    public val icon: String? = null,
)

/** `POST /game/update` 的请求体。 */
@Serializable
internal data class GameUpdateRequest(
    @Serializable(with = FlexibleIntSerializer::class) public val id: Int,
    public val name: String? = null,
    public val icon: String? = null,
)

/** `POST /game/activity` 的请求体。 */
@Serializable
public data class GameActivityRequest(
    @Serializable(with = FlexibleIntSerializer::class) public val id: Int,
    @SerialName("data_type") @Serializable(with = FlexibleIntSerializer::class) public val dataType: Int,
    public val software: String? = null,
    public val singer: String? = null,
    @SerialName("music_name") public val musicName: String? = null,
)

/** `POST /game/delete-activity` 的请求体。 */
@Serializable
internal data class GameDeleteActivityRequest(
    @SerialName("data_type") @Serializable(with = FlexibleIntSerializer::class) public val dataType: Int,
)
