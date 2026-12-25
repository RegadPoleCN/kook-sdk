// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.model.OnlineStatus;
import top.regadpole.kook.model.User;

/**
 * UserApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class UserApi {

    private final top.regadpole.kook.http.api.UserApi delegate;

    public UserApi(top.regadpole.kook.http.api.UserApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.UserApi delegate() {
        return delegate;
    }

    public User me() {
        return Bridge.blocking(cont -> delegate.me(cont));
    }

    public User view(String userId, String guildId) {
        return Bridge.blocking(cont -> delegate.view(userId, guildId, cont));
    }

    public OnlineStatus onlineStatus() {
        return Bridge.blocking(cont -> delegate.onlineStatus(cont));
    }

    public void online() {
        Bridge.blocking(cont -> {
            delegate.online(cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void offline() {
        Bridge.blocking(cont -> {
            delegate.offline(cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
