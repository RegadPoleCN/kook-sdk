// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 34 个系统事件 + 7 个消息事件的全量解码测试。
 *
 * 契约 `kook-events.json` 里 34 个 SystemEvent* schema 的 `d.extra.type` 是字符串常量，
 * 载荷在 `d.extra.body`。这里对每一个 `extra.type` 都造一帧，断言落到**正确的类**上——
 * 漏掉一个 when 分支的表现是静默落到 UnknownEvent，靠人眼看代码是看不出来的。
 */
class SystemEventDecodeTest {

    private fun systemFrame(extraType: String, body: String = "{}"): JsonObject {
        val raw = """{"type":255,"channel_type":"GROUP","target_id":"100","author_id":"1","content":"","msg_id":"m1","msg_timestamp":123,"nonce":"","verify_token":"","extra":{"type":"$extraType","body":$body}}"""
        return top.regadpole.kook.serialization.KookJson.parseToJsonElement(raw) as JsonObject
    }

    private val expected: Map<String, Class<out KookEvent>> = mapOf(
        "added_reaction" to AddedReactionEvent::class.java,
        "deleted_reaction" to DeletedReactionEvent::class.java,
        "updated_message" to UpdatedMessageEvent::class.java,
        "deleted_message" to DeletedMessageEvent::class.java,
        "added_channel" to AddedChannelEvent::class.java,
        "updated_channel" to UpdatedChannelEvent::class.java,
        "deleted_channel" to DeletedChannelEvent::class.java,
        "pinned_message" to PinnedMessageEvent::class.java,
        "unpinned_message" to UnpinnedMessageEvent::class.java,
        "updated_private_message" to UpdatedPrivateMessageEvent::class.java,
        "deleted_private_message" to DeletedPrivateMessageEvent::class.java,
        "private_added_reaction" to PrivateAddedReactionEvent::class.java,
        "private_deleted_reaction" to PrivateDeletedReactionEvent::class.java,
        "joined_guild" to JoinedGuildEvent::class.java,
        "exited_guild" to ExitedGuildEvent::class.java,
        "updated_guild_member" to UpdatedGuildMemberEvent::class.java,
        "guild_member_online" to GuildMemberOnlineEvent::class.java,
        "guild_member_offline" to GuildMemberOfflineEvent::class.java,
        "added_role" to AddedRoleEvent::class.java,
        "deleted_role" to DeletedRoleEvent::class.java,
        "updated_role" to UpdatedRoleEvent::class.java,
        "updated_guild" to UpdatedGuildEvent::class.java,
        "deleted_guild" to DeletedGuildEvent::class.java,
        "added_block_list" to AddedBlockListEvent::class.java,
        "deleted_block_list" to DeletedBlockListEvent::class.java,
        "added_emoji" to AddedEmojiEvent::class.java,
        "removed_emoji" to RemovedEmojiEvent::class.java,
        "updated_emoji" to UpdatedEmojiEvent::class.java,
        "joined_channel" to JoinedChannelEvent::class.java,
        "exited_channel" to ExitedChannelEvent::class.java,
        "user_updated" to UserUpdatedEvent::class.java,
        "self_joined_guild" to SelfJoinedGuildEvent::class.java,
        "self_exited_guild" to SelfExitedGuildEvent::class.java,
        "message_btn_click" to MessageBtnClickEvent::class.java,
    )

    @Test
    fun `契约里的 34 个系统事件全部有对应类`() {
        assertEquals(34, expected.size, "契约有 34 个 SystemEvent* schema")
    }

    @Test
    fun `每个系统事件都解码到正确的类`() {
        expected.forEach { (extraType, type) ->
            val event = EventDecoder.decode(systemFrame(extraType))
            assertInstanceOf(type, event, "extra.type=$extraType 应当解码成 " + type.simpleName)
            val system = event as SystemEvent
            assertEquals(extraType, system.eventType)
            assertEquals(255, system.base.type)
            assertEquals("100", system.base.targetId)
            assertEquals("m1", system.base.msgId)
            assertEquals(123L, system.base.msgTimestamp)
        }
    }

    @Test
    fun `未知系统事件落到 UnknownEvent 并保留 extraType`() {
        val event = EventDecoder.decode(systemFrame("future_event_type"))
        val unknown = assertInstanceOf(UnknownEvent::class.java, event)
        assertEquals(255, unknown.type)
        assertEquals("future_event_type", unknown.extraType)
    }

    @Test
    fun `body 缺失时仍产出强类型事件而不是 Unknown`() {
        // 契约把 extra.body 标成必填，但线上出现过空对象；丢了 body 不等于事件类型未知。
        val raw = top.regadpole.kook.serialization.KookJson.parseToJsonElement(
            """{"type":255,"extra":{"type":"added_reaction"}}"""
        ) as JsonObject
        val event = EventDecoder.decode(raw)
        assertInstanceOf(AddedReactionEvent::class.java, event)
        assertEquals("", (event as AddedReactionEvent).body.userId)
    }

    @Test
    fun `added_reaction 的 body 字段被完整解出`() {
        val body = """{"channel_id":"200","channel_type":2,"emoji":{"id":"e1","name":"smile"},"user_id":"300","msg_id":"m9"}"""
        val event = EventDecoder.decode(systemFrame("added_reaction", body))
        val added = assertInstanceOf(AddedReactionEvent::class.java, event)
        assertEquals("200", added.body.channelId)
        assertEquals(2, added.body.channelType)
        assertEquals("smile", added.body.emoji.name)
        assertEquals("300", added.body.userId)
        assertEquals("m9", added.body.msgId)
    }

    @Test
    fun `updated_message 的 body 保留 content 与 updated_at`() {
        val body = """{"channel_id":"200","content":"改过了","mention":[],"mention_all":false,"mention_here":false,"mention_roles":[],"updated_at":1700000000000,"msg_id":"m9","channel_type":1}"""
        val event = EventDecoder.decode(systemFrame("updated_message", body))
        val updated = assertInstanceOf(UpdatedMessageEvent::class.java, event)
        assertEquals("改过了", updated.body.content)
        assertEquals(1700000000000L, updated.body.updatedAt)
    }

    @Test
    fun `added_channel 的 body 把 is_category 当整数吃下`() {
        val body = """{"id":"200","name":"闲聊","user_id":"1","guild_id":"9","is_category":1,"parent_id":"0","level":2,"slow_mode":0,"topic":"","type":1}"""
        val event = EventDecoder.decode(systemFrame("added_channel", body))
        val added = assertInstanceOf(AddedChannelEvent::class.java, event)
        assertEquals("闲聊", added.body.name)
        assertEquals(1, added.body.isCategory)
        assertEquals(2, added.body.level)
    }

    @Test
    fun `message_btn_click 的 value 被解出`() {
        val body = """{"value":"refresh","msg_id":"m9","user_id":"300","target_id":"200"}"""
        val event = EventDecoder.decode(systemFrame("message_btn_click", body))
        val click = assertInstanceOf(MessageBtnClickEvent::class.java, event)
        assertEquals("refresh", click.body.value)
        assertEquals("300", click.body.userId)
    }

    @Test
    fun `7 种消息事件各自落到正确的类`() {
        val map = mapOf(
            1 to TextMessageEvent::class.java,
            2 to ImageMessageEvent::class.java,
            3 to VideoMessageEvent::class.java,
            4 to FileMessageEvent::class.java,
            9 to KMarkdownMessageEvent::class.java,
            10 to CardMessageEvent::class.java,
            12 to ItemMessageEvent::class.java,
        )
        map.forEach { (type, cls) ->
            val raw = buildJsonObject {
                put("type", type)
                put("channel_type", "GROUP")
                put("target_id", "200")
                put("author_id", "300")
                put("content", "hi")
                put("msg_id", "m1")
                put("msg_timestamp", 1)
                put("extra", buildJsonObject { put("type", type) })
            }
            val event = EventDecoder.decode(raw)
            assertInstanceOf(cls, event, "type=$type")
            assertEquals(type, (event as MessageEvent).type)
            assertEquals("hi", event.base.content)
        }
    }

    @Test
    fun `系统事件的 raw 保留全部原始字段`() {
        val event = EventDecoder.decode(systemFrame("added_reaction"))
        assertTrue(event.raw.containsKey("extra"))
        assertTrue(event.raw.containsKey("verify_token"))
    }
}
