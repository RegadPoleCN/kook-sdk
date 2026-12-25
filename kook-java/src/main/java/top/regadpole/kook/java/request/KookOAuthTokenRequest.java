// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.request;

import top.regadpole.kook.http.api.OAuthTokenRequest;

/**
 * OAuthTokenRequest 的 Java Builder。未设置的字段保持 Kotlin 侧默认值。
 */
public final class KookOAuthTokenRequest {

    private String grantType;
    private String clientId;
    private String clientSecret;
    private String code;
    private String redirectUri;

    public KookOAuthTokenRequest() {
    }

    public KookOAuthTokenRequest grantType(String value) {
        this.grantType = value;
        return this;
    }

    public KookOAuthTokenRequest clientId(String value) {
        this.clientId = value;
        return this;
    }

    public KookOAuthTokenRequest clientSecret(String value) {
        this.clientSecret = value;
        return this;
    }

    public KookOAuthTokenRequest code(String value) {
        this.code = value;
        return this;
    }

    public KookOAuthTokenRequest redirectUri(String value) {
        this.redirectUri = value;
        return this;
    }

    public OAuthTokenRequest build() {
        return new OAuthTokenRequest(this.grantType, this.clientId, this.clientSecret, this.code, this.redirectUri);
    }
}
