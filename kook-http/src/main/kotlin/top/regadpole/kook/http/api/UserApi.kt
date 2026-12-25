// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.OnlineStatus
import top.regadpole.kook.model.User

/** `/user/`：机器人自己的资料与在线状态。 */
public class UserApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /user/me`：当前机器人。
     *
     * 响应比 [User] 多出 `client_id`、`verified`、`mobile`、`invited_count` 等字段，
     * 靠 `ignoreUnknownKeys` 吃掉——它们对机器人没有意义。
     */
    public suspend fun me(): User =
        http.request(http.get("/user/me", "user-me"), User.serializer())

    /** `GET /user/view`：看别人。`guildId` 可省略，省略时只返回基础资料。 */
    public suspend fun view(userId: String, guildId: String? = null): User {
        val query = buildList {
            add("user_id" to userId)
            if (guildId != null) add("guild_id" to guildId)
        }
        return http.request(http.get("/user/view", "user-view", query), User.serializer())
    }

    /** `GET /user/get-online-status`：机器人在哪些端在线。 */
    public suspend fun onlineStatus(): OnlineStatus =
        http.request(http.get("/user/get-online-status", "user-get-online-status"), OnlineStatus.serializer())

    /** `POST /user/online`：把机器人标记为在线。 */
    public suspend fun online() {
        http.requestUnit(http.post("/user/online", "user-online"))
    }

    /** `POST /user/offline`：把机器人标记为离线。 */
    public suspend fun offline() {
        http.requestUnit(http.post("/user/offline", "user-offline"))
    }
}
