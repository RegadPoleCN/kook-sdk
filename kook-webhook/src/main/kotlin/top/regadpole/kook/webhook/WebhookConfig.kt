package top.regadpole.kook.webhook

import java.time.Duration

/**
 * Webhook 处理器配置。
 *
 * @property verifyToken 开发者后台的 verify_token（**不是**机器人的 token）。
 * @property encryptKey Encrypt Key；为空表示未启用消息加密。
 * @property compressor 回调 URL 是否带 `compress=0`。默认压缩，即 `true`。
 */
public data class WebhookConfig(
    public val verifyToken: String,
    public val encryptKey: String? = null,
    public val compressor: Boolean = true,
)
