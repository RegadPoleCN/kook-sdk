// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.JoinedChannelQuery;
import top.regadpole.kook.model.Channel;
import top.regadpole.kook.model.KookPage;

/**
 * ChannelUserApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class ChannelUserApi {

    private final top.regadpole.kook.http.api.ChannelUserApi delegate;

    public ChannelUserApi(top.regadpole.kook.http.api.ChannelUserApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.ChannelUserApi delegate() {
        return delegate;
    }

    public KookPage<Channel> getJoinedChannel(JoinedChannelQuery query) {
        return Bridge.blocking(cont -> delegate.getJoinedChannel(query, cont));
    }

}
