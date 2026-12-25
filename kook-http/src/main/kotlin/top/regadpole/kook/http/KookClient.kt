// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.serialization.json.Json
import top.regadpole.kook.http.api.AssetApi
import top.regadpole.kook.http.api.BadgeApi
import top.regadpole.kook.http.api.BlacklistApi
import top.regadpole.kook.http.api.ChannelApi
import top.regadpole.kook.http.api.ChannelUserApi
import top.regadpole.kook.http.api.DirectMessageApi
import top.regadpole.kook.http.api.FriendApi
import top.regadpole.kook.http.api.GameApi
import top.regadpole.kook.http.api.GatewayApi
import top.regadpole.kook.http.api.GuildApi
import top.regadpole.kook.http.api.GuildEmojiApi
import top.regadpole.kook.http.api.GuildRoleApi
import top.regadpole.kook.http.api.IntimacyApi
import top.regadpole.kook.http.api.InviteApi
import top.regadpole.kook.http.api.MessageApi
import top.regadpole.kook.http.api.OAuthApi
import top.regadpole.kook.http.api.TemplateApi
import top.regadpole.kook.http.api.ThreadApi
import top.regadpole.kook.http.api.UserApi
import top.regadpole.kook.http.api.UserChatApi
import top.regadpole.kook.http.api.VoiceApi
import top.regadpole.kook.http.ratelimit.RateLimiter
import top.regadpole.kook.http.ratelimit.TokenBucketRateLimiter
import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.OkHttpTransport
import top.regadpole.kook.serialization.KookJson

/**
 * 21 个端点组的入口。
 *
 * 所有 `*Api` 都只有 internal 构造器，只能从这里取——这样将来换传输层、
 * 加指标、加 mock，都只需要改这一处，不用动 102 个方法的签名。
 */
public class KookClient(public val http: KookHttp) : AutoCloseable {

    public constructor(
        token: String,
        transport: KookHttpTransport = OkHttpTransport(),
        rateLimiter: RateLimiter = TokenBucketRateLimiter(),
        json: Json = KookJson,
        maxRetries: Int = KookHttp.MAX_RETRY,
        acceptLanguage: String = KookHttp.DEFAULT_LANGUAGE,
    ) : this(KookHttp(transport, token, rateLimiter, json, maxRetries, acceptLanguage))

    public val asset: AssetApi = AssetApi(http)
    public val badge: BadgeApi = BadgeApi(http)
    public val blacklist: BlacklistApi = BlacklistApi(http)
    public val channel: ChannelApi = ChannelApi(http)
    public val channelUser: ChannelUserApi = ChannelUserApi(http)
    public val directMessage: DirectMessageApi = DirectMessageApi(http)
    public val friend: FriendApi = FriendApi(http)
    public val game: GameApi = GameApi(http)
    public val gateway: GatewayApi = GatewayApi(http)
    public val guild: GuildApi = GuildApi(http)
    public val guildEmoji: GuildEmojiApi = GuildEmojiApi(http)
    public val guildRole: GuildRoleApi = GuildRoleApi(http)
    public val intimacy: IntimacyApi = IntimacyApi(http)
    public val invite: InviteApi = InviteApi(http)
    public val message: MessageApi = MessageApi(http)
    public val oauth: OAuthApi = OAuthApi(http)
    public val template: TemplateApi = TemplateApi(http)
    public val thread: ThreadApi = ThreadApi(http)
    public val user: UserApi = UserApi(http)
    public val userChat: UserChatApi = UserChatApi(http)
    public val voice: VoiceApi = VoiceApi(http)

    override fun close() {
        http.transport.close()
    }
}
