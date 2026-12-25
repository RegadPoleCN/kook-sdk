// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp

/** P0-03：guild-mute 三个端点必须使用 /guild-mute/ 前缀。 */
class GuildApiTest {

    @Test
    fun `mute 三个端点使用正确路径`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":{\"mic\":{\"type\":1,\"user_ids\":[\"u1\"]},\"headset\":{\"type\":2,\"user_ids\":[]}}}")
        transport.enqueue(200, "{\"code\":0,\"data\":{}}")
        transport.enqueue(200, "{\"code\":0,\"data\":{}}")
        val api = GuildApi(KookHttp(transport, "token"))

        api.muteList("g1")
        api.muteCreate("g1", "u1", 1)
        api.muteDelete("g1", "u1", 1)

        assertEquals(
            listOf("/api/v3/guild-mute/list", "/api/v3/guild-mute/create", "/api/v3/guild-mute/delete"),
            transport.requests.map { it.path },
        )
    }
}
