// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.DirectMessageCreateRequest;
import top.regadpole.kook.http.api.DirectMessageListQuery;
import top.regadpole.kook.http.api.DirectMessageUpdateRequest;
import top.regadpole.kook.model.DirectMessage;
import top.regadpole.kook.model.MsgRef;
import top.regadpole.kook.model.ReactionUser;

/**
 * DirectMessageApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class DirectMessageApi {

    private final top.regadpole.kook.http.api.DirectMessageApi delegate;

    public DirectMessageApi(top.regadpole.kook.http.api.DirectMessageApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.DirectMessageApi delegate() {
        return delegate;
    }

    public java.util.List<DirectMessage> list(DirectMessageListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public DirectMessage view(String chatCode, String msgId) {
        return Bridge.blocking(cont -> delegate.view(chatCode, msgId, cont));
    }

    public MsgRef create(DirectMessageCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public void update(DirectMessageUpdateRequest request) {
        Bridge.blocking(cont -> {
            delegate.update(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void delete(String msgId) {
        Bridge.blocking(cont -> {
            delegate.delete(msgId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void addReaction(String msgId, String emoji) {
        Bridge.blocking(cont -> {
            delegate.addReaction(msgId, emoji, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void deleteReaction(String msgId, String emoji, String userId) {
        Bridge.blocking(cont -> {
            delegate.deleteReaction(msgId, emoji, userId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public java.util.List<ReactionUser> reactionList(String msgId, String emoji) {
        return Bridge.blocking(cont -> delegate.reactionList(msgId, emoji, cont));
    }

}
