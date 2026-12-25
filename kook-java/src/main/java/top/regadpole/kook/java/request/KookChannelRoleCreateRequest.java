// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ChannelRoleCreateRequest;

/**
 * ChannelRoleCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookChannelRoleCreateRequest {

    private String channelId;
    private String type;
    private String value;

    public KookChannelRoleCreateRequest() {
    }

    public KookChannelRoleCreateRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookChannelRoleCreateRequest type(String value) {
        this.type = value;
        return this;
    }

    public KookChannelRoleCreateRequest value(String value) {
        this.value = value;
        return this;
    }

    public ChannelRoleCreateRequest build() {
        return new ChannelRoleCreateRequest(this.channelId, this.type, this.value);
    }
}
