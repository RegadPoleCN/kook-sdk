// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.model.GuildEmoji;
import top.regadpole.kook.model.KookPage;

/**
 * GuildEmojiApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class GuildEmojiApi {

    private final top.regadpole.kook.http.api.GuildEmojiApi delegate;

    public GuildEmojiApi(top.regadpole.kook.http.api.GuildEmojiApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.GuildEmojiApi delegate() {
        return delegate;
    }

    public KookPage<GuildEmoji> list(String guildId, Integer page, Integer pageSize) {
        return Bridge.blocking(cont -> delegate.list(guildId, page, pageSize, cont));
    }

    public GuildEmoji create(String guildId, byte[] emoji, String name) {
        return Bridge.blocking(cont -> delegate.create(guildId, emoji, name, cont));
    }

    public void update(String id, String name) {
        Bridge.blocking(cont -> {
            delegate.update(id, name, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void delete(String id) {
        Bridge.blocking(cont -> {
            delegate.delete(id, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
