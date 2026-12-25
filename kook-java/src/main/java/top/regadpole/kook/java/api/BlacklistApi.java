// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.BlacklistCreateRequest;
import top.regadpole.kook.model.BlacklistEntry;
import top.regadpole.kook.model.KookPage;

/**
 * BlacklistApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class BlacklistApi {

    private final top.regadpole.kook.http.api.BlacklistApi delegate;

    public BlacklistApi(top.regadpole.kook.http.api.BlacklistApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.BlacklistApi delegate() {
        return delegate;
    }

    public void create(BlacklistCreateRequest request) {
        Bridge.blocking(cont -> {
            delegate.create(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void delete(String guildId, String targetId) {
        Bridge.blocking(cont -> {
            delegate.delete(guildId, targetId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public KookPage<BlacklistEntry> list(String guildId) {
        return Bridge.blocking(cont -> delegate.list(guildId, cont));
    }

}
