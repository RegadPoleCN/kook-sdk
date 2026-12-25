// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** 只有 `guild_id` 的请求体：`guild/leave`。 */
@Serializable
internal data class GuildIdRequest(
    @SerialName("guild_id") public val guildId: String,
)
