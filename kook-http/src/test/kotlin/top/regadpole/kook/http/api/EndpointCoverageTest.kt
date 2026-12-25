// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * 端点覆盖测试（自动生成，勿手改）。
 *
 * 由 tools/gen-endpoints.mjs 从契约生成。契约新增端点时本测试直接变红，
 * 强制 review 契约 diff —— 契约变更必须先过人工确认，不能被生成器静默吸收。
 */
internal class EndpointCoverageTest {

    /** operationId -> "METHOD expectedPath"（expectedPath 为去掉 /api/v3 前缀的 x-address）。 */
    private val endpoints: Map<String, String> = mapOf(
        "asset-create" to "POST /asset/create",
        "badge-guild" to "GET /badge/guild",
        "blacklist-create" to "POST /blacklist/create",
        "blacklist-delete" to "POST /blacklist/delete",
        "blacklist-list" to "GET /blacklist/list",
        "channel-create" to "POST /channel/create",
        "channel-delete" to "POST /channel/delete",
        "channel-kickout" to "POST /channel/kickout",
        "channel-list" to "GET /channel/list",
        "channel-move-user" to "POST /channel/move-user",
        "channel-role-create" to "POST /channel-role/create",
        "channel-role-delete" to "POST /channel-role/delete",
        "channel-role-index" to "GET /channel-role/index",
        "channel-role-sync" to "POST /channel-role/sync",
        "channel-role-update" to "POST /channel-role/update",
        "channel-update" to "POST /channel/update",
        "channel-user-list" to "GET /channel/user-list",
        "channel-view" to "GET /channel/view",
        "channel-user-get-joined-channel" to "GET /channel-user/get-joined-channel",
        "direct-message-add-reaction" to "POST /direct-message/add-reaction",
        "direct-message-create" to "POST /direct-message/create",
        "direct-message-delete" to "POST /direct-message/delete",
        "direct-message-delete-reaction" to "POST /direct-message/delete-reaction",
        "direct-message-list" to "GET /direct-message/list",
        "direct-message-reaction-list" to "GET /direct-message/reaction-list",
        "direct-message-update" to "POST /direct-message/update",
        "direct-message-view" to "GET /direct-message/view",
        "friend" to "GET /friend",
        "friend-block" to "POST /friend/block",
        "friend-delete" to "POST /friend/delete",
        "friend-handle-request" to "POST /friend/handle-request",
        "friend-request" to "POST /friend/request",
        "friend-unblock" to "POST /friend/unblock",
        "game" to "GET /game",
        "game-activity" to "POST /game/activity",
        "game-create" to "POST /game/create",
        "game-delete" to "POST /game/delete",
        "game-delete-activity" to "POST /game/delete-activity",
        "game-update" to "POST /game/update",
        "gateway-index" to "GET /gateway/index",
        "guild-boost-history" to "GET /guild-boost/history",
        "guild-kickout" to "POST /guild/kickout",
        "guild-leave" to "POST /guild/leave",
        "guild-list" to "GET /guild/list",
        "guild-mute-create" to "POST /guild-mute/create",
        "guild-mute-delete" to "POST /guild-mute/delete",
        "guild-mute-list" to "GET /guild-mute/list",
        "guild-nickname" to "POST /guild/nickname",
        "guild-user-list" to "GET /guild/user-list",
        "guild-view" to "GET /guild/view",
        "guild-emoji-create" to "POST /guild-emoji/create",
        "guild-emoji-delete" to "POST /guild-emoji/delete",
        "guild-emoji-list" to "GET /guild-emoji/list",
        "guild-emoji-update" to "POST /guild-emoji/update",
        "guild-role-create" to "POST /guild-role/create",
        "guild-role-delete" to "POST /guild-role/delete",
        "guild-role-grant" to "POST /guild-role/grant",
        "guild-role-list" to "GET /guild-role/list",
        "guild-role-revoke" to "POST /guild-role/revoke",
        "guild-role-update" to "POST /guild-role/update",
        "intimacy-index" to "GET /intimacy/index",
        "intimacy-update" to "POST /intimacy/update",
        "invite-create" to "POST /invite/create",
        "invite-delete" to "POST /invite/delete",
        "invite-invitees" to "GET /invite/invitees",
        "invite-list" to "GET /invite/list",
        "message-add-reaction" to "POST /message/add-reaction",
        "message-create" to "POST /message/create",
        "message-delete" to "POST /message/delete",
        "message-delete-reaction" to "POST /message/delete-reaction",
        "message-list" to "GET /message/list",
        "message-pin" to "POST /message/pin",
        "message-reaction-list" to "GET /message/reaction-list",
        "message-send-pipemsg" to "POST /message/send-pipemsg",
        "message-unpin" to "POST /message/unpin",
        "message-update" to "POST /message/update",
        "message-view" to "GET /message/view",
        "oauth2-token" to "POST /api/oauth2/token",
        "template-create" to "POST /template/create",
        "template-delete" to "POST /template/delete",
        "template-list" to "GET /template/list",
        "template-update" to "POST /template/update",
        "category-list" to "GET /category/list",
        "thread-create" to "POST /thread/create",
        "thread-delete" to "POST /thread/delete",
        "thread-list" to "GET /thread/list",
        "thread-post" to "GET /thread/post",
        "thread-reply" to "POST /thread/reply",
        "thread-view" to "GET /thread/view",
        "user-get-online-status" to "GET /user/get-online-status",
        "user-me" to "GET /user/me",
        "user-offline" to "POST /user/offline",
        "user-online" to "POST /user/online",
        "user-view" to "GET /user/view",
        "user-chat-create" to "POST /user-chat/create",
        "user-chat-delete" to "POST /user-chat/delete",
        "user-chat-list" to "GET /user-chat/list",
        "user-chat-view" to "GET /user-chat/view",
        "voice-join" to "POST /voice/join",
        "voice-keep-alive" to "POST /voice/keep-alive",
        "voice-leave" to "POST /voice/leave",
        "voice-list" to "GET /voice/list",
    )

    /** tag -> API 文件名。 */
    private val tagToApiFile: Map<String, String> = mapOf(
        "asset" to "AssetApi.kt",
        "badge" to "BadgeApi.kt",
        "blacklist" to "BlacklistApi.kt",
        "channel" to "ChannelApi.kt",
        "channel-user" to "ChannelUserApi.kt",
        "direct-message" to "DirectMessageApi.kt",
        "friend" to "FriendApi.kt",
        "game" to "GameApi.kt",
        "gateway" to "GatewayApi.kt",
        "guild" to "GuildApi.kt",
        "guild-emoji" to "GuildEmojiApi.kt",
        "guild-role" to "GuildRoleApi.kt",
        "intimacy" to "IntimacyApi.kt",
        "invite" to "InviteApi.kt",
        "message" to "MessageApi.kt",
        "oauth" to "OAuthApi.kt",
        "template" to "TemplateApi.kt",
        "thread" to "ThreadApi.kt",
        "user" to "UserApi.kt",
        "user-chat" to "UserChatApi.kt",
        "voice" to "VoiceApi.kt",
    )

    /** operationId -> tag。 */
    private val operationTags: Map<String, String> = mapOf(
        "asset-create" to "asset",
        "badge-guild" to "badge",
        "blacklist-create" to "blacklist",
        "blacklist-delete" to "blacklist",
        "blacklist-list" to "blacklist",
        "channel-create" to "channel",
        "channel-delete" to "channel",
        "channel-kickout" to "channel",
        "channel-list" to "channel",
        "channel-move-user" to "channel",
        "channel-role-create" to "channel",
        "channel-role-delete" to "channel",
        "channel-role-index" to "channel",
        "channel-role-sync" to "channel",
        "channel-role-update" to "channel",
        "channel-update" to "channel",
        "channel-user-list" to "channel",
        "channel-view" to "channel",
        "channel-user-get-joined-channel" to "channel-user",
        "direct-message-add-reaction" to "direct-message",
        "direct-message-create" to "direct-message",
        "direct-message-delete" to "direct-message",
        "direct-message-delete-reaction" to "direct-message",
        "direct-message-list" to "direct-message",
        "direct-message-reaction-list" to "direct-message",
        "direct-message-update" to "direct-message",
        "direct-message-view" to "direct-message",
        "friend" to "friend",
        "friend-block" to "friend",
        "friend-delete" to "friend",
        "friend-handle-request" to "friend",
        "friend-request" to "friend",
        "friend-unblock" to "friend",
        "game" to "game",
        "game-activity" to "game",
        "game-create" to "game",
        "game-delete" to "game",
        "game-delete-activity" to "game",
        "game-update" to "game",
        "gateway-index" to "gateway",
        "guild-boost-history" to "guild",
        "guild-kickout" to "guild",
        "guild-leave" to "guild",
        "guild-list" to "guild",
        "guild-mute-create" to "guild",
        "guild-mute-delete" to "guild",
        "guild-mute-list" to "guild",
        "guild-nickname" to "guild",
        "guild-user-list" to "guild",
        "guild-view" to "guild",
        "guild-emoji-create" to "guild-emoji",
        "guild-emoji-delete" to "guild-emoji",
        "guild-emoji-list" to "guild-emoji",
        "guild-emoji-update" to "guild-emoji",
        "guild-role-create" to "guild-role",
        "guild-role-delete" to "guild-role",
        "guild-role-grant" to "guild-role",
        "guild-role-list" to "guild-role",
        "guild-role-revoke" to "guild-role",
        "guild-role-update" to "guild-role",
        "intimacy-index" to "intimacy",
        "intimacy-update" to "intimacy",
        "invite-create" to "invite",
        "invite-delete" to "invite",
        "invite-invitees" to "invite",
        "invite-list" to "invite",
        "message-add-reaction" to "message",
        "message-create" to "message",
        "message-delete" to "message",
        "message-delete-reaction" to "message",
        "message-list" to "message",
        "message-pin" to "message",
        "message-reaction-list" to "message",
        "message-send-pipemsg" to "message",
        "message-unpin" to "message",
        "message-update" to "message",
        "message-view" to "message",
        "oauth2-token" to "oauth",
        "template-create" to "template",
        "template-delete" to "template",
        "template-list" to "template",
        "template-update" to "template",
        "category-list" to "thread",
        "thread-create" to "thread",
        "thread-delete" to "thread",
        "thread-list" to "thread",
        "thread-post" to "thread",
        "thread-reply" to "thread",
        "thread-view" to "thread",
        "user-get-online-status" to "user",
        "user-me" to "user",
        "user-offline" to "user",
        "user-online" to "user",
        "user-view" to "user",
        "user-chat-create" to "user-chat",
        "user-chat-delete" to "user-chat",
        "user-chat-list" to "user-chat",
        "user-chat-view" to "user-chat",
        "voice-join" to "voice",
        "voice-keep-alive" to "voice",
        "voice-leave" to "voice",
        "voice-list" to "voice",
    )

    @Test
    fun contractEndpointCountMatchesDesign() {
        assertEquals(102, endpoints.size)
    }

    @Test
    fun everyOperationIdAppearsInEndpointLayer() {
        val missing = endpoints.entries.filterNot { (id, signature) ->
            val file = apiFile(id) ?: return@filterNot true
            val source = file.readText()
            val path = signature.substringAfter(' ')
            source.contains(quoted(id)) &&
                source.contains(quoted(path)) &&
                !source.contains("TODO(\"未实现：" + id + "\")")
        }.map { it.key }
        assertTrue(missing.isEmpty(), "未实现或路径不符的端点: " + missing)
    }

    @Test
    fun endpointLayerHasNoUnknownOperations() {
        val found = Regex("\"([a-z0-9]+(?:-[a-z0-9]+)+)\"")
            .findAll(apiSource())
            .map { it.groupValues[1] }
            .toSet()
        val extra = found.filterNot { it in endpoints.keys }
        assertTrue(extra.isEmpty(), "契约里没有的操作名: " + extra)
    }

    @Test
    fun everyEndpointHasExpectedMethodAndPath() {
        val wrong = mutableListOf<String>()
        for ((id, signature) in endpoints) {
            val method = signature.substringBefore(' ')
            val path = signature.substringAfter(' ')
            val source = apiFile(id)?.readText().orEmpty()
            val found = Regex("http\\.(get|post|postAnonymous)\\(\\s*\"" + Regex.escape(path) + "\"")
                .find(source)?.groupValues?.get(1)
            val matched = when (method) {
                "GET" -> found == "get"
                else -> found == "post" || found == "postAnonymous"
            }
            if (!matched) wrong.add(id + ": expected " + method + " " + path + ", found " + found)
        }
        assertTrue(wrong.isEmpty(), "方法与路径不匹配的端点: " + wrong)
    }

    private fun apiFile(operationId: String): File? {
        val tag = operationTags[operationId] ?: return null
        val name = tagToApiFile[tag] ?: return null
        val dir = apiDir() ?: return null
        val file = File(dir, name)
        return if (file.isFile) file else null
    }

    private fun quoted(value: String): String = "\"" + value + "\""

    private fun apiSource(): String {
        val dir = apiDir() ?: return ""
        return dir.listFiles { f -> f.name.endsWith(".kt") }
            ?.joinToString("\n") { it.readText() }
            .orEmpty()
    }

    private fun apiDir(): File? {
        val root = projectRoot() ?: return null
        val dir = File(root, "kook-http/src/main/kotlin/top/regadpole/kook/http/api")
        return if (dir.isDirectory) dir else null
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
