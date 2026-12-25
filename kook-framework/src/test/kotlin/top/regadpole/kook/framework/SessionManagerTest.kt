// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.time.Duration

/** 会话等待测试：超时必须清理槽位，否则会话表会无限增长。 */
class SessionManagerTest {

    @Test
    fun offerUnblocksAwait() = runBlocking {
        val sessions = SessionManager()
        val waiting = async { sessions.await("u1", Duration.ofSeconds(5)) }
        delay(50)
        assertTrue(sessions.offer("u1", "hello"))
        assertEquals(Answer.Reply("hello"), waiting.await())
    }

    @Test
    fun awaitTimesOut() = runBlocking {
        val sessions = SessionManager()
        assertEquals(Answer.Timeout, sessions.await("u1", Duration.ofMillis(50)))
        assertEquals(0, sessions.size, "超时后必须清理槽位")
    }

    @Test
    fun offerWithoutWaiterReturnsFalse() {
        val sessions = SessionManager()
        assertTrue(!sessions.offer("nobody", "x"))
    }

    @Test
    fun separateKeysDoNotCollide() = runBlocking {
        val sessions = SessionManager()
        val a = async { sessions.await("u1", Duration.ofSeconds(5), "a") }
        val b = async { sessions.await("u1", Duration.ofSeconds(5), "b") }
        delay(50)
        sessions.offer("u1", "for-a", "a")
        sessions.offer("u1", "for-b", "b")
        assertEquals(Answer.Reply("for-a"), a.await())
        assertEquals(Answer.Reply("for-b"), b.await())
    }

    @Test
    fun clearDropsEverything() = runBlocking {
        val sessions = SessionManager()
        val waiting = async { sessions.await("u1", Duration.ofSeconds(5)) }
        delay(50)
        sessions.clear()
        assertEquals(Answer.Timeout, waiting.await())
    }
}
