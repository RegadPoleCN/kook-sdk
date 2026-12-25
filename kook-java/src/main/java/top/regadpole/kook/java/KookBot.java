// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.jvm.JvmClassMappingKt;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import kotlin.reflect.KClass;
import top.regadpole.kook.event.TextMessageEvent;
import top.regadpole.kook.event.ImageMessageEvent;
import top.regadpole.kook.event.VideoMessageEvent;
import top.regadpole.kook.event.FileMessageEvent;
import top.regadpole.kook.event.KMarkdownMessageEvent;
import top.regadpole.kook.event.CardMessageEvent;
import top.regadpole.kook.event.ItemMessageEvent;
import top.regadpole.kook.event.AddedReactionEvent;
import top.regadpole.kook.event.DeletedReactionEvent;
import top.regadpole.kook.event.UpdatedMessageEvent;
import top.regadpole.kook.event.DeletedMessageEvent;
import top.regadpole.kook.event.AddedChannelEvent;
import top.regadpole.kook.event.UpdatedChannelEvent;
import top.regadpole.kook.event.DeletedChannelEvent;
import top.regadpole.kook.event.PinnedMessageEvent;
import top.regadpole.kook.event.UnpinnedMessageEvent;
import top.regadpole.kook.event.UpdatedPrivateMessageEvent;
import top.regadpole.kook.event.DeletedPrivateMessageEvent;
import top.regadpole.kook.event.PrivateAddedReactionEvent;
import top.regadpole.kook.event.PrivateDeletedReactionEvent;
import top.regadpole.kook.event.JoinedGuildEvent;
import top.regadpole.kook.event.ExitedGuildEvent;
import top.regadpole.kook.event.UpdatedGuildMemberEvent;
import top.regadpole.kook.event.GuildMemberOnlineEvent;
import top.regadpole.kook.event.GuildMemberOfflineEvent;
import top.regadpole.kook.event.AddedRoleEvent;
import top.regadpole.kook.event.DeletedRoleEvent;
import top.regadpole.kook.event.UpdatedRoleEvent;
import top.regadpole.kook.event.UpdatedGuildEvent;
import top.regadpole.kook.event.DeletedGuildEvent;
import top.regadpole.kook.event.AddedBlockListEvent;
import top.regadpole.kook.event.DeletedBlockListEvent;
import top.regadpole.kook.event.AddedEmojiEvent;
import top.regadpole.kook.event.RemovedEmojiEvent;
import top.regadpole.kook.event.UpdatedEmojiEvent;
import top.regadpole.kook.event.JoinedChannelEvent;
import top.regadpole.kook.event.ExitedChannelEvent;
import top.regadpole.kook.event.UserUpdatedEvent;
import top.regadpole.kook.event.SelfJoinedGuildEvent;
import top.regadpole.kook.event.SelfExitedGuildEvent;
import top.regadpole.kook.event.MessageBtnClickEvent;
import top.regadpole.kook.event.UnknownEvent;
import top.regadpole.kook.event.KookEvent;
import top.regadpole.kook.framework.BotState;
import top.regadpole.kook.framework.EventBus;
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.framework.Priority;
import top.regadpole.kook.framework.SessionManager;
import top.regadpole.kook.framework.StopReport;
import top.regadpole.kook.framework.Subscription;
import top.regadpole.kook.framework.command.CommandRegistry;
import top.regadpole.kook.gateway.EventJournal;

/**
 * {@link top.regadpole.kook.framework.KookBot} 的 Java 门面。
 *
 * <p>典型用法：
 * <pre>{@code
 * KookBot bot = KookBot.builder().token(token).build();
 * bot.on(TextMessageEvent.class, event -> {
 *     System.out.println(event.getExtra().getContent());
 * });
 * bot.startBlocking();
 * }</pre>
 *
 * <p>所有 Kotlin 的 suspend 方法在这里都是阻塞的；需要异步请用 {@link Bridge#future}。
 */
public final class KookBot implements AutoCloseable {

    /**
     * Java 侧的全局默认实例。
     *
     * <p>与 Kotlin 侧 {@code top.regadpole.kook.framework.KookBot.default} 是
     * <b>两个独立槽位</b>：两个制品各有自己的入口，互不干扰。混用会让
     * 「我用的是哪个 default」变成依赖 classpath 顺序的谜题。
     */
    private static final java.util.concurrent.atomic.AtomicReference<KookBot> DEFAULT =
            new java.util.concurrent.atomic.AtomicReference<>();

    private final top.regadpole.kook.framework.KookBot delegate;
    private final KookClient http;

    public KookBot(KookBotConfig config) {
        this.delegate = new top.regadpole.kook.framework.KookBot(config);
        this.http = new KookClient(delegate.getHttp());
    }

    /** 用现成的配置构造。 */
    public static KookBot create(KookBotConfig config) {
        return new KookBot(config);
    }

    /**
     * Builder 入口，对应 Kotlin 的 `KookBot { ... }` DSL。
     *
     * <p>终点有两个：{@code build()} 直接拿到 {@code KookBot}，
     * {@code buildConfig()} 只拿到配置对象。
     */
    public static BotConfigBuilder builder() {
        return new BotConfigBuilder();
    }

    /**
     * 注册全局默认实例。
     *
     * @throws IllegalStateException 已经注册过别的实例时
     */
    public static void setDefault(KookBot bot) {
        if (bot == null) {
            throw new IllegalArgumentException("bot 不能为 null");
        }
        if (!DEFAULT.compareAndSet(null, bot)) {
            throw new IllegalStateException(
                    "KookBot.default 已注册为 " + DEFAULT.get() + "，不允许重复赋值");
        }
    }

    /**
     * 读取全局默认实例。
     *
     * @throws IllegalStateException 尚未注册时，消息里带修复代码
     */
    public static KookBot getDefault() {
        KookBot bot = DEFAULT.get();
        if (bot == null) {
            throw new IllegalStateException("KookBot.default 未注册。先执行：KookBot.setDefault(bot)");
        }
        return bot;
    }

    /** 解除注册。只清引用，不停止实例。 */
    public static void clearDefault() {
        DEFAULT.set(null);
    }

    public top.regadpole.kook.framework.KookBot delegate() {
        return delegate;
    }

    public KookBotConfig config() {
        return delegate.getConfig();
    }

    /** 阻塞启动。返回时已连上网关。 */
    public void startBlocking() {
        Bridge.blocking(cont -> delegate.start(cont));
    }

    /** 异步启动。返回的 future 在网关连上后完成。 */
    public java.util.concurrent.CompletableFuture<Void> startAsync() {
        java.util.concurrent.CompletableFuture<Unit> started =
                Bridge.future((Continuation<? super Unit> cont) -> delegate.start(cont));
        return started.thenApply(ignored -> null);
    }

    /** 阻塞停止，返回丢失台账。 */
    public StopReport stopBlocking() {
        return Bridge.blocking(cont -> delegate.stop(cont));
    }

    /** 异步停止。 */
    public java.util.concurrent.CompletableFuture<StopReport> stopAsync() {
        return Bridge.future(cont -> delegate.stop(cont));
    }

    /** 当前状态快照。 */
    public BotState state() {
        return delegate.getLifecycle().getValue();
    }

    /** 自己的用户 id，未启动时为 null。 */
    public String self() {
        return delegate.getSelf();
    }

    /** HTTP 门面，21 个 API 都是阻塞调用。 */
    public KookClient http() {
        return http;
    }

    public EventBus events() {
        return delegate.getEvents();
    }

    public top.regadpole.kook.framework.EntityCache cache() {
        return delegate.getCache();
    }

    public SessionManager sessions() {
        return delegate.getSessions();
    }

    public CommandRegistry commandsRegistry() {
        return delegate.getCommands();
    }

    public EventJournal journal() {
        return delegate.getJournal();
    }

    /**
     * 注册事件监听。
     *
     * <p>等价于 Kotlin 的 {@code bot.on<T>(priority) { ... }}。
     * 注意 Kotlin 侧是 inline reified，Java 无法直接调用，所以这里走
     * {@link EventBus#register} 的 KClass 重载。
     */
    public <T extends KookEvent> Subscription on(Class<T> type, Priority priority, EventCallback<T> callback) {
        KClass<T> kclass = JvmClassMappingKt.getKotlinClass(type);
        Function2<T, Continuation<? super Unit>, Object> handler = (event, cont) -> {
            try {
                callback.on(event);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return Unit.INSTANCE;
        };
        return delegate.getEvents().register(kclass, priority, handler);
    }

    /** 注册事件监听，优先级为 NORMAL。 */
    public <T extends KookEvent> Subscription on(Class<T> type, EventCallback<T> callback) {
        return on(type, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.TextMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onTextMessage(EventCallback<TextMessageEvent> callback) {
        return on(TextMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.TextMessageEvent} 的监听。 */
    public Subscription onTextMessage(Priority priority, EventCallback<TextMessageEvent> callback) {
        return on(TextMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.ImageMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onImageMessage(EventCallback<ImageMessageEvent> callback) {
        return on(ImageMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.ImageMessageEvent} 的监听。 */
    public Subscription onImageMessage(Priority priority, EventCallback<ImageMessageEvent> callback) {
        return on(ImageMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.VideoMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onVideoMessage(EventCallback<VideoMessageEvent> callback) {
        return on(VideoMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.VideoMessageEvent} 的监听。 */
    public Subscription onVideoMessage(Priority priority, EventCallback<VideoMessageEvent> callback) {
        return on(VideoMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.FileMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onFileMessage(EventCallback<FileMessageEvent> callback) {
        return on(FileMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.FileMessageEvent} 的监听。 */
    public Subscription onFileMessage(Priority priority, EventCallback<FileMessageEvent> callback) {
        return on(FileMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.KMarkdownMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onKMarkdownMessage(EventCallback<KMarkdownMessageEvent> callback) {
        return on(KMarkdownMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.KMarkdownMessageEvent} 的监听。 */
    public Subscription onKMarkdownMessage(Priority priority, EventCallback<KMarkdownMessageEvent> callback) {
        return on(KMarkdownMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.CardMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onCardMessage(EventCallback<CardMessageEvent> callback) {
        return on(CardMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.CardMessageEvent} 的监听。 */
    public Subscription onCardMessage(Priority priority, EventCallback<CardMessageEvent> callback) {
        return on(CardMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.ItemMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onItemMessage(EventCallback<ItemMessageEvent> callback) {
        return on(ItemMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.ItemMessageEvent} 的监听。 */
    public Subscription onItemMessage(Priority priority, EventCallback<ItemMessageEvent> callback) {
        return on(ItemMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.AddedReactionEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onAddedReaction(EventCallback<AddedReactionEvent> callback) {
        return on(AddedReactionEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.AddedReactionEvent} 的监听。 */
    public Subscription onAddedReaction(Priority priority, EventCallback<AddedReactionEvent> callback) {
        return on(AddedReactionEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedReactionEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedReaction(EventCallback<DeletedReactionEvent> callback) {
        return on(DeletedReactionEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedReactionEvent} 的监听。 */
    public Subscription onDeletedReaction(Priority priority, EventCallback<DeletedReactionEvent> callback) {
        return on(DeletedReactionEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedMessage(EventCallback<UpdatedMessageEvent> callback) {
        return on(UpdatedMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedMessageEvent} 的监听。 */
    public Subscription onUpdatedMessage(Priority priority, EventCallback<UpdatedMessageEvent> callback) {
        return on(UpdatedMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedMessage(EventCallback<DeletedMessageEvent> callback) {
        return on(DeletedMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedMessageEvent} 的监听。 */
    public Subscription onDeletedMessage(Priority priority, EventCallback<DeletedMessageEvent> callback) {
        return on(DeletedMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.AddedChannelEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onAddedChannel(EventCallback<AddedChannelEvent> callback) {
        return on(AddedChannelEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.AddedChannelEvent} 的监听。 */
    public Subscription onAddedChannel(Priority priority, EventCallback<AddedChannelEvent> callback) {
        return on(AddedChannelEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedChannelEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedChannel(EventCallback<UpdatedChannelEvent> callback) {
        return on(UpdatedChannelEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedChannelEvent} 的监听。 */
    public Subscription onUpdatedChannel(Priority priority, EventCallback<UpdatedChannelEvent> callback) {
        return on(UpdatedChannelEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedChannelEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedChannel(EventCallback<DeletedChannelEvent> callback) {
        return on(DeletedChannelEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedChannelEvent} 的监听。 */
    public Subscription onDeletedChannel(Priority priority, EventCallback<DeletedChannelEvent> callback) {
        return on(DeletedChannelEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.PinnedMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onPinnedMessage(EventCallback<PinnedMessageEvent> callback) {
        return on(PinnedMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.PinnedMessageEvent} 的监听。 */
    public Subscription onPinnedMessage(Priority priority, EventCallback<PinnedMessageEvent> callback) {
        return on(PinnedMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UnpinnedMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUnpinnedMessage(EventCallback<UnpinnedMessageEvent> callback) {
        return on(UnpinnedMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UnpinnedMessageEvent} 的监听。 */
    public Subscription onUnpinnedMessage(Priority priority, EventCallback<UnpinnedMessageEvent> callback) {
        return on(UnpinnedMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedPrivateMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedPrivateMessage(EventCallback<UpdatedPrivateMessageEvent> callback) {
        return on(UpdatedPrivateMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedPrivateMessageEvent} 的监听。 */
    public Subscription onUpdatedPrivateMessage(Priority priority, EventCallback<UpdatedPrivateMessageEvent> callback) {
        return on(UpdatedPrivateMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedPrivateMessageEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedPrivateMessage(EventCallback<DeletedPrivateMessageEvent> callback) {
        return on(DeletedPrivateMessageEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedPrivateMessageEvent} 的监听。 */
    public Subscription onDeletedPrivateMessage(Priority priority, EventCallback<DeletedPrivateMessageEvent> callback) {
        return on(DeletedPrivateMessageEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.PrivateAddedReactionEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onPrivateAddedReaction(EventCallback<PrivateAddedReactionEvent> callback) {
        return on(PrivateAddedReactionEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.PrivateAddedReactionEvent} 的监听。 */
    public Subscription onPrivateAddedReaction(Priority priority, EventCallback<PrivateAddedReactionEvent> callback) {
        return on(PrivateAddedReactionEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.PrivateDeletedReactionEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onPrivateDeletedReaction(EventCallback<PrivateDeletedReactionEvent> callback) {
        return on(PrivateDeletedReactionEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.PrivateDeletedReactionEvent} 的监听。 */
    public Subscription onPrivateDeletedReaction(Priority priority, EventCallback<PrivateDeletedReactionEvent> callback) {
        return on(PrivateDeletedReactionEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.JoinedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onJoinedGuild(EventCallback<JoinedGuildEvent> callback) {
        return on(JoinedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.JoinedGuildEvent} 的监听。 */
    public Subscription onJoinedGuild(Priority priority, EventCallback<JoinedGuildEvent> callback) {
        return on(JoinedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.ExitedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onExitedGuild(EventCallback<ExitedGuildEvent> callback) {
        return on(ExitedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.ExitedGuildEvent} 的监听。 */
    public Subscription onExitedGuild(Priority priority, EventCallback<ExitedGuildEvent> callback) {
        return on(ExitedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedGuildMemberEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedGuildMember(EventCallback<UpdatedGuildMemberEvent> callback) {
        return on(UpdatedGuildMemberEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedGuildMemberEvent} 的监听。 */
    public Subscription onUpdatedGuildMember(Priority priority, EventCallback<UpdatedGuildMemberEvent> callback) {
        return on(UpdatedGuildMemberEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.GuildMemberOnlineEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onGuildMemberOnline(EventCallback<GuildMemberOnlineEvent> callback) {
        return on(GuildMemberOnlineEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.GuildMemberOnlineEvent} 的监听。 */
    public Subscription onGuildMemberOnline(Priority priority, EventCallback<GuildMemberOnlineEvent> callback) {
        return on(GuildMemberOnlineEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.GuildMemberOfflineEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onGuildMemberOffline(EventCallback<GuildMemberOfflineEvent> callback) {
        return on(GuildMemberOfflineEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.GuildMemberOfflineEvent} 的监听。 */
    public Subscription onGuildMemberOffline(Priority priority, EventCallback<GuildMemberOfflineEvent> callback) {
        return on(GuildMemberOfflineEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.AddedRoleEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onAddedRole(EventCallback<AddedRoleEvent> callback) {
        return on(AddedRoleEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.AddedRoleEvent} 的监听。 */
    public Subscription onAddedRole(Priority priority, EventCallback<AddedRoleEvent> callback) {
        return on(AddedRoleEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedRoleEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedRole(EventCallback<DeletedRoleEvent> callback) {
        return on(DeletedRoleEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedRoleEvent} 的监听。 */
    public Subscription onDeletedRole(Priority priority, EventCallback<DeletedRoleEvent> callback) {
        return on(DeletedRoleEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedRoleEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedRole(EventCallback<UpdatedRoleEvent> callback) {
        return on(UpdatedRoleEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedRoleEvent} 的监听。 */
    public Subscription onUpdatedRole(Priority priority, EventCallback<UpdatedRoleEvent> callback) {
        return on(UpdatedRoleEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedGuild(EventCallback<UpdatedGuildEvent> callback) {
        return on(UpdatedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedGuildEvent} 的监听。 */
    public Subscription onUpdatedGuild(Priority priority, EventCallback<UpdatedGuildEvent> callback) {
        return on(UpdatedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedGuild(EventCallback<DeletedGuildEvent> callback) {
        return on(DeletedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedGuildEvent} 的监听。 */
    public Subscription onDeletedGuild(Priority priority, EventCallback<DeletedGuildEvent> callback) {
        return on(DeletedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.AddedBlockListEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onAddedBlockList(EventCallback<AddedBlockListEvent> callback) {
        return on(AddedBlockListEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.AddedBlockListEvent} 的监听。 */
    public Subscription onAddedBlockList(Priority priority, EventCallback<AddedBlockListEvent> callback) {
        return on(AddedBlockListEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedBlockListEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onDeletedBlockList(EventCallback<DeletedBlockListEvent> callback) {
        return on(DeletedBlockListEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.DeletedBlockListEvent} 的监听。 */
    public Subscription onDeletedBlockList(Priority priority, EventCallback<DeletedBlockListEvent> callback) {
        return on(DeletedBlockListEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.AddedEmojiEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onAddedEmoji(EventCallback<AddedEmojiEvent> callback) {
        return on(AddedEmojiEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.AddedEmojiEvent} 的监听。 */
    public Subscription onAddedEmoji(Priority priority, EventCallback<AddedEmojiEvent> callback) {
        return on(AddedEmojiEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.RemovedEmojiEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onRemovedEmoji(EventCallback<RemovedEmojiEvent> callback) {
        return on(RemovedEmojiEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.RemovedEmojiEvent} 的监听。 */
    public Subscription onRemovedEmoji(Priority priority, EventCallback<RemovedEmojiEvent> callback) {
        return on(RemovedEmojiEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedEmojiEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUpdatedEmoji(EventCallback<UpdatedEmojiEvent> callback) {
        return on(UpdatedEmojiEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UpdatedEmojiEvent} 的监听。 */
    public Subscription onUpdatedEmoji(Priority priority, EventCallback<UpdatedEmojiEvent> callback) {
        return on(UpdatedEmojiEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.JoinedChannelEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onJoinedChannel(EventCallback<JoinedChannelEvent> callback) {
        return on(JoinedChannelEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.JoinedChannelEvent} 的监听。 */
    public Subscription onJoinedChannel(Priority priority, EventCallback<JoinedChannelEvent> callback) {
        return on(JoinedChannelEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.ExitedChannelEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onExitedChannel(EventCallback<ExitedChannelEvent> callback) {
        return on(ExitedChannelEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.ExitedChannelEvent} 的监听。 */
    public Subscription onExitedChannel(Priority priority, EventCallback<ExitedChannelEvent> callback) {
        return on(ExitedChannelEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UserUpdatedEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUserUpdated(EventCallback<UserUpdatedEvent> callback) {
        return on(UserUpdatedEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UserUpdatedEvent} 的监听。 */
    public Subscription onUserUpdated(Priority priority, EventCallback<UserUpdatedEvent> callback) {
        return on(UserUpdatedEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.SelfJoinedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onSelfJoinedGuild(EventCallback<SelfJoinedGuildEvent> callback) {
        return on(SelfJoinedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.SelfJoinedGuildEvent} 的监听。 */
    public Subscription onSelfJoinedGuild(Priority priority, EventCallback<SelfJoinedGuildEvent> callback) {
        return on(SelfJoinedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.SelfExitedGuildEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onSelfExitedGuild(EventCallback<SelfExitedGuildEvent> callback) {
        return on(SelfExitedGuildEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.SelfExitedGuildEvent} 的监听。 */
    public Subscription onSelfExitedGuild(Priority priority, EventCallback<SelfExitedGuildEvent> callback) {
        return on(SelfExitedGuildEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.MessageBtnClickEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onMessageBtnClick(EventCallback<MessageBtnClickEvent> callback) {
        return on(MessageBtnClickEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.MessageBtnClickEvent} 的监听。 */
    public Subscription onMessageBtnClick(Priority priority, EventCallback<MessageBtnClickEvent> callback) {
        return on(MessageBtnClickEvent.class, priority, callback);
    }

    /** {@link top.regadpole.kook.event.UnknownEvent} 的监听（NORMAL 优先级）。 */
    public Subscription onUnknown(EventCallback<UnknownEvent> callback) {
        return on(UnknownEvent.class, Priority.NORMAL, callback);
    }

    /** {@link top.regadpole.kook.event.UnknownEvent} 的监听。 */
    public Subscription onUnknown(Priority priority, EventCallback<UnknownEvent> callback) {
        return on(UnknownEvent.class, priority, callback);
    }
    /** 注册命令。 */
    public void commands(CommandRegistrar registrar) {
        registrar.register(delegate.getCommands());
    }

    /** 清空所有监听与命令。 */
    public void clearAll() {
        delegate.getEvents().clear();
        delegate.getCommands().clear();
    }

    @Override
    public void close() {
        http.close();
        delegate.close();
    }
}
