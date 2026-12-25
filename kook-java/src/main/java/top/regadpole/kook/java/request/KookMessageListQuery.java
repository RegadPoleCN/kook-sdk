// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.MessageListQuery;

/**
 * MessageListQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookMessageListQuery {

    private String targetId;
    private String msgId;
    private Integer pin;
    private String flag;
    private Integer pageSize;

    public KookMessageListQuery() {
    }

    public KookMessageListQuery targetId(String value) {
        this.targetId = value;
        return this;
    }

    public KookMessageListQuery msgId(String value) {
        this.msgId = value;
        return this;
    }

    public KookMessageListQuery pin(Integer value) {
        this.pin = value;
        return this;
    }

    public KookMessageListQuery flag(String value) {
        this.flag = value;
        return this;
    }

    public KookMessageListQuery pageSize(Integer value) {
        this.pageSize = value;
        return this;
    }

    public MessageListQuery build() {
        return new MessageListQuery(this.targetId, this.msgId, this.pin, this.flag, this.pageSize);
    }
}
