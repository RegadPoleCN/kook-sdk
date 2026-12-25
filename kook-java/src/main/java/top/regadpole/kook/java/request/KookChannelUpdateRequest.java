// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ChannelUpdateRequest;

/**
 * ChannelUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookChannelUpdateRequest {

    private String channelId;
    private String name;
    private Integer level;
    private String parentId;
    private String topic;
    private Integer slowMode;
    private Integer limitAmount;
    private String voiceQuality;
    private String password;

    public KookChannelUpdateRequest() {
    }

    public KookChannelUpdateRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookChannelUpdateRequest name(String value) {
        this.name = value;
        return this;
    }

    public KookChannelUpdateRequest level(Integer value) {
        this.level = value;
        return this;
    }

    public KookChannelUpdateRequest parentId(String value) {
        this.parentId = value;
        return this;
    }

    public KookChannelUpdateRequest topic(String value) {
        this.topic = value;
        return this;
    }

    public KookChannelUpdateRequest slowMode(Integer value) {
        this.slowMode = value;
        return this;
    }

    public KookChannelUpdateRequest limitAmount(Integer value) {
        this.limitAmount = value;
        return this;
    }

    public KookChannelUpdateRequest voiceQuality(String value) {
        this.voiceQuality = value;
        return this;
    }

    public KookChannelUpdateRequest password(String value) {
        this.password = value;
        return this;
    }

    public ChannelUpdateRequest build() {
        return new ChannelUpdateRequest(this.channelId, this.name, this.level, this.parentId, this.topic, this.slowMode, this.limitAmount, this.voiceQuality, this.password);
    }
}
