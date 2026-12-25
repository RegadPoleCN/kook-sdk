// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.VoiceChannel
import top.regadpole.kook.model.VoiceChannelInfo
import top.regadpole.kook.serialization.FlexibleBooleanSerializer

/** `/voice/`：语音频道。 */
public class VoiceApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /voice/list`：机器人当前能看到的语音频道。
     *
     * 返回分页形状但没有 `page` 参数——只能拿第一页。
     */
    public suspend fun list(): KookPage<VoiceChannel> =
        http.requestPage(http.get("/voice/list", "voice-list"), VoiceChannel.serializer())

    /**
     * `POST /voice/join`：加入语音频道，返回推流地址。
     *
     * `audio_ssrc` 与 `audio_pt` 是 **string**（RTP 参数片段，不是数值），
     * `rtcp_mux` 是 boolean。
     */
    public suspend fun join(request: VoiceJoinRequest): VoiceChannelInfo =
        http.request(
            http.post("/voice/join", "voice-join", http.json.bodyOf(request)),
            VoiceChannelInfo.serializer(),
        )

    /** `POST /voice/keep-alive`：保活。每 45 秒一次，否则会被踢出。 */
    public suspend fun keepAlive(channelId: String) {
        http.requestUnit(
            http.post("/voice/keep-alive", "voice-keep-alive", http.json.bodyOf(VoiceChannelIdRequest(channelId)))
        )
    }

    /** `POST /voice/leave`：离开语音频道。 */
    public suspend fun leave(channelId: String) {
        http.requestUnit(
            http.post("/voice/leave", "voice-leave", http.json.bodyOf(VoiceChannelIdRequest(channelId)))
        )
    }
}

/**
 * `POST /voice/join` 的请求体。
 *
 * **注意**：本类含凭据字段（password），请勿整体打印或写入日志。
 */
@Serializable
public data class VoiceJoinRequest(
    @SerialName("channel_id") public val channelId: String,
    @SerialName("audio_ssrc") public val audioSsrc: String,
    @SerialName("audio_pt") public val audioPt: String,
    @SerialName("rtcp_mux") @Serializable(with = FlexibleBooleanSerializer::class) public val rtcpMux: Boolean? = null,
    public val password: String? = null,
)

/** `voice/keep-alive` 与 `voice/leave` 的请求体。 */
@Serializable
internal data class VoiceChannelIdRequest(
    @SerialName("channel_id") public val channelId: String,
)
