// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ChannelListQuery;

/**
 * ChannelListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookChannelListQuery {

    private String guildId;
    private Integer page;
    private Integer pageSize;
    private Integer type;
    private String parentId;

    public KookChannelListQuery() {
    }

    public KookChannelListQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookChannelListQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookChannelListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public KookChannelListQuery type(Integer value) {
        this.type = value;
        return this;
    }

    public KookChannelListQuery parentId(String value) {
        this.parentId = value;
        return this;
    }

    public ChannelListQuery build() {
        return new ChannelListQuery(this.guildId, this.page, this.pageSize, this.type, this.parentId);
    }
}
