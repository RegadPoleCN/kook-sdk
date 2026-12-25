// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * 契约与端点层的一致性测试（自动生成，勿手改）。
 *
 * 与 EndpointCoverageTest 使用同一张 operationId -> API 文件映射，但独立断言，
 * 防止覆盖测试被删除或绕过时失去最后一道契约守卫。
 */
internal class ApiParityTestGenerated {

    /** operationId -> API 文件名。 */
    private val operationFiles: Map<String, String> = mapOf(
        "asset-create" to "AssetApi.kt",
        "badge-guild" to "BadgeApi.kt",
        "blacklist-create" to "BlacklistApi.kt",
        "blacklist-delete" to "BlacklistApi.kt",
        "blacklist-list" to "BlacklistApi.kt",
        "channel-create" to "ChannelApi.kt",
        "channel-delete" to "ChannelApi.kt",
        "channel-kickout" to "ChannelApi.kt",
        "channel-list" to "ChannelApi.kt",
        "channel-move-user" to "ChannelApi.kt",
        "channel-role-create" to "ChannelApi.kt",
        "channel-role-delete" to "ChannelApi.kt",
        "channel-role-index" to "ChannelApi.kt",
        "channel-role-sync" to "ChannelApi.kt",
        "channel-role-update" to "ChannelApi.kt",
        "channel-update" to "ChannelApi.kt",
        "channel-user-list" to "ChannelApi.kt",
        "channel-view" to "ChannelApi.kt",
        "channel-user-get-joined-channel" to "ChannelUserApi.kt",
        "direct-message-add-reaction" to "DirectMessageApi.kt",
        "direct-message-create" to "DirectMessageApi.kt",
        "direct-message-delete" to "DirectMessageApi.kt",
        "direct-message-delete-reaction" to "DirectMessageApi.kt",
        "direct-message-list" to "DirectMessageApi.kt",
        "direct-message-reaction-list" to "DirectMessageApi.kt",
        "direct-message-update" to "DirectMessageApi.kt",
        "direct-message-view" to "DirectMessageApi.kt",
        "friend" to "FriendApi.kt",
        "friend-block" to "FriendApi.kt",
        "friend-delete" to "FriendApi.kt",
        "friend-handle-request" to "FriendApi.kt",
        "friend-request" to "FriendApi.kt",
        "friend-unblock" to "FriendApi.kt",
        "game" to "GameApi.kt",
        "game-activity" to "GameApi.kt",
        "game-create" to "GameApi.kt",
        "game-delete" to "GameApi.kt",
        "game-delete-activity" to "GameApi.kt",
        "game-update" to "GameApi.kt",
        "gateway-index" to "GatewayApi.kt",
        "guild-boost-history" to "GuildApi.kt",
        "guild-kickout" to "GuildApi.kt",
        "guild-leave" to "GuildApi.kt",
        "guild-list" to "GuildApi.kt",
        "guild-mute-create" to "GuildApi.kt",
        "guild-mute-delete" to "GuildApi.kt",
        "guild-mute-list" to "GuildApi.kt",
        "guild-nickname" to "GuildApi.kt",
        "guild-user-list" to "GuildApi.kt",
        "guild-view" to "GuildApi.kt",
        "guild-emoji-create" to "GuildEmojiApi.kt",
        "guild-emoji-delete" to "GuildEmojiApi.kt",
        "guild-emoji-list" to "GuildEmojiApi.kt",
        "guild-emoji-update" to "GuildEmojiApi.kt",
        "guild-role-create" to "GuildRoleApi.kt",
        "guild-role-delete" to "GuildRoleApi.kt",
        "guild-role-grant" to "GuildRoleApi.kt",
        "guild-role-list" to "GuildRoleApi.kt",
        "guild-role-revoke" to "GuildRoleApi.kt",
        "guild-role-update" to "GuildRoleApi.kt",
        "intimacy-index" to "IntimacyApi.kt",
        "intimacy-update" to "IntimacyApi.kt",
        "invite-create" to "InviteApi.kt",
        "invite-delete" to "InviteApi.kt",
        "invite-invitees" to "InviteApi.kt",
        "invite-list" to "InviteApi.kt",
        "message-add-reaction" to "MessageApi.kt",
        "message-create" to "MessageApi.kt",
        "message-delete" to "MessageApi.kt",
        "message-delete-reaction" to "MessageApi.kt",
        "message-list" to "MessageApi.kt",
        "message-pin" to "MessageApi.kt",
        "message-reaction-list" to "MessageApi.kt",
        "message-send-pipemsg" to "MessageApi.kt",
        "message-unpin" to "MessageApi.kt",
        "message-update" to "MessageApi.kt",
        "message-view" to "MessageApi.kt",
        "oauth2-token" to "OAuthApi.kt",
        "template-create" to "TemplateApi.kt",
        "template-delete" to "TemplateApi.kt",
        "template-list" to "TemplateApi.kt",
        "template-update" to "TemplateApi.kt",
        "category-list" to "ThreadApi.kt",
        "thread-create" to "ThreadApi.kt",
        "thread-delete" to "ThreadApi.kt",
        "thread-list" to "ThreadApi.kt",
        "thread-post" to "ThreadApi.kt",
        "thread-reply" to "ThreadApi.kt",
        "thread-view" to "ThreadApi.kt",
        "user-get-online-status" to "UserApi.kt",
        "user-me" to "UserApi.kt",
        "user-offline" to "UserApi.kt",
        "user-online" to "UserApi.kt",
        "user-view" to "UserApi.kt",
        "user-chat-create" to "UserChatApi.kt",
        "user-chat-delete" to "UserChatApi.kt",
        "user-chat-list" to "UserChatApi.kt",
        "user-chat-view" to "UserChatApi.kt",
        "voice-join" to "VoiceApi.kt",
        "voice-keep-alive" to "VoiceApi.kt",
        "voice-leave" to "VoiceApi.kt",
        "voice-list" to "VoiceApi.kt",
    )

    @Test
    fun everyContractOperationHasImplementation() {
        val missing = operationFiles.filterNot { (id, fileName) ->
            val file = apiFile(fileName) ?: return@filterNot true
            file.readText().contains(quoted(id))
        }.keys
        assertTrue(missing.isEmpty(), "缺少实现的端点: " + missing)
    }

    @Test
    fun everyImplementationIsNotStub() {
        val stubs = operationFiles.filter { (id, fileName) ->
            val file = apiFile(fileName) ?: return@filter true
            file.readText().contains("TODO(\"未实现：" + id + "\")")
        }.keys
        assertTrue(stubs.isEmpty(), "仍是 TODO 的端点: " + stubs)
    }

    private fun quoted(value: String): String = "\"" + value + "\""

    private fun apiFile(fileName: String): File? {
        val root = projectRoot() ?: return null
        val file = File(root, "kook-http/src/main/kotlin/top/regadpole/kook/http/api/" + fileName)
        return if (file.isFile) file else null
    }

    private fun projectRoot(): File? {
        var dir: File? = File("").absoluteFile
        while (dir != null) {
            if (File(dir, "contract/MANIFEST.json").isFile && File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        return null
    }
}
