// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.TemplateUpdateRequest;

/**
 * TemplateUpdateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookTemplateUpdateRequest {

    private String id;
    private String title;
    private String content;
    private String testData;
    private Integer msgtype;
    private Integer type;
    private String testChannel;

    public KookTemplateUpdateRequest() {
    }

    public KookTemplateUpdateRequest id(String value) {
        this.id = value;
        return this;
    }

    public KookTemplateUpdateRequest title(String value) {
        this.title = value;
        return this;
    }

    public KookTemplateUpdateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookTemplateUpdateRequest testData(String value) {
        this.testData = value;
        return this;
    }

    public KookTemplateUpdateRequest msgtype(Integer value) {
        this.msgtype = value;
        return this;
    }

    public KookTemplateUpdateRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookTemplateUpdateRequest testChannel(String value) {
        this.testChannel = value;
        return this;
    }

    public TemplateUpdateRequest build() {
        return new TemplateUpdateRequest(this.id, this.title, this.content, this.testData, this.msgtype, this.type, this.testChannel);
    }
}
