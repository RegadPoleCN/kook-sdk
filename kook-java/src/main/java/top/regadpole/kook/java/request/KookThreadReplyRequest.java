// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadReplyRequest;

/**
 * ThreadReplyRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadReplyRequest {

    private String channelId;
    private String threadId;
    private String replyId;
    private String content;

    public KookThreadReplyRequest() {
    }

    public KookThreadReplyRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadReplyRequest threadId(String value) {
        this.threadId = value;
        return this;
    }

    public KookThreadReplyRequest replyId(String value) {
        this.replyId = value;
        return this;
    }

    public KookThreadReplyRequest content(String value) {
        this.content = value;
        return this;
    }

    public ThreadReplyRequest build() {
        return new ThreadReplyRequest(this.channelId, this.threadId, this.replyId, this.content);
    }
}
