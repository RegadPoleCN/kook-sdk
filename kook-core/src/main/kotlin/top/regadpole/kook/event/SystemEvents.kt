// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.event

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import top.regadpole.kook.model.Emoji
import top.regadpole.kook.model.PermissionOverwrite
import top.regadpole.kook.serialization.FlexibleBooleanSerializer
import top.regadpole.kook.serialization.FlexibleIntSerializer
import top.regadpole.kook.serialization.FlexibleLongSerializer
import top.regadpole.kook.serialization.FlexibleStringListSerializer
import top.regadpole.kook.serialization.FlexibleStringSerializer
import top.regadpole.kook.model.KookModel

/** 系统事件 `added_reaction` 的 `extra.body`（契约 schema `SystemEventAddedReaction`）。 */
@Serializable
public data class AddedReactionBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
    public val emoji: Emoji = Emoji(),
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
) : KookModel

/** 系统事件 `deleted_reaction` 的 `extra.body`（契约 schema `SystemEventDeletedReaction`）。 */
@Serializable
public data class DeletedReactionBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
    public val emoji: Emoji = Emoji(),
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
) : KookModel

/** 系统事件 `updated_message` 的 `extra.body`（契约 schema `SystemEventUpdatedMessage`）。 */
@Serializable
public data class UpdatedMessageBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val content: String = "",
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mention: List<String> = emptyList(),
    @SerialName("mention_all")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionAll: Boolean = false,
    @SerialName("mention_here")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mentionHere: Boolean = false,
    @SerialName("mention_roles")
    @Serializable(with = FlexibleStringListSerializer::class)
    public val mentionRoles: List<String> = emptyList(),
    @SerialName("updated_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val updatedAt: Long = 0L,
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
) : KookModel

/** 系统事件 `deleted_message` 的 `extra.body`（契约 schema `SystemEventDeletedMessage`）。 */
@Serializable
public data class DeletedMessageBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
) : KookModel

/** 系统事件 `added_channel` 的 `extra.body`（契约 schema `SystemEventAddedChannel`）。 */
@Serializable
public data class AddedChannelBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("is_category")
    @Serializable(with = FlexibleIntSerializer::class)
    public val isCategory: Int = 0,
    @SerialName("parent_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val parentId: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val level: Int = 0,
    @SerialName("slow_mode")
    @Serializable(with = FlexibleIntSerializer::class)
    public val slowMode: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    public val topic: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @SerialName("permission_overwrites")
    public val permissionOverwrites: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_users")
    public val permissionUsers: List<JsonElement> = emptyList(),
    @SerialName("permission_sync")
    @Serializable(with = FlexibleIntSerializer::class)
    public val permissionSync: Int = 0,
) : KookModel

/** 系统事件 `updated_channel` 的 `extra.body`（契约 schema `SystemEventUpdatedChannel`）。 */
@Serializable
public data class UpdatedChannelBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @SerialName("is_category")
    @Serializable(with = FlexibleIntSerializer::class)
    public val isCategory: Int = 0,
    @SerialName("parent_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val parentId: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val level: Int = 0,
    @SerialName("slow_mode")
    @Serializable(with = FlexibleIntSerializer::class)
    public val slowMode: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    public val topic: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @SerialName("permission_overwrites")
    public val permissionOverwrites: List<PermissionOverwrite> = emptyList(),
    @SerialName("permission_users")
    public val permissionUsers: List<JsonElement> = emptyList(),
    @SerialName("permission_sync")
    @Serializable(with = FlexibleIntSerializer::class)
    public val permissionSync: Int = 0,
) : KookModel

/** 系统事件 `deleted_channel` 的 `extra.body`（契约 schema `SystemEventDeletedChannel`）。 */
@Serializable
public data class DeletedChannelBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @SerialName("deleted_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val deletedAt: Long = 0L,
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
) : KookModel

/** 系统事件 `pinned_message` 的 `extra.body`（契约 schema `SystemEventPinnedMessage`）。 */
@Serializable
public data class PinnedMessageBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("operator_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val operatorId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
) : KookModel

/** 系统事件 `unpinned_message` 的 `extra.body`（契约 schema `SystemEventUnpinnedMessage`）。 */
@Serializable
public data class UnpinnedMessageBody(
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("operator_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val operatorId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("channel_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val channelType: Int = 0,
) : KookModel

/** 系统事件 `updated_private_message` 的 `extra.body`（契约 schema `SystemEventUpdatedPrivateMessage`）。 */
@Serializable
public data class UpdatedPrivateMessageBody(
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    @SerialName("target_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val content: String = "",
    @SerialName("updated_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val updatedAt: Long = 0L,
    @SerialName("chat_code")
    @Serializable(with = FlexibleStringSerializer::class)
    public val chatCode: String = "",
) : KookModel

/** 系统事件 `deleted_private_message` 的 `extra.body`（契约 schema `SystemEventDeletedPrivateMessage`）。 */
@Serializable
public data class DeletedPrivateMessageBody(
    @SerialName("chat_code")
    @Serializable(with = FlexibleStringSerializer::class)
    public val chatCode: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("author_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val authorId: String = "",
    @SerialName("target_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
    @SerialName("deleted_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val deletedAt: Long = 0L,
) : KookModel

/** 系统事件 `private_added_reaction` 的 `extra.body`（契约 schema `SystemEventPrivateAddedReaction`）。 */
@Serializable
public data class PrivateAddedReactionBody(
    public val emoji: Emoji = Emoji(),
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("chat_code")
    @Serializable(with = FlexibleStringSerializer::class)
    public val chatCode: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
) : KookModel

/** 系统事件 `private_deleted_reaction` 的 `extra.body`（契约 schema `SystemEventPrivateDeletedReaction`）。 */
@Serializable
public data class PrivateDeletedReactionBody(
    public val emoji: Emoji = Emoji(),
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("chat_code")
    @Serializable(with = FlexibleStringSerializer::class)
    public val chatCode: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
) : KookModel

/** 系统事件 `joined_guild` 的 `extra.body`（契约 schema `SystemEventJoinedGuild`）。 */
@Serializable
public data class JoinedGuildBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("joined_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val joinedAt: Long = 0L,
) : KookModel

/** 系统事件 `exited_guild` 的 `extra.body`（契约 schema `SystemEventExitedGuild`）。 */
@Serializable
public data class ExitedGuildBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("exited_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val exitedAt: Long = 0L,
) : KookModel

/** 系统事件 `updated_guild_member` 的 `extra.body`（契约 schema `SystemEventUpdatedGuildMember`）。 */
@Serializable
public data class UpdatedGuildMemberBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val nickname: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val username: String = "",
    @SerialName("identify_num")
    @Serializable(with = FlexibleStringSerializer::class)
    public val identifyNum: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val online: Boolean = false,
    @Serializable(with = FlexibleStringSerializer::class)
    public val avatar: String = "",
    @SerialName("vip_avatar")
    @Serializable(with = FlexibleStringSerializer::class)
    public val vipAvatar: String = "",
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val bot: Boolean = false,
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    @SerialName("mobile_verified")
    @Serializable(with = FlexibleBooleanSerializer::class)
    public val mobileVerified: Boolean = false,
    @Serializable(with = FlexibleStringListSerializer::class)
    public val roles: List<String> = emptyList(),
    @SerialName("boost_start_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val boostStartAt: Long = 0L,
) : KookModel

/** 系统事件 `guild_member_online` 的 `extra.body`（契约 schema `SystemEventGuildMemberOnline`）。 */
@Serializable
public data class GuildMemberOnlineBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("event_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val eventTime: Long = 0L,
    @Serializable(with = FlexibleStringListSerializer::class)
    public val guilds: List<String> = emptyList(),
) : KookModel

/** 系统事件 `guild_member_offline` 的 `extra.body`（契约 schema `SystemEventGuildMemberOffline`）。 */
@Serializable
public data class GuildMemberOfflineBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("event_time")
    @Serializable(with = FlexibleLongSerializer::class)
    public val eventTime: Long = 0L,
    @Serializable(with = FlexibleStringListSerializer::class)
    public val guilds: List<String> = emptyList(),
) : KookModel

/** 系统事件 `added_role` 的 `extra.body`（契约 schema `SystemEventAddedRole`）。 */
@Serializable
public data class AddedRoleBody(
    @SerialName("role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val color: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val position: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val hoist: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val mentionable: Int = 0,
    @Serializable(with = FlexibleLongSerializer::class)
    public val permissions: Long = 0L,
) : KookModel

/** 系统事件 `deleted_role` 的 `extra.body`（契约 schema `SystemEventDeletedRole`）。 */
@Serializable
public data class DeletedRoleBody(
    @SerialName("role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val color: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val position: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val hoist: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val mentionable: Int = 0,
    @Serializable(with = FlexibleLongSerializer::class)
    public val permissions: Long = 0L,
) : KookModel

/** 系统事件 `updated_role` 的 `extra.body`（契约 schema `SystemEventUpdatedRole`）。 */
@Serializable
public data class UpdatedRoleBody(
    @SerialName("role_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val roleId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val color: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val position: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val hoist: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val mentionable: Int = 0,
    @Serializable(with = FlexibleLongSerializer::class)
    public val permissions: Long = 0L,
) : KookModel

/** 系统事件 `updated_guild` 的 `extra.body`（契约 schema `SystemEventUpdatedGuild`）。 */
@Serializable
public data class UpdatedGuildBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val icon: String = "",
    @SerialName("notify_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val notifyType: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    public val region: String = "",
    @SerialName("enable_open")
    @Serializable(with = FlexibleIntSerializer::class)
    public val enableOpen: Int = 0,
    @SerialName("open_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val openId: String = "",
    @SerialName("default_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val defaultChannelId: String = "",
    @SerialName("welcome_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val welcomeChannelId: String = "",
) : KookModel

/** 系统事件 `deleted_guild` 的 `extra.body`（契约 schema `SystemEventDeletedGuild`）。 */
@Serializable
public data class DeletedGuildBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val icon: String = "",
    @SerialName("notify_type")
    @Serializable(with = FlexibleIntSerializer::class)
    public val notifyType: Int = 0,
    @Serializable(with = FlexibleStringSerializer::class)
    public val region: String = "",
    @SerialName("enable_open")
    @Serializable(with = FlexibleIntSerializer::class)
    public val enableOpen: Int = 0,
    @SerialName("open_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val openId: String = "",
    @SerialName("default_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val defaultChannelId: String = "",
    @SerialName("welcome_channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val welcomeChannelId: String = "",
) : KookModel

/** 系统事件 `added_block_list` 的 `extra.body`（契约 schema `SystemEventAddedBlockList`）。 */
@Serializable
public data class AddedBlockListBody(
    @SerialName("operator_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val operatorId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val remark: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
) : KookModel

/** 系统事件 `deleted_block_list` 的 `extra.body`（契约 schema `SystemEventDeletedBlockList`）。 */
@Serializable
public data class DeletedBlockListBody(
    @SerialName("operator_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val operatorId: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
) : KookModel

/** 系统事件 `added_emoji` 的 `extra.body`（契约 schema `SystemEventAddedEmoji`）。 */
@Serializable
public data class AddedEmojiBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
) : KookModel

/** 系统事件 `removed_emoji` 的 `extra.body`（契约 schema `SystemEventRemovedEmoji`）。 */
@Serializable
public data class RemovedEmojiBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
) : KookModel

/** 系统事件 `updated_emoji` 的 `extra.body`（契约 schema `SystemEventUpdatedEmoji`）。 */
@Serializable
public data class UpdatedEmojiBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val id: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val name: String = "",
) : KookModel

/** 系统事件 `joined_channel` 的 `extra.body`（契约 schema `SystemEventJoinedChannel`）。 */
@Serializable
public data class JoinedChannelBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("joined_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val joinedAt: Long = 0L,
) : KookModel

/** 系统事件 `exited_channel` 的 `extra.body`（契约 schema `SystemEventExitedChannel`）。 */
@Serializable
public data class ExitedChannelBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("channel_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val channelId: String = "",
    @SerialName("exited_at")
    @Serializable(with = FlexibleLongSerializer::class)
    public val exitedAt: Long = 0L,
) : KookModel

/** 系统事件 `user_updated` 的 `extra.body`（契约 schema `SystemEventUserUpdated`）。 */
@Serializable
public data class UserUpdatedBody(
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val username: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val avatar: String = "",
) : KookModel

/** 系统事件 `self_joined_guild` 的 `extra.body`（契约 schema `SystemEventSelfJoinedGuild`）。 */
@Serializable
public data class SelfJoinedGuildBody(
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
    @Serializable(with = FlexibleStringSerializer::class)
    public val state: String = "",
) : KookModel

/** 系统事件 `self_exited_guild` 的 `extra.body`（契约 schema `SystemEventSelfExitedGuild`）。 */
@Serializable
public data class SelfExitedGuildBody(
    @SerialName("guild_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val guildId: String = "",
) : KookModel

/** 系统事件 `message_btn_click` 的 `extra.body`（契约 schema `SystemEventMessageBtnClick`）。 */
@Serializable
public data class MessageBtnClickBody(
    @Serializable(with = FlexibleStringSerializer::class)
    public val value: String = "",
    @SerialName("msg_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val msgId: String = "",
    @SerialName("user_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val userId: String = "",
    @SerialName("target_id")
    @Serializable(with = FlexibleStringSerializer::class)
    public val targetId: String = "",
    @SerialName("user_info")
    public val userInfo: JsonElement? = null,
) : KookModel

/** `d.extra.type = "added_reaction"`。 */
public class AddedReactionEvent internal constructor(
    override val base: SystemEventBase,
    public val body: AddedReactionBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "added_reaction"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_reaction"`。 */
public class DeletedReactionEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedReactionBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_reaction"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_message"`。 */
public class UpdatedMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_message"`。 */
public class DeletedMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "added_channel"`。 */
public class AddedChannelEvent internal constructor(
    override val base: SystemEventBase,
    public val body: AddedChannelBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "added_channel"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_channel"`。 */
public class UpdatedChannelEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedChannelBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_channel"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_channel"`。 */
public class DeletedChannelEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedChannelBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_channel"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "pinned_message"`。 */
public class PinnedMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: PinnedMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "pinned_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "unpinned_message"`。 */
public class UnpinnedMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UnpinnedMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "unpinned_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_private_message"`。 */
public class UpdatedPrivateMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedPrivateMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_private_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_private_message"`。 */
public class DeletedPrivateMessageEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedPrivateMessageBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_private_message"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "private_added_reaction"`。 */
public class PrivateAddedReactionEvent internal constructor(
    override val base: SystemEventBase,
    public val body: PrivateAddedReactionBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "private_added_reaction"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "private_deleted_reaction"`。 */
public class PrivateDeletedReactionEvent internal constructor(
    override val base: SystemEventBase,
    public val body: PrivateDeletedReactionBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "private_deleted_reaction"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "joined_guild"`。 */
public class JoinedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: JoinedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "joined_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "exited_guild"`。 */
public class ExitedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: ExitedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "exited_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_guild_member"`。 */
public class UpdatedGuildMemberEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedGuildMemberBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_guild_member"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "guild_member_online"`。 */
public class GuildMemberOnlineEvent internal constructor(
    override val base: SystemEventBase,
    public val body: GuildMemberOnlineBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "guild_member_online"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "guild_member_offline"`。 */
public class GuildMemberOfflineEvent internal constructor(
    override val base: SystemEventBase,
    public val body: GuildMemberOfflineBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "guild_member_offline"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "added_role"`。 */
public class AddedRoleEvent internal constructor(
    override val base: SystemEventBase,
    public val body: AddedRoleBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "added_role"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_role"`。 */
public class DeletedRoleEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedRoleBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_role"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_role"`。 */
public class UpdatedRoleEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedRoleBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_role"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_guild"`。 */
public class UpdatedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_guild"`。 */
public class DeletedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "added_block_list"`。 */
public class AddedBlockListEvent internal constructor(
    override val base: SystemEventBase,
    public val body: AddedBlockListBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "added_block_list"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "deleted_block_list"`。 */
public class DeletedBlockListEvent internal constructor(
    override val base: SystemEventBase,
    public val body: DeletedBlockListBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "deleted_block_list"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "added_emoji"`。 */
public class AddedEmojiEvent internal constructor(
    override val base: SystemEventBase,
    public val body: AddedEmojiBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "added_emoji"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "removed_emoji"`。 */
public class RemovedEmojiEvent internal constructor(
    override val base: SystemEventBase,
    public val body: RemovedEmojiBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "removed_emoji"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "updated_emoji"`。 */
public class UpdatedEmojiEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UpdatedEmojiBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "updated_emoji"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "joined_channel"`。 */
public class JoinedChannelEvent internal constructor(
    override val base: SystemEventBase,
    public val body: JoinedChannelBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "joined_channel"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "exited_channel"`。 */
public class ExitedChannelEvent internal constructor(
    override val base: SystemEventBase,
    public val body: ExitedChannelBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "exited_channel"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "user_updated"`。 */
public class UserUpdatedEvent internal constructor(
    override val base: SystemEventBase,
    public val body: UserUpdatedBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "user_updated"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "self_joined_guild"`。 */
public class SelfJoinedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: SelfJoinedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "self_joined_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "self_exited_guild"`。 */
public class SelfExitedGuildEvent internal constructor(
    override val base: SystemEventBase,
    public val body: SelfExitedGuildBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "self_exited_guild"

    init {
        this.raw = raw
    }
}

/** `d.extra.type = "message_btn_click"`。 */
public class MessageBtnClickEvent internal constructor(
    override val base: SystemEventBase,
    public val body: MessageBtnClickBody,
    raw: JsonObject,
) : KookEventBase(), SystemEvent {
    override val eventType: String get() = "message_btn_click"

    init {
        this.raw = raw
    }
}
