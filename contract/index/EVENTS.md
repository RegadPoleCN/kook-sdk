# 事件与信令总表

> 由 gen-events 1.0.0 从 docs/zh-cn 自动生成，勿手工修改。契约见 oas/kook-openapi.events.yaml，类型见 oas/kook-openapi.events.d.ts。

事件 41 个（系统事件 34 / 消息事件 7）· 系统事件枚举 34 个 · 信令 7 条 · schema 54 个。

## 系统事件（d.type = 255，按 d.extra.type 判别）

| d.extra.type | 事件 | schema | 源文件:行 |
|---|---|---|---|
| `added_reaction` | 频道内用户添加 reaction | `SystemEventAddedReaction` | event/channel.md:5-51 |
| `deleted_reaction` | 频道内用户取消 reaction | `SystemEventDeletedReaction` | event/channel.md:52-99 |
| `updated_message` | 频道消息更新 | `SystemEventUpdatedMessage` | event/channel.md:100-150 |
| `deleted_message` | 频道消息被删除 | `SystemEventDeletedMessage` | event/channel.md:151-191 |
| `added_channel` | 新增频道 | `SystemEventAddedChannel` | event/channel.md:192-263 |
| `updated_channel` | 修改频道信息 | `SystemEventUpdatedChannel` | event/channel.md:264-316 |
| `deleted_channel` | 删除频道 | `SystemEventDeletedChannel` | event/channel.md:317-356 |
| `pinned_message` | 新的频道置顶消息 | `SystemEventPinnedMessage` | event/channel.md:357-398 |
| `unpinned_message` | 取消频道置顶消息 | `SystemEventUnpinnedMessage` | event/channel.md:399-440 |
| `updated_private_message` | 私聊消息更新 | `SystemEventUpdatedPrivateMessage` | event/direct-message.md:5-50 |
| `deleted_private_message` | 私聊消息被删除 | `SystemEventDeletedPrivateMessage` | event/direct-message.md:51-94 |
| `private_added_reaction` | 私聊内用户添加 reaction | `SystemEventPrivateAddedReaction` | event/direct-message.md:95-139 |
| `private_deleted_reaction` | 私聊内用户取消 reaction | `SystemEventPrivateDeletedReaction` | event/direct-message.md:140-184 |
| `joined_guild` | 新成员加入服务器 | `SystemEventJoinedGuild` | event/guild-member.md:5-42 |
| `exited_guild` | 服务器成员退出 | `SystemEventExitedGuild` | event/guild-member.md:43-80 |
| `updated_guild_member` | 服务器成员信息更新 | `SystemEventUpdatedGuildMember` | event/guild-member.md:81-147 |
| `guild_member_online` | 服务器成员上线 | `SystemEventGuildMemberOnline` | event/guild-member.md:148-187 |
| `guild_member_offline` | 服务器成员下线 | `SystemEventGuildMemberOffline` | event/guild-member.md:188-227 |
| `added_role` | 服务器角色增加 | `SystemEventAddedRole` | event/guild-role.md:5-45 |
| `deleted_role` | 服务器角色删除 | `SystemEventDeletedRole` | event/guild-role.md:46-86 |
| `updated_role` | 服务器角色更新 | `SystemEventUpdatedRole` | event/guild-role.md:87-127 |
| `updated_guild` | 服务器信息更新 | `SystemEventUpdatedGuild` | event/guild.md:5-58 |
| `deleted_guild` | 服务器删除 | `SystemEventDeletedGuild` | event/guild.md:59-112 |
| `added_block_list` | 服务器封禁用户 | `SystemEventAddedBlockList` | event/guild.md:113-154 |
| `deleted_block_list` | 服务器取消封禁用户 | `SystemEventDeletedBlockList` | event/guild.md:155-192 |
| `added_emoji` | 服务器添加新表情 | `SystemEventAddedEmoji` | event/guild.md:193-230 |
| `removed_emoji` | 服务器删除表情 | `SystemEventRemovedEmoji` | event/guild.md:231-269 |
| `updated_emoji` | 服务器更新表情 | `SystemEventUpdatedEmoji` | event/guild.md:270-309 |
| `joined_channel` | 用户加入语音频道 | `SystemEventJoinedChannel` | event/user.md:5-44 |
| `exited_channel` | 用户退出语音频道 | `SystemEventExitedChannel` | event/user.md:45-84 |
| `user_updated` | 用户信息更新 | `SystemEventUserUpdated` | event/user.md:85-133 |
| `self_joined_guild` | 自己新加入服务器 | `SystemEventSelfJoinedGuild` | event/user.md:134-173 |
| `self_exited_guild` | 自己退出服务器 | `SystemEventSelfExitedGuild` | event/user.md:174-211 |
| `message_btn_click` | Card 消息中的 Button 点击事件 | `SystemEventMessageBtnClick` | event/user.md:212-253 |

## 消息事件（d.type 为 1/2/3/4/8/9/10/12）

| d.type | 事件 | schema | 源文件:行 |
|---|---|---|---|
| 1 | 文字消息 | `MessageEventText` | event/message.md:5-57 |
| 2 | 图片消息 | `MessageEventImage` | event/message.md:58-108 |
| 3 | 视频消息 | `MessageEventVideo` | event/message.md:109-162 |
| 4 | 文件消息 | `MessageEventFile` | event/message.md:163-214 |
| 9 | KMarkdown 消息 | `MessageEventKMarkdown` | event/message.md:215-284 |
| 10 | Card 消息 | `MessageEventCard` | event/message.md:285-353 |
| 12 | 道具 消息 | `MessageEventItem` | event/message.md:354-442 |

## 网关信令

| s | 信令 | 方向 | schema | 源文件:行 |
|---|---|---|---|---|
| 1 | HELLO | server->client | `SignalHello` | websocket.md:78-113 |
| 0 | EVENT | server->client | `SignalEvent` | websocket.md:114-143 |
| 2 | PING | client->server | `SignalPing` | websocket.md:144-167 |
| 3 | PONG | server->client | `SignalPong` | websocket.md:168-179 |
| 4 | RESUME | client->server | `SignalResume` | websocket.md:180-192 |
| 5 | RECONNECT | server->client | `SignalReconnect` | websocket.md:193-222 |
| 6 | RESUME ACK | server->client | `SignalResumeAck` | websocket.md:223-237 |

## 未纳入的节（非事件）

- event/event-introduction.md:5 · 事件基本结构及含义说明 — no-extra-table
- event/event-introduction.md:20 · 事件主要格式 — no-json-example
