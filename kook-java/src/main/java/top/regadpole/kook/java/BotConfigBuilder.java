// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import java.util.function.BiConsumer;
import top.regadpole.kook.framework.EventConfig;
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.framework.MessageQuotaConfig;
import top.regadpole.kook.framework.RateLimitConfig;
import top.regadpole.kook.gateway.EventJournal;
import top.regadpole.kook.gateway.EventLoss;
import top.regadpole.kook.gateway.OverflowPolicy;

/**
 * {@link KookBotConfig} 的 Java Builder。
 *
 * <p>Kotlin 侧用 DSL（{@code KookBot { events { handlerTimeout = 30.seconds } }}），
 * Java 没有 receiver lambda，只能用 Builder。内部仍然转发给
 * {@link JavaConfigs}，因为 {@code Duration} 字段在 JVM 上是 value class，
 * Java 直接调构造器会撞上改名的 setter。
 *
 * <p>用法：
 * <pre>{@code
 * KookBot bot = KookBot.builder()
 *     .token(System.getenv("KOOK_TOKEN"))
 *     .consumerCount(32)
 *     .handlerTimeoutMillis(10_000)
 *     .build();
 * // 只想要配置对象：
 * KookBotConfig config = KookBot.builder().token(token).buildConfig();
 * }</pre>
 */
public final class BotConfigBuilder {

    private String token;
    private boolean compression = true;
    private String acceptLanguage = "zh-cn";

    private boolean rateLimitEnabled = true;
    private int maxRetries = 3;

    private boolean quotaEnabled = true;
    private int dailyLimit = 10_000;
    private double quotaAlertAt = 0.9;

    private int queueCapacity = 2048;
    private int consumerCount = 64;
    private OverflowPolicy overflow = OverflowPolicy.SHED;
    private long handlerTimeoutMillis = 30_000L;
    private boolean interruptibleHandlers = false;
    private long shutdownGraceMillis = 5_000L;
    private int journalCapacity = 1024;
    private EventJournal journal = null;
    private long lossSummaryIntervalMillis = 60_000L;
    private BiConsumer<Integer, Integer> quotaAlert = null;
    private java.util.function.Consumer<EventLoss> onEventLoss = null;

    public BotConfigBuilder token(String token) {
        this.token = token;
        return this;
    }

    public BotConfigBuilder compression(boolean compression) {
        this.compression = compression;
        return this;
    }

    /** 默认 {@code zh-cn}：KOOK 的错误 message 只有中文版是完整的。 */
    public BotConfigBuilder acceptLanguage(String acceptLanguage) {
        this.acceptLanguage = acceptLanguage;
        return this;
    }

    public BotConfigBuilder rateLimit(boolean enabled, int maxRetries) {
        this.rateLimitEnabled = enabled;
        this.maxRetries = maxRetries;
        return this;
    }

    public BotConfigBuilder messageQuota(boolean enabled, int dailyLimit, double alertAt) {
        this.quotaEnabled = enabled;
        this.dailyLimit = dailyLimit;
        this.quotaAlertAt = alertAt;
        return this;
    }

    /** 达到配额阈值时的回调，参数是 {@code (used, limit)}。 */
    public BotConfigBuilder onQuotaAlert(BiConsumer<Integer, Integer> callback) {
        this.quotaAlert = callback;
        return this;
    }

    public BotConfigBuilder queueCapacity(int queueCapacity) {
        this.queueCapacity = queueCapacity;
        return this;
    }

    public BotConfigBuilder consumerCount(int consumerCount) {
        this.consumerCount = consumerCount;
        return this;
    }

    public BotConfigBuilder overflow(OverflowPolicy overflow) {
        this.overflow = overflow;
        return this;
    }

    public BotConfigBuilder handlerTimeoutMillis(long millis) {
        this.handlerTimeoutMillis = millis;
        return this;
    }

    public BotConfigBuilder interruptibleHandlers(boolean interruptible) {
        this.interruptibleHandlers = interruptible;
        return this;
    }

    public BotConfigBuilder shutdownGraceMillis(long millis) {
        this.shutdownGraceMillis = millis;
        return this;
    }

    public BotConfigBuilder journalCapacity(int journalCapacity) {
        this.journalCapacity = journalCapacity;
        return this;
    }

    /** 换成自定义台账（例如 {@code EventJournal.appending(path)} 落盘）。 */
    public BotConfigBuilder journal(EventJournal journal) {
        this.journal = journal;
        return this;
    }

    public BotConfigBuilder lossSummaryIntervalMillis(long millis) {
        this.lossSummaryIntervalMillis = millis;
        return this;
    }

    /** 每条丢失事件的即时回调。 */
    public BotConfigBuilder onEventLoss(java.util.function.Consumer<EventLoss> callback) {
        this.onEventLoss = callback;
        return this;
    }

    /**
     * 构造配置对象。需要自己持有 {@code KookBotConfig} 时用它。
     *
     * @throws IllegalArgumentException token 为空时
     */
    public KookBotConfig buildConfig() {
        if (token == null || token.isEmpty()) {
            throw new IllegalArgumentException("token 不能为空");
        }
        kotlin.jvm.functions.Function2<Integer, Integer, kotlin.Unit> alert = null;
        if (quotaAlert != null) {
            alert = (used, limit) -> {
                quotaAlert.accept(used, limit);
                return kotlin.Unit.INSTANCE;
            };
        }
        MessageQuotaConfig quota = JavaConfigs.messageQuotaConfig(
                quotaEnabled, dailyLimit, quotaAlertAt, alert);
        RateLimitConfig rate = JavaConfigs.rateLimitConfig(rateLimitEnabled, maxRetries);
        kotlin.jvm.functions.Function1<EventLoss, kotlin.Unit> loss = null;
        if (onEventLoss != null) {
            loss = eventLoss -> {
                onEventLoss.accept(eventLoss);
                return kotlin.Unit.INSTANCE;
            };
        }
        EventConfig events = JavaConfigs.eventConfig(
                queueCapacity, consumerCount, overflow, handlerTimeoutMillis,
                interruptibleHandlers, shutdownGraceMillis, journalCapacity,
                journal, lossSummaryIntervalMillis, loss);
        return JavaConfigs.botConfig(token, compression, rate, quota, events, acceptLanguage);
    }

    /**
     * 直接构造 {@link KookBot}。这是 {@code KookBot.builder()...build()} 的终点，
     * 与 Kotlin 侧 KookBotConfig 的用法一致。
     *
     * @throws IllegalArgumentException token 为空时
     */
    public KookBot build() {
        return new KookBot(buildConfig());
    }
}
