// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.card

import top.regadpole.kook.KookConfigurationException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * 卡片 DSL 与契约边界。
 *
 * 这些数字来自契约文档，改错了会在服务端被静默拒绝（消息发不出去但不报错），
 * 所以每一条边界都要有测试钉住。
 */
internal class CardDslTest {

    @Test
    fun `基础 DSL 组装出预期模块序列`() {
        val card = cardMessage {
            card(theme = Theme.PRIMARY) {
                header("服务器状态")
                section {
                    kmarkdown("**在线**: 12 人")
                    accessory { button(text = "刷新", value = "refresh", theme = Theme.SUCCESS) }
                }
                divider()
                context { plainText("更新于 12:00") }
            }
        }
        assertEquals(1, card.cards.size)
        assertEquals(4, card.moduleCount)
        val modules = card.cards.first().modules
        assertTrue(modules[0] is HeaderModule)
        assertTrue(modules[1] is SectionModule)
        assertTrue(modules[2] is DividerModule)
        assertTrue(modules[3] is ContextModule)
    }

    @Test
    fun `五张卡片可以，六张抛异常`() {
        val five = cardMessage {
            repeat(5) {
                card { header("c" + it) }
            }
        }
        assertEquals(5, five.cards.size)

        val error = assertThrows(KookConfigurationException::class.java) {
            cardMessage {
                repeat(6) {
                    card { header("c" + it) }
                }
            }
        }
        assertTrue(error.message!!.contains("5"), "实际 " + error.message)
    }

    @Test
    fun `模块总数上限是 50`() {
        // 2 张卡片 × 25 个 header = 50，正好到顶。
        val atLimit = cardMessage {
            repeat(2) {
                card {
                    repeat(25) { header("h" + it) }
                }
            }
        }
        assertEquals(50, atLimit.moduleCount)

        assertThrows(KookConfigurationException::class.java) {
            cardMessage {
                repeat(2) {
                    card {
                        repeat(26) { header("h" + it) }
                    }
                }
            }
        }
    }

    @Test
    fun `header 上限是 100 字`() {
        val atLimit = cardMessage { card { header("a".repeat(100)) } }
        assertEquals(100, (atLimit.cards.first().modules.first() as HeaderModule).text.content.length)

        assertThrows(KookConfigurationException::class.java) {
            cardMessage { card { header("a".repeat(101)) } }
        }
    }

    @Test
    fun `section 必须设置正文`() {
        val error = assertThrows(KookConfigurationException::class.java) {
            cardMessage { card { section { } } }
        }
        assertTrue(error.message!!.contains("section"), "实际 " + error.message)
    }

    @Test
    fun `图片组最多 9 张`() {
        cardMessage { card { imageGroup(*Array(9) { "https://x/" + it + ".png" }) } }
        assertThrows(KookConfigurationException::class.java) {
            cardMessage { card { imageGroup(*Array(10) { "https://x/" + it + ".png" }) } }
        }
    }

    @Test
    fun `action-group 最多 4 个按钮`() {
        cardMessage {
            card {
                actionGroup {
                    repeat(4) { button(text = "b" + it, value = "v" + it) }
                }
            }
        }
        assertThrows(KookConfigurationException::class.java) {
            cardMessage {
                card {
                    actionGroup {
                        repeat(5) { button(text = "b" + it, value = "v" + it) }
                    }
                }
            }
        }
    }

    @Test
    fun `序列化结果是 JSON 数组而不是对象`() {
        val text = cardMessage { card { header("hi") } }.toString()
        assertTrue(text.startsWith("["), "实际 " + text)
        assertTrue(text.endsWith("]"), "实际 " + text)
    }
}