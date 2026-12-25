// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.Intimacy
import top.regadpole.kook.serialization.FlexibleIntSerializer

/** `/intimacy/`：机器人与用户的亲密度。 */
public class IntimacyApi internal constructor(private val http: KookHttp) {

    /** `GET /intimacy/index`：亲密度详情。 */
    public suspend fun index(userId: String): Intimacy =
        http.request(
            http.get("/intimacy/index", "intimacy-index", listOf("user_id" to userId)),
            Intimacy.serializer(),
        )

    /**
     * `POST /intimacy/update`：改亲密度。
     *
     * `score` 上限 2200；`img_id` 来自 [Intimacy.imgList] 里的 id。
     */
    public suspend fun update(request: IntimacyUpdateRequest) {
        http.requestUnit(http.post("/intimacy/update", "intimacy-update", http.json.bodyOf(request)))
    }
}

/** `POST /intimacy/update` 的请求体。 */
@Serializable
public data class IntimacyUpdateRequest(
    @SerialName("user_id") public val userId: String,
    @Serializable(with = FlexibleIntSerializer::class) public val score: Int? = null,
    @SerialName("social_info") public val socialInfo: String? = null,
    @SerialName("img_id") public val imgId: String? = null,
)
