// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.regadpole.kook.event.KookEvent
import top.regadpole.kook.event.UpdatedChannelEvent
import top.regadpole.kook.event.UpdatedGuildEvent
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.model.Channel
import top.regadpole.kook.model.Guild
import java.util.concurrent.ConcurrentHashMap

/**
 * 实体缓存。
 *
 * 存在的理由是限流：KOOK 的 GET 接口按桶限流，`/guild/view` 这类接口
 * 在命令里被反复调用会直接撞 429，而 429 累积会**导致 bot 被禁用**。
 *
 * 策略是"读穿 + 事件失效"：
 * - 未命中就拉一次并缓存；
 * - 收到 `updated_guild` / `updated_channel` 时把对应条目打掉，下次读时重拉。
 *
 * 不做定时刷新：KOOK 的更新事件覆盖得够全，轮询只是浪费配额。
 */
public class EntityCache(
    private val client: KookClient,
) {

    private val guilds = ConcurrentHashMap<String, Guild>()
    private val channels = ConcurrentHashMap<String, Channel>()

    /** 防止同一个 id 被并发拉取多次（缓存击穿）。 */
    private val guildLocks = ConcurrentHashMap<String, Mutex>()
    private val channelLocks = ConcurrentHashMap<String, Mutex>()

    /** 只读本地缓存，不触发网络请求。 */
    public fun guild(id: String): Guild? = guilds[id]

    /** 只读本地缓存，不触发网络请求。 */
    public fun channel(id: String): Channel? = channels[id]

    /** 读穿：未命中就拉取。 */
    public suspend fun guildOrFetch(id: String): Guild {
        guilds[id]?.let { return it }
        val lock = guildLocks.computeIfAbsent(id) { Mutex() }
        return lock.withLock {
            guilds[id] ?: client.guild.view(id).also { guilds[id] = it }
        }
    }

    /** 读穿：未命中就拉取。 */
    public suspend fun channelOrFetch(id: String): Channel {
        channels[id]?.let { return it }
        val lock = channelLocks.computeIfAbsent(id) { Mutex() }
        return lock.withLock {
            channels[id] ?: client.channel.view(id).also { channels[id] = it }
        }
    }

    /** 手动放入（例如自己刚创建完实体，省一次 GET）。 */
    public fun put(guild: Guild) {
        guilds[guild.id] = guild
    }

    /** 手动放入。 */
    public fun put(channel: Channel) {
        channels[channel.id] = channel
    }

    /** 打掉一个 guild。 */
    public fun invalidateGuild(id: String) {
        guilds.remove(id)
    }

    /** 打掉一个 channel。 */
    public fun invalidateChannel(id: String) {
        channels.remove(id)
    }

    /**
     * 用事件增量更新缓存。
     *
     * 只处理"实体本身变了"的两类事件；其余（消息、成员进出等）不影响这里。
     * 收到变更事件时**打掉**而不是合并：事件里的 body 是部分字段，
     * 拿它覆盖缓存会得到半新半旧的脏对象，比没有缓存更糟。
     */
    public fun onEvent(event: KookEvent) {
        when (event) {
            is UpdatedGuildEvent -> guilds.remove(event.body.id)
            is UpdatedChannelEvent -> channels.remove(event.body.id)
            else -> Unit
        }
    }

    /** 清空。 */
    public fun clear() {
        guilds.clear()
        channels.clear()
    }
}
