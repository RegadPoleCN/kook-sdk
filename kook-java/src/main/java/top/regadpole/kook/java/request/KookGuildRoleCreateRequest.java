// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GuildRoleCreateRequest;

/**
 * GuildRoleCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGuildRoleCreateRequest {

    private String guildId;
    private String name;

    public KookGuildRoleCreateRequest() {
    }

    public KookGuildRoleCreateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookGuildRoleCreateRequest name(String value) {
        this.name = value;
        return this;
    }

    public GuildRoleCreateRequest build() {
        return new GuildRoleCreateRequest(this.guildId, this.name);
    }
}
