// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook

/**
 * KOOK SDK 所有异常的基类。
 *
 * 刻意不是 `sealed`：`kook-http`、`kook-gateway`、`kook-webhook` 三个模块都要往这个层次里加子类，
 * 而 sealed 的继承者必须与基类同模块（Kotlin 1.9 起还要求同包）。
 */
public open class KookException(
    message: String,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/**
 * 服务端返回了非 0 的业务码。
 *
 * [code] 是信封里的 `code`，[message] 是信封里的 `message`。
 * 常见的非 0 码见 KOOK 开放平台错误码文档；401/403 这类 HTTP 层错误另见 [KookHttpException]。
 */
public class KookApiException(
    public val code: Int,
    public val apiMessage: String,
    public val httpStatus: Int = 200,
    /** 出错的 operationId，例如 message-create；用于定位是哪个端点。 */
    public val operation: String = "",
) : KookException(
    "KOOK API error: code=" + code + ", message=" + apiMessage +
        " (HTTP " + httpStatus + (if (operation.isEmpty()) "" else ", operation=" + operation) + ")",
)

/** HTTP 状态码不在 2xx 且无法解析出业务信封。 */
public class KookHttpException(
    public val statusCode: Int,
    public val url: String,
    public val responseBody: String = "",
    cause: Throwable? = null,
) : KookException("KOOK HTTP error: status=" + statusCode + ", url=" + url, cause)

/** 响应体无法解析成预期的结构。 */
public class KookSerializationException(
    message: String,
    cause: Throwable? = null,
) : KookException(message, cause)

/** 网络层失败（连接超时、DNS、TLS 等），可重试。 */
public class KookNetworkException(
    message: String,
    cause: Throwable? = null,
) : KookException(message, cause)

/** 配置有误（缺 token、超时非法、必填参数为空等），不可重试。 */
public class KookConfigurationException(
    message: String,
    cause: Throwable? = null,
) : KookException(message, cause)
