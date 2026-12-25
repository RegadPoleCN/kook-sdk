// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.cancellation.CancellationException
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap

/** 会话键：同一个用户可以同时开多个不同用途的会话。 */
public data class SessionKey(public val userId: String, public val key: String)

/** 一次等待的结果。 */
public sealed interface Answer {
    /** 用户回复了。 */
    public data class Reply(public val content: String) : Answer

    /** 超时，用户没回。 */
    public data object Timeout : Answer
}

/**
 * 多轮对话会话。
 *
 * 典型用法：命令里问「请输入新昵称」，然后 `sessions.await(userId, 30.seconds)`
 * 阻塞等待该用户的下一条消息。
 *
 * 实现是 `ConcurrentHashMap<SessionKey, CompletableDeferred<String>>`，
 * **必须在超时后清理**，否则长时间运行的 bot 会积累上百万个死键——
 * 这是这类 API 最常见的泄漏点。
 */
public class SessionManager {

    private val pending = ConcurrentHashMap<SessionKey, CompletableDeferred<String>>()

    /**
     * 开启一个会话槽位。
     *
     * 同一 (userId, key) 重复调用会**替换**旧槽位，旧等待者收到 [Answer.Timeout]。
     */
    public fun session(userId: String, key: String = "default"): SessionKey {
        val sessionKey = SessionKey(userId, key)
        pending.put(sessionKey, CompletableDeferred())?.cancel()
        return sessionKey
    }

    /**
     * 等待用户回复。
     *
     * 无论成功、超时还是取消，**都会清理槽位**。
     */
    public suspend fun await(userId: String, timeout: Duration, key: String = "default"): Answer {
        val sessionKey = SessionKey(userId, key)
        val deferred = pending.computeIfAbsent(sessionKey) { CompletableDeferred() }
        return try {
            val result = withTimeoutOrNull(timeout.toMillis()) { deferred.await() }
            if (result == null) Answer.Timeout else Answer.Reply(result)
        } catch (e: CancellationException) {
            // 槽位被 clear() 或新的 session() 取消：对调用方来说是「没等到」，不是协程被取消。
            // 但如果外层协程本身已不在活动状态，必须原样抛出，否则会吞掉真正的取消。
            if (!currentCoroutineContext().isActive) throw e
            Answer.Timeout
        } finally {
            // 只有当前槽位还是自己时才移除，避免误删别人刚建的新槽。
            pending.remove(sessionKey, deferred)
        }
    }

    /**
     * 投递一条用户消息。
     *
     * 返回 true 表示确实有等待者在等；false 表示没有会话，消息应当走正常的事件流。
     */
    public fun offer(userId: String, content: String, key: String = "default"): Boolean {
        val sessionKey = SessionKey(userId, key)
        val deferred = pending[sessionKey] ?: return false
        val delivered = deferred.complete(content)
        if (delivered) pending.remove(sessionKey, deferred)
        return delivered
    }

    /** 当前挂起的会话数，用于诊断泄漏。 */
    public val size: Int get() = pending.size

    /** 清空全部会话（停止 bot 时调用）。等待者收到 [Answer.Timeout]。 */
    public fun clear() {
        pending.values.forEach { it.cancel() }
        pending.clear()
    }
}
