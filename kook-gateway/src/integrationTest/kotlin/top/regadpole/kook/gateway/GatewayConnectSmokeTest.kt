// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.gateway

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable
import top.regadpole.kook.http.KookClient

/**
 * 真实网关连接冒烟测试。
 *
 * 只有设置 KOOK_TOKEN 时才运行；只验证 HELLO/心跳/鉴权成功，不注册业务 handler。
 */
@EnabledIfEnvironmentVariable(named = "KOOK_TOKEN", matches = ".+")
internal class GatewayConnectSmokeTest {

    @Test
    fun gatewayReachesConnected() = runBlocking {
        val token = System.getenv("KOOK_TOKEN") ?: error("KOOK_TOKEN 未设置")
        val client = KookClient(token)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val gateway = KookGateway(client = client, onEvent = {})
        try {
            gateway.start(scope)
            val state = withTimeout(15_000) {
                gateway.state.first { it is GatewayState.Connected }
            }
            assertTrue(state is GatewayState.Connected, "网关应在 15 秒内进入 Connected，实际 " + state)
        } finally {
            gateway.stop()
            gateway.close()
            client.close()
            scope.cancel()
        }
    }
}
