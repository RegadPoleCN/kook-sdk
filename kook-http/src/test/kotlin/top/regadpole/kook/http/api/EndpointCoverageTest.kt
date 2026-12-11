package top.regadpole.kook.http.api

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File

/**
 * 端点覆盖测试（自动生成，勿手改）。
 *
 * 由 tools/gen-endpoints.mjs 从契约生成。契约新增端点时本测试直接变红，
 * 强制 review 契约 diff —— 这是 DESIGN 第 8 节第 3 条的全部目的。
 */
internal class EndpointCoverageTest {

    /** operationId -> "METHOD path"。契约里的全部 ' + endpoints.length + ' 个端点。 */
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
        "oauth2-token" to "POST /token",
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

    @Test
    fun contractEndpointCountMatchesDesign() {
        assertEquals(102, endpoints.size)
    }

    @Test
    fun everyOperationIdAppearsInEndpointLayer() {
        val source = apiSource()
        val missing = endpoints.keys.filterNot { source.contains("\"" + it + "\"") }
        assertTrue(missing.isEmpty(), "未实现的端点: " + missing)
    }

    @Test
    fun endpointLayerHasNoUnknownOperations() {
        val source = apiSource()
        val known = endpoints.keys
        val found = Regex("\"([a-z0-9]+(?:-[a-z0-9]+)+)\"")
            .findAll(source)
            .map { it.groupValues[1] }
            .toSet()
        val extra = found.filterNot { it in known }
        assertTrue(extra.isEmpty(), "契约里没有的操作名: " + extra)
    }

    private fun apiSource(): String {
        val root = projectRoot() ?: run {
            assumeTrue(false, "找不到仓库根目录，跳过")
            return ""
        }
        val dir = File(root, "kook-http/src/main/kotlin/top/regadpole/kook/http/api")
        assertTrue(dir.isDirectory, "端点层目录不存在: " + dir)
        return dir.listFiles { f -> f.name.endsWith(".kt") }
            ?.joinToString("\n") { it.readText() }
            .orEmpty()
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
