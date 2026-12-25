// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.DirectMessageCreateRequest;

/**
 * DirectMessageCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookDirectMessageCreateRequest {

    private String content;
    private Integer type;
    private String targetId;
    private String chatCode;
    private String quote;
    private String nonce;
    private String templateId;
    private String replyMsgId;

    public KookDirectMessageCreateRequest() {
    }

    public KookDirectMessageCreateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookDirectMessageCreateRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookDirectMessageCreateRequest targetId(String value) {
        this.targetId = value;
        return this;
    }

    public KookDirectMessageCreateRequest chatCode(String value) {
        this.chatCode = value;
        return this;
    }

    public KookDirectMessageCreateRequest quote(String value) {
        this.quote = value;
        return this;
    }

    public KookDirectMessageCreateRequest nonce(String value) {
        this.nonce = value;
        return this;
    }

    public KookDirectMessageCreateRequest templateId(String value) {
        this.templateId = value;
        return this;
    }

    public KookDirectMessageCreateRequest replyMsgId(String value) {
        this.replyMsgId = value;
        return this;
    }

    public DirectMessageCreateRequest build() {
        return new DirectMessageCreateRequest(this.content, this.type, this.targetId, this.chatCode, this.quote, this.nonce, this.templateId, this.replyMsgId);
    }
}
