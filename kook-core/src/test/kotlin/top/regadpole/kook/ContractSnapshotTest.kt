// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test
import java.io.File
import java.security.MessageDigest

/**
 * 契约快照校验：contract/ 下 22 个文件的 sha256 必须与 MANIFEST.json 一致。
 *
 * SDK 的每一个字段名、每一个端点路径都是从 `contract/` 抄下来的。契约一改，抄错的地方
 * 不会编译失败——只会安静地反序列化出一堆 null。所以这里对 MANIFEST 里记录的 sha256
 * 做逐文件比对：契约换了版本，这个测试先红，再决定是跟随还是钉住。
 *
 * 找不到 `contract/` 时（比如从发布产物构建）跳过，不阻塞别人的构建。
 */
internal class ContractSnapshotTest {

    private fun projectRoot(): File? {
        var dir: File? = File("").absoluteFile
        while (dir != null) {
            if (File(dir, "contract/MANIFEST.json").isFile && File(dir, "settings.gradle.kts").isFile) return dir
            dir = dir.parentFile
        }
        return null
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { stream ->
            val buffer = ByteArray(8192)
            while (true) {
                val read = stream.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { byte ->
            val value = byte.toInt() and 0xFF
            (if (value < 16) "0" else "") + Integer.toHexString(value)
        }
    }

    @Test
    fun `契约文件与 MANIFEST 的 sha256 一致`() {
        val root = projectRoot()
        assumeTrue(root != null, "没有 contract/ 目录，跳过契约快照校验")

        val manifest = Json.parseToJsonElement(File(root!!, "contract/MANIFEST.json").readText()).jsonObject
        val files = manifest.getValue("groups").jsonArray
            .flatMap { it.jsonObject.getValue("files").jsonArray }
            .map { it.jsonObject }

        assertTrue(files.size >= 20, "MANIFEST 里的文件数不对：" + files.size)

        val mismatched = mutableListOf<String>()
        for (entry in files) {
            val path = entry.getValue("path").jsonPrimitive.content
            val expected = entry.getValue("sha256").jsonPrimitive.content
            val file = File(root, "contract/" + path)
            if (!file.isFile) {
                mismatched += path + "（文件缺失）"
                continue
            }
            val actual = sha256(file)
            if (actual != expected) mismatched += path + "（期望 " + expected.take(8) + "，实际 " + actual.take(8) + "）"
        }
        assertEquals(emptyList<String>(), mismatched, "契约快照与 MANIFEST 不一致，契约已更新？")
    }

    @Test
    fun `契约里记录的端点总数是 102`() {
        val root = projectRoot()
        assumeTrue(root != null)
        val spec = Json.parseToJsonElement(File(root!!, "contract/openapi/kook-openapi.json").readText()).jsonObject
        val paths = spec.getValue("paths").jsonObject
        val count = paths.values.sumOf { it.jsonObject.size }
        assertEquals(102, count, "契约的端点总数变了，请同步 contract/MANIFEST.json 与 kook-java 的端点覆盖测试。")
    }
}