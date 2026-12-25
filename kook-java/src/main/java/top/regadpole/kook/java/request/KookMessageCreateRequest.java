// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.MessageCreateRequest;

/**
 * MessageCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookMessageCreateRequest {

    private String targetId;
    private String content;
    private Integer type;
    private String quote;
    private String nonce;
    private String tempTargetId;
    private String templateId;
    private String replyMsgId;

    public KookMessageCreateRequest() {
    }

    public KookMessageCreateRequest targetId(String value) {
        this.targetId = value;
        return this;
    }

    public KookMessageCreateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookMessageCreateRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookMessageCreateRequest quote(String value) {
        this.quote = value;
        return this;
    }

    public KookMessageCreateRequest nonce(String value) {
        this.nonce = value;
        return this;
    }

    public KookMessageCreateRequest tempTargetId(String value) {
        this.tempTargetId = value;
        return this;
    }

    public KookMessageCreateRequest templateId(String value) {
        this.templateId = value;
        return this;
    }

    public KookMessageCreateRequest replyMsgId(String value) {
        this.replyMsgId = value;
        return this;
    }

    public MessageCreateRequest build() {
        return new MessageCreateRequest(this.targetId, this.content, this.type, this.quote, this.nonce, this.tempTargetId, this.templateId, this.replyMsgId);
    }
}
