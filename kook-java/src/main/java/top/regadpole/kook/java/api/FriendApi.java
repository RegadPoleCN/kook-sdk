// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.FriendRequestBody;
import top.regadpole.kook.model.FriendList;

/**
 * FriendApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class FriendApi {

    private final top.regadpole.kook.http.api.FriendApi delegate;

    public FriendApi(top.regadpole.kook.http.api.FriendApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.FriendApi delegate() {
        return delegate;
    }

    public FriendList list(String type) {
        return Bridge.blocking(cont -> delegate.list(type, cont));
    }

    public void request(FriendRequestBody request) {
        Bridge.blocking(cont -> {
            delegate.request(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public boolean handleRequest(int id, boolean accept) {
        return Bridge.blocking(cont -> delegate.handleRequest(id, accept, cont));
    }

    public void block(String userId) {
        Bridge.blocking(cont -> {
            delegate.block(userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void unblock(String userId) {
        Bridge.blocking(cont -> {
            delegate.unblock(userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void delete(String userId) {
        Bridge.blocking(cont -> {
            delegate.delete(userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
