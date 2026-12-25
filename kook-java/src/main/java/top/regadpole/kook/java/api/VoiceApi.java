// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.VoiceJoinRequest;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.VoiceChannel;
import top.regadpole.kook.model.VoiceChannelInfo;

/**
 * VoiceApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class VoiceApi {

    private final top.regadpole.kook.http.api.VoiceApi delegate;

    public VoiceApi(top.regadpole.kook.http.api.VoiceApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.VoiceApi delegate() {
        return delegate;
    }

    public KookPage<VoiceChannel> list() {
        return Bridge.blocking(cont -> delegate.list(cont));
    }

    public VoiceChannelInfo join(VoiceJoinRequest request) {
        return Bridge.blocking(cont -> delegate.join(request, cont));
    }

    public void keepAlive(String channelId) {
        Bridge.blocking(cont -> {
            delegate.keepAlive(channelId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void leave(String channelId) {
        Bridge.blocking(cont -> {
            delegate.leave(channelId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
