// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * 三个执行器。
 *
 * 为什么不直接用 `Dispatchers.Default`：
 * - 网关读循环必须**单线程且固定**。`Dispatchers.Default.limitedParallelism(1)` 只保证并发度为 1，
 *   不保证固定线程；zlib 的 `java.util.zip.Inflater` 与 sn 重排都依赖"同一时刻只有一个线程碰它"。
 *   单线程执行器是唯一能给出这个保证的原语。
 * - handler 用**虚拟线程**：KOOK 的 handler 大多是阻塞式的（查数据库、调 HTTP），
 *   放在 `Dispatchers.Default`（CPU 核数个线程）上，64 个消费者会瞬间占满并饿死其它协程。
 *   虚拟线程让"64 个消费者 + 阻塞调用"变成廉价操作。
 *
 * [io] 默认借用 `Dispatchers.IO`，**不归本对象关闭**——关掉它会波及整个进程。
 */
public class KookDispatchers private constructor(
    /** 网关单线程。读循环、zlib、sn 全在这里。 */
    public val gateway: CoroutineDispatcher,
    /** IO 池，用于 HTTP 之外的阻塞 IO。 */
    public val io: CoroutineDispatcher,
    /** 事件 handler 池。虚拟线程，数量随需增长。 */
    public val handler: CoroutineDispatcher,
    private val owned: List<ExecutorService>,
) : AutoCloseable {

    /**
     * 关闭本对象自建的执行器。
     *
     * 只关自建的那几个；[io] 与用户传入的执行器不在此列。
     */
    override fun close() {
        for (executor in owned) {
            executor.shutdown()
            try {
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) executor.shutdownNow()
            } catch (_: InterruptedException) {
                executor.shutdownNow()
                Thread.currentThread().interrupt()
            }
        }
    }

    public companion object {
        /** 单线程执行器。线程名可读，便于 jstack 定位。 */
        public fun newSingleThread(name: String): CoroutineDispatcher {
            val executor = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, name).apply { isDaemon = true }
            }
            return executor.asCoroutineDispatcher()
        }

        /** 虚拟线程执行器（JDK 21+）。每个任务一个虚拟线程。 */
        public fun newVirtualThreads(name: String): CoroutineDispatcher {
            val executor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name(name + "-", 0).factory(),
            )
            return executor.asCoroutineDispatcher()
        }

        /** 默认组合：自建 gateway 与 handler，复用全局 IO 池。 */
        public fun defaults(): KookDispatchers {
            val gatewayExecutor = Executors.newSingleThreadExecutor { runnable ->
                Thread(runnable, "kook-gateway").apply { isDaemon = true }
            }
            val handlerExecutor = Executors.newThreadPerTaskExecutor(
                Thread.ofVirtual().name("kook-handler-", 0).factory(),
            )
            return KookDispatchers(
                gateway = gatewayExecutor.asCoroutineDispatcher(),
                io = Dispatchers.IO.limitedParallelism(64),
                handler = handlerExecutor.asCoroutineDispatcher(),
                owned = listOf(gatewayExecutor, handlerExecutor),
            )
        }

        /** 自定义组合。传入的执行器由调用方负责关闭。 */
        public fun of(
            gateway: CoroutineDispatcher,
            io: CoroutineDispatcher = Dispatchers.IO.limitedParallelism(64),
            handler: CoroutineDispatcher,
        ): KookDispatchers = KookDispatchers(gateway, io, handler, emptyList())
    }
}
