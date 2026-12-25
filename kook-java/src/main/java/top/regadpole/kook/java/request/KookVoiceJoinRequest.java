// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.VoiceJoinRequest;

/**
 * VoiceJoinRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookVoiceJoinRequest {

    private String channelId;
    private String audioSsrc;
    private String audioPt;
    private Boolean rtcpMux;
    private String password;

    public KookVoiceJoinRequest() {
    }

    public KookVoiceJoinRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookVoiceJoinRequest audioSsrc(String value) {
        this.audioSsrc = value;
        return this;
    }

    public KookVoiceJoinRequest audioPt(String value) {
        this.audioPt = value;
        return this;
    }

    public KookVoiceJoinRequest rtcpMux(Boolean value) {
        this.rtcpMux = value;
        return this;
    }

    public KookVoiceJoinRequest password(String value) {
        this.password = value;
        return this;
    }

    public VoiceJoinRequest build() {
        return new VoiceJoinRequest(this.channelId, this.audioSsrc, this.audioPt, this.rtcpMux, this.password);
    }
}
