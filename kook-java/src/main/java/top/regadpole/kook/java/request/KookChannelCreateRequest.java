// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ChannelCreateRequest;

/**
 * ChannelCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookChannelCreateRequest {

    private String guildId;
    private String name;
    private String parentId;
    private Integer type;
    private Integer limitAmount;
    private String voiceQuality;
    private Integer isCategory;

    public KookChannelCreateRequest() {
    }

    public KookChannelCreateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookChannelCreateRequest name(String value) {
        this.name = value;
        return this;
    }

    public KookChannelCreateRequest parentId(String value) {
        this.parentId = value;
        return this;
    }

    public KookChannelCreateRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookChannelCreateRequest limitAmount(Integer value) {
        this.limitAmount = value;
        return this;
    }

    public KookChannelCreateRequest voiceQuality(String value) {
        this.voiceQuality = value;
        return this;
    }

    public KookChannelCreateRequest isCategory(Integer value) {
        this.isCategory = value;
        return this;
    }

    public ChannelCreateRequest build() {
        return new ChannelCreateRequest(this.guildId, this.name, this.parentId, this.type, this.limitAmount, this.voiceQuality, this.isCategory);
    }
}
