// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.CancellationException
import top.regadpole.kook.event.KookEvent
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.reflect.KClass

/**
 * 处理器优先级。
 *
 * 语义对齐 Bukkit，因为目标用户熟悉那套：HIGHEST 最先跑，MONITOR 最后跑且**只能观察**。
 */
public enum class Priority {
    HIGHEST,
    HIGH,
    NORMAL,
    LOW,
    LOWEST,

    /** 最后执行，且不能被取消（只观察）。 */
    MONITOR,
}

/** 订阅句柄。 */
public interface Subscription : AutoCloseable {
    override fun close()
}

/**
 * 事件总线。
 *
 * 三个设计约束：
 *
 * 1. **类型安全**：用 `reified` 取 [KClass] 注册，不用字符串事件名。
 *    字符串 map 拼错只会在运行时静默失效，是最难排查的一类 bug。
 * 2. **无串行保证**：同一事件的不同订阅者按优先级顺序执行，但**不同事件之间并发**，
 *    因此同一个 handler 可能被并发调用。需要串行的用户自己加锁。
 * 3. **异常隔离**：单个 handler 抛异常只上报，绝不影响其他 handler，也绝不断开网关。
 */
public class EventBus(
    /** handler 抛异常时的回调。默认丢弃（由上层计入 HANDLER_ERROR）。 */
    private val onHandlerError: ((KookEvent, Throwable) -> Unit)? = null,
) {

    private val handlers = ConcurrentHashMap<KClass<*>, CopyOnWriteArrayList<Registration>>()

    /**
     * 注册一个类型化处理器。
     *
     * ```
     * bot.on<TextMessageEvent> { event -> println(event.base.content) }
     * ```
     */
    public inline fun <reified T : KookEvent> on(
        priority: Priority = Priority.NORMAL,
        noinline handler: suspend (T) -> Unit,
    ): Subscription = register(T::class, priority, handler)

    @PublishedApi
    internal fun <T : KookEvent> register(
        type: KClass<T>,
        priority: Priority,
        handler: suspend (T) -> Unit,
    ): Subscription {
        val list = handlers.computeIfAbsent(type) { CopyOnWriteArrayList() }
        @Suppress("UNCHECKED_CAST")
        val registration = Registration(priority, handler as suspend (Any) -> Unit)
        list.add(registration)

        // MONITOR 不能取消：close() 什么都不做，句柄退化成空对象。
        if (priority == Priority.MONITOR) {
            return object : Subscription {
                override fun close() = Unit
            }
        }
        return object : Subscription {
            override fun close() {
                if (registration.removed.compareAndSet(false, true)) {
                    list.remove(registration)
                }
            }
        }
    }

    /** 已注册的处理器总数，用于诊断。 */
    public val size: Int get() = handlers.values.sumOf { it.size }

    /**
     * 分发一个事件。
     *
     * 匹配规则用 `isAssignableFrom`：注册 [KookEvent] 能收到全部事件，
     * 注册 `MessageEvent` 能收到 7 种消息事件，注册具体类型只收那一种。
     *
     * 处理器**顺序执行**（保证优先级有意义），单个异常被吞掉后继续下一个。
     */
    public suspend fun dispatch(event: KookEvent) {
        val matched = ArrayList<Registration>(4)
        for ((type, list) in handlers) {
            if (type.isInstance(event)) {
                for (registration in list) {
                    if (!registration.removed.get()) matched.add(registration)
                }
            }
        }
        if (matched.isEmpty()) return

        // 稳定的优先级排序：数量很小（通常个位数），插入排序足够。
        matched.sortBy { it.priority.ordinal }

        for (registration in matched) {
            try {
                registration.invoke(event)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onHandlerError?.invoke(event, e)
            }
        }
    }

    /** 清空全部注册。 */
    public fun clear() {
        handlers.clear()
    }

    private class Registration(
        val priority: Priority,
        handler: suspend (Any) -> Unit,
    ) {
        @Suppress("UNCHECKED_CAST")
        val invoke: suspend (KookEvent) -> Unit = handler as suspend (KookEvent) -> Unit
        val removed = AtomicBoolean(false)
    }
}
