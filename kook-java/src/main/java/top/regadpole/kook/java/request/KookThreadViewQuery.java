// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadViewQuery;

/**
 * ThreadViewQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadViewQuery {

    private String channelId;
    private String threadId;

    public KookThreadViewQuery() {
    }

    public KookThreadViewQuery channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadViewQuery threadId(String value) {
        this.threadId = value;
        return this;
    }

    public ThreadViewQuery build() {
        return new ThreadViewQuery(this.channelId, this.threadId);
    }
}
