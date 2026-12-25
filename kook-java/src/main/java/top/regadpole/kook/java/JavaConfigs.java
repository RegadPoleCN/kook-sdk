// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import kotlin.Unit;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import top.regadpole.kook.framework.EventConfig;
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.framework.MessageQuotaConfig;
import top.regadpole.kook.framework.RateLimitConfig;
import top.regadpole.kook.gateway.EventJournal;
import top.regadpole.kook.gateway.EventLoss;
import top.regadpole.kook.gateway.OverflowPolicy;

/**
 * 配置对象的 Java 互操作桥。
 *
 * <p>Kotlin 侧请直接用 DSL（{@code KookBot { events { handlerTimeout = 30.seconds } }}）。
 * 这里的工厂接收毫秒数，避免 Java 用户接触 Kotlin {@code Duration} 的 value-class 编码。
 * 该类位于纯 Java 的 kook-java 模块，主模块 core/http/gateway/framework 不含
 * {@code @JvmStatic}/{@code @JvmOverloads}。
 */
public final class JavaConfigs {

    private JavaConfigs() {
    }

    /** 用毫秒构造 {@link EventConfig}。 */
    public static EventConfig eventConfig(
            int queueCapacity,
            int consumerCount,
            OverflowPolicy overflow,
            long handlerTimeoutMillis,
            boolean interruptibleHandlers,
            long shutdownGraceMillis,
            int journalCapacity,
            EventJournal journal,
            long lossSummaryIntervalMillis,
            Function1<EventLoss, Unit> onEventLoss) {
        return EventConfig.Companion.fromMillis(
                queueCapacity,
                consumerCount,
                overflow,
                handlerTimeoutMillis,
                interruptibleHandlers,
                shutdownGraceMillis,
                journalCapacity,
                journal,
                lossSummaryIntervalMillis,
                onEventLoss);
    }

    /** 构造 {@link RateLimitConfig}。 */
    public static RateLimitConfig rateLimitConfig(boolean enabled, int maxRetries) {
        return new RateLimitConfig(enabled, maxRetries);
    }

    /** 构造 {@link MessageQuotaConfig}。 */
    public static MessageQuotaConfig messageQuotaConfig(
            boolean enabled,
            int dailyLimit,
            double alertAt,
            Function2<Integer, Integer, Unit> onAlert) {
        return new MessageQuotaConfig(enabled, dailyLimit, alertAt, onAlert);
    }

    /** 构造 {@link KookBotConfig}。 */
    public static KookBotConfig botConfig(
            String token,
            boolean compression,
            RateLimitConfig rateLimit,
            MessageQuotaConfig messageQuota,
            EventConfig events,
            String acceptLanguage) {
        return new KookBotConfig(token, compression, rateLimit, messageQuota, events, acceptLanguage);
    }
}
