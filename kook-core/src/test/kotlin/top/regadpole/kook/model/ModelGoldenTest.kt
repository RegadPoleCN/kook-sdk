// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.serialization.KookJson

/**
 * 领域模型的 golden JSON 反序列化测试。
 *
 * 每个用例用一段**贴近线上真实返回**的 JSON，而不是按模型字段顺序手写的理想 JSON。
 * 契约里有 20 处字段类型冲突，只按模型手写输入等于自证：
 * 类型冲突永远测不出来。
 */
class ModelGoldenTest {

    private inline fun <reified T> decode(json: String): T = KookJson.decodeFromString<T>(json)

    @Test
    fun `User 吃下 string 与 integer 混合的 id 和 tag_info`() {
        // 真实 /user/me 返回：id 是字符串，但 tag_info 的 color 是字符串 "#FF0000"。
        val json = """{
            "id":"12345","username":"bot","identify_num":"0001","online":true,
            "os":"Linux","status":1,"avatar":"https://a.png","vip_avatar":"",
            "banner":"","roles":[1,2,3],"is_vip":false,"vip_amp":false,
            "bot":true,"bot_status":1,"mobile_verified":true,"is_sys":false,
            "joined_at":1700000000000,"active_time":1700000000000,
            "live_info":{"in_live":false,"audience_count":0,"live_thumb":"","live_start_time":0},
            "is_ai_reduce_noise":false,"is_personal_card_bg":false,
            "tag_info":{"color":"#FF0000","bg_color":"#00FF00","text":"官方"},
            "client_id":"abc","verified":true,"mobile_prefix":"86","mobile":"138****",
            "invited_count":0,"intent":[]
        }"""
        val user = decode<User>(json)
        assertEquals("12345", user.id)
        assertEquals("bot", user.username)
        assertTrue(user.online)
        assertTrue(user.bot)
        // roles 契约里声明为 [string]，线上给的是 [1,2,3]
        assertEquals(listOf("1", "2", "3"), user.roles)
        assertNotNull(user.liveInfo)
        assertFalse(user.liveInfo!!.inLive)
        assertNotNull(user.tagInfo)
        // tag_info 的 color / bg_color 是十六进制字符串，不是整数
        assertEquals("#FF0000", user.tagInfo!!.color)
        assertEquals("#00FF00", user.tagInfo!!.bgColor)
        assertEquals("官方", user.tagInfo!!.text)
        // 未建模的字段（client_id / verified / intent…）必须被 ignoreUnknownKeys 吃掉而不是抛异常
    }

    @Test
    fun `Guild 的 channels 里 channel id 声明成 integer 也能解`() {
        // guild/view 的 dataSchema 里 channels[].id 声明为 integer，guild/list 里是 string。
        val json = """{
            "id":"900","name":"我的服务器","topic":"","user_id":"1","icon":"",
            "notify_type":1,"region":"cn","enable_open":true,"open_id":"o1",
            "default_channel_id":"100","welcome_channel_id":"101",
            "boost_num":3,"level":2,
            "roles":[{"role_id":1,"name":"管理员","color":16711680,"position":1,
                       "hoist":1,"mentionable":1,"permissions":2147483647}],
            "channels":[{"id":100,"guild_id":"900","name":"闲聊","type":1,
                          "is_category":false,"level":1,"slow_mode":0}]
        }"""
        val guild = decode<Guild>(json)
        assertEquals("900", guild.id)
        assertTrue(guild.enableOpen)
        assertEquals(3, guild.boostNum)
        assertEquals(1, guild.roles!!.size)
        // permissions 是 31 位无符号，2147483647 正好是 Int.MAX_VALUE，不能溢出
        assertEquals(2147483647L, guild.roles!![0].permissions)
        assertEquals("100", guild.channels!![0].id)
    }

    @Test
    fun `Message 的 attachments 是 false 时变成空列表`() {
        // message/list 的实测：attachments 可能是 [null]、false 或缺省。
        val json = """{
            "id":"m1","type":1,"content":"hi","mention":[],"mention_all":false,
            "mention_roles":[],"mention_here":false,"embeds":[],"attachments":false,
            "create_at":1700000000000,"updated_at":0,"reactions":[],
            "author":{"id":"1","username":"u","identify_num":"1","online":true,
                       "avatar":"","vip_avatar":"","nickname":"","roles":[],"bot":false},
            "author_id":"1","image_name":"","read_status":true,"quote":null,
            "mention_info":null,"channel_id":"100"
        }"""
        val msg = decode<Message>(json)
        assertEquals("m1", msg.id)
        assertEquals(1, msg.type)
        assertTrue(msg.attachments.isEmpty())
        assertNotNull(msg.author)
        assertEquals("u", msg.author!!.username)
        assertNull(msg.quote)
    }

    @Test
    fun `Message 的 quote 与 attachments 都带内容时正常解出`() {
        val json = """{
            "id":"m2","type":9,"content":"**粗**","attachments":[{"type":"image",
            "url":"https://a.png","name":"a.png","size":1024}],
            "quote":{"id":"m1","type":1,"content":"原消息","create_at":1,
                       "author":{"id":"2","username":"v","identify_num":"2"}},
            "reactions":[{"emoji":{"id":"e1","name":"smile"},"count":3,"me":true}]
        }"""
        val msg = decode<Message>(json)
        assertEquals(1, msg.attachments.size)
        assertEquals("image", msg.attachments[0].type)
        assertEquals(1024L, msg.attachments[0].size)
        assertNotNull(msg.quote)
        assertEquals("原消息", msg.quote!!.content)
        assertEquals("2", msg.quote!!.author!!.id)
        assertEquals(3, msg.reactions[0].count)
        assertTrue(msg.reactions[0].me)
    }

    @Test
    fun `Channel 的 permission_overwrites 里 allow 与 deny 是 31 位无符号`() {
        val json = """{
            "id":"100","guild_id":"900","user_id":"1","parent_id":"0","name":"语音房",
            "topic":"","type":2,"level":1,"slow_mode":0,"is_category":false,
            "has_password":false,"limit_amount":0,"permission_sync":1,
            "permission_overwrites":[{"role_id":1,"allow":2147483648,"deny":0}],
            "permission_users":[],"voice_quality":"2","server_url":"",
            "is_readonly":false,"is_private":false,"is_master":false,
            "server_type":0,"mode":0
        }"""
        val ch = decode<Channel>(json)
        assertEquals("100", ch.id)
        assertEquals(2, ch.type)
        assertEquals(1, ch.permissionOverwrites.size)
        // bit31 = 2147483648 超出 Int 范围，必须走 Long
        assertEquals(2147483648L, ch.permissionOverwrites[0].allow)
    }

    @Test
    fun `Thread 的 tags 与 mention_part 保留成 JsonElement`() {
        val json = """{
            "id":"p1","status":1,"title":"公告","cover":"","post_id":"p1",
            "medias":[{"type":1,"src":"https://a.png","title":""}],
            "preview_content":"摘要","user":{"id":"1","username":"u"},
            "category":{"id":"c1","name":"分类","allow":0,"deny":0,"roles":[]},
            "tags":[{"id":1,"name":"tag"}],"content":"正文","mention":[],
            "mention_all":false,"mention_here":false,"mention_part":[{"id":"1"}],
            "mention_role_part":[],"channel_part":[],"item_part":[],
            "latest_active_time":2,"create_time":1,"is_updated":false,
            "content_deleted":false,"content_deleted_type":0,
            "collect_num":5,"post_count":3
        }"""
        val thread = decode<Thread>(json)
        assertEquals("p1", thread.id)
        assertEquals("公告", thread.title)
        assertEquals(1, thread.medias.size)
        assertEquals("c1", thread.category!!.id)
        assertEquals(1, thread.tags.size)
        assertEquals(1, thread.mentionPart.size)
        assertEquals(5, thread.collectNum)
    }

    @Test
    fun `KookPage 的 sort 三种形态都能解`() {
        // 契约里 sort 是 {id} / [] / 缺失 三种。
        val withObject = decode<KookPage<User>>("""{"items":[],"meta":{"page":1,"page_total":1,"page_size":50,"total":0},"sort":{"id":-1}}""")
        assertTrue(withObject.sort is JsonObject)
        val withArray = decode<KookPage<User>>("""{"items":[],"sort":[]}""")
        assertNotNull(withArray.sort)
        val missing = decode<KookPage<User>>("""{"items":[]}""")
        assertNull(missing.sort)
        assertEquals(1, missing.meta.page)
        assertEquals(50, missing.meta.pageSize)
    }

    @Test
    fun `GuildUserPage 与 InviteePage 的附加计数解出`() {
        val gu = decode<GuildUserPage>("""{"items":[],"meta":{"page":1,"page_total":1,"page_size":50,"total":7},"user_count":7,"online_count":3,"offline_count":4}""")
        assertEquals(7, gu.userCount)
        assertEquals(3, gu.onlineCount)
        assertEquals(4, gu.offlineCount)
        val inv = decode<InviteePage>("""{"items":[],"count":10,"keep_count":6,"loss_count":4}""")
        assertEquals(10, inv.count)
        assertEquals(6, inv.keepCount)
        assertEquals(4, inv.lossCount)
    }

    @Test
    fun `VoiceChannelInfo 的端口与 ssrc 是字符串 而 bitrate 是整数`() {
        // voice/join 的 dataSchema：ip/port/rtcp_port/audio_ssrc/audio_pt 是 string，
        // 只有 bitrate 声明为 integer——照抄「全是字符串」会把 bitrate 读成 0。
        val json = """{"ip":"1.2.3.4","port":"50000","rtcp_port":"50001",
            "rtcp_mux":true,"bitrate":"64000","audio_ssrc":"12345","audio_pt":"111"}"""
        val info = decode<VoiceChannelInfo>(json)
        assertEquals("1.2.3.4", info.ip)
        assertEquals("50000", info.port)
        assertEquals("50001", info.rtcpPort)
        assertTrue(info.rtcpMux)
        assertEquals(64000, info.bitrate)
        assertEquals("12345", info.audioSsrc)
        assertEquals("111", info.audioPt)
    }

    @Test
    fun `GuildMuteList 的 mic 与 headset 解出`() {
        val json = """{"mic":{"type":1,"user_ids":["1","2"]},"headset":{"type":2,"user_ids":["3"]}}"""
        val list = decode<GuildMuteList>(json)
        assertEquals(1, list.mic.type)
        assertEquals(listOf("1", "2"), list.mic.userIds)
        assertEquals(2, list.headset.type)
        assertEquals(listOf("3"), list.headset.userIds)
    }

    @Test
    fun `OAuthToken 的 expires_in 是整数且无信封`() {
        val json = """{"access_token":"tok","expires_in":7200,"token_type":"Bearer","scope":""}"""
        val token = decode<OAuthToken>(json)
        assertEquals("tok", token.accessToken)
        assertEquals(7200L, token.expiresIn)
        assertEquals("Bearer", token.tokenType)
    }
}
