// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.model.GatewayInfo;

/**
 * GatewayApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class GatewayApi {

    private final top.regadpole.kook.http.api.GatewayApi delegate;

    public GatewayApi(top.regadpole.kook.http.api.GatewayApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.GatewayApi delegate() {
        return delegate;
    }

    public GatewayInfo index(Integer compress) {
        return Bridge.blocking(cont -> delegate.index(compress, cont));
    }

}
