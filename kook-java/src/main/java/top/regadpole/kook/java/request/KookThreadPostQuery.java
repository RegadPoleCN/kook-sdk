// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadPostQuery;

/**
 * ThreadPostQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadPostQuery {

    private String channelId;
    private String postId;
    private String threadId;
    private String time;
    private String pageSize;
    private String order;
    private String page;

    public KookThreadPostQuery() {
    }

    public KookThreadPostQuery channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadPostQuery postId(String value) {
        this.postId = value;
        return this;
    }

    public KookThreadPostQuery threadId(String value) {
        this.threadId = value;
        return this;
    }

    public KookThreadPostQuery time(String value) {
        this.time = value;
        return this;
    }

    public KookThreadPostQuery pageSize(String value) {
        this.pageSize = value;
        return this;
    }

    public KookThreadPostQuery order(String value) {
        this.order = value;
        return this;
    }

    public KookThreadPostQuery page(String value) {
        this.page = value;
        return this;
    }

    public ThreadPostQuery build() {
        return new ThreadPostQuery(this.channelId, this.postId, this.threadId, this.time, this.pageSize, this.order, this.page);
    }
}
