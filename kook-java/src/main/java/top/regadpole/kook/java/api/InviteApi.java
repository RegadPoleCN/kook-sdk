// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.InviteCreateRequest;
import top.regadpole.kook.http.api.InviteDeleteRequest;
import top.regadpole.kook.http.api.InviteListQuery;
import top.regadpole.kook.http.api.InviteeQuery;
import top.regadpole.kook.model.Invite;
import top.regadpole.kook.model.InviteInfo;
import top.regadpole.kook.model.InviteePage;
import top.regadpole.kook.model.KookPage;

/**
 * InviteApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class InviteApi {

    private final top.regadpole.kook.http.api.InviteApi delegate;

    public InviteApi(top.regadpole.kook.http.api.InviteApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.InviteApi delegate() {
        return delegate;
    }

    public KookPage<Invite> list(InviteListQuery query) {
        return Bridge.blocking(cont -> delegate.list(query, cont));
    }

    public InviteePage invitees(InviteeQuery query) {
        return Bridge.blocking(cont -> delegate.invitees(query, cont));
    }

    public InviteInfo create(InviteCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public void delete(InviteDeleteRequest request) {
        Bridge.blocking(cont -> {
            delegate.delete(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
