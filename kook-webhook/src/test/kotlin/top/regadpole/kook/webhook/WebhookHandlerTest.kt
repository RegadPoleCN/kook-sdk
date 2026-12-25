// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook

import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.Deflater
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Webhook 处理管线测试。
 *
 * 处理顺序是硬性的：解压 -> 解密 -> 解析 -> challenge -> verify_token -> sn 去重。
 * 顺序错了要么解不出来，要么把伪造请求当正常事件消费。
 */
class WebhookHandlerTest {

    private val verifyToken = "verify-token"
    private val encryptKey = "encrypt-key"

    private fun deflate(input: ByteArray): ByteArray {
        val deflater = Deflater()
        try {
            deflater.setInput(input)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            while (!deflater.finished()) {
                val n = deflater.deflate(buf)
                out.write(buf, 0, n)
            }
            return out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    private fun encrypt(plain: String, key: String): String {
        val iv = ByteArray(16) { (it + 1).toByte() }
        val keyBytes = key.padEnd(32, '\u0000').toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(iv))
        val encrypted = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        val inner = Base64.getEncoder().encode(encrypted)
        val combined = iv + inner
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun challengeBody(token: String = "verify-token"): String =
        "{\"s\":0,\"d\":{\"channel_type\":\"WEBHOOK_CHALLENGE\",\"challenge\":\"abc123\",\"verify_token\":\"" + token + "\"}}"

    @Test
    fun challengeIsEchoed() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        val result = handler.handle(challengeBody().toByteArray())
        assertTrue(result is WebhookResult.Challenge)
        assertEquals("abc123", (result as WebhookResult.Challenge).challenge)
    }

    @Test
    fun challengeIsEchoedEvenBeforeTokenCheck() {
        // challenge 必须 1 秒内原样回显，先于任何校验。
        val handler = WebhookHandler(verifyToken, compressor = false)
        val result = handler.handle(challengeBody(token = "wrong").toByteArray())
        assertTrue(result is WebhookResult.Challenge)
    }

    @Test
    fun wrongVerifyTokenIsInvalid() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        val body = "{\"s\":0,\"d\":{\"type\":1,\"verify_token\":\"bad\",\"msg_id\":\"1\"}}"
        assertTrue(handler.handle(body.toByteArray()) is WebhookResult.Invalid)
    }

    @Test
    fun eventIsDecoded() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        val body = "{\"s\":0,\"d\":{\"type\":1,\"verify_token\":\"verify-token\",\"msg_id\":\"m1\",\"content\":\"hi\"}}"
        val result = handler.handle(body.toByteArray())
        assertTrue(result is WebhookResult.Events)
        assertEquals(1, (result as WebhookResult.Events).events.size)
    }

    @Test
    fun compressedBodyIsInflatedFirst() {
        val handler = WebhookHandler(verifyToken, compressor = true)
        val result = handler.handle(deflate(challengeBody().toByteArray()))
        assertTrue(result is WebhookResult.Challenge)
    }

    @Test
    fun encryptedBodyIsDecrypted() {
        val handler = WebhookHandler(verifyToken, encryptKey, compressor = false)
        val encrypted = encrypt(challengeBody(), encryptKey)
        val body = "{\"encrypt\":\"" + encrypted + "\"}"
        val result = handler.handle(body.toByteArray())
        assertTrue(result is WebhookResult.Challenge)
    }

    @Test
    fun encryptedWithoutKeyIsInvalid() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        val body = "{\"encrypt\":\"anything\"}"
        assertTrue(handler.handle(body.toByteArray()) is WebhookResult.Invalid)
    }

    @Test
    fun duplicateSnIsDropped() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        fun body(sn: Int) =
            "{\"s\":0,\"sn\":" + sn + ",\"d\":{\"type\":1,\"verify_token\":\"verify-token\",\"msg_id\":\"m" + sn + "\"}}"
        assertTrue(handler.handle(body(5).toByteArray()) is WebhookResult.Events)
        assertTrue(handler.handle(body(5).toByteArray()) is WebhookResult.Duplicate)
        assertTrue(handler.handle(body(6).toByteArray()) is WebhookResult.Events)
    }

    @Test
    fun snWrapsAt65535() {
        // Webhook 的 sn 到 65535 归 1，与 WS 不同。
        val handler = WebhookHandler(verifyToken, compressor = false)
        fun body(sn: Int) =
            "{\"s\":0,\"sn\":" + sn + ",\"d\":{\"type\":1,\"verify_token\":\"verify-token\"}}"
        assertTrue(handler.handle(body(65535).toByteArray()) is WebhookResult.Events)
        assertTrue(handler.handle(body(1).toByteArray()) is WebhookResult.Events)
        assertTrue(handler.handle(body(1).toByteArray()) is WebhookResult.Duplicate)
    }

    @Test
    fun malformedJsonIsInvalid() {
        val handler = WebhookHandler(verifyToken, compressor = false)
        assertTrue(handler.handle("not json".toByteArray()) is WebhookResult.Invalid)
    }

    @Test
    fun snDeduplicatorStandalone() {
        val dedup = SnDeduplicator()
        assertTrue(dedup.accept(1))
        assertTrue(!dedup.accept(1))
        assertTrue(dedup.accept(2))
        assertTrue(!dedup.accept(1))
        dedup.reset()
        assertTrue(dedup.accept(1))
    }
}
