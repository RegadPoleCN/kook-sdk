// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import java.io.ByteArrayOutputStream
import java.util.zip.Deflater
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/** zlib 解压测试。compress=1 时所有 server 到 client 的帧都是 zlib 压缩的 binary。 */
class ZlibDecompressorTest {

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

    @Test
    fun roundTrip() {
        val original = "{\"s\":1,\"d\":{\"code\":0}}".toByteArray(Charsets.UTF_8)
        val decompressor = ZlibDecompressor()
        try {
            assertArrayEquals(original, decompressor.inflate(deflate(original)))
        } finally {
            decompressor.close()
        }
    }

    @Test
    fun multipleFramesReuseInflater() {
        val first = "{\"s\":0,\"sn\":1}".toByteArray(Charsets.UTF_8)
        val second = "{\"s\":0,\"sn\":2}".toByteArray(Charsets.UTF_8)
        val decompressor = ZlibDecompressor()
        try {
            assertArrayEquals(first, decompressor.inflate(deflate(first)))
            assertArrayEquals(second, decompressor.inflate(deflate(second)))
        } finally {
            decompressor.close()
        }
    }

    @Test
    fun largePayload() {
        val original = ByteArray(200_000) { (it % 251).toByte() }
        val decompressor = ZlibDecompressor()
        try {
            assertArrayEquals(original, decompressor.inflate(deflate(original)))
        } finally {
            decompressor.close()
        }
    }

    @Test
    fun corruptFrameThrows() {
        val decompressor = ZlibDecompressor()
        try {
            assertThrows(Exception::class.java) {
                decompressor.inflate(byteArrayOf(1, 2, 3, 4, 5))
            }
        } finally {
            decompressor.close()
        }
    }

    @Test
    fun rawDeflateStreamIsDetectedOnFirstFrame() {
        // 裸 deflate：没有 RFC1950 的两字节头。契约没说清用哪种，必须两种都吃。
        val original = "{\"s\":1,\"d\":{\"code\":0}}".toByteArray(Charsets.UTF_8)
        val raw = rawDeflate(original)
        val decompressor = ZlibDecompressor()
        try {
            assertArrayEquals(original, decompressor.inflate(raw))
            assertEquals(true, decompressor.rawDeflate)
            // 切换过一次之后，后续帧继续用裸 deflate。
            val second = "{\"s\":0,\"sn\":7}".toByteArray(Charsets.UTF_8)
            assertArrayEquals(second, decompressor.inflate(rawDeflate(second)))
        } finally {
            decompressor.close()
        }
    }

    @Test
    fun nowrapFallbackCanBeDisabled() {
        val original = "hello".toByteArray(Charsets.UTF_8)
        val decompressor = ZlibDecompressor(allowNowrapFallback = false)
        try {
            assertThrows(Exception::class.java) { decompressor.inflate(rawDeflate(original)) }
        } finally {
            decompressor.close()
        }
    }

    private fun rawDeflate(input: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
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
}
