// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GuildRoleUpdateRequest;

/**
 * GuildRoleUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGuildRoleUpdateRequest {

    private String guildId;
    private String roleId;
    private String name;
    private Integer color;
    private Integer hoist;
    private Integer mentionable;
    private Long permissions;

    public KookGuildRoleUpdateRequest() {
    }

    public KookGuildRoleUpdateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookGuildRoleUpdateRequest roleId(String value) {
        this.roleId = value;
        return this;
    }

    public KookGuildRoleUpdateRequest name(String value) {
        this.name = value;
        return this;
    }

    public KookGuildRoleUpdateRequest color(Integer value) {
        this.color = value;
        return this;
    }

    public KookGuildRoleUpdateRequest hoist(Integer value) {
        this.hoist = value;
        return this;
    }

    public KookGuildRoleUpdateRequest mentionable(Integer value) {
        this.mentionable = value;
        return this;
    }

    public KookGuildRoleUpdateRequest permissions(Long value) {
        this.permissions = value;
        return this;
    }

    public GuildRoleUpdateRequest build() {
        return new GuildRoleUpdateRequest(this.guildId, this.roleId, this.name, this.color, this.hoist, this.mentionable, this.permissions);
    }
}
