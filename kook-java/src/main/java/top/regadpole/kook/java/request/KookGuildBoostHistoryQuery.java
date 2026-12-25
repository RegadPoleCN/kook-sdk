// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.GuildBoostHistoryQuery;

/**
 * GuildBoostHistoryQuery 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookGuildBoostHistoryQuery {

    private String guildId;
    private Integer startTime;
    private Integer endTime;

    public KookGuildBoostHistoryQuery() {
    }

    public KookGuildBoostHistoryQuery guildId(String value) {
        this.guildId = value;
        return this;
    }

    public KookGuildBoostHistoryQuery startTime(Integer value) {
        this.startTime = value;
        return this;
    }

    public KookGuildBoostHistoryQuery endTime(Integer value) {
        this.endTime = value;
        return this;
    }

    public GuildBoostHistoryQuery build() {
        return new GuildBoostHistoryQuery(this.guildId, this.startTime, this.endTime);
    }
}
