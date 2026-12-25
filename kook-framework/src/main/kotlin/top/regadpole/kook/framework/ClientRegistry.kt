// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.runBlocking
import java.util.concurrent.ConcurrentHashMap

/**
 * 多实例管理。**只是便利容器，不改变 [KookBot] 的任何语义**。
 *
 * 设计取舍：
 * - **不改 [KookBot.default]**。registry 与全局单例是两条独立的路，
 *   让 registry 顺手写 default 会造成「我注册了三个 bot，default 是哪一个」的隐式耦合。
 * - **重名注册抛异常**而不是覆盖。覆盖会静默丢弃一个已经 start() 的实例，
 *   它的网关线程还在跑，调用方却再也拿不到句柄。
 * - [startAll] 失败要**回滚**：把已经启动的逐个 stop() 再抛，不留半启动状态。
 *   半启动的进程最难排查——它在收事件、在打日志，但没有人在等它。
 */
public class ClientRegistry : AutoCloseable {

    private val bots = ConcurrentHashMap<String, KookBot>()

    /** 注册并**立即构造**（尚未 start()）。重名抛 [IllegalStateException]。 */
    public fun register(name: String, config: KookBotConfig): KookBot {
        require(name.isNotBlank()) { "name 不能为空" }
        val bot = KookBot(config)
        val previous = bots.putIfAbsent(name, bot)
        if (previous != null) {
            error("ClientRegistry 里已有名为 \"" + name + "\" 的实例，不允许重复注册")
        }
        return bot
    }

    public operator fun get(name: String): KookBot? = bots[name]

    public fun require(name: String): KookBot = bots[name]
        ?: error("ClientRegistry 里没有名为 \"" + name + "\" 的实例")

    public fun names(): Set<String> = bots.keys.toSet()

    public val size: Int get() = bots.size

    /**
     * 启动全部实例。任一失败则把**本次已启动的**全部停掉再抛。
     *
     * 注意：不并发启动。多实例共享同一条网络栈时并发启动会把限流桶和
     * 网关握手搅在一起，串行启动的代价（每个几十毫秒）不值得换这个风险。
     */
    public suspend fun startAll() {
        val started = mutableListOf<KookBot>()
        try {
            for (bot in bots.values) {
                bot.start()
                started += bot
            }
        } catch (e: Throwable) {
            started.forEach { runCatching { it.stop() } }
            throw e
        }
    }

    public suspend fun stopAll() {
        var first: Throwable? = null
        for (bot in bots.values) {
            try {
                bot.stop()
            } catch (e: Throwable) {
                if (first == null) first = e else first.addSuppressed(e)
            }
        }
        first?.let { throw it }
    }

    /** 移除并停止单个实例。 */
    public suspend fun unregister(name: String): Boolean {
        val bot = bots.remove(name) ?: return false
        bot.stop()
        return true
    }

    override fun close() {
        runBlocking { stopAll() }
        bots.clear()
    }
}