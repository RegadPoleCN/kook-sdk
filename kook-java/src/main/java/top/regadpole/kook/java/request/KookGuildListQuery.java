// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GuildListQuery;

/**
 * GuildListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGuildListQuery {

    private Integer page;
    private Integer pageSize;
    private String sort;

    public KookGuildListQuery() {
    }

    public KookGuildListQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookGuildListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public KookGuildListQuery sort(String value) {
        this.sort = value;
        return this;
    }

    public GuildListQuery build() {
        return new GuildListQuery(this.page, this.pageSize, this.sort);
    }
}
