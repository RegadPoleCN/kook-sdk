// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.OAuthToken

/**
 * `POST /api/oauth2/token`：OAuth2 换取 access_token。
 *
 * 这是全库唯一**不带信封**、且**不带 Bot 头**的端点：请求用 client_id/client_secret，
 * 响应直接是 `{access_token, expires_in, token_type, scope}`。
 */
public class OAuthApi internal constructor(private val http: KookHttp) {

    /** `POST /api/oauth2/token`：用授权码换令牌。 */
    public suspend fun token(request: OAuthTokenRequest): OAuthToken =
        http.requestDirect(
            http.postAnonymous("/api/oauth2/token", "oauth2-token", http.json.bodyOf(request)),
            OAuthToken.serializer(),
        )
}

/**
 * `POST /api/oauth2/token` 的请求体（`application/x-www-form-urlencoded` 语义，但 KOOK 收 JSON）。
 *
 * **注意**：本类含凭据字段（clientSecret），请勿整体打印或写入日志。
 */
@Serializable
public data class OAuthTokenRequest(
    @SerialName("grant_type") public val grantType: String = "authorization_code",
    @SerialName("client_id") public val clientId: String,
    @SerialName("client_secret") public val clientSecret: String,
    public val code: String,
    @SerialName("redirect_uri") public val redirectUri: String,
)
