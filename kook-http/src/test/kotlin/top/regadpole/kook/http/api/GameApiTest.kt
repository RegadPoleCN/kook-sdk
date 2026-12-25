// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp

/** P1-01：game/create 与 game/update 必须返回契约中的 Game 对象。 */
class GameApiTest {

    private val gameJson = "{\"id\":42,\"name\":\"原神\",\"type\":1,\"options\":\"{}\",\"kmhook_admin\":true," +
        "\"process_name\":[\"YuanShen.exe\"],\"product_name\":[],\"icon\":\"https://example.com/g.png\"}"

    @Test
    fun `create 返回 Game`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":$gameJson}")
        val api = GameApi(KookHttp(transport, "token"))

        val game = api.create("原神", "https://example.com/g.png")

        assertEquals("42", game.id)
        assertEquals("原神", game.name)
        assertEquals(1, game.type)
        assertEquals(true, game.kmhookAdmin)
        assertEquals("/api/v3/game/create", transport.last().path)
    }

    @Test
    fun `update 返回 Game`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":$gameJson}")
        val api = GameApi(KookHttp(transport, "token"))

        val game = api.update(42, "原神")

        assertEquals("42", game.id)
        assertEquals("/api/v3/game/update", transport.last().path)
    }
}
