// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GameActivityRequest;

/**
 * GameActivityRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGameActivityRequest {

    private int id;
    private int dataType;
    private String software;
    private String singer;
    private String musicName;

    public KookGameActivityRequest() {
    }

    public KookGameActivityRequest id(int value) {
        this.id = value;
        return this;
    }

    public KookGameActivityRequest dataType(int value) {
        this.dataType = value;
        return this;
    }

    public KookGameActivityRequest software(String value) {
        this.software = value;
        return this;
    }

    public KookGameActivityRequest singer(String value) {
        this.singer = value;
        return this;
    }

    public KookGameActivityRequest musicName(String value) {
        this.musicName = value;
        return this;
    }

    public GameActivityRequest build() {
        return new GameActivityRequest(this.id, this.dataType, this.software, this.singer, this.musicName);
    }
}
