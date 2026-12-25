// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.webhook

import java.nio.charset.StandardCharsets
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * KOOK webhook 的 AES-256-CBC 解密。
 *
 * 这套流程和常见的"标准"写法不一样，**不能想当然**：
 * 1. 对 `encrypt` 做 base64 解码，得到一段字节；
 * 2. 前 16 字节当作 IV（按 UTF-8 解释成字符串）；
 * 3. 剩下部分**再 base64 解码一次**，才是真正的密文；
 * 4. key = encryptKey 用 NUL 补齐到 32 字节；
 * 5. `AES/CBC/PKCS5Padding` 解密。
 *
 * 第 3 步的双层 base64 是最容易写错的地方：只解一次会得到乱码而不是异常，
 * 排查成本很高。
 */
internal object WebhookDecryptor {

    private const val KEY_LENGTH = 32
    private const val IV_LENGTH = 16

    /**
     * 解密。
     *
     * @return 明文；任何一步失败都返回 null，由调用方转成 [WebhookResult.Invalid]。
     */
    fun decrypt(encrypted: String, encryptKey: String): String? = try {
        val raw = Base64.getDecoder().decode(encrypted)
        if (raw.size <= IV_LENGTH) {
            null
        } else {
            val iv = raw.copyOfRange(0, IV_LENGTH)
            val cipherBytes = Base64.getDecoder().decode(raw.copyOfRange(IV_LENGTH, raw.size))
            val key = padKey(encryptKey)

            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                IvParameterSpec(iv),
            )
            String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
        }
    } catch (e: Throwable) {
        null
    }

    /** key 用 NUL 补齐到 32 字节；超长直接截断（配置错误时至少不会抛）。 */
    private fun padKey(encryptKey: String): ByteArray {
        val bytes = encryptKey.toByteArray(StandardCharsets.UTF_8)
        val padded = ByteArray(KEY_LENGTH)
        val copy = minOf(bytes.size, KEY_LENGTH)
        System.arraycopy(bytes, 0, padded, 0, copy)
        return padded
    }
}
