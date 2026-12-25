// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.FriendRequestBody;

/**
 * FriendRequestBody 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookFriendRequestBody {

    private String userCode;
    private Integer from;
    private String guildId;

    public KookFriendRequestBody() {
    }

    public KookFriendRequestBody userCode(String value) {
        this.userCode = value;
        return this;
    }

    public KookFriendRequestBody from(Integer value) {
        this.from = value;
        return this;
    }

    public KookFriendRequestBody guildId(String value) {
        this.guildId = value;
        return this;
    }

    public FriendRequestBody build() {
        return new FriendRequestBody(this.userCode, this.from, this.guildId);
    }
}
