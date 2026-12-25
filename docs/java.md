# Java 互操作

`kook-java` 是面向 Java 的阻塞式门面。它在 Kotlin API 之上提供 Builder、`CompletableFuture`、静态工厂和请求包装器，让 Java 代码不必直接处理协程、默认参数和带接收者的 DSL。

[返回文档索引](README.md)

## 依赖

只依赖 `kook-java` 即可获得框架层与 HTTP/网关的传递依赖：

```kotlin
dependencies {
    implementation("top.regadpole.kook:kook-java:0.1.0-SNAPSHOT")
}
```

还需要 `kook-webhook` 时单独加：

```kotlin
implementation("top.regadpole.kook:kook-webhook:0.1.0-SNAPSHOT")
```

Java 21 编译，运行时需要 Kotlin 标准库（由 Gradle 传递）。安装方式见[安装与构建](installation.md)。

## 最小机器人

```java
import top.regadpole.kook.event.TextMessageEvent;
import top.regadpole.kook.framework.command.CommandBuilder;
import top.regadpole.kook.java.Commands;
import top.regadpole.kook.java.Contexts;
import top.regadpole.kook.java.KookBot;

public final class BotMain {
    public static void main(String[] args) throws Exception {
        String token = System.getenv("KOOK_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("请先设置环境变量 KOOK_TOKEN");
        }

        KookBot bot = KookBot.builder()
                .token(token)
                .compression(true)
                .build();

        bot.onTextMessage((TextMessageEvent event) ->
                System.out.println("收到消息: " + event.getBase().getContent()));

        bot.commands(registry -> {
            CommandBuilder ping = Commands.command(registry, "ping");
            ping.setDescription("延迟检测");
            Commands.execute(ping, context -> Contexts.reply(context, "pong"));
        });

        bot.startBlocking();
        System.out.println("已启动");

        Runtime.getRuntime().addShutdownHook(new Thread(bot::stopBlocking));
        Thread.currentThread().join();
    }
}
```

`startBlocking()` 会一直阻塞到网关启动流程完成；`stopBlocking()` 阻塞到完全停止。需要在 Web 框架或线程池里使用时，改用 `startAsync()` / `stopAsync()`，它们返回 `CompletableFuture`。

## 创建机器人

`KookBot` 有三种创建方式：

```java
// 1. Builder：推荐
KookBot bot = KookBot.builder()
        .token(token)
        .compression(true)
        .build();

// 2. 直接构造配置
KookBot bot2 = new KookBot(config);

// 3. 静态工厂
KookBot bot3 = KookBot.create(config);
```

`BotConfigBuilder` 的完整方法见[配置](configuration.md) 的 Java Builder 一节。时间字段统一用毫秒，避免 Java 接触 Kotlin `Duration`。

### 默认实例

Java 门面有独立的默认槽位：

```java
KookBot.setDefault(bot);
KookBot current = KookBot.getDefault();
KookBot.clearDefault();
```

它和 Kotlin 的 `KookBot.default` 不是同一个槽位，互不影响。重复 `setDefault` 会抛 `IllegalStateException`。

## 状态与生命周期

```java
bot.startBlocking();
System.out.println(bot.state());
System.out.println(bot.self());

StopReport report = bot.stopBlocking();
System.out.println("丢失 " + report.getLossCount() + " 条");
```

| 方法 | 返回 | 说明 |
| --- | --- | --- |
| `startBlocking()` | `void` | 阻塞启动 |
| `startAsync()` | `CompletableFuture<Void>` | 异步启动 |
| `stopBlocking()` | `StopReport` | 阻塞停止 |
| `stopAsync()` | `CompletableFuture<StopReport>` | 异步停止 |
| `state()` | `BotState` | 当前状态 |
| `self()` | `String` | 机器人自身 id |
| `config()` | `KookBotConfig` | 配置快照 |
| `delegate()` | `top.regadpole.kook.framework.KookBot` | 底层 Kotlin 实例 |

`close()` 实现 `AutoCloseable`，等价于快速关闭，不等待事件排空。

## 事件订阅

每种消息事件都有便捷方法，也支持泛型注册：

```java
import top.regadpole.kook.framework.Priority;
import top.regadpole.kook.event.KookEvent;

// 文本消息
bot.onTextMessage(event -> System.out.println(event.getBase().getContent()));

// 带优先级
bot.onTextMessage(Priority.HIGH, event -> System.out.println("优先处理"));

// 任意事件类型
bot.on(TextMessageEvent.class, event -> System.out.println(event.getMsgId()));

// 所有事件
bot.on(KookEvent.class, event -> System.out.println(event));
```

便捷方法覆盖 7 种消息事件与常见系统事件：`onImageMessage`、`onVideoMessage`、`onFileMessage`、`onKMarkdownMessage`、`onCardMessage`、`onItemMessage`、`onAddedReaction`、`onDeletedReaction`、`onUpdatedMessage`、`onDeletedMessage`、`onPinnedMessage`、`onUnpinnedMessage` 等。

`on(...)` 返回 `Subscription`，可以 `close()` 取消。回调是 `EventCallback<T>` 函数式接口，只有 `on(T event)` 一个方法，可以用 lambda。

事件顺序、优先级、超时与丢失台账与 Kotlin 侧完全一致，见[事件与命令](events-and-commands.md)。

## 命令

Java 没有接收者 lambda，命令分两步：

1. `Commands.command(registry, name)` 取得 `CommandBuilder`；
2. 设置属性，再用 `Commands.execute(builder, body)` 绑定执行体。

```java
import top.regadpole.kook.framework.command.CommandBuilder;
import top.regadpole.kook.java.Commands;
import top.regadpole.kook.java.Contexts;
import top.regadpole.kook.java.KMarkdowns;

bot.commands(registry -> {
    CommandBuilder hello = Commands.command(registry, "hello");
    hello.setDescription("打个招呼");
    hello.setGuildOnly(true);
    hello.greedy("name");
    Commands.execute(hello, context -> {
        String name = Contexts.stringArg(context, "name");
        Contexts.reply(context, "你好，" + KMarkdowns.escape(name == null ? "陌生人" : name));
    });
});
```

`CommandBuilder` 的 Java 可见属性：

| 属性 | 类型 | 说明 |
| --- | --- | --- |
| `setDescription` / `getDescription` | `String` | 命令说明 |
| `setAliases` / `getAliases` | `List<String>` | 别名 |
| `setGuildOnly` / `getGuildOnly` | `boolean` | 只允许服务器频道 |
| `setPermission` / `getPermission` | `Permission` | 所需权限，`null` 不检查 |

方法 `guildOnly()`、`permission(Permission)`、`userArgument(name)`、`channelArgument(name)`、`roleArgument(name)`、`greedy(name)` 与 Kotlin 侧同名。

`Contexts` 提供：

- `reply(ctx, String)` / `reply(ctx, CardMessage)`，返回 `MsgRef`；
- `arg(ctx, name)`，返回 `Object`；
- `stringArg(ctx, name)`，返回 `String` 或 `null`。

命令解析顺序、会话优先、缺参静默返回等规则与 Kotlin 相同。

## 卡片

Java 卡片使用 `Cards` 静态工厂与 `CardBuilder`：

```java
import top.regadpole.kook.card.CardMessage;
import top.regadpole.kook.card.Theme;
import top.regadpole.kook.java.card.CardBuilder;
import top.regadpole.kook.java.card.Cards;

CardMessage card = Cards.message(
        new CardBuilder()
                .theme(Theme.PRIMARY)
                .header("服务器状态")
                .section(Cards.kmarkdown("**在线**: 12 人"))
                .divider()
                .build()
);

Contexts.reply(context, card);
```

`Cards` 的静态方法：

| 方法 | 说明 |
| --- | --- |
| `message(Card...)` / `message(List<Card>)` | 组装卡片消息 |
| `header(text)` | 标题模块 |
| `section(text)` / `section(text, accessory)` | 内容模块 |
| `divider()` | 分割线 |
| `imageGroup(ImageElement...)` | 图片组 |
| `container(ImageElement...)` | 图片容器 |
| `actionGroup(ButtonElement...)` | 按钮组 |
| `context(CardElement...)` | 备注区 |
| `file/audio/video/countdown/invite` | 对应模块 |
| `plainText/kmarkdown/image/button/paragraph` | 对应元素 |

`CardBuilder` 用链式方法拼一张卡片，最后 `build()`。校验仍在 Kotlin 的 `CardMessage` 构造器里，Java 侧不重复规则；超限同样抛 `KookConfigurationException`。

## KMarkdown

`KMarkdowns` 是 `KMarkdown` 的 Java 包装：

```java
import top.regadpole.kook.java.KMarkdowns;

String safe = KMarkdowns.escape(userInput);
String mention = KMarkdowns.mentionUser(userId);
String link = KMarkdowns.link("文档", "https://example.com");
```

方法与 Kotlin 版一一对应：`escape`、`mentionUser`、`mentionAll`、`mentionHere`、`mentionRole`、`channel`、`emoji`、`guildEmoji`、`underline`、`spoiler`、`font`、`inlineCode`、`codeBlock`、`link`。

## HTTP API

`KookClient` 是 Java 包装，提供 21 组 API 与请求构建器：

```java
import top.regadpole.kook.model.MsgRef;
import top.regadpole.kook.java.KookClient;
import top.regadpole.kook.java.request.KookMessageCreateRequest;

try (KookClient client = new KookClient(token)) {
    MsgRef ref = client.message()
            .create(new KookMessageCreateRequest()
                    .targetId(channelId)
                    .content("hello")
                    .build());
    System.out.println(ref.getMsgId());
}
```

请求构建器位于 `top.regadpole.kook.java.request`，命名规则是 `Kook + 请求名 + Request`，例如：

- `KookMessageCreateRequest` → `MessageCreateRequest`
- `KookGuildUserListQuery` → `GuildUserListQuery`
- `KookChannelCreateRequest` → `ChannelCreateRequest`

每个构建器都是链式 setter，最后 `build()` 返回底层 Kotlin 请求对象。必填字段缺失时由 Kotlin 数据类或服务端校验。

`KookClient` 也可以包装已有的 Kotlin 客户端：`new KookClient(delegate)`。`close()` 关闭底层客户端；如果底层是外部传入的，关闭责任在调用方。

## 配置

用 `KookBot.builder()`，或 `JavaConfigs` 构造底层配置：

```java
import top.regadpole.kook.framework.KookBotConfig;
import top.regadpole.kook.java.JavaConfigs;

KookBotConfig config = JavaConfigs.botConfig(
        token,
        true,
        JavaConfigs.rateLimitConfig(true, 3),
        JavaConfigs.messageQuotaConfig(true, 10_000, 0.9, (used, limit) -> {
            System.out.println("配额 " + used + "/" + limit);
            return kotlin.Unit.INSTANCE;
        }),
        JavaConfigs.eventConfig(
                2048, 64,
                top.regadpole.kook.gateway.OverflowPolicy.SHED,
                30_000, false, 5_000,
                1024, null, 60_000, null),
        "zh-cn"
);
```

`JavaConfigs` 只做参数搬运，不做额外校验。大多数场景直接用 `KookBot.builder()` 更简洁。

## 与 Kotlin API 的边界

Java 门面覆盖常用路径，但不是全部 Kotlin API：

- Kotlin 的挂起函数不能从 Java 直接调用；用 `kook-java` 的阻塞方法或 `Bridge.blocking(...)`。
- Kotlin 默认参数在 Java 中不可见；部分 Kotlin 类没有 `@JvmOverloads`，需要显式传全部参数，或用 `JavaConfigs`。
- Kotlin 的 sealed class 在 Java 中用 `instanceof` 判断，没有模式匹配。
- Kotlin DSL（`KookBot { }`、`cardMessage { }`、`commands { }`）在 Java 中不可用，改用 Builder/静态工厂。
- 协程作用域、`Flow` 等类型仍可通过 `delegate()` 拿到，但需要 Kotlin 互操作知识。

需要高级能力时，可以拿到 `delegate()` 后用 Kotlin API；不要同时用两套生命周期管理，避免重复启动。

## 常见问题

**编译报找不到 Kotlin 标准库。** 依赖没有传递完整。使用 Gradle/Maven 的传递依赖，或显式加 `org.jetbrains.kotlin:kotlin-stdlib`。

**lambda 无法匹配 `EventCallback`。** 确认事件类型与泛型一致，例如 `onTextMessage(TextMessageEvent)`；必要时显式写参数类型。

**命令回调不执行。** `Commands.execute` 必须在 `Commands.command` 之后调用，且 `bot.commands(...)` 要在 `startBlocking()` 前完成注册。

**卡片编译不过。** Java 侧没有 Kotlin 的命名参数和默认参数；`Cards.button` 等重载必须按签名传参。参考 `Cards` 的 KDoc 与 JavaDemo。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。完整 Java 示例见 `examples/src/main/java/demo/JavaDemo.java`。
