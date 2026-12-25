// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.MessageUpdateRequest;

/**
 * MessageUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookMessageUpdateRequest {

    private String msgId;
    private String content;
    private String quote;
    private String tempTargetId;
    private String templateId;
    private String replyMsgId;

    public KookMessageUpdateRequest() {
    }

    public KookMessageUpdateRequest msgId(String value) {
        this.msgId = value;
        return this;
    }

    public KookMessageUpdateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookMessageUpdateRequest quote(String value) {
        this.quote = value;
        return this;
    }

    public KookMessageUpdateRequest tempTargetId(String value) {
        this.tempTargetId = value;
        return this;
    }

    public KookMessageUpdateRequest templateId(String value) {
        this.templateId = value;
        return this;
    }

    public KookMessageUpdateRequest replyMsgId(String value) {
        this.replyMsgId = value;
        return this;
    }

    public MessageUpdateRequest build() {
        return new MessageUpdateRequest(this.msgId, this.content, this.quote, this.tempTargetId, this.templateId, this.replyMsgId);
    }
}
