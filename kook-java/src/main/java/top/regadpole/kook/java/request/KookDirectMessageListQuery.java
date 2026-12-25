// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.DirectMessageListQuery;

/**
 * DirectMessageListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookDirectMessageListQuery {

    private String chatCode;
    private String targetId;
    private String msgId;
    private String flag;
    private Integer page;
    private Integer pageSize;

    public KookDirectMessageListQuery() {
    }

    public KookDirectMessageListQuery chatCode(String value) {
        this.chatCode = value;
        return this;
    }

    public KookDirectMessageListQuery targetId(String value) {
        this.targetId = value;
        return this;
    }

    public KookDirectMessageListQuery msgId(String value) {
        this.msgId = value;
        return this;
    }

    public KookDirectMessageListQuery flag(String value) {
        this.flag = value;
        return this;
    }

    public KookDirectMessageListQuery page(Integer value) {
        this.page = value;
        return this;
    }

    public KookDirectMessageListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public DirectMessageListQuery build() {
        return new DirectMessageListQuery(this.chatCode, this.targetId, this.msgId, this.flag, this.page, this.pageSize);
    }
}
