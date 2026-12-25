// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.concurrent.CopyOnWriteArrayList

/**
 * 执行器选择。
 *
 * 这两条不是「能跑就行」的细节：
 * - handler 必须跑在**虚拟线程**上。用 Dispatchers.Default 会让阻塞式 handler 把
 *   CPU 池占满，网关读循环跟着饿死，表现为「心跳超时但 CPU 不高」。
 * - gateway 必须是**单线程**。zlib 的 Inflater、sn 水位、写 socket 都不是线程安全的。
 */
internal class KookDispatchersTest {

    @Test
    fun `handler 池跑在虚拟线程上`() = runBlocking {
        val dispatchers = KookDispatchers.defaults()
        try {
            val names = CopyOnWriteArrayList<String>()
            val jobs = (1..8).map {
                launch(dispatchers.handler) {
                    val thread = Thread.currentThread()
                    assertTrue(thread.isVirtual, "handler 线程必须是虚拟线程，实际 " + thread)
                    names += thread.name
                }
            }
            jobs.joinAll()
            assertEquals(8, names.size)
            assertTrue(names.all { it.startsWith("kook-handler-") }, "线程名 " + names)
        } finally {
            dispatchers.close()
        }
    }

    @Test
    fun `gateway 是单线程且不共享`() = runBlocking {
        val dispatchers = KookDispatchers.defaults()
        try {
            val threads = CopyOnWriteArrayList<Thread>()
            val jobs = (1..20).map {
                launch(dispatchers.gateway) { threads += Thread.currentThread() }
            }
            jobs.joinAll()
            // 按 Thread 对象判同，不按线程名。Gradle 的 Test 任务默认开断言，
            // kotlinx.coroutines 检测到断言后会启用 DEBUG 的 CoroutineId，把正在跑协程的
            // 线程名临时改成 "kook-gateway @coroutine#N"；joinAll 返回时最后一帧可能还没恢复。
            val distinct = threads.distinct()
            assertEquals(1, distinct.size, "gateway 必须固定在一个线程上，实际 " + distinct)
            assertEquals("kook-gateway", distinct.single().name.substringBefore(" @coroutine#"))
            assertFalse(threads.first().isVirtual, "网关线程应当是平台线程，便于 jstack 定位")

            val another = KookDispatchers.defaults()
            try {
                val otherThreads = CopyOnWriteArrayList<Thread>()
                launch(another.gateway) { otherThreads += Thread.currentThread() }.join()
                assertNotSame(threads.first(), otherThreads.single(), "每个 dispatcher 的 gateway 线程不应共享")
            } finally {
                another.close()
            }
        } finally {
            dispatchers.close()
        }
    }
}
