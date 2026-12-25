// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.time.Instant
import java.util.concurrent.atomic.AtomicReferenceArray
import java.util.concurrent.atomic.LongAdder

/**
 * 事件丢失的原因。
 *
 * 这套分类是本模块丢失台账的核心：at-most-once 的代价是丢事件，
 * 但**丢不能静默**。KookyBot（`Client.kt:483`）收到帧就更新 sn，丢了没有任何痕迹；
 * 本 SDK 要求每一条丢失都有名字、有原因、有回调、有汇总。
 */
public enum class LossReason {
    /** 通道满且策略是 SHED。调大容量或改 BLOCK 可以避免。 */
    QUEUE_OVERFLOW,

    /** handler 超时被取消。 */
    HANDLER_TIMEOUT,

    /** handler 抛异常。事件被消费了但没处理成功。 */
    HANDLER_ERROR,

    /** 帧反序列化失败（契约缺口：type 8 音频事件在 contract/ 里没有对应模型）。 */
    DECODE_FAILED,

    /**
     * sn 出现空洞：中间那些帧没有到达。
     *
     * 这是上述六类之外的补充。原设计只有六类，但空洞是 at-most-once
     * 语义下最常见的丢失形态，归到任何一类都是错的：
     * 不是解析失败、不是 handler 问题、也不是 session 重建。
     * 不单列就只能静默，而"丢不能静默"是这套设计的核心。
     *
     * 注意它是**诊断记录不是审计台账**：乱序帧随后补到时，这条记录不会撤回。
     */
    SN_GAP,

    /** RECONNECT / session 重建时队列或暂存区未清空。协议要求，无法避免。 */
    SESSION_RESET,

    /** `stop()` 时队列或暂存区仍有剩余。 */
    SHUTDOWN_DISCARD,
}

/**
 * 一条丢失记录。
 *
 * [sn] 在解码失败时是该帧的 sn（可能为 -1，表示帧里连 sn 都没有）。
 */
public data class EventLoss(
    public val sn: Int,
    public val eventType: String?,
    public val reason: LossReason,
    public val detail: String? = null,
    public val at: Instant = Instant.now(),
) {
    override fun toString(): String {
        val type = eventType ?: "unknown"
        val extra = if (detail == null) "" else ", detail=" + detail
        return "EventLoss(sn=" + sn + ", type=" + type + ", reason=" + reason + extra + ")"
    }
}

/**
 * 丢失记账。
 *
 * 三条硬约束：
 * 1. [recordLoss] **不得阻塞、不得抛异常**——它跑在读循环路径上，阻塞就会制造新的丢失源。
 * 2. 计数与明细分离：明细有界（环形缓冲会被覆盖），计数用 [LongAdder] 单调递增。
 * 3. **不假装是审计日志**：默认只保最近 N 条。进程被 SIGKILL / OOM 时任何代码都来不及执行，
 *    要完整覆盖只能用落盘实现。
 */
public interface EventJournal {

    /** 记一条丢失。非阻塞、绝不抛异常。 */
    public fun recordLoss(loss: EventLoss)

    /** 热流：每条丢失立即推送。订阅者慢则丢，不影响记账。 */
    public val losses: SharedFlow<EventLoss>

    /** 累计丢失条数，环形缓冲被覆盖也不丢。 */
    public val lossCount: Long

    /** 取出并清空缓冲区的明细（`stop()` 内部调用）。 */
    public fun drain(): List<EventLoss>

    /**
     * 释放内部资源。
     *
     * 环形缓冲实现什么都不用做；落盘实现要在这里关掉写线程。
     * 默认空实现，因此老实现不需要改。
     */
    public fun close() {}

    public companion object {
        /** 默认实现：环形缓冲，只保留最近 [capacity] 条明细 + 完整计数。 */
        public fun ringBuffer(capacity: Int = 1024): EventJournal = RingBufferEventJournal(capacity)

        /**
         * 落盘实现：每条丢失追加一行到 [file]。
         *
         * 这是唯一能覆盖 `SIGKILL` / OOM / 断电的实现，代价是 IO 进入记账路径，
         * 因此写入走**独立单线程 + 有界队列**：队列满时退化为只计数，
         * 该退化本身也计入 [lossCount]。**默认不开启**，需要完整审计时才用。
         */
        public fun appending(file: java.nio.file.Path, capacity: Int = 4096): EventJournal =
            AppendingEventJournal(file, capacity)
    }
}

/**
 * 环形缓冲实现。
 *
 * 写入路径只有一次 [AtomicReferenceArray.set] 加一次计数自增，没有锁、没有分配
 * （[EventLoss] 由调用方构造），因此放在读循环里是安全的。
 */
public class RingBufferEventJournal(public val capacity: Int = 1024) : EventJournal {

    init {
        require(capacity > 0) { "capacity 必须为正数" }
    }

    private val slots = AtomicReferenceArray<EventLoss?>(capacity)
    private val cursor = java.util.concurrent.atomic.AtomicInteger(0)
    private val counter = LongAdder()

    /** 容量 64 的广播流：订阅者慢了就丢，绝不给记账路径施加背压。 */
    private val sink = MutableSharedFlow<EventLoss>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )

    override val losses: SharedFlow<EventLoss> = sink.asSharedFlow()

    override val lossCount: Long get() = counter.sum()

    override fun recordLoss(loss: EventLoss) {
        counter.increment()
        val index = Math.floorMod(cursor.getAndIncrement(), capacity)
        slots.set(index, loss)
        // tryEmit 永不挂起、永不失败（DROP_OLDEST），符合"记账路径不得阻塞"。
        sink.tryEmit(loss)
    }

    override fun drain(): List<EventLoss> {
        val out = ArrayList<EventLoss>(capacity)
        for (i in 0 until capacity) {
            val item = slots.getAndSet(i, null) ?: continue
            out.add(item)
        }
        out.sortBy { it.at }
        return out
    }

    /** 只读快照，不清空。[drain] 会清空，适合 `stop()`；这个适合随时查。 */
    public fun snapshot(): List<EventLoss> {
        val out = ArrayList<EventLoss>(capacity)
        for (i in 0 until capacity) {
            slots.get(i)?.let { out.add(it) }
        }
        out.sortBy { it.at }
        return out
    }
}

/**
 * 给 [EventJournal] 挂回调的装饰器。
 *
 * 单独一层而不是在 [RingBufferEventJournal] 里塞回调，是为了让"记账"和"通知"解耦：
 * 用户可以换成落盘实现，回调行为不变；也可以只换回调，不影响存储。
 *
 * 回调**同步执行在记账线程上**，因此它必须快速返回。
 */
public class CallbackEventJournal(
    private val delegate: EventJournal,
    private val callback: ((EventLoss) -> Unit)?,
) : EventJournal {

    override val losses: SharedFlow<EventLoss> get() = delegate.losses

    override val lossCount: Long get() = delegate.lossCount

    override fun recordLoss(loss: EventLoss) {
        delegate.recordLoss(loss)
        if (callback == null) return
        try {
            callback.invoke(loss)
        } catch (_: Throwable) {
            // 用户回调炸了不能反过来打断记账路径，静默吞掉。
        }
    }

    override fun drain(): List<EventLoss> = delegate.drain()

    override fun close(): Unit = delegate.close()
}

/**
 * 落盘实现。
 *
 * 写入路径只有一次 `ArrayBlockingQueue.offer`：队列满就丢弃并只计数，
 * **绝不在记账路径上做 IO**。真正的写文件发生在单独的守护线程里。
 *
 * 明细同时留在内存环形缓冲里，因此 [drain] 仍然可用（`stop()` 要返回它）。
 */
public class AppendingEventJournal(
    private val file: java.nio.file.Path,
    capacity: Int = 4096,
) : EventJournal {

    init {
        require(capacity > 0) { "capacity 必须为正数" }
    }

    private val buffer = RingBufferEventJournal(1024)
    private val queue = java.util.concurrent.ArrayBlockingQueue<Any>(capacity)
    private val dropped = LongAdder()
    private val poison = Any()

    private val writer = java.util.concurrent.Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "kook-event-journal").apply { isDaemon = true }
    }

    init {
        writer.execute { writeLoop() }
    }

    override val losses: SharedFlow<EventLoss> get() = buffer.losses

    override val lossCount: Long get() = buffer.lossCount + dropped.sum()

    override fun recordLoss(loss: EventLoss) {
        buffer.recordLoss(loss)
        // offer 永不阻塞；失败说明写线程跟不上，退化为计数。
        if (!queue.offer(loss)) dropped.increment()
    }

    override fun drain(): List<EventLoss> = buffer.drain()

    override fun close() {
        if (!queue.offer(poison)) {
            // 队列还满着，说明积压很多：放弃排空，直接停线程。
            writer.shutdownNow()
            return
        }
        writer.shutdown()
        try {
            writer.awaitTermination(2, java.util.concurrent.TimeUnit.SECONDS)
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        }
    }

    private fun writeLoop() {
        var out: java.io.BufferedWriter? = null
        try {
            file.toAbsolutePath().parent?.let { java.nio.file.Files.createDirectories(it) }
            out = java.nio.file.Files.newBufferedWriter(
                file,
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.APPEND,
            )
            while (true) {
                val item = queue.take()
                if (item === poison) break
                val loss = item as EventLoss
                try {
                    out.write(format(loss))
                    out.newLine()
                    out.flush()
                } catch (_: Throwable) {
                    dropped.increment()
                }
            }
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
        } catch (_: Throwable) {
            // 打不开文件：退化为纯内存记账，剩下的全部计为未落盘。
            while (true) {
                val item = queue.take()
                if (item === poison) break
                dropped.increment()
            }
        } finally {
            try {
                out?.close()
            } catch (_: Throwable) {
                // 关闭失败无能为力，也不该影响调用方。
            }
        }
    }

    private fun format(loss: EventLoss): String {
        val sb = StringBuilder()
        sb.append(loss.at).append('	').append(loss.reason.name)
        sb.append("	sn=").append(loss.sn)
        sb.append("	type=").append(loss.eventType ?: "-")
        loss.detail?.let { sb.append("	detail=").append(it.replace('\n', ' ')) }
        return sb.toString()
    }
}
