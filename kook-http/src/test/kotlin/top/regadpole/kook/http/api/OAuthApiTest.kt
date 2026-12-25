// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.http.transport.KookAuth

/** P0-02：OAuth2 token 必须打到 /api/oauth2/token，且不能带 Bot Authorization。 */
class OAuthApiTest {

    @Test
    fun `token 使用绝对路径且不带 Bot 头`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(
            200,
            "{\"access_token\":\"access\",\"expires_in\":7200,\"token_type\":\"Bearer\",\"scope\":\"\"}",
        )
        val http = KookHttp(transport, "bot-token")
        val api = OAuthApi(http)

        val token = api.token(
            OAuthTokenRequest(
                clientId = "client",
                clientSecret = "secret",
                code = "code",
                redirectUri = "https://example.com/callback",
            ),
        )

        assertEquals("access", token.accessToken)
        assertEquals(7200L, token.expiresIn)
        assertEquals("/api/oauth2/token", transport.last().path)
        assertEquals(KookAuth.NONE, transport.last().auth)
        assertNull(transport.last().headers["Authorization"])
    }
}
