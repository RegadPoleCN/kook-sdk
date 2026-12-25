// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.TemplateCreateRequest;

/**
 * TemplateCreateRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookTemplateCreateRequest {

    private String title;
    private String content;
    private String testData;
    private Integer msgtype;
    private Integer type;
    private String testChannel;

    public KookTemplateCreateRequest() {
    }

    public KookTemplateCreateRequest title(String value) {
        this.title = value;
        return this;
    }

    public KookTemplateCreateRequest content(String value) {
        this.content = value;
        return this;
    }

    public KookTemplateCreateRequest testData(String value) {
        this.testData = value;
        return this;
    }

    public KookTemplateCreateRequest msgtype(Integer value) {
        this.msgtype = value;
        return this;
    }

    public KookTemplateCreateRequest type(Integer value) {
        this.type = value;
        return this;
    }

    public KookTemplateCreateRequest testChannel(String value) {
        this.testChannel = value;
        return this;
    }

    public TemplateCreateRequest build() {
        return new TemplateCreateRequest(this.title, this.content, this.testData, this.msgtype, this.type, this.testChannel);
    }
}
