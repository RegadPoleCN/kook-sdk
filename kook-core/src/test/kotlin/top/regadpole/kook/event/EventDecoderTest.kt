// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 事件解码测试。
 *
 * 判别链是手写的：d.type==255 -> 系统事件看 d.extra.type；1..12 -> 消息事件。
 * 最关键的一条：任何畸形帧都必须落到 UnknownEvent，绝不能抛异常。
 */
class EventDecoderTest {

    private fun decode(json: String): KookEvent =
        EventDecoder.decode(Json.parseToJsonElement(json).jsonObject)

    @Test
    fun textMessage() {
        val event = decode(
            "{\"type\":1,\"channel_type\":\"GROUP\",\"msg_id\":\"m1\",\"content\":\"hi\",\"extra\":{\"type\":1,\"guild_id\":\"g1\"}}"
        )
        assertTrue(event is TextMessageEvent)
        assertEquals("m1", (event as TextMessageEvent).msgId)
        assertEquals("GROUP", event.channelType)
        assertEquals("g1", event.extra.guildId)
    }

    @Test
    fun kmarkdownMessage() {
        val event = decode("{\"type\":9,\"msg_id\":\"m9\",\"extra\":{\"kmarkdown\":{\"raw_content\":\"x\"}}}")
        assertTrue(event is KMarkdownMessageEvent)
        assertEquals("x", (event as KMarkdownMessageEvent).extra.kmarkdown?.rawContent)
    }

    @Test
    fun cardMessage() {
        assertTrue(decode("{\"type\":10,\"msg_id\":\"m10\"}") is CardMessageEvent)
    }

    @Test
    fun itemMessageKeepsObjectContent() {
        val event = decode("{\"type\":12,\"msg_id\":\"m12\",\"content\":{\"k\":\"v\"}}")
        assertTrue(event is ItemMessageEvent)
        assertEquals("v", (event as ItemMessageEvent).content?.get("k")?.toString()?.trim('\"'))
    }

    @Test
    fun audioTypeIsUnknown() {
        // x-envelope 声明 type 8 是音频，但没有对应 schema：这是契约缺口。
        val event = decode("{\"type\":8,\"msg_id\":\"m8\"}")
        assertTrue(event is UnknownEvent)
        assertEquals(8, (event as UnknownEvent).type)
    }

    @Test
    fun systemEventUsesExtraType() {
        val event = decode(
            "{\"type\":255,\"msg_id\":\"m\",\"extra\":{\"type\":\"added_reaction\",\"body\":{\"msg_id\":\"m1\",\"user_id\":\"u1\",\"channel_id\":\"c1\",\"emoji\":{\"id\":\"e1\",\"name\":\"x\"}}}}"
        )
        assertTrue(event is AddedReactionEvent)
        assertEquals("added_reaction", (event as AddedReactionEvent).eventType)
        assertEquals("u1", event.body.userId)
    }

    @Test
    fun unknownSystemTypeIsUnknown() {
        val event = decode("{\"type\":255,\"extra\":{\"type\":\"brand_new_event\"}}")
        assertTrue(event is UnknownEvent)
        assertEquals("brand_new_event", (event as UnknownEvent).extraType)
    }

    @Test
    fun missingTypeIsUnknown() {
        assertTrue(decode("{\"content\":\"x\"}") is UnknownEvent)
    }

    @Test
    fun unknownTypeCarriesSignal() {
        val event = EventDecoder.decode(Json.parseToJsonElement("{\"type\":99}").jsonObject, 42)
        assertTrue(event is UnknownEvent)
        assertEquals(42, (event as UnknownEvent).signal)
    }

    @Test
    fun missingSnDefaultsToMinusOne() {
        val event = decode("{\"type\":99}")
        assertTrue(event is UnknownEvent)
        assertEquals(-1, (event as UnknownEvent).signal)
    }

    @Test
    fun malformedBodyStillProducesEvent() {
        // body 字段类型全错时，base 仍要能产出事件，不能抛。
        val event = decode("{\"type\":255,\"extra\":{\"type\":\"joined_guild\",\"body\":123}}")
        assertTrue(event is JoinedGuildEvent)
    }

    @Test
    fun rawIsPreserved() {
        val event = decode("{\"type\":1,\"msg_id\":\"m1\",\"custom_field\":\"keep me\"}")
        assertEquals("keep me", event.raw["custom_field"]?.toString()?.trim('\"'))
    }

    @Test
    fun nonObjectElementIsUnknown() {
        val event = EventDecoder.decode(kotlinx.serialization.json.JsonArray(emptyList()))
        assertTrue(event is UnknownEvent)
    }

    @Test
    fun allSevenMessageTypesDecode() {
        val expected = mapOf(
            1 to TextMessageEvent::class.java,
            2 to ImageMessageEvent::class.java,
            3 to VideoMessageEvent::class.java,
            4 to FileMessageEvent::class.java,
            9 to KMarkdownMessageEvent::class.java,
            10 to CardMessageEvent::class.java,
            12 to ItemMessageEvent::class.java,
        )
        for ((type, clazz) in expected) {
            val event = decode("{\"type\":" + type + ",\"msg_id\":\"m\"}")
            assertEquals(clazz, event.javaClass, "type=" + type)
        }
    }
}
