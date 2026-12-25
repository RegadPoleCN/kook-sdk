// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.BlacklistCreateRequest;

/**
 * BlacklistCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookBlacklistCreateRequest {

    private String guildId;
    private String targetId;
    private String remark;
    private Integer delMsgDays;

    public KookBlacklistCreateRequest() {
    }

    public KookBlacklistCreateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookBlacklistCreateRequest targetId(String value) {
        this.targetId = value;
        return this;
    }

    public KookBlacklistCreateRequest remark(String value) {
        this.remark = value;
        return this;
    }

    public KookBlacklistCreateRequest delMsgDays(Integer value) {
        this.delMsgDays = value;
        return this;
    }

    public BlacklistCreateRequest build() {
        return new BlacklistCreateRequest(this.guildId, this.targetId, this.remark, this.delMsgDays);
    }
}
