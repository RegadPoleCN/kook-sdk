// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive

/** 网关信令的 `s` 取值（`docs/websocket.md` 的信令表）。 */
public enum class GatewaySignalCode(public val code: Int) {
    /** 0，server->client，事件。 */
    EVENT(0),

    /** 1，server->client，握手结果。 */
    HELLO(1),

    /** 2，client->server，心跳 ping。 */
    PING(2),

    /** 3，server->client，心跳 pong。 */
    PONG(3),

    /** 4，client->server，resume。 */
    RESUME(4),

    /** 5，server->client，要求重新连接。 */
    RECONNECT(5),

    /** 6，server->client，resume 成功。 */
    RESUME_ACK(6),
    ;

    public companion object {
        private val BY_CODE: Map<Int, GatewaySignalCode> = entries.associateBy { it.code }

        public fun of(code: Int): GatewaySignalCode? = BY_CODE[code]
    }
}

/**
 * 一帧解出来的信令。
 *
 * `sn` 只在 `s = 0` 时出现（契约原话：「该字段并不一定有，只在 s=0 时有」），
 * 因此这里用可空表达，而不是给个 -1 默认值——调用方必须显式处理"没有 sn"的情况。
 */
public class GatewaySignal(
    public val code: GatewaySignalCode,
    public val d: JsonObject,
    public val sn: Int?,
) {
    /** `d.code`，HELLO / RECONNECT 用它表达结果。 */
    public val resultCode: Int? get() = d["code"]?.let { (it as? JsonPrimitive)?.intOrNull }

    /** `d.session_id`，HELLO / RESUME_ACK 用它下发会话标识。 */
    public val sessionId: String? get() = d["session_id"]?.let { (it as? JsonPrimitive)?.content }

    override fun toString(): String =
        "GatewaySignal(" + code + ", sn=" + sn + (if (resultCode == null) "" else ", resultCode=" + resultCode) + ")"

    public companion object {
        /**
         * 解析一帧。
         *
         * 解析失败返回 null 而不是抛异常：畸形帧只能丢弃并记账，不能让读循环停摆。
         */
        public fun parse(element: JsonElement): GatewaySignal? {
            val obj = element as? JsonObject ?: return null
            val s = (obj["s"] as? JsonPrimitive)?.intOrNull ?: return null
            val code = GatewaySignalCode.of(s) ?: return null
            val d = obj["d"] as? JsonObject ?: JsonObject(emptyMap())
            val sn = (obj["sn"] as? JsonPrimitive)?.intOrNull
            return GatewaySignal(code, d, sn)
        }
    }
}

/** 构造客户端发给服务端的信令（只有 PING 与 RESUME 两种）。 */
public object GatewaySignalWriter {

    /** 信令 2：`{"s": 2, "sn": <已收到的最大 sn>}`。 */
    public fun ping(sn: Int): String = "{\"s\":2,\"sn\":" + sn + "}"

    /** 信令 4：`{"s": 4, "sn": <已收到的最大 sn>}`。 */
    public fun resume(sn: Int): String = "{\"s\":4,\"sn\":" + sn + "}"
}
