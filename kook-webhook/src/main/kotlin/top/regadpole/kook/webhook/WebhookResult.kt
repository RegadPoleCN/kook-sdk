// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook

import top.regadpole.kook.event.KookEvent

/**
 * Webhook 一次请求的处理结果。
 *
 * 四种形态对应调用方要做的四件不同的事：
 * - [Challenge]：1 秒内回 `{"challenge": "..."}`；
 * - [Events]：立即回 200，然后**异步**分发事件；
 * - [Duplicate]：重投，回 200 但不重复处理；
 * - [Invalid]：来源不可信，回 4xx。
 */
public sealed interface WebhookResult {

    /** 验证请求。把 [challenge] 原样回给 KOOK，必须 1 秒内完成。 */
    public data class Challenge(val challenge: String) : WebhookResult

    /** 正常事件。 */
    public data class Events(val events: List<KookEvent>) : WebhookResult

    /** 重复投递（sn 已见过）。回 200，不再分发。 */
    public data object Duplicate : WebhookResult

    /**
     * 校验失败：verify_token 不匹配、解密失败、解压失败、JSON 坏掉。
     *
     * 契约只列了三种结果，但"来源不可信"必须和"处理成功"区分开，
     * 否则伪造请求会被当成正常事件消费掉。
     */
    public data class Invalid(val reason: String) : WebhookResult
}
