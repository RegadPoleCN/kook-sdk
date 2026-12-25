// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.ThreadCreateRequest;

/**
 * ThreadCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookThreadCreateRequest {

    private String channelId;
    private String guildId;
    private String categoryId;
    private String title;
    private String cover;
    private String content;

    public KookThreadCreateRequest() {
    }

    public KookThreadCreateRequest channelId(String value) {
        this.channelId = value;
        return this;
    }

    public KookThreadCreateRequest guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookThreadCreateRequest categoryId(String value) {
        this.categoryId = value;
        return this;
    }

    public KookThreadCreateRequest title(String value) {
        this.title = value;
        return this;
    }

    public KookThreadCreateRequest cover(String value) {
        this.cover = value;
        return this;
    }

    public KookThreadCreateRequest content(String value) {
        this.content = value;
        return this;
    }

    public ThreadCreateRequest build() {
        return new ThreadCreateRequest(this.channelId, this.guildId, this.categoryId, this.title, this.cover, this.content);
    }
}
