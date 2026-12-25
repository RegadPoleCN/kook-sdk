// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook

/**
 * Webhook 的 sn 去重。
 *
 * **注意和 WebSocket 的差别**：网关的 sn 单调递增不回绕，webhook 的 sn 到 65535 之后
 * **归 1**（不是归 0）。因此不能只写 `sn <= last` 就判重复，必须单独处理回绕。
 *
 * 只保留水位而不是保留历史集合：webhook 的重投窗口是秒级（2/4/8/16/32/64s），
 * 只需要挡住"刚处理过的那些"，保留 65535 个 sn 的集合是浪费。
 *
 * 非线程安全：一个 [WebhookHandler] 实例内部加锁使用。
 */
internal class SnDeduplicator {

    private var lastSn: Int = -1

    /**
     * 判断并记录。
     *
     * @return true 表示是新事件；false 表示重复投递，应丢弃。
     */
    fun accept(sn: Int): Boolean {
        // sn 缺省或非正数：无从判断，交给上层正常处理，不参与去重。
        if (sn <= 0) return true

        if (lastSn < 0) {
            lastSn = sn
            return true
        }

        // 回绕：65535 → 1。
        if (lastSn == MAX_SN && sn == 1) {
            lastSn = sn
            return true
        }

        if (sn <= lastSn) return false

        lastSn = sn
        return true
    }

    fun reset() {
        lastSn = -1
    }

    private companion object {
        const val MAX_SN = 65535
    }
}
