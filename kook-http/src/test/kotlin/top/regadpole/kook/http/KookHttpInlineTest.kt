// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.transport.KookHttpMethod
import top.regadpole.kook.http.transport.KookRequest

/**
 * inline reified request 重载测试：调用点不显式传 serializer。
 */
class KookHttpInlineTest {

    @Serializable
    data class SimpleDto(val id: String = "", val name: String = "")

    private fun req() = KookRequest(
        method = KookHttpMethod.GET,
        path = "/api/v3/simple",
        operation = "simple",
    )

    @Test
    fun reifiedOverloadParsesWithoutExplicitSerializer() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"message\":\"\",\"data\":{\"id\":\"1\",\"name\":\"x\"}}")
        val http = KookHttp(transport, "token")
        val dto = http.request<SimpleDto>(req())
        assertEquals(SimpleDto("1", "x"), dto)
        assertEquals(1, transport.requests.size)
    }

    @Test
    fun explicitDeserializerOverloadStillWorks() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":{\"id\":\"2\",\"name\":\"y\"}}")
        val http = KookHttp(transport, "token")
        val dto = http.request(req(), SimpleDto.serializer())
        assertEquals("2", dto.id)
    }
}