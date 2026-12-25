// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.InviteCreateRequest;

/**
 * InviteCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookInviteCreateRequest {

    private String guildId;
    private String channelId;
    private Integer duration;
    private Integer settingTimes;

    public KookInviteCreateRequest() {
    }

    public KookInviteCreateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookInviteCreateRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookInviteCreateRequest duration(Integer value) {
        this.duration = value;
        return this;
    }

    public KookInviteCreateRequest settingTimes(Integer value) {
        this.settingTimes = value;
        return this;
    }

    public InviteCreateRequest build() {
        return new InviteCreateRequest(this.guildId, this.channelId, this.duration, this.settingTimes);
    }
}
