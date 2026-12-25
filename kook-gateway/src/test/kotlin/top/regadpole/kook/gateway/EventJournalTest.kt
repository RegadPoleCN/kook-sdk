// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path

/**
 * 丢失台账的落盘与共享。
 *
 * 三条硬约束在这里钉死：
 * 1. recordLoss 不阻塞（跑在读循环上，阻塞就等于制造新的丢失）；
 * 2. 计数与明细分离（明细有界会被覆盖，计数单调递增）；
 * 3. 外部传入的台账不被网关关闭（可能被多个网关共享）。
 */
internal class EventJournalTest {

    @Test
    fun `落盘台账把每条丢失写进文件`(@TempDir dir: Path) {
        val file = dir.resolve("losses.log")
        val journal = EventJournal.appending(file)
        try {
            journal.recordLoss(EventLoss(1, "TextMessageEvent", LossReason.QUEUE_OVERFLOW))
            journal.recordLoss(EventLoss(2, null, LossReason.SN_GAP, "sn 2..4 缺失 3 条"))
            journal.recordLoss(EventLoss(3, "CardMessageEvent", LossReason.HANDLER_TIMEOUT))
        } finally {
            journal.close()
        }
        val text = Files.readString(file)
        assertTrue(text.contains("QUEUE_OVERFLOW"), text)
        assertTrue(text.contains("sn=2"), text)
        assertTrue(text.contains("SN_GAP"), text)
        assertTrue(text.contains("HANDLER_TIMEOUT"), text)
        assertEquals(3L, journal.lossCount)
    }

    @Test
    fun `落盘失败退化为内存计数而不是抛异常`(@TempDir dir: Path) {
        // 目录当文件用：必然打不开。记账路径不能因此炸掉读循环。
        val journal = EventJournal.appending(dir)
        try {
            journal.recordLoss(EventLoss(1, null, LossReason.DECODE_FAILED))
            assertEquals(1L, journal.lossCount)
        } finally {
            journal.close()
        }
    }

    @Test
    fun `计数与明细分离`() {
        val journal = EventJournal.ringBuffer(capacity = 4)
        repeat(10) { journal.recordLoss(EventLoss(it + 1, null, LossReason.QUEUE_OVERFLOW)) }
        assertEquals(10L, journal.lossCount, "计数必须单调，不受环形缓冲容量影响")
        assertTrue(journal.drain().size <= 4, "明细受容量限制")
    }

    @Test
    fun `网关关闭时不关闭外部传入的台账`(@TempDir dir: Path) {
        val file = dir.resolve("shared.log")
        val shared = EventJournal.appending(file)
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(compression = false),
            transport = FakeWsTransport(),
            onEvent = { },
            journal = shared,
        )
        gw.close()
        // 外部台账仍然可写：共享实例不应被某一个网关关掉。
        shared.recordLoss(EventLoss(99, null, LossReason.HANDLER_ERROR))
        shared.close()
        assertTrue(Files.readString(file).contains("HANDLER_ERROR"))
    }

    @Test
    fun `默认台账是网关自建的环形缓冲`() {
        val gw = KookGateway(
            client = fakeClient(),
            config = GatewayConfig(compression = false, lossRingCapacity = 8),
            transport = FakeWsTransport(),
            onEvent = { },
        )
        gw.journal.recordLoss(EventLoss(1, null, LossReason.QUEUE_OVERFLOW))
        assertEquals(1L, gw.journal.lossCount)
        gw.close()
        assertNotEquals(0L, gw.journal.lossCount)
    }
}
