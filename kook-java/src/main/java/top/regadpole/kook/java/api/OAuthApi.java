// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.OAuthTokenRequest;
import top.regadpole.kook.model.OAuthToken;

/**
 * OAuthApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class OAuthApi {

    private final top.regadpole.kook.http.api.OAuthApi delegate;

    public OAuthApi(top.regadpole.kook.http.api.OAuthApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.OAuthApi delegate() {
        return delegate;
    }

    public OAuthToken token(OAuthTokenRequest request) {
        return Bridge.blocking(cont -> delegate.token(request, cont));
    }

}
