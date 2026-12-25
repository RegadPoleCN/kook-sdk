// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.ChannelCreateRequest;
import top.regadpole.kook.http.api.ChannelListQuery;
import top.regadpole.kook.http.api.ChannelRoleCreateRequest;
import top.regadpole.kook.http.api.ChannelRoleUpdateRequest;
import top.regadpole.kook.http.api.ChannelUpdateRequest;
import top.regadpole.kook.model.Channel;
import top.regadpole.kook.model.ChannelRoleIndex;
import top.regadpole.kook.model.ChannelRoleOverwrite;
import top.regadpole.kook.model.ChannelRoleSync;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.User;

/**
 * ChannelApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class ChannelApi {

    private final top.regadpole.kook.http.api.ChannelApi delegate;

    public ChannelApi(top.regadpole.kook.http.api.ChannelApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.ChannelApi delegate() {
        return delegate;
    }

    public KookPage<Channel> list(ChannelListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public Channel view(String targetId, Boolean needChildren) {
        return Bridge.blocking(cont -> delegate.view(targetId, needChildren, cont));
    }

    public Channel create(ChannelCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public Channel update(ChannelUpdateRequest request) {
        return Bridge.blocking(cont -> delegate.update(request, cont));
    }

    public void delete(String channelId) {
        Bridge.blocking(cont -> {
            delegate.delete(channelId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public java.util.List<User> users(String channelId) {
        return Bridge.blocking(cont -> delegate.users(channelId, cont));
    }

    public void kickout(String channelId, String userId) {
        Bridge.blocking(cont -> {
            delegate.kickout(channelId, userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void moveUser(String targetId, java.util.List<String> userIds) {
        Bridge.blocking(cont -> {
            delegate.moveUser(targetId, userIds, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public ChannelRoleIndex roleIndex(String channelId) {
        return Bridge.blocking(cont -> delegate.roleIndex(channelId, cont));
    }

    public ChannelRoleOverwrite roleCreate(ChannelRoleCreateRequest request) {
        return Bridge.blocking(cont -> delegate.roleCreate(request, cont));
    }

    public ChannelRoleOverwrite roleUpdate(ChannelRoleUpdateRequest request) {
        return Bridge.blocking(cont -> delegate.roleUpdate(request, cont));
    }

    public void roleDelete(ChannelRoleCreateRequest request) {
        Bridge.blocking(cont -> {
            delegate.roleDelete(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public ChannelRoleSync roleSync(String channelId) {
        return Bridge.blocking(cont -> delegate.roleSync(channelId, cont));
    }

}
