// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.InviteListQuery;

/**
 * InviteListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookInviteListQuery {

    private String guildId;
    private String channelId;
    private Integer page;
    private Integer pageSize;

    public KookInviteListQuery() {
    }

    public KookInviteListQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookInviteListQuery channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookInviteListQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookInviteListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public InviteListQuery build() {
        return new InviteListQuery(this.guildId, this.channelId, this.page, this.pageSize);
    }
}
