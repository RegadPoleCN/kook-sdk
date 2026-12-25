// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.UserChat;

/**
 * UserChatApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class UserChatApi {

    private final top.regadpole.kook.http.api.UserChatApi delegate;

    public UserChatApi(top.regadpole.kook.http.api.UserChatApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.UserChatApi delegate() {
        return delegate;
    }

    public KookPage<UserChat> list(Integer page, Integer pageSize) {
        return Bridge.blocking(cont -> delegate.list(page, pageSize, cont));
    }

    public UserChat view(String chatCode) {
        return Bridge.blocking(cont -> delegate.view(chatCode, cont));
    }

    public UserChat create(String targetId) {
        return Bridge.blocking(cont -> delegate.create(targetId, cont));
    }

    public void delete(String chatCode) {
        Bridge.blocking(cont -> {
            delegate.delete(chatCode, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
