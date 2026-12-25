// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.model.AssetInfo;

/**
 * AssetApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class AssetApi {

    private final top.regadpole.kook.http.api.AssetApi delegate;

    public AssetApi(top.regadpole.kook.http.api.AssetApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.AssetApi delegate() {
        return delegate;
    }

    public AssetInfo create(byte[] file, String fileName) {
        return Bridge.blocking(cont -> delegate.create(file, fileName, cont));
    }

}
