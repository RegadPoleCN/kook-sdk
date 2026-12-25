// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.serialization

import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * 把 JSON 的任意标量（字符串 / 数字 / 布尔）都读成 [String]。
 *
 * KOOK 的契约里 `id` 字段在 37 处声明为 string、11 处声明为 number，
 * 服务端实际也可能两种都给。所有 id 类字段都必须用这个序列化器，
 * 否则一旦收到 `"id": 123` 就整个响应反序列化失败。
 *
 * 写出时永远输出 JSON 字符串。
 */
public object FlexibleStringSerializer : KSerializer<String> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("top.regadpole.kook.FlexibleString", PrimitiveKind.STRING)

    override fun deserialize(decoder: Decoder): String {
        val json = decoder as? JsonDecoder ?: return decoder.decodeString()
        return when (val element = json.decodeJsonElement()) {
            is JsonPrimitive -> if (element is JsonNull) "" else element.content
            JsonNull -> ""
            else -> element.toString()
        }
    }

    override fun serialize(encoder: Encoder, value: String) {
        encoder.encodeString(value)
    }
}

/**
 * `Int` / `"12"` / `true` 都能读成 [Int]。
 *
 * 用于 `is_category`、`hoist`、`mentionable`、`type` 这类「有时是 0/1，有时是 true/false」的字段。
 */
public object FlexibleIntSerializer : KSerializer<Int> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("top.regadpole.kook.FlexibleInt", PrimitiveKind.INT)

    override fun deserialize(decoder: Decoder): Int {
        val json = decoder as? JsonDecoder ?: return decoder.decodeInt()
        return when (val element = json.decodeJsonElement()) {
            is JsonPrimitive -> when {
                element is JsonNull -> 0
                element.isString -> element.content.trim().toIntOrNull() ?: parseBoolish(element.content)
                else -> element.content.toIntOrNull() ?: parseBoolish(element.content)
            }
            JsonNull -> 0
            else -> 0
        }
    }

    override fun serialize(encoder: Encoder, value: Int) {
        encoder.encodeInt(value)
    }
}

/**
 * `true` / `1` / `"true"` / `"1"` 都能读成 [Boolean]。
 */
public object FlexibleBooleanSerializer : KSerializer<Boolean> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("top.regadpole.kook.FlexibleBoolean", PrimitiveKind.BOOLEAN)

    override fun deserialize(decoder: Decoder): Boolean {
        val json = decoder as? JsonDecoder ?: return decoder.decodeBoolean()
        return when (val element = json.decodeJsonElement()) {
            is JsonPrimitive -> when {
                element is JsonNull -> false
                else -> parseBool(element.content)
            }
            JsonNull -> false
            else -> false
        }
    }

    override fun serialize(encoder: Encoder, value: Boolean) {
        encoder.encodeBoolean(value)
    }
}

/**
 * 权限位是「无符号 32 位整数」，Kotlin `Int` 会显示成负数，所以统一用 [Long] 承载。
 *
 * 服务端可能给 `70656005` 也可能给 `"70656005"`，甚至给 `4294967295` 这种超出 Int 范围的值。
 */
public object FlexibleLongSerializer : KSerializer<Long> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("top.regadpole.kook.FlexibleLong", PrimitiveKind.LONG)

    override fun deserialize(decoder: Decoder): Long {
        val json = decoder as? JsonDecoder ?: return decoder.decodeLong()
        return when (val element = json.decodeJsonElement()) {
            is JsonPrimitive -> when {
                element is JsonNull -> 0L
                else -> element.content.toLongOrNull() ?: element.content.toDoubleOrNull()?.toLong() ?: 0L
            }
            JsonNull -> 0L
            else -> 0L
        }
    }

    override fun serialize(encoder: Encoder, value: Long) {
        encoder.encodeLong(value)
    }
}

/**
 * 把 `null` / `false` / `{}` 都读成空列表，把单个对象读成单元素列表。
 *
 * 契约里 `attachments` 声明为 array，但 `direct-message-view` 实际返回 `false`，
 * `message-view` 返回 `null`。
 */
public class FlexibleListSerializer<T>(
    private val elementSerializer: KSerializer<T>,
) : KSerializer<List<T>> {
    override val descriptor: SerialDescriptor =
        kotlinx.serialization.builtins.ListSerializer(elementSerializer).descriptor

    override fun deserialize(decoder: Decoder): List<T> {
        val json = decoder as? JsonDecoder ?: return decoder.decodeSerializableValue(
            kotlinx.serialization.builtins.ListSerializer(elementSerializer),
        )
        val listSerializer = kotlinx.serialization.builtins.ListSerializer(elementSerializer)
        return when (val element = json.decodeJsonElement()) {
            is kotlinx.serialization.json.JsonArray ->
                json.json.decodeFromJsonElement(listSerializer, element)
            JsonNull -> emptyList()
            is JsonPrimitive -> if (parseBool(element.content)) emptyList() else emptyList()
            else -> listOf(json.json.decodeFromJsonElement(elementSerializer, element))
        }
    }

    override fun serialize(encoder: Encoder, value: List<T>) {
        kotlinx.serialization.builtins.ListSerializer(elementSerializer).serialize(encoder, value)
    }
}

/**
 * 分页的 `sort` 字段有三态：`{"id": -1}` / `[]` / 缺失。
 *
 * 三种形态无法用强类型表达，统一落到 [JsonElement] 上由调用方自行解释。
 */
public object SortSerializer : KSerializer<JsonElement?> {
    override val descriptor: SerialDescriptor =
        kotlinx.serialization.descriptors.PrimitiveSerialDescriptor(
            "top.regadpole.kook.Sort",
            kotlinx.serialization.descriptors.PrimitiveKind.STRING,
        )

    override fun deserialize(decoder: Decoder): JsonElement? {
        val json = decoder as? JsonDecoder ?: return null
        return json.decodeJsonElement().takeUnless { it is JsonNull }
    }

    override fun serialize(encoder: Encoder, value: JsonElement?) {
        if (encoder is kotlinx.serialization.json.JsonEncoder) {
            encoder.encodeJsonElement(value ?: JsonNull)
        }
    }
}

private fun parseBool(value: String): Boolean = when (value.trim().lowercase()) {
    "true", "1", "yes", "y" -> true
    else -> false
}

private fun parseBoolish(value: String): Int = if (parseBool(value)) 1 else 0


/** `List<String>`，元素可以是数字或布尔（`roles` 在 `guild-user-list` 里是 `[702]`）。 */
public object FlexibleStringListSerializer : KSerializer<List<String>> {
    private val delegate = FlexibleListSerializer(FlexibleStringSerializer)

    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<String> = delegate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: List<String>) {
        delegate.serialize(encoder, value)
    }
}

/** `List<Long>`，`null`/`false` 都读成空列表。 */
public object FlexibleLongListSerializer : KSerializer<List<Long>> {
    private val delegate = FlexibleListSerializer(FlexibleLongSerializer)

    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<Long> = delegate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: List<Long>) {
        delegate.serialize(encoder, value)
    }
}

/** `List<Attachment>`，`attachments` 在 `direct-message-view` 里是 `false`、在 `message-view` 里是 `null`。 */
public object FlexibleAttachmentListSerializer : KSerializer<List<top.regadpole.kook.model.Attachment>> {
    private val delegate = FlexibleListSerializer(top.regadpole.kook.model.Attachment.serializer())

    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<top.regadpole.kook.model.Attachment> =
        delegate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: List<top.regadpole.kook.model.Attachment>) {
        delegate.serialize(encoder, value)
    }
}

/** `List<Reaction>`，`reactions` 在 `message-view` 里可能是 `null`。 */
public object FlexibleReactionListSerializer : KSerializer<List<top.regadpole.kook.model.Reaction>> {
    private val delegate = FlexibleListSerializer(top.regadpole.kook.model.Reaction.serializer())

    override val descriptor: SerialDescriptor get() = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<top.regadpole.kook.model.Reaction> =
        delegate.deserialize(decoder)

    override fun serialize(encoder: Encoder, value: List<top.regadpole.kook.model.Reaction>) {
        delegate.serialize(encoder, value)
    }
}

