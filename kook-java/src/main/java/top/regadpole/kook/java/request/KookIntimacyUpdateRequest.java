// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.IntimacyUpdateRequest;

/**
 * IntimacyUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookIntimacyUpdateRequest {

    private String userId;
    private Integer score;
    private String socialInfo;
    private String imgId;

    public KookIntimacyUpdateRequest() {
    }

    public KookIntimacyUpdateRequest userId(String value) {
        this.userId = value;
        return this;
    }

    public KookIntimacyUpdateRequest score(Integer value) {
        this.score = value;
        return this;
    }

    public KookIntimacyUpdateRequest socialInfo(String value) {
        this.socialInfo = value;
        return this;
    }

    public KookIntimacyUpdateRequest imgId(String value) {
        this.imgId = value;
        return this;
    }

    public IntimacyUpdateRequest build() {
        return new IntimacyUpdateRequest(this.userId, this.score, this.socialInfo, this.imgId);
    }
}
