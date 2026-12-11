package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.GuildRoleCreateRequest;
import top.regadpole.kook.http.api.GuildRoleUpdateRequest;
import top.regadpole.kook.model.GuildRole;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.UserRoleResult;

/**
 * GuildRoleApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class GuildRoleApi {

    private final top.regadpole.kook.http.api.GuildRoleApi delegate;

    public GuildRoleApi(top.regadpole.kook.http.api.GuildRoleApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.GuildRoleApi delegate() {
        return delegate;
    }

    public KookPage<GuildRole> list(String guildId, Integer page, Integer pageSize) {
        return Bridge.blocking(cont -> delegate.list(guildId, page, pageSize, cont));
    }

    public java.util.List<GuildRole> create(GuildRoleCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public java.util.List<GuildRole> update(GuildRoleUpdateRequest request) {
        return Bridge.blocking(cont -> delegate.update(request, cont));
    }

    public void delete(String guildId, String roleId) {
        Bridge.blocking(cont -> {
            delegate.delete(guildId, roleId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public UserRoleResult grant(String guildId, String userId, String roleId) {
        return Bridge.blocking(cont -> delegate.grant(guildId, userId, roleId, cont));
    }

    public void revoke(String guildId, String userId, String roleId) {
        Bridge.blocking(cont -> {
            delegate.revoke(guildId, userId, roleId, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
