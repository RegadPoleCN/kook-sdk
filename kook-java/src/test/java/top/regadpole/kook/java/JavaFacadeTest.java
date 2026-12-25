// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;
import top.regadpole.kook.event.KookEvent;
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.gateway.OverflowPolicy;

/**
 * kook-java 门面本身的行为测试。
 *
 * {@code ApiParityTest} 只保证 21 个 *Api 的每个方法都有镜像；这里补的是
 * 「Java 用户能不能真的把 SDK 用起来」：Builder 能构造出合法配置、42 个
 * onXxx 回调都在、阻塞与异步桥都能拿到结果。
 */
class JavaFacadeTest {

    @Test
    void builderProducesUsableConfig() {
        KookBotConfig config = KookBot.builder()
                .token("fake-token")
                .compression(false)
                .acceptLanguage("en-US")
                .queueCapacity(16)
                .consumerCount(2)
                .overflow(OverflowPolicy.BLOCK)
                .handlerTimeoutMillis(1234)
                .shutdownGraceMillis(999)
                .lossSummaryIntervalMillis(5000)
                .buildConfig();
        assertEquals("fake-token", config.getToken());
        assertEquals(false, config.getCompression());
        assertEquals("en-US", config.getAcceptLanguage());
        assertEquals(16, config.getEvents().getQueueCapacity());
        assertEquals(2, config.getEvents().getConsumerCount());
        assertEquals(OverflowPolicy.BLOCK, config.getEvents().getOverflow());
        // Duration 是 value class：getter 在 JVM 上被改名成 getHandlerTimeout-UwyO8pc()，
        // 而且返回值是 Kotlin 内部的打包 long（1234ms 读出来是 2468000000），
        // Java 源码既调不到也读不懂。这正是 JavaConfigs / BotConfigBuilder 存在的理由：
        // 对外只收毫秒数。要验证时长确实被转发，用数据类相等比较。
        assertEquals(
                JavaConfigs.eventConfig(
                        16, 2, OverflowPolicy.BLOCK, 1234L, false, 999L, 1024, null, 5000L, null),
                config.getEvents());
    }

    @Test
    void builderRejectsEmptyToken() {
        assertThrows(IllegalArgumentException.class, () -> KookBot.builder().buildConfig());
    }

    @Test
    void everyEventHasAnOnXxxCallback() throws Exception {
        // 7 个消息事件 + 34 个系统事件 + UnknownEvent = 42。
        String[] events = {
            "TextMessageEvent", "ImageMessageEvent", "VideoMessageEvent", "FileMessageEvent",
            "KMarkdownMessageEvent", "CardMessageEvent", "ItemMessageEvent",
            "AddedReactionEvent", "DeletedReactionEvent", "UpdatedMessageEvent", "DeletedMessageEvent",
            "AddedChannelEvent", "UpdatedChannelEvent", "DeletedChannelEvent",
            "PinnedMessageEvent", "UnpinnedMessageEvent",
            "UpdatedPrivateMessageEvent", "DeletedPrivateMessageEvent",
            "PrivateAddedReactionEvent", "PrivateDeletedReactionEvent",
            "JoinedGuildEvent", "ExitedGuildEvent", "UpdatedGuildMemberEvent",
            "GuildMemberOnlineEvent", "GuildMemberOfflineEvent",
            "AddedRoleEvent", "DeletedRoleEvent", "UpdatedRoleEvent",
            "UpdatedGuildEvent", "DeletedGuildEvent",
            "AddedBlockListEvent", "DeletedBlockListEvent",
            "AddedEmojiEvent", "RemovedEmojiEvent", "UpdatedEmojiEvent",
            "JoinedChannelEvent", "ExitedChannelEvent", "UserUpdatedEvent",
            "SelfJoinedGuildEvent", "SelfExitedGuildEvent", "MessageBtnClickEvent",
            "UnknownEvent",
        };
        assertEquals(42, events.length);
        for (String name : events) {
            Class<?> eventType = Class.forName("top.regadpole.kook.event." + name);
            assertTrue(KookEvent.class.isAssignableFrom(eventType), name + " 应当是 KookEvent");
            String method = "on" + name.substring(0, name.length() - "Event".length());
            Method single = KookBot.class.getMethod(method, EventCallback.class);
            assertTrue(Modifier.isPublic(single.getModifiers()), method + " 必须是 public");
            Method prioritized = KookBot.class.getMethod(
                    method, top.regadpole.kook.framework.Priority.class, EventCallback.class);
            assertNotNull(prioritized, method + " 需要带优先级的重载");
        }
    }

    @Test
    void asyncBridgesExist() throws Exception {
        assertEquals(java.util.concurrent.CompletableFuture.class,
                KookBot.class.getMethod("startAsync").getReturnType());
        assertEquals(java.util.concurrent.CompletableFuture.class,
                KookBot.class.getMethod("stopAsync").getReturnType());
    }

    @Test
    void bridgeRunsSuspendBlockSynchronously() {
        // Bridge 是唯一把协程世界接进 Java 的通道，它自己必须是可用的。
        Integer value = Bridge.blocking(cont -> 42);
        assertEquals(42, value);
    }

    @Test
    void bridgeFutureCompletes() throws Exception {
        assertEquals("ok", Bridge.future(cont -> "ok").get());
    }

    @Test
    void defaultSlotIsSeparateFromKotlinSide() {
        // Java 门面的 default 与 Kotlin 侧的 default 是两个槽位，这里只验证本侧语义。
        KookBot bot = KookBot.builder().token("t").build();
        try {
            KookBot.clearDefault();
            assertThrows(IllegalStateException.class, KookBot::getDefault);
            KookBot.setDefault(bot);
            assertSame(bot, KookBot.getDefault());
            assertThrows(IllegalStateException.class, () -> KookBot.setDefault(bot));
        } finally {
            KookBot.clearDefault();
            bot.close();
        }
    }

}
