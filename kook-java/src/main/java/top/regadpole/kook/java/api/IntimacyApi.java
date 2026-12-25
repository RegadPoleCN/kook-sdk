// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.IntimacyUpdateRequest;
import top.regadpole.kook.model.Intimacy;

/**
 * IntimacyApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class IntimacyApi {

    private final top.regadpole.kook.http.api.IntimacyApi delegate;

    public IntimacyApi(top.regadpole.kook.http.api.IntimacyApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.IntimacyApi delegate() {
        return delegate;
    }

    public Intimacy index(String userId) {
        return Bridge.blocking(cont -> delegate.index(userId, cont));
    }

    public void update(IntimacyUpdateRequest request) {
        Bridge.blocking(cont -> {
            delegate.update(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
