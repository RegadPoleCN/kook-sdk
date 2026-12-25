// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.InviteeQuery;

/**
 * InviteeQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookInviteeQuery {

    private String id;
    private String inviteUrl;
    private String guildId;
    private Integer status;
    private String startTime;
    private String endTime;
    private int page;
    private int pageSize;

    public KookInviteeQuery() {
    }

    public KookInviteeQuery id(String value) {
        this.id = value;
        return this;
    }

    public KookInviteeQuery inviteUrl(String value) {
        this.inviteUrl = value;
        return this;
    }

    public KookInviteeQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookInviteeQuery status(Integer value) {
        this.status = value;
        return this;
    }

    public KookInviteeQuery startTime(String value) {
        this.startTime = value;
        return this;
    }

    public KookInviteeQuery endTime(String value) {
        this.endTime = value;
        return this;
    }

    public KookInviteeQuery page(int value) {
        this.page = value;
        return this;
    }

    public KookInviteeQuery pageSize(int value) {
        this.pageSize = value;
        return this;
    }

    public InviteeQuery build() {
        return new InviteeQuery(this.id, this.inviteUrl, this.guildId, this.status, this.startTime, this.endTime, this.page, this.pageSize);
    }
}
