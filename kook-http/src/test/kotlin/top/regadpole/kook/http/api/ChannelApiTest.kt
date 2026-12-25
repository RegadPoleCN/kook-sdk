// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.http.api

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import top.regadpole.kook.http.FakeTransport
import top.regadpole.kook.http.KookHttp

/** P1-03：channel-role/delete 的 data 是空对象，API 返回 Unit 但仍校验 code。 */
class ChannelApiTest {

    @Test
    fun `roleDelete 返回 Unit 且请求路径正确`() = runTest {
        val transport = FakeTransport()
        transport.enqueue(200, "{\"code\":0,\"data\":{}}")
        val api = ChannelApi(KookHttp(transport, "token"))

        api.roleDelete(ChannelRoleCreateRequest("c1", "role", "r1"))

        assertEquals("/api/v3/channel-role/delete", transport.last().path)
    }
}
