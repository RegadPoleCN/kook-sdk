// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.model.KookPage
import top.regadpole.kook.model.KookModel
import top.regadpole.kook.model.Template
import top.regadpole.kook.serialization.FlexibleIntSerializer

/**
 * `/template/`：消息模板。
 *
 * 模板用 twig 渲染，`content` 是模板源文，`test_data` 是渲染用的 JSON 字符串。
 */
public class TemplateApi internal constructor(private val http: KookHttp) {

    /**
     * `GET /template/list`：模板列表。
     *
     * 这个端点**没有任何查询参数**，但返回分页形状——所以永远只能拿到第一页。
     */
    public suspend fun list(): KookPage<Template> =
        http.requestPage(http.get("/template/list", "template-list"), Template.serializer())

    /**
     * `POST /template/create`：建模板。
     *
     * 返回体是 `{model: {...}, 以及同一份模板的扁平字段}`——`model` 是服务端回显，
     * 扁平字段才是权威结果，所以 [TemplateResult] 两者都给。
     */
    public suspend fun create(request: TemplateCreateRequest): TemplateResult =
        http.request(
            http.post("/template/create", "template-create", http.json.bodyOf(request)),
            TemplateResult.serializer(),
        )

    /** `POST /template/update`：改模板。返回形状与 [create] 相同。 */
    public suspend fun update(request: TemplateUpdateRequest): TemplateResult =
        http.request(
            http.post("/template/update", "template-update", http.json.bodyOf(request)),
            TemplateResult.serializer(),
        )

    /** `POST /template/delete`：删模板。`id` 是 string。 */
    public suspend fun delete(id: String) {
        http.requestUnit(
            http.post("/template/delete", "template-delete", http.json.bodyOf(TemplateIdRequest(id)))
        )
    }
}

/** `POST /template/create` 的请求体。 */
@Serializable
public data class TemplateCreateRequest(
    public val title: String,
    public val content: String,
    @SerialName("test_data") public val testData: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val msgtype: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("test_channel") public val testChannel: String? = null,
)

/** `POST /template/update` 的请求体。`id` 必填，其余留 null 表示不改。 */
@Serializable
public data class TemplateUpdateRequest(
    public val id: String,
    public val title: String? = null,
    public val content: String? = null,
    @SerialName("test_data") public val testData: String? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val msgtype: Int? = null,
    @Serializable(with = FlexibleIntSerializer::class) public val type: Int? = null,
    @SerialName("test_channel") public val testChannel: String? = null,
)

/**
 * `template/create` 与 `template/update` 的返回。
 *
 * `model` 与扁平字段是同一份数据的两份拷贝：契约这么写，我们照收，
 * 免得将来某一边先变。
 */
@Serializable
public data class TemplateResult(
    public val model: Template? = null,
    @Serializable(with = top.regadpole.kook.serialization.FlexibleStringSerializer::class)
    public val id: String = "",
    public val title: String = "",
    @Serializable(with = FlexibleIntSerializer::class)
    public val type: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val msgtype: Int = 0,
    @Serializable(with = FlexibleIntSerializer::class)
    public val status: Int = 0,
    @SerialName("test_data")
    public val testData: String = "",
    @SerialName("test_channel")
    public val testChannel: String = "",
    public val content: String = "",
) : KookModel
