// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp

/** P1-02：guild-role/revoke 必须返回契约中的 {user_id,guild_id,roles} 对象。 */
class GuildRoleApiTest {

    @Test
    fun `revoke 返回 UserRoleResult`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":{\"user_id\":\"u1\",\"guild_id\":\"g1\",\"roles\":[\"r1\",\"r2\"]}}")
        val api = GuildRoleApi(KookHttp(transport, "token"))

        val result = api.revoke("g1", "u1", "r1")

        assertEquals("u1", result.userId)
        assertEquals("g1", result.guildId)
        assertEquals(listOf("r1", "r2"), result.roles)
        assertEquals("/api/v3/guild-role/revoke", transport.last().path)
    }
}
