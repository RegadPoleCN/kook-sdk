// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import top.regadpole.kook.http.KookHttp;
import top.regadpole.kook.http.ratelimit.RateLimiter;
import top.regadpole.kook.http.transport.KookHttpTransport;

/**
 * {@link top.regadpole.kook.http.KookClient} 的 Java 门面。
 *
 * <p>21 个 API 门面都是阻塞式调用。要拿 Kotlin 侧对象请用 {@link #delegate()}。
 */
public final class KookClient implements AutoCloseable {

    private final top.regadpole.kook.http.KookClient delegate;

    private final top.regadpole.kook.java.api.AssetApi asset;
    private final top.regadpole.kook.java.api.BadgeApi badge;
    private final top.regadpole.kook.java.api.BlacklistApi blacklist;
    private final top.regadpole.kook.java.api.ChannelApi channel;
    private final top.regadpole.kook.java.api.ChannelUserApi channelUser;
    private final top.regadpole.kook.java.api.DirectMessageApi directMessage;
    private final top.regadpole.kook.java.api.FriendApi friend;
    private final top.regadpole.kook.java.api.GameApi game;
    private final top.regadpole.kook.java.api.GatewayApi gateway;
    private final top.regadpole.kook.java.api.GuildApi guild;
    private final top.regadpole.kook.java.api.GuildEmojiApi guildEmoji;
    private final top.regadpole.kook.java.api.GuildRoleApi guildRole;
    private final top.regadpole.kook.java.api.IntimacyApi intimacy;
    private final top.regadpole.kook.java.api.InviteApi invite;
    private final top.regadpole.kook.java.api.MessageApi message;
    private final top.regadpole.kook.java.api.OAuthApi oauth;
    private final top.regadpole.kook.java.api.TemplateApi template;
    private final top.regadpole.kook.java.api.ThreadApi thread;
    private final top.regadpole.kook.java.api.UserApi user;
    private final top.regadpole.kook.java.api.UserChatApi userChat;
    private final top.regadpole.kook.java.api.VoiceApi voice;

    public KookClient(top.regadpole.kook.http.KookClient delegate) {
        this.delegate = delegate;
        this.asset = new top.regadpole.kook.java.api.AssetApi(delegate.getAsset());
        this.badge = new top.regadpole.kook.java.api.BadgeApi(delegate.getBadge());
        this.blacklist = new top.regadpole.kook.java.api.BlacklistApi(delegate.getBlacklist());
        this.channel = new top.regadpole.kook.java.api.ChannelApi(delegate.getChannel());
        this.channelUser = new top.regadpole.kook.java.api.ChannelUserApi(delegate.getChannelUser());
        this.directMessage = new top.regadpole.kook.java.api.DirectMessageApi(delegate.getDirectMessage());
        this.friend = new top.regadpole.kook.java.api.FriendApi(delegate.getFriend());
        this.game = new top.regadpole.kook.java.api.GameApi(delegate.getGame());
        this.gateway = new top.regadpole.kook.java.api.GatewayApi(delegate.getGateway());
        this.guild = new top.regadpole.kook.java.api.GuildApi(delegate.getGuild());
        this.guildEmoji = new top.regadpole.kook.java.api.GuildEmojiApi(delegate.getGuildEmoji());
        this.guildRole = new top.regadpole.kook.java.api.GuildRoleApi(delegate.getGuildRole());
        this.intimacy = new top.regadpole.kook.java.api.IntimacyApi(delegate.getIntimacy());
        this.invite = new top.regadpole.kook.java.api.InviteApi(delegate.getInvite());
        this.message = new top.regadpole.kook.java.api.MessageApi(delegate.getMessage());
        this.oauth = new top.regadpole.kook.java.api.OAuthApi(delegate.getOauth());
        this.template = new top.regadpole.kook.java.api.TemplateApi(delegate.getTemplate());
        this.thread = new top.regadpole.kook.java.api.ThreadApi(delegate.getThread());
        this.user = new top.regadpole.kook.java.api.UserApi(delegate.getUser());
        this.userChat = new top.regadpole.kook.java.api.UserChatApi(delegate.getUserChat());
        this.voice = new top.regadpole.kook.java.api.VoiceApi(delegate.getVoice());
    }

    /** 用 bot token 创建默认客户端（OkHttp 传输 + 令牌桶限流）。 */
    public KookClient(String token) {
        // Kotlin 次构造器没有 @JvmOverloads（主模块零 Jvm 注解，Java 侧靠本模块显式包装），
        // 所以 Java 侧必须把 6 个参数全部给齐，不能靠默认值。
        this(new top.regadpole.kook.http.KookClient(token, new top.regadpole.kook.http.transport.OkHttpTransport(),
                new top.regadpole.kook.http.ratelimit.TokenBucketRateLimiter(),
                top.regadpole.kook.serialization.KookJsonKt.getKookJson(),
                top.regadpole.kook.http.KookHttp.MAX_RETRY,
                top.regadpole.kook.http.KookHttp.DEFAULT_LANGUAGE));
    }

    public top.regadpole.kook.http.KookClient delegate() {
        return delegate;
    }

    public top.regadpole.kook.http.KookHttp http() {
        return delegate.getHttp();
    }

    public top.regadpole.kook.java.api.AssetApi asset() {
        return asset;
    }

    public top.regadpole.kook.java.api.BadgeApi badge() {
        return badge;
    }

    public top.regadpole.kook.java.api.BlacklistApi blacklist() {
        return blacklist;
    }

    public top.regadpole.kook.java.api.ChannelApi channel() {
        return channel;
    }

    public top.regadpole.kook.java.api.ChannelUserApi channelUser() {
        return channelUser;
    }

    public top.regadpole.kook.java.api.DirectMessageApi directMessage() {
        return directMessage;
    }

    public top.regadpole.kook.java.api.FriendApi friend() {
        return friend;
    }

    public top.regadpole.kook.java.api.GameApi game() {
        return game;
    }

    public top.regadpole.kook.java.api.GatewayApi gateway() {
        return gateway;
    }

    public top.regadpole.kook.java.api.GuildApi guild() {
        return guild;
    }

    public top.regadpole.kook.java.api.GuildEmojiApi guildEmoji() {
        return guildEmoji;
    }

    public top.regadpole.kook.java.api.GuildRoleApi guildRole() {
        return guildRole;
    }

    public top.regadpole.kook.java.api.IntimacyApi intimacy() {
        return intimacy;
    }

    public top.regadpole.kook.java.api.InviteApi invite() {
        return invite;
    }

    public top.regadpole.kook.java.api.MessageApi message() {
        return message;
    }

    public top.regadpole.kook.java.api.OAuthApi oauth() {
        return oauth;
    }

    public top.regadpole.kook.java.api.TemplateApi template() {
        return template;
    }

    public top.regadpole.kook.java.api.ThreadApi thread() {
        return thread;
    }

    public top.regadpole.kook.java.api.UserApi user() {
        return user;
    }

    public top.regadpole.kook.java.api.UserChatApi userChat() {
        return userChat;
    }

    public top.regadpole.kook.java.api.VoiceApi voice() {
        return voice;
    }

    @Override
    public void close() {
        delegate.close();
    }
}
