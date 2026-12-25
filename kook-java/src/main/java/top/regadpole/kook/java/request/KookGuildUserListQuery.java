// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GuildUserListQuery;

/**
 * GuildUserListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGuildUserListQuery {

    private String guildId;
    private String channelId;
    private String search;
    private String roleId;
    private Integer mobileVerified;
    private Integer activeTime;
    private Integer joinedAt;
    private Integer page;
    private Integer pageSize;
    private String filterUserId;

    public KookGuildUserListQuery() {
    }

    public KookGuildUserListQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookGuildUserListQuery channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookGuildUserListQuery search(String value) {
        this.search = value;
        return this;
    }

    public KookGuildUserListQuery roleId(String value) {
        this.roleId = value;
        return this;
    }

    public KookGuildUserListQuery mobileVerified(Integer value) {
        this.mobileVerified = value;
        return this;
    }

    public KookGuildUserListQuery activeTime(Integer value) {
        this.activeTime = value;
        return this;
    }

    public KookGuildUserListQuery joinedAt(Integer value) {
        this.joinedAt = value;
        return this;
    }

    public KookGuildUserListQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookGuildUserListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public KookGuildUserListQuery filterUserId(String value) {
        this.filterUserId = value;
        return this;
    }

    public GuildUserListQuery build() {
        return new GuildUserListQuery(this.guildId, this.channelId, this.search, this.roleId, this.mobileVerified, this.activeTime, this.joinedAt, this.page, this.pageSize, this.filterUserId);
    }
}
