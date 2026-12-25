// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import top.regadpole.kook.http.KookHttp
import top.regadpole.kook.http.transport.KookPart
import top.regadpole.kook.http.transport.KookRequestBody
import top.regadpole.kook.model.AssetInfo

/** `/asset/`：把文件先上传成可复用的 URL。 */
public class AssetApi internal constructor(private val http: KookHttp) {

    /** `POST /asset/create`：上传一个文件，返回它的 URL。 */
    public suspend fun create(file: ByteArray, fileName: String): AssetInfo =
        http.request(
            http.post(
                "/asset/create",
                "asset-create",
                KookRequestBody.Multipart(listOf(KookPart("file", file, fileName))),
            ),
            AssetInfo.serializer(),
        )
}
