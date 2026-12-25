// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ChannelRoleUpdateRequest;

/**
 * ChannelRoleUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookChannelRoleUpdateRequest {

    private String channelId;
    private String type;
    private String value;
    private long allow;
    private long deny;

    public KookChannelRoleUpdateRequest() {
    }

    public KookChannelRoleUpdateRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookChannelRoleUpdateRequest type(String value) {
        this.type = value;
        return this;
    }

    public KookChannelRoleUpdateRequest value(String value) {
        this.value = value;
        return this;
    }

    public KookChannelRoleUpdateRequest allow(long value) {
        this.allow = value;
        return this;
    }

    public KookChannelRoleUpdateRequest deny(long value) {
        this.deny = value;
        return this;
    }

    public ChannelRoleUpdateRequest build() {
        return new ChannelRoleUpdateRequest(this.channelId, this.type, this.value, this.allow, this.deny);
    }
}
