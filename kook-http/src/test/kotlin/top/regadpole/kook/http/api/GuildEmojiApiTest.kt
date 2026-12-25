// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.http.transport.KookRequestBody

/** P0-04：guild-emoji/create 必须使用 multipart，而不是 JSON。 */
class GuildEmojiApiTest {

    @Test
    fun `create 发送 multipart 且分段顺序正确`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":{\"id\":\"e1\",\"name\":\"cat\"}}")
        val api = GuildEmojiApi(KookHttp(transport, "token"))
        val png = byteArrayOf(1, 2, 3, 4)

        api.create(guildId = "g1", emoji = png, name = "cat")

        val body = transport.last().body
        assertTrue(body is KookRequestBody.Multipart, body?.javaClass?.name)
        val parts = (body as KookRequestBody.Multipart).parts
        assertEquals(listOf("guild_id", "emoji", "name"), parts.map { it.name })
        assertArrayEquals("g1".toByteArray(Charsets.UTF_8), parts[0].bytes)
        assertArrayEquals(png, parts[1].bytes)
        assertEquals("emoji.png", parts[1].fileName)
        assertEquals("image/png", parts[1].contentType)
        assertArrayEquals("cat".toByteArray(Charsets.UTF_8), parts[2].bytes)
    }

    @Test
    fun `超过 256 KB 在发出请求前拒绝`() = runTest {
        val transport = FakeTransport()
        val api = GuildEmojiApi(KookHttp(transport, "token"))

        var failure: IllegalArgumentException? = null
        try {
            api.create("g1", ByteArray(256 * 1024 + 1), null)
        } catch (e: IllegalArgumentException) {
            failure = e
        }
        assertTrue(failure != null, "应当抛出 IllegalArgumentException")
        assertTrue(transport.requests.isEmpty())
    }
}
