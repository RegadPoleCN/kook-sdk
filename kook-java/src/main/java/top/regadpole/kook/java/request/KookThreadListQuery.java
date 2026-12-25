// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadListQuery;

/**
 * ThreadListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadListQuery {

    private String channelId;
    private String categoryId;
    private Integer sort;
    private Integer pageSize;
    private Integer time;

    public KookThreadListQuery() {
    }

    public KookThreadListQuery channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadListQuery categoryId(String value) {
        this.categoryId = value;
        return this;
    }

    public KookThreadListQuery sort(Integer value) {
        this.sort = value;
        return this;
    }

    public KookThreadListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public KookThreadListQuery time(Integer value) {
        this.time = value;
        return this;
    }

    public ThreadListQuery build() {
        return new ThreadListQuery(this.channelId, this.categoryId, this.sort, this.pageSize, this.time);
    }
}
