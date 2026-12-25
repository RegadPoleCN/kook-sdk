// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * 事件解码器：把网关/Webhook 的 `d` 对象转成强类型 [KookEvent]。
 *
 * **为什么手写判别链而不是用契约的 `EventD.oneOf`**：
 * 1. kotlinx.serialization 的 `oneOf` 是"逐个尝试，第一个成功的算"，对 41 个分支
 *    意味着最坏 41 次完整反序列化；而且字段大量可空时**第一个分支几乎总是成功**，
 *    结果永远是 AddedReaction。
 * 2. 契约有 20 处类型冲突（见 contract/openapi/kook-openapi.json 的 x-id-rule），oneOf 无法表达"哪个字段是判别式"。
 * 3. 判别式是明确的：`d.type == 255` → 系统事件，再看 `d.extra.type` 字符串。
 *
 * 任何解析失败都返回 [UnknownEvent]，**绝不抛异常**——一个畸形帧不能让整个连接停摆。
 */
public object EventDecoder {

    /** 解析 `d` 对象。[sn] 仅网关有，Webhook 传 -1。 */
    public fun decode(d: JsonObject, sn: Int = -1): KookEvent {
        val type = (d["type"] as? JsonPrimitive)?.intOrNull
        return when {
            type == null -> UnknownEvent(sn, null, null, d)
            type == 255 -> decodeSystem(d, sn)
            type in 1..12 -> decodeMessage(d, type, sn)
            else -> UnknownEvent(sn, type, null, d)
        }
    }

    private fun decodeSystem(d: JsonObject, sn: Int): KookEvent {
        val extra = d["extra"] as? JsonObject ?: return UnknownEvent(sn, 255, null, d)
        val evType = (extra["type"] as? JsonPrimitive)?.content ?: return UnknownEvent(sn, 255, null, d)
        val base = runCatching {
            top.regadpole.kook.serialization.KookJson.decodeFromJsonElement(
                SystemEventBase.serializer(),
                d,
            )
        }.getOrNull() ?: SystemEventBase()
        return buildSystem(evType, base, extra, d, sn)
    }

    @Suppress("CyclomaticComplexMethod", "LongMethod")
    private fun buildSystem(
        evType: String,
        base: SystemEventBase,
        extra: JsonObject,
        raw: JsonObject,
        sn: Int,
    ): KookEvent {
        val body = extra["body"] as? JsonObject ?: JsonObject(emptyMap())
        fun <T> bodyOf(serializer: kotlinx.serialization.KSerializer<T>): T? = runCatching {
            top.regadpole.kook.serialization.KookJson.decodeFromJsonElement(serializer, body)
        }.getOrNull()

        return when (evType) {
            "added_reaction" -> bodyOf(AddedReactionBody.serializer())?.let {
                AddedReactionEvent(base, it, raw)
            }
            "deleted_reaction" -> bodyOf(DeletedReactionBody.serializer())?.let {
                DeletedReactionEvent(base, it, raw)
            }
            "updated_message" -> bodyOf(UpdatedMessageBody.serializer())?.let {
                UpdatedMessageEvent(base, it, raw)
            }
            "deleted_message" -> bodyOf(DeletedMessageBody.serializer())?.let {
                DeletedMessageEvent(base, it, raw)
            }
            "added_channel" -> bodyOf(AddedChannelBody.serializer())?.let {
                AddedChannelEvent(base, it, raw)
            }
            "updated_channel" -> bodyOf(UpdatedChannelBody.serializer())?.let {
                UpdatedChannelEvent(base, it, raw)
            }
            "deleted_channel" -> bodyOf(DeletedChannelBody.serializer())?.let {
                DeletedChannelEvent(base, it, raw)
            }
            "pinned_message" -> bodyOf(PinnedMessageBody.serializer())?.let {
                PinnedMessageEvent(base, it, raw)
            }
            "unpinned_message" -> bodyOf(UnpinnedMessageBody.serializer())?.let {
                UnpinnedMessageEvent(base, it, raw)
            }
            "updated_private_message" -> bodyOf(UpdatedPrivateMessageBody.serializer())?.let {
                UpdatedPrivateMessageEvent(base, it, raw)
            }
            "deleted_private_message" -> bodyOf(DeletedPrivateMessageBody.serializer())?.let {
                DeletedPrivateMessageEvent(base, it, raw)
            }
            "private_added_reaction" -> bodyOf(PrivateAddedReactionBody.serializer())?.let {
                PrivateAddedReactionEvent(base, it, raw)
            }
            "private_deleted_reaction" -> bodyOf(PrivateDeletedReactionBody.serializer())?.let {
                PrivateDeletedReactionEvent(base, it, raw)
            }
            "joined_guild" -> bodyOf(JoinedGuildBody.serializer())?.let {
                JoinedGuildEvent(base, it, raw)
            }
            "exited_guild" -> bodyOf(ExitedGuildBody.serializer())?.let {
                ExitedGuildEvent(base, it, raw)
            }
            "updated_guild_member" -> bodyOf(UpdatedGuildMemberBody.serializer())?.let {
                UpdatedGuildMemberEvent(base, it, raw)
            }
            "guild_member_online" -> bodyOf(GuildMemberOnlineBody.serializer())?.let {
                GuildMemberOnlineEvent(base, it, raw)
            }
            "guild_member_offline" -> bodyOf(GuildMemberOfflineBody.serializer())?.let {
                GuildMemberOfflineEvent(base, it, raw)
            }
            "added_role" -> bodyOf(AddedRoleBody.serializer())?.let {
                AddedRoleEvent(base, it, raw)
            }
            "deleted_role" -> bodyOf(DeletedRoleBody.serializer())?.let {
                DeletedRoleEvent(base, it, raw)
            }
            "updated_role" -> bodyOf(UpdatedRoleBody.serializer())?.let {
                UpdatedRoleEvent(base, it, raw)
            }
            "updated_guild" -> bodyOf(UpdatedGuildBody.serializer())?.let {
                UpdatedGuildEvent(base, it, raw)
            }
            "deleted_guild" -> bodyOf(DeletedGuildBody.serializer())?.let {
                DeletedGuildEvent(base, it, raw)
            }
            "added_block_list" -> bodyOf(AddedBlockListBody.serializer())?.let {
                AddedBlockListEvent(base, it, raw)
            }
            "deleted_block_list" -> bodyOf(DeletedBlockListBody.serializer())?.let {
                DeletedBlockListEvent(base, it, raw)
            }
            "added_emoji" -> bodyOf(AddedEmojiBody.serializer())?.let {
                AddedEmojiEvent(base, it, raw)
            }
            "removed_emoji" -> bodyOf(RemovedEmojiBody.serializer())?.let {
                RemovedEmojiEvent(base, it, raw)
            }
            "updated_emoji" -> bodyOf(UpdatedEmojiBody.serializer())?.let {
                UpdatedEmojiEvent(base, it, raw)
            }
            "joined_channel" -> bodyOf(JoinedChannelBody.serializer())?.let {
                JoinedChannelEvent(base, it, raw)
            }
            "exited_channel" -> bodyOf(ExitedChannelBody.serializer())?.let {
                ExitedChannelEvent(base, it, raw)
            }
            "user_updated" -> bodyOf(UserUpdatedBody.serializer())?.let {
                UserUpdatedEvent(base, it, raw)
            }
            "self_joined_guild" -> bodyOf(SelfJoinedGuildBody.serializer())?.let {
                SelfJoinedGuildEvent(base, it, raw)
            }
            "self_exited_guild" -> bodyOf(SelfExitedGuildBody.serializer())?.let {
                SelfExitedGuildEvent(base, it, raw)
            }
            "message_btn_click" -> bodyOf(MessageBtnClickBody.serializer())?.let {
                MessageBtnClickEvent(base, it, raw)
            }
            else -> UnknownEvent(sn, 255, evType, raw)
        } ?: UnknownEvent(sn, 255, evType, raw)
    }

    private fun decodeMessage(d: JsonObject, type: Int, sn: Int): KookEvent {
        val base = runCatching {
            top.regadpole.kook.serialization.KookJson.decodeFromJsonElement(
                MessageEventBase.serializer(),
                d,
            )
        }.getOrNull() ?: MessageEventBase()
        val extraElement = d["extra"] as? JsonObject ?: JsonObject(emptyMap())
        val extra = runCatching {
            top.regadpole.kook.serialization.KookJson.decodeFromJsonElement(
                MessageExtra.serializer(),
                extraElement,
            )
        }.getOrNull() ?: MessageExtra()

        return when (type) {
            1 -> TextMessageEvent(base, extra, d)
            2 -> ImageMessageEvent(base, extra, d)
            3 -> VideoMessageEvent(base, extra, d)
            4 -> FileMessageEvent(base, extra, d)
            9 -> KMarkdownMessageEvent(base, extra, d)
            10 -> CardMessageEvent(base, extra, d)
            12 -> ItemMessageEvent(base, extra, (d["content"] as? JsonObject), d)
            else -> UnknownEvent(sn, type, null, d)
        }
    }

    /** 把 `d` 的 `type` 取成整数，供判别用。 */
    internal fun typeOf(d: JsonObject): Int? = (d["type"] as? JsonPrimitive)?.intOrNull

    /** 把 `d.extra.type` 取成字符串。 */
    internal fun extraTypeOf(d: JsonObject): String? =
        ((d["extra"] as? JsonObject)?.get("type") as? JsonPrimitive)?.content

    /** 便捷方法：直接从 `JsonElement` 解析。 */
    public fun decode(element: JsonElement, sn: Int = -1): KookEvent =
        when (element) {
            is JsonObject -> decode(element, sn)
            else -> UnknownEvent(sn, null, null, JsonObject(emptyMap()))
        }
}
