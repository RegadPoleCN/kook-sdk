// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;
import top.regadpole.kook.framework.EventConfig;
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.framework.MessageQuotaConfig;
import top.regadpole.kook.framework.RateLimitConfig;
import top.regadpole.kook.gateway.OverflowPolicy;

/** P1-04：Java 配置桥必须落在 kook-java 的纯 Java 类里，且全部方法为 public static。 */
class JavaConfigsTest {

    @Test
    void allMethodsArePublicStatic() {
        Method[] methods = JavaConfigs.class.getDeclaredMethods();
        assertEquals(4, methods.length);
        for (Method method : methods) {
            assertTrue(Modifier.isPublic(method.getModifiers()), method.getName());
            assertTrue(Modifier.isStatic(method.getModifiers()), method.getName());
        }
    }

    @Test
    void eventConfigEqualsKotlinCompanionFactory() {
        assertEquals(
                EventConfig.Companion.fromMillis(
                        16, 2, OverflowPolicy.BLOCK, 1234L, false, 999L, 1024, null, 5000L, null),
                JavaConfigs.eventConfig(
                        16, 2, OverflowPolicy.BLOCK, 1234L, false, 999L, 1024, null, 5000L, null));
    }

    @Test
    void configFactoriesCarryFields() {
        RateLimitConfig rate = JavaConfigs.rateLimitConfig(false, 7);
        assertEquals(false, rate.getEnabled());
        assertEquals(7, rate.getMaxRetries());

        MessageQuotaConfig quota = JavaConfigs.messageQuotaConfig(true, 1234, 0.75, null);
        assertEquals(true, quota.getEnabled());
        assertEquals(1234, quota.getDailyLimit());
        assertEquals(0.75, quota.getAlertAt());

        EventConfig events = JavaConfigs.eventConfig(
                16, 2, OverflowPolicy.BLOCK, 1234L, false, 999L, 1024, null, 5000L, null);
        KookBotConfig bot = JavaConfigs.botConfig("token", false, rate, quota, events, "en-US");
        assertEquals("token", bot.getToken());
        assertEquals(false, bot.getCompression());
        assertEquals("en-US", bot.getAcceptLanguage());
        assertEquals(16, bot.getEvents().getQueueCapacity());
    }
}
