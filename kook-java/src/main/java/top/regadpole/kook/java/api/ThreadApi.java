// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.ThreadCreateRequest;
import top.regadpole.kook.http.api.ThreadDeleteRequest;
import top.regadpole.kook.http.api.ThreadListQuery;
import top.regadpole.kook.http.api.ThreadPostQuery;
import top.regadpole.kook.http.api.ThreadReplyRequest;
import top.regadpole.kook.http.api.ThreadViewQuery;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.Thread;
import top.regadpole.kook.model.ThreadCategory;
import top.regadpole.kook.model.ThreadReply;

/**
 * ThreadApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class ThreadApi {

    private final top.regadpole.kook.http.api.ThreadApi delegate;

    public ThreadApi(top.regadpole.kook.http.api.ThreadApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.ThreadApi delegate() {
        return delegate;
    }

    public java.util.List<ThreadCategory> categories(String channelId) {
        return Bridge.blocking(cont -> delegate.categories(channelId, cont));
    }

    public java.util.List<Thread> list(ThreadListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public Thread view(ThreadViewQuery query) {
        return Bridge.blocking(cont -> delegate.view(query, cont));
    }

    public Thread create(ThreadCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public ThreadReply reply(ThreadReplyRequest request) {
        return Bridge.blocking(cont -> delegate.reply(request, cont));
    }

    public void delete(ThreadDeleteRequest request) {
        Bridge.blocking(cont -> {
            delegate.delete(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public KookPage<ThreadReply> posts(ThreadPostQuery query) {
        return Bridge.blocking(cont -> delegate.posts(query, cont));
    }

}
