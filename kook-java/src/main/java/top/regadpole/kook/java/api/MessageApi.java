// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.MessageCreateRequest;
import top.regadpole.kook.http.api.MessageListQuery;
import top.regadpole.kook.http.api.MessageUpdateRequest;
import top.regadpole.kook.http.api.PipeMsgRequest;
import top.regadpole.kook.model.Message;
import top.regadpole.kook.model.MsgRef;
import top.regadpole.kook.model.PipeMsgRef;
import top.regadpole.kook.model.ReactionUser;

/**
 * MessageApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class MessageApi {

    private final top.regadpole.kook.http.api.MessageApi delegate;

    public MessageApi(top.regadpole.kook.http.api.MessageApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.MessageApi delegate() {
        return delegate;
    }

    public java.util.List<Message> list(MessageListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public Message view(String msgId) {
        return Bridge.blocking(cont -> delegate.view(msgId, cont));
    }

    public MsgRef create(MessageCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public void update(MessageUpdateRequest request) {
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

    public void pin(String msgId, String targetId) {
        Bridge.blocking(cont -> {
            delegate.pin(msgId, targetId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void unpin(String msgId, String targetId) {
        Bridge.blocking(cont -> {
            delegate.unpin(msgId, targetId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public java.util.List<ReactionUser> reactionList(String msgId, String emoji) {
        return Bridge.blocking(cont -> delegate.reactionList(msgId, emoji, cont));
    }

    public PipeMsgRef sendPipeMsg(PipeMsgRequest request) {
        return Bridge.blocking(cont -> delegate.sendPipeMsg(request, cont));
    }

}
