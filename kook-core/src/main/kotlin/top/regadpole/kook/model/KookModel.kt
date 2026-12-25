// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.model

import kotlinx.serialization.Serializable

/**
 * 所有领域实体的公共标记接口。
 *
 * 它不带任何成员：实体之间没有可共享的行为，加方法只会逼着每个实体去实现空壳。
 * 它的价值在类型层面——API 层可以写 `suspend fun <T : KookModel> request(...)`，
 * 缓存层可以写 `fun put(id: String, model: KookModel)`，而不必引入泛型上界为 Any 的弱签名。
 */
public interface KookModel

/** 消息引用，发送消息后返回的三元组。 */
@Serializable
public data class MsgRef(
    @Serializable(with = top.regadpole.kook.serialization.FlexibleStringSerializer::class)
    public val msgId: String = "",
    @Serializable(with = top.regadpole.kook.serialization.FlexibleLongSerializer::class)
    public val msgTimestamp: Long = 0L,
    public val nonce: String = "",
) : KookModel
