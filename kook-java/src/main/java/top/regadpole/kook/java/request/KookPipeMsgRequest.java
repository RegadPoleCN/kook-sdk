// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.PipeMsgRequest;

/**
 * PipeMsgRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookPipeMsgRequest {

    private String accessToken;
    private Integer type;
    private String targetId;

    public KookPipeMsgRequest() {
    }

    public KookPipeMsgRequest accessToken(String value) {
        this.accessToken = value;
        return this;
    }

    public KookPipeMsgRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookPipeMsgRequest targetId(String value) {
        this.targetId = value;
        return this;
    }

    public PipeMsgRequest build() {
        return new PipeMsgRequest(this.accessToken, this.type, this.targetId);
    }
}
