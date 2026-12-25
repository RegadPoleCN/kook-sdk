// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** 信令解析测试。契约的信令表是 0..6，共 7 个。 */
class GatewaySignalTest {

    private fun parse(json: String) = GatewaySignal.parse(Json.parseToJsonElement(json))

    @Test
    fun helloCarriesSessionId() {
        val s = parse("{\"s\":1,\"d\":{\"code\":0,\"session_id\":\"abc\"}}")
        assertEquals(GatewaySignalCode.HELLO, s!!.code)
        assertEquals(0, s.resultCode)
        assertEquals("abc", s.sessionId)
    }

    @Test
    fun helloFailureCode() {
        val s = parse("{\"s\":1,\"d\":{\"code\":40101}}")
        assertEquals(40101, s!!.resultCode)
        assertNull(s.sessionId)
    }

    @Test
    fun eventKeepsSn() {
        val s = parse("{\"s\":0,\"d\":{\"type\":1},\"sn\":42}")
        assertEquals(GatewaySignalCode.EVENT, s!!.code)
        assertEquals(42, s.sn)
    }

    @Test
    fun eventWithoutSnHasNull() {
        val s = parse("{\"s\":0,\"d\":{}}")
        assertNull(s!!.sn)
    }

    @Test
    fun reconnectToleratesDocumentedAndTableCodes() {
        // 文档示例写 41008，信令表写 40108，两种都要能读出来。
        assertEquals(41008, parse("{\"s\":5,\"d\":{\"code\":41008}}")!!.resultCode)
        assertEquals(40108, parse("{\"s\":5,\"d\":{\"code\":40108}}")!!.resultCode)
    }

    @Test
    fun resumeAckCarriesSessionId() {
        val s = parse("{\"s\":6,\"d\":{\"session_id\":\"xyz\"}}")
        assertEquals(GatewaySignalCode.RESUME_ACK, s!!.code)
        assertEquals("xyz", s.sessionId)
    }

    @Test
    fun unknownSignalIsNull() {
        assertNull(parse("{\"s\":99,\"d\":{}}"))
        // 非对象与非法 JSON 由调用方在 parse 之前挡住，这里只验非对象输入。
        assertNull(GatewaySignal.parse(JsonPrimitive("x")))
    }

    @Test
    fun writerProducesContractShape() {
        assertEquals("{\"s\":2,\"sn\":7}", GatewaySignalWriter.ping(7))
        assertEquals("{\"s\":4,\"sn\":7}", GatewaySignalWriter.resume(7))
    }

    @Test
    fun allCodesCovered() {
        assertEquals(7, GatewaySignalCode.entries.size)
        assertTrue(GatewaySignalCode.of(0) == GatewaySignalCode.EVENT)
    }
}
