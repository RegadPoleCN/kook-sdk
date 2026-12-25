// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.KookApiException
import top.regadpole.kook.KookSerializationException
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.http.transport.KookAuth
import top.regadpole.kook.http.transport.KookHttpMethod
import top.regadpole.kook.http.transport.KookRequest

/**
 * 信封解包测试：覆盖 data 的全部七种形态。
 *
 * 这七种不是猜的，是 102 个端点实测分布。
 * 任何一处判错，对应的一批端点就会静默返回空值或抛假异常。
 */
class EnvelopeTest {

    @Serializable
    data class Simple(val id: String = "", val name: String = "")

    private fun http(transport: FakeTransport) = KookHttp(transport, "token")

    private fun req(op: String = "test") = KookRequest(
        method = KookHttpMethod.GET,
        path = "/api/v3/test",
        operation = op,
    )

    @Test
    fun objectWithFields() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"message\":\"ok\",\"data\":{\"id\":\"1\",\"name\":\"a\"}}")
        val result = http(t).request(req(), Simple.serializer())
        assertEquals(Simple("1", "a"), result)
    }

    @Test
    fun emptyObjectIsUnit() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"message\":\"ok\",\"data\":{}}")
        http(t).requestUnit(req())
        assertEquals(1, t.requests.size)
    }

    @Test
    fun emptyArrayIsUnit() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"message\":\"ok\",\"data\":[]}")
        http(t).requestUnit(req())
        assertEquals(1, t.requests.size)
    }

    @Test
    fun pageShape() = runTest {
        val t = FakeTransport()
        t.enqueue(
            200,
            "{\"code\":0,\"data\":{\"items\":[{\"id\":\"1\",\"name\":\"a\"}],\"meta\":{\"page\":1,\"page_total\":3,\"page_size\":50,\"total\":120},\"sort\":{\"id\":-1}}}"
        )
        val page: KookPage<Simple> = http(t).requestPage(req(), Simple.serializer())
        assertEquals(1, page.items.size)
        assertEquals(3, page.meta.pageTotal)
        assertEquals(120, page.meta.total)
    }

    @Test
    fun itemsOnlyShape() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":{\"items\":[{\"id\":\"1\"},{\"id\":\"2\"}]}}")
        val items = http(t).requestItems(req(), Simple.serializer())
        assertEquals(listOf("1", "2"), items.map { it.id })
    }

    @Test
    fun topLevelArrayShape() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":[{\"id\":\"1\"},{\"id\":\"2\"}]}")
        val items = http(t).requestArray(req(), Simple.serializer())
        assertEquals(2, items.size)
    }

    @Test
    fun keyedListShape() = runTest {
        // /category/list 返回 {list: [...]}，键名不是 items。
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":{\"list\":[{\"id\":\"9\"}]}}")
        val items = http(t).requestItems(req(), "list", Simple.serializer())
        assertEquals(listOf("9"), items.map { it.id })
    }

    @Test
    fun singleObjectToleratedAsList() = runTest {
        // 反应列表：契约写单个对象，线上返回数组，两种都要吃。
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":{\"id\":\"7\"}}")
        val items = http(t).requestList(req(), Simple.serializer())
        assertEquals(1, items.size)
        assertEquals("7", items[0].id)
    }

    @Test
    fun booleanData() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":true}")
        val value = http(t).request(req(), Boolean.serializer())
        assertTrue(value)
    }

    @Test
    fun missingDataThrows() {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"message\":\"ok\"}")
        assertThrows(KookSerializationException::class.java) {
            runBlocking { http(t).request(req(), Simple.serializer()) }
        }
    }

    @Test
    fun nonZeroCodeThrowsApiException() {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":40000,\"message\":\"no permission\"}")
        val ex = assertThrows(KookApiException::class.java) {
            runBlocking { http(t).requestUnit(req()) }
        }
        assertEquals(40000, ex.code)
        assertEquals("no permission", ex.apiMessage)
    }

    @Test
    fun authHeaderIsBotPrefixed() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"code\":0,\"data\":{}}")
        http(t).requestUnit(req())
        assertEquals("Bot token", t.last().headers["Authorization"])
    }

    @Test
    fun anonymousRequestHasNoAuthHeader() = runTest {
        val t = FakeTransport()
        t.enqueue(200, "{\"access_token\":\"a\",\"expires_in\":7200,\"token_type\":\"Bearer\",\"scope\":\"\"}")
        val anonymous = KookRequest(
            method = KookHttpMethod.POST,
            path = "/oauth2/token",
            auth = KookAuth.NONE,
            operation = "oauth2-token",
        )
        @Serializable
        data class Token(val access_token: String = "")
        val token = http(t).requestDirect(anonymous, Token.serializer())
        assertEquals("a", token.access_token)
        assertNull(t.last().headers["Authorization"])
    }
}
