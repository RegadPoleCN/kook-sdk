// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.DirectMessageUpdateRequest;

/**
 * DirectMessageUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookDirectMessageUpdateRequest {

    private String msgId;
    private String content;
    private String quote;
    private String templateId;
    private String replyMsgId;

    public KookDirectMessageUpdateRequest() {
    }

    public KookDirectMessageUpdateRequest msgId(String value) {
        this.msgId = value;
        return this;
    }

    public KookDirectMessageUpdateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookDirectMessageUpdateRequest quote(String value) {
        this.quote = value;
        return this;
    }

    public KookDirectMessageUpdateRequest templateId(String value) {
        this.templateId = value;
        return this;
    }

    public KookDirectMessageUpdateRequest replyMsgId(String value) {
        this.replyMsgId = value;
        return this;
    }

    public DirectMessageUpdateRequest build() {
        return new DirectMessageUpdateRequest(this.msgId, this.content, this.quote, this.templateId, this.replyMsgId);
    }
}
