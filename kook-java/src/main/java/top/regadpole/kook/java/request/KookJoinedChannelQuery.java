// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.JoinedChannelQuery;

/**
 * JoinedChannelQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookJoinedChannelQuery {

    private String guildId;
    private String userId;
    private Integer page;
    private Integer pageSize;

    public KookJoinedChannelQuery() {
    }

    public KookJoinedChannelQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookJoinedChannelQuery userId(String value) {
        this.userId = value;
        return this;
    }

    public KookJoinedChannelQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookJoinedChannelQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public JoinedChannelQuery build() {
        return new JoinedChannelQuery(this.guildId, this.userId, this.page, this.pageSize);
    }
}
