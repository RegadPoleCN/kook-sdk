// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.serialization

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 容错序列化器的契约测试。
 *
 * 每个用例都对应契约里一处真实存在的字段类型冲突。
 * 这些不是防御性编程，是实测的脏数据形态；删掉任何一个用例前先回看契约。
 */
class FlexibleSerializersTest {

    @Serializable
    data class StrHolder(@Serializable(with = FlexibleStringSerializer::class) val v: String = "")

    @Serializable
    data class IntHolder(@Serializable(with = FlexibleIntSerializer::class) val v: Int = -1)

    @Serializable
    data class BoolHolder(@Serializable(with = FlexibleBooleanSerializer::class) val v: Boolean = false)

    @Serializable
    data class LongHolder(@Serializable(with = FlexibleLongSerializer::class) val v: Long = 0L)

    @Serializable
    data class StrListHolder(
        @Serializable(with = FlexibleStringListSerializer::class) val v: List<String> = emptyList(),
    )

    @Serializable
    data class SortHolder(@Serializable(with = SortSerializer::class) val sort: JsonElement? = null)

    private inline fun <reified T> decode(json: String): T =
        KookJson.decodeFromString(kotlinx.serialization.serializer(), json)

    @Test
    fun idNumberBecomesString() {
        assertEquals("123", decode<StrHolder>("{\"v\":123}").v)
    }

    @Test
    fun idBooleanBecomesString() {
        assertEquals("true", decode<StrHolder>("{\"v\":true}").v)
    }

    @Test
    fun idStringStays() {
        assertEquals("702", decode<StrHolder>("{\"v\":\"702\"}").v)
    }

    @Test
    fun codeStringBecomesInt() {
        assertEquals(0, decode<IntHolder>("{\"v\":\"0\"}").v)
    }

    @Test
    fun isCategoryNumberBecomesBoolean() {
        assertTrue(decode<BoolHolder>("{\"v\":1}").v)
    }

    @Test
    fun permissionsUnsigned32DoesNotOverflow() {
        // bit 31 置位：有符号 Int 会是 -2147483648。
        assertEquals(2147483648L, decode<LongHolder>("{\"v\":2147483648}").v)
    }

    @Test
    fun rolesNumberArrayBecomesStringArray() {
        // guild-user-list.data.roles = [702]，而 guild-view 里是完整对象。
        assertEquals(listOf("702"), decode<StrListHolder>("{\"v\":[702]}").v)
    }

    @Test
    fun attachmentsFalseBecomesEmptyList() {
        assertEquals(emptyList<String>(), decode<StrListHolder>("{\"v\":false}").v)
    }

    @Test
    fun attachmentsNullBecomesEmptyList() {
        assertEquals(emptyList<String>(), decode<StrListHolder>("{\"v\":null}").v)
    }

    @Test
    fun sortObjectIsKept() {
        val sort = decode<SortHolder>("{\"sort\":{\"id\":-1}}").sort
        assertTrue(sort is JsonObject)
    }

    @Test
    fun sortEmptyArrayIsKept() {
        val sort = decode<SortHolder>("{\"sort\":[]}").sort
        assertTrue(sort is JsonArray)
    }

    @Test
    fun sortMissingIsNull() {
        assertNull(decode<SortHolder>("{}").sort)
    }

    @Test
    fun unknownFieldIsIgnored() {
        assertEquals(0, decode<IntHolder>("{\"v\":0,\"brand_new\":\"x\"}").v)
    }
}
