// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.InviteDeleteRequest;

/**
 * InviteDeleteRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookInviteDeleteRequest {

    private String urlCode;
    private String guildId;
    private String channelId;

    public KookInviteDeleteRequest() {
    }

    public KookInviteDeleteRequest urlCode(String value) {
        this.urlCode = value;
        return this;
    }

    public KookInviteDeleteRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookInviteDeleteRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public InviteDeleteRequest build() {
        return new InviteDeleteRequest(this.urlCode, this.guildId, this.channelId);
    }
}
