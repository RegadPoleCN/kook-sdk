// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;

/**
 * BadgeApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class BadgeApi {

    private final top.regadpole.kook.http.api.BadgeApi delegate;

    public BadgeApi(top.regadpole.kook.http.api.BadgeApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.BadgeApi delegate() {
        return delegate;
    }

    public byte[] guild(String guildId, Integer style) {
        return Bridge.blocking(cont -> delegate.guild(guildId, style, cont));
    }

}
