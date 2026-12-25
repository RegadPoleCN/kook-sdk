// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadDeleteRequest;

/**
 * ThreadDeleteRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadDeleteRequest {

    private String channelId;
    private String threadId;
    private String postId;

    public KookThreadDeleteRequest() {
    }

    public KookThreadDeleteRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadDeleteRequest threadId(String value) {
        this.threadId = value;
        return this;
    }

    public KookThreadDeleteRequest postId(String value) {
        this.postId = value;
        return this;
    }

    public ThreadDeleteRequest build() {
        return new ThreadDeleteRequest(this.channelId, this.threadId, this.postId);
    }
}
