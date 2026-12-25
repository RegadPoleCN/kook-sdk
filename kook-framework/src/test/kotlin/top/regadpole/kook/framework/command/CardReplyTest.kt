// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework.command

import kotlinx.coroutines.runBlocking
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import top.regadpole.kook.card.cardMessage
import top.regadpole.kook.framework.KookBot
import top.regadpole.kook.framework.KookBotConfig
import top.regadpole.kook.framework.MessageQuotaConfig
import top.regadpole.kook.gateway.KookDispatchers
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.ratelimit.NoopRateLimiter
import top.regadpole.kook.http.transport.KookHttpTransport
import top.regadpole.kook.http.transport.KookRawResponse
import top.regadpole.kook.http.transport.KookRequest
import top.regadpole.kook.http.transport.KookRequestBody
import top.regadpole.kook.model.User

/**
 * 命令上下文回复卡片时必须显式带 type = 10，否则服务端按默认的 9（KMarkdown）处理。
 */
internal class CardReplyTest {

    private class CaptureTransport : KookHttpTransport {
        val bodies: MutableList<String> = mutableListOf()

        override suspend fun execute(request: KookRequest): KookRawResponse {
            val body = request.body
            if (body is KookRequestBody.Json) {
                bodies += body.bytes.toString(Charsets.UTF_8)
            }
            val response = """{"code":0,"message":"","data":{"msg_id":"m1","msg_timestamp":1}}"""
            return KookRawResponse(200, emptyMap(), response.toByteArray(Charsets.UTF_8), "application/json")
        }

        override fun close() = Unit
    }

    @Test
    fun cardReplySetsTypeTen() = runBlocking {
        val transport = CaptureTransport()
        val client = KookClient(
            token = "fake-token",
            transport = transport,
            rateLimiter = NoopRateLimiter,
            maxRetries = 0,
        )
        val dispatchers = KookDispatchers.defaults()
        val bot = KookBot(
            KookBotConfig(token = "fake-token", messageQuota = MessageQuotaConfig(enabled = false)),
            KookBot.Components(null, client),
            null,
            dispatchers,
        )
        try {
            val card = cardMessage { card { header("hi") } }
            val context = MessageCommandContext(
                bot = bot,
                author = User(id = "u1"),
                channel = null,
                guild = null,
                raw = "",
                channelId = "c1",
                arguments = emptyMap(),
            )
            context.reply(card)
            assertTrue(transport.bodies.single().contains("\"type\":10"))
        } finally {
            bot.close()
            dispatchers.close()
        }
    }
}
