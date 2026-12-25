# 消息与卡片

本文说明如何发送、回复、更新和删除消息，如何构造卡片消息，以及 KMarkdown 的安全用法。HTTP 细节（分页、异常、限流）见 [HTTP API](http-api.md)。

[返回文档索引](README.md)

## 两种调用方式

消息 API 挂在 `KookClient.message` 上。机器人内部可以直接用 `bot.http.message`：

```kotlin
import top.regadpole.kook.http.api.MessageCreateRequest

suspend fun sendHello(bot: top.regadpole.kook.framework.KookBot, channelId: String) {
    val ref = bot.http.message.create(
        MessageCreateRequest(targetId = channelId, content = "hello"),
    )
    println("消息 id = " + ref.msgId)
}
```

独立使用 HTTP 时自己创建 `KookClient`，用完 `close()`：

```kotlin
import top.regadpole.kook.http.KookClient
import top.regadpole.kook.http.api.MessageCreateRequest

suspend fun sendWithClient(token: String, channelId: String) {
    val client = KookClient(token = token)
    try {
        client.message.create(
            MessageCreateRequest(targetId = channelId, content = "hello"),
        )
    } finally {
        client.close()
    }
}
```

`bot.http` 是 `KookClient`，其生命周期由 `KookBot` 管理，不要手动关闭。

## 发送消息

`MessageCreateRequest` 的字段：

| 字段 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `targetId` | `String` | 是 | 频道 id 或私聊 target id |
| `content` | `String` | 是 | 消息内容；卡片消息传 `CardMessage.toString()` |
| `type` | `Int?` | 否 | 消息类型，卡片为 10；不传时服务端默认按 9（KMarkdown）处理，SDK 不推断类型 |
| `quote` | `String?` | 否 | 引用消息 id |
| `nonce` | `String?` | 否 | 去重随机串 |
| `tempTargetId` | `String?` | 否 | 临时会话目标 id |
| `templateId` | `String?` | 否 | 模板 id |
| `replyMsgId` | `String?` | 否 | 回复的消息 id |

`create` 返回 `MsgRef`，其中 `msgId` 是服务端生成的消息 id，`msgTimestamp` 是发送时间戳（毫秒）。需要后续更新或删除时保存 `msgId`。

### 回复与引用

回复使用 `replyMsgId`，引用使用 `quote`：

```kotlin
client.message.create(
    MessageCreateRequest(
        targetId = channelId,
        content = "收到",
        replyMsgId = event.msgId,
    ),
)
```

回复会显示被回复消息的摘要；引用只显示引用条。两者可以同时设置，具体呈现由客户端决定。

### 卡片消息

卡片消息本质上是 `type = 10` 的消息，`content` 是卡片 JSON 数组的字符串。SDK 的 `CardMessage.toString()` 已经完成序列化：

```kotlin
import top.regadpole.kook.card.Theme
import top.regadpole.kook.card.cardMessage

val card = cardMessage {
    card(theme = Theme.PRIMARY) {
        header("服务器状态")
        section {
            kmarkdown("**在线**: 12 人")
        }
    }
}

client.message.create(
    MessageCreateRequest(targetId = channelId, content = card.toString(), type = 10),
)
```

必须显式传 `type = 10`：`POST /message/create` 的 `type` 不传时默认按 `9`（KMarkdown）处理，卡片 JSON 会被当作普通文本。在命令上下文里可以直接用 `ctx.reply(card)`，该方法会自动设置 `type = 10`。

## 查询、更新与删除

`MessageApi` 的完整方法：

| 方法 | 说明 |
| --- | --- |
| `list(MessageListQuery)` | 拉取频道历史，返回 `List<Message>` |
| `view(msgId)` | 查看单条消息 |
| `create(MessageCreateRequest)` | 发送消息，返回 `MsgRef` |
| `update(MessageUpdateRequest)` | 更新消息内容 |
| `delete(msgId)` | 删除消息 |
| `addReaction(msgId, emoji)` | 添加表情回应 |
| `deleteReaction(msgId, emoji, userId?)` | 移除表情回应 |
| `pin(msgId, targetId)` | 置顶消息 |
| `unpin(msgId, targetId)` | 取消置顶 |
| `reactionList(msgId, emoji?)` | 查看表情回应用户 |
| `sendPipeMsg(PipeMsgRequest)` | 发送管道消息（需要 access token） |

`MessageListQuery` 的 `targetId` 必填，其余可选：`msgId`、`pin`、`flag`、`pageSize`。历史接口返回的是普通 `List`，不是分页信封；需要翻页时用最后一条消息的 `msgId` 继续查询。

`MessageUpdateRequest` 的 `msgId` 与 `content` 必填，其余字段与发送请求相近。更新只改内容，不会改变消息类型。

### 私聊

`client.directMessage` 提供对应的私聊方法：`list`、`view(chatCode, msgId)`、`create`、`update`、`delete`、`addReaction`、`deleteReaction`、`reactionList`。私聊的 `DirectMessageCreateRequest` 用 `targetId` 或 `chatCode` 二选一定位会话：

```kotlin
import top.regadpole.kook.http.api.DirectMessageCreateRequest

client.directMessage.create(
    DirectMessageCreateRequest(targetId = userId, content = "私聊消息"),
)
```

## 卡片 DSL

`cardMessage { }` 返回 `CardMessage`。一条消息最多 5 张卡片，所有卡片的模块总数最多 50。

```kotlin
import top.regadpole.kook.card.Theme
import top.regadpole.kook.card.cardMessage

val card = cardMessage {
    card(theme = Theme.PRIMARY, size = top.regadpole.kook.card.Size.LG) {
        header("KOOK SDK")
        section {
            kmarkdown("**状态**: 在线")
            accessory {
                button(text = "刷新", value = "refresh", theme = Theme.SUCCESS)
            }
        }
        divider()
        context { plainText("来自 kook-framework 示例") }
    }
}
```

`card` 的参数是 `theme`、`size`、`color` 和构建块。`color` 只在部分主题下生效，格式为 `#RGB` 或 `#RRGGBB`。

### 构建块

| 方法 | 说明 | 限制 |
| --- | --- | --- |
| `header(content, emoji = true)` | 标题 | 最多 100 字 |
| `section(mode = RIGHT) { }` | 内容区，必须设置正文，可带 accessory | 见下方 |
| `imageGroup(vararg src)` | 图片组，正方形裁切 | 1–9 张 |
| `container(vararg src)` | 图片容器，不裁切，纵向排列 | 1–9 张 |
| `actionGroup { }` | 按钮组 | 最多 4 个 button |
| `context { }` | 备注区 | 最多 10 个元素 |
| `divider()` | 分割线 | 无 |
| `file(src, title = "")` | 文件 | 无 |
| `audio(src, title = "", cover = null)` | 音频 | `cover` 仅音频有效 |
| `video(src, title = "")` | 视频 | 无 |
| `countdown(endTime, mode = DAY, startTime = null)` | 倒计时 | `startTime` 仅 `mode = SECOND` 可用 |
| `invite(code)` | 邀请 | 无 |

`section` 内先用 `plainText`、`kmarkdown` 或 `paragraph(cols) { }` 设置正文，再可选调用 `accessory { }`。`accessory` 只允许 `image` 或 `button`，且按钮不能放在左侧。

`paragraph` 的 `cols` 取 1–3，`fields` 最多 50 个 `plainText`/`kmarkdown` 元素。

`actionGroup` 与 `accessory` 里的 `button` 参数一致：

```kotlin
button(
    theme = Theme.PRIMARY,
    text = "按钮",
    value = "click-value",
    click = top.regadpole.kook.card.ButtonClick.RETURN_VAL,
    emoji = true,
)
```

`ButtonClick` 有 `NONE`、`LINK`、`RETURN_VAL`。`LINK` 时 `value` 必须是可访问的 URL；`RETURN_VAL` 时点击会触发 `message_btn_click` 事件，`value` 原样回传。

### 硬限制

`CardMessage` 在构造时立即校验，超出限制抛出 `KookConfigurationException`：

| 项目 | 上限 |
| --- | --- |
| 卡片数 | 5 |
| 所有卡片的模块总数 | 50 |
| `header` 文本 | 100 字 |
| `plain-text` | 2000 字 |
| `kmarkdown` | 5000 字 |
| 图片组/容器 | 1–9 张 |
| `action-group` 按钮 | 4 个 |
| `context` 元素 | 10 个 |
| `paragraph.cols` | 1–3 |
| `paragraph.fields` | 50 个 |

`invisible` 主题只允许部分模块，且 `section` 不能带 `accessory`。主题与尺寸的完整枚举见 `CardModel.kt` 的 KDoc。

## KMarkdown

KMarkdown 是 KOOK 的富文本标记。用户输入直接拼进 KMarkdown 会被解释成语法，甚至伪造提及或链接。所有回显的用户输入都必须先 `escape`。

```kotlin
import top.regadpole.kook.kmarkdown.KMarkdown

val safe = KMarkdown.escape(userInput)
ctx.reply("你说：" + safe)
```

`escape` 转义 `\`、反引号、`*`、`_`、`~`、`(`、`)`、`[`、`]`，以及行首的 `>`、`-`、`#`、`+`。它**不转义冒号**，因为冒号不构成 KMarkdown 语法。

### 生成标签

以下方法生成 KMarkdown 标签，参数中的 id 必须是纯数字，否则抛出 `KookConfigurationException`：

| 方法 | 结果 |
| --- | --- |
| `mentionUser(userId)` | `(met)id(met)` |
| `mentionHere()` | `(met)here(met)` |
| `mentionAll()` | `(met)all(met)` |
| `mentionRole(roleId)` | `(rol)id(rol)` |
| `channel(channelId)` | `(chn)id(chn)` |
| `emoji(name)` | 表情短码 |
| `guildEmoji(name, id)` | 服务器表情 |
| `underline(text)` | `(ins)text(ins)` |
| `spoiler(text)` | `(spl)text(spl)` |
| `font(text, theme)` | 卡片内字体 |
| `inlineCode(code)` | 行内代码 |
| `codeBlock(code, language = "")` | 代码块 |
| `link(text, url)` | 链接，仅 `http`/`https` |

`underline`、`spoiler`、`font` 内部会先 `escape(text)`。**生成好的标签绝对不能再 escape**，否则 `(met)123(met)` 会变成普通文本。

### 解析顺序

命令参数在 KMarkdown 转义之前解析，因此 `(met)123(met)` 能被识别为用户 id。业务层拿到的是原始文本，回显时再自行 `escape`。这个顺序不能颠倒。

## 常见问题

**发送卡片后显示纯文本 JSON。** 常见原因是 `content` 传了 `CardMessage` 对象而不是 `toString()`，或忘了设置 `type = 10`。用 `card.toString()`，并显式传 `type = 10`。

**更新消息报 404。** `msgId` 可能来自私聊接口，但用了频道接口更新。频道与私聊是两套 API，id 不互通。

**提及没有生效。** 检查 id 是否为纯数字字符串，以及生成标签后是否又被 `escape`。

**卡片构造抛 KookConfigurationException。** 对照上面的硬限制表检查模块数、文本长度和图片数量。错误消息会指出具体卡片与模块。

---

版本说明：本文面向 `0.1.x`；兼容性规则见[兼容性政策](compatibility.md)。消息字段与卡片协议以 [contract/docs/message.md](../contract/docs/http/message.md) 和 [contract/docs/cardmessage.md](../contract/docs/cardmessage.md) 为准。
