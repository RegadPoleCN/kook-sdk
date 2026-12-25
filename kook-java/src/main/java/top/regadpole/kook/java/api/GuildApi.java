// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.GuildBoostHistoryQuery;
import top.regadpole.kook.http.api.GuildListQuery;
import top.regadpole.kook.http.api.GuildUserListQuery;
import top.regadpole.kook.model.Guild;
import top.regadpole.kook.model.GuildBoostPage;
import top.regadpole.kook.model.GuildMuteList;
import top.regadpole.kook.model.GuildUserPage;

/**
 * GuildApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class GuildApi {

    private final top.regadpole.kook.http.api.GuildApi delegate;

    public GuildApi(top.regadpole.kook.http.api.GuildApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.GuildApi delegate() {
        return delegate;
    }

    public top.regadpole.kook.model.KookPage<Guild> list(GuildListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public Guild view(String guildId) {
        return Bridge.blocking(cont -> delegate.view(guildId, cont));
    }

    public GuildUserPage userList(GuildUserListQuery query) {
        return Bridge.blocking(cont -> delegate.userList(query, cont));
    }

    public void kickout(String guildId, String targetId) {
        Bridge.blocking(cont -> {
            delegate.kickout(guildId, targetId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void leave(String guildId) {
        Bridge.blocking(cont -> {
            delegate.leave(guildId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void nickname(String guildId, String nickname, String userId) {
        Bridge.blocking(cont -> {
            delegate.nickname(guildId, nickname, userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public GuildMuteList muteList(String guildId, String returnType) {
        return Bridge.blocking(cont -> delegate.muteList(guildId, returnType, cont));
    }

    public void muteCreate(String guildId, String userId, int type) {
        Bridge.blocking(cont -> {
            delegate.muteCreate(guildId, userId, type, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void muteDelete(String guildId, String userId, int type) {
        Bridge.blocking(cont -> {
            delegate.muteDelete(guildId, userId, type, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public GuildBoostPage boostHistory(GuildBoostHistoryQuery query) {
        return Bridge.blocking(cont -> delegate.boostHistory(query, cont));
    }

}
