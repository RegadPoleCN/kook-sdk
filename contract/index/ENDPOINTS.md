# KOOK 端点总表（自动生成）

> 生成器 gen-oas 2.0.0 · 源 commit 71c9cd56a86f493171e687ed3a40fe74db7452de · 端点 102 · 页面 21
> 请勿手工修改；重新生成：`node scripts/gen-oas.mjs --deterministic`。

## http/asset.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 上传媒体文件 | POST | `/api/v3/asset/create` | `asset-create` | 1 | 字段表 | 9-40 |

## http/badge.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取服务器 Badge | GET | `/api/v3/badge/guild` | `badge-guild` | 2 | 无表 | 9-35 |

## http/blacklist.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取黑名单列表 | GET | `/api/v3/blacklist/list` | `blacklist-list` | 1 | 字段表 | 12-74 |
| 加入黑名单 | POST | `/api/v3/blacklist/create` | `blacklist-create` | 4 | 空表 | 75-105 |
| 移除黑名单 | POST | `/api/v3/blacklist/delete` | `blacklist-delete` | 2 | 空表 | 106-134 |

## http/channel-user.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 根据用户 id 和服务器 id 获取用户所在语音频道 | GET | `/api/v3/channel-user/get-joined-channel` | `channel-user-get-joined-channel` | 4 | 字段表 | 11-88 |

## http/channel.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取频道列表 | GET | `/api/v3/channel/list` | `channel-list` | 5 | 字段表 | 24-94 |
| 获取频道详情 | GET | `/api/v3/channel/view` | `channel-view` | 2 | 字段表 | 95-170 |
| 创建频道 | POST | `/api/v3/channel/create` | `channel-create` | 7 | 无表 | 171-240 |
| 编辑频道 | POST | `/api/v3/channel/update` | `channel-update` | 9 | 无表 | 241-345 |
| 删除频道 | POST | `/api/v3/channel/delete` | `channel-delete` | 1 | 无表 | 346-371 |
| 语音频道用户列表 | GET | `/api/v3/channel/user-list` | `channel-user-list` | 1 | 无表 | 372-427 |
| 语音频道之间移动用户 | POST | `/api/v3/channel/move-user` | `channel-move-user` | 2 | 空表 | 428-458 |
| 踢出语音频道中的用户 | POST | `/api/v3/channel/kickout` | `channel-kickout` | 2 | 空表 | 459-489 |
| 频道角色权限详情 | GET | `/api/v3/channel-role/index` | `channel-role-index` | 1 | 字段表 | 490-562 |
| 创建频道角色权限 | POST | `/api/v3/channel-role/create` | `channel-role-create` | 3 | 字段表 | 563-600 |
| 更新频道角色权限 | POST | `/api/v3/channel-role/update` | `channel-role-update` | 5 | 字段表 | 601-640 |
| 同步频道角色权限 | POST | `/api/v3/channel-role/sync` | `channel-role-sync` | 1 | 字段表 | 641-680 |
| 删除频道角色权限 | POST | `/api/v3/channel-role/delete` | `channel-role-delete` | 3 | 空表 | 681-710 |

## http/direct-message.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取私信聊天消息列表 | GET | `/api/v3/direct-message/list` | `direct-message-list` | 6 | 字段表 | 55-114 |
| 获取私信聊天消息详情 | GET | `/api/v3/direct-message/view` | `direct-message-view` | 2 | 无表 | 115-171 |
| 发送私信聊天消息 | POST | `/api/v3/direct-message/create` | `direct-message-create` | 8 | 字段表 | 172-214 |
| 更新私信聊天消息 | POST | `/api/v3/direct-message/update` | `direct-message-update` | 5 | 无表 | 215-248 |
| 删除私信聊天消息 | POST | `/api/v3/direct-message/delete` | `direct-message-delete` | 1 | 无表 | 249-278 |
| 获取频道消息某回应的用户列表 | GET | `/api/v3/direct-message/reaction-list` | `direct-message-reaction-list` | 2 | 字段表 | 279-330 |
| 给某个消息添加回应 | POST | `/api/v3/direct-message/add-reaction` | `direct-message-add-reaction` | 2 | 无表 | 331-359 |
| 删除消息的某个回应 | POST | `/api/v3/direct-message/delete-reaction` | `direct-message-delete-reaction` | 3 | 无表 | 360-389 |

## http/friend.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 好友列表 | GET | `/api/v3/friend` | `friend` | 1 | 字段表 | 16-112 |
| 好友申请 | POST | `/api/v3/friend/request` | `friend-request` | 3 | 空表 | 113-142 |
| 处理好友申请 | POST | `/api/v3/friend/handle-request` | `friend-handle-request` | 2 | 空表 | 143-171 |
| 删除好友 | POST | `/api/v3/friend/delete` | `friend-delete` | 1 | 空表 | 172-199 |
| 屏蔽用户 | POST | `/api/v3/friend/block` | `friend-block` | 1 | 空表 | 200-227 |
| 取消屏蔽用户 | POST | `/api/v3/friend/unblock` | `friend-unblock` | 1 | 空表 | 228-255 |

## http/game.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 游戏列表 | GET | `/api/v3/game` | `game` | 1 | 字段表 | 16-81 |
| 添加游戏 | POST | `/api/v3/game/create` | `game-create` | 2 | 字段表 | 82-128 |
| 更新游戏 | POST | `/api/v3/game/update` | `game-update` | 3 | 字段表 | 129-176 |
| 删除游戏 | POST | `/api/v3/game/delete` | `game-delete` | 1 | 空表 | 177-204 |
| 添加游戏/音乐记录-开始玩/听 | POST | `/api/v3/game/activity` | `game-activity` | 5 | 空表 | 205-250 |
| 删除游戏/音乐记录-结束玩/听 | POST | `/api/v3/game/delete-activity` | `game-delete-activity` | 1 | 空表 | 251-284 |

## http/gateway.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取网关连接地址 | GET | `/api/v3/gateway/index` | `gateway-index` | 1 | 字段表 | 11-42 |

## http/guild-emoji.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取服务器表情列表 | GET | `/api/v3/guild-emoji/list` | `guild-emoji-list` | 3 | 字段表 | 14-85 |
| 创建服务器表情 | POST | `/api/v3/guild-emoji/create` | `guild-emoji-create` | 3 | 字段表 | 86-131 |
| 更新服务器表情 | POST | `/api/v3/guild-emoji/update` | `guild-emoji-update` | 2 | 无表 | 132-160 |
| 删除服务器表情 | POST | `/api/v3/guild-emoji/delete` | `guild-emoji-delete` | 1 | 无表 | 161-188 |

## http/guild-role.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取服务器角色列表 | GET | `/api/v3/guild-role/list` | `guild-role-list` | 3 | 字段表 | 66-124 |
| 创建服务器角色 | POST | `/api/v3/guild-role/create` | `guild-role-create` | 2 | 字段表 | 125-171 |
| 更新服务器角色 | POST | `/api/v3/guild-role/update` | `guild-role-update` | 7 | 字段表 | 172-223 |
| 删除服务器角色 | POST | `/api/v3/guild-role/delete` | `guild-role-delete` | 2 | 空表 | 224-252 |
| 赋予用户角色 | POST | `/api/v3/guild-role/grant` | `guild-role-grant` | 3 | 字段表 | 253-291 |
| 删除用户角色 | POST | `/api/v3/guild-role/revoke` | `guild-role-revoke` | 3 | 字段表 | 292-329 |

## http/guild.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取当前用户加入的服务器列表 | GET | `/api/v3/guild/list` | `guild-list` | 3 | 字段表 | 20-101 |
| 获取服务器详情 | GET | `/api/v3/guild/view` | `guild-view` | 1 | 字段表 | 102-191 |
| 获取服务器中的用户列表 | GET | `/api/v3/guild/user-list` | `guild-user-list` | 10 | 字段表 | 192-276 |
| 修改服务器中用户的昵称 | POST | `/api/v3/guild/nickname` | `guild-nickname` | 3 | 完整返回表 | 277-310 |
| 离开服务器 | POST | `/api/v3/guild/leave` | `guild-leave` | 1 | 完整返回表 | 311-342 |
| 踢出服务器 | POST | `/api/v3/guild/kickout` | `guild-kickout` | 2 | 完整返回表 | 343-375 |
| 服务器静音闭麦列表 | GET | `/api/v3/guild-mute/list` | `guild-mute-list` | 2 | 无表 | 376-418 |
| 添加服务器静音或闭麦 | POST | `/api/v3/guild-mute/create` | `guild-mute-create` | 3 | 空表 | 419-448 |
| 删除服务器静音或闭麦 | POST | `/api/v3/guild-mute/delete` | `guild-mute-delete` | 3 | 空表 | 449-478 |
| 服务器助力历史 | GET | `/api/v3/guild-boost/history` | `guild-boost-history` | 3 | 字段表 | 479-544 |

## http/intimacy.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取用户亲密度 | GET | `/api/v3/intimacy/index` | `intimacy-index` | 1 | 字段表 | 12-71 |
| 更新用户亲密度 | POST | `/api/v3/intimacy/update` | `intimacy-update` | 4 | 空表 | 72-113 |

## http/invite.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取邀请列表 | GET | `/api/v3/invite/list` | `invite-list` | 4 | 字段表 | 13-77 |
| 创建邀请链接 | POST | `/api/v3/invite/create` | `invite-create` | 4 | 字段表 | 78-114 |
| 删除邀请链接 | POST | `/api/v3/invite/delete` | `invite-delete` | 3 | 空表 | 115-144 |
| 邀请用户列表 | GET | `/api/v3/invite/invitees` | `invite-invitees` | 8 | 字段表 | 145-214 |

## http/message.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取频道聊天消息列表 | GET | `/api/v3/message/list` | `message-list` | 5 | 字段表 | 64-183 |
| 获取频道聊天消息详情 | GET | `/api/v3/message/view` | `message-view` | 1 | 字段表 | 184-250 |
| 发送频道聊天消息 | POST | `/api/v3/message/create` | `message-create` | 8 | 字段表 | 251-321 |
| 更新频道聊天消息 | POST | `/api/v3/message/update` | `message-update` | 6 | 无表 | 322-355 |
| 删除频道聊天消息 | POST | `/api/v3/message/delete` | `message-delete` | 1 | 无表 | 356-385 |
| 获取频道消息某回应的用户列表 | GET | `/api/v3/message/reaction-list` | `message-reaction-list` | 2 | 字段表 | 386-442 |
| 给某个消息添加回应 | POST | `/api/v3/message/add-reaction` | `message-add-reaction` | 2 | 无表 | 443-471 |
| 删除消息的某个回应 | POST | `/api/v3/message/delete-reaction` | `message-delete-reaction` | 3 | 无表 | 472-501 |
| 发送管道消息 | POST | `/api/v3/message/send-pipemsg` | `message-send-pipemsg` | 3 | 无表 | 502-543 |
| 置顶频道消息 | POST | `/api/v3/message/pin` | `message-pin` | 2 | 无表 | 544-573 |
| 取消置顶频道消息 | POST | `/api/v3/message/unpin` | `message-unpin` | 2 | 无表 | 574-603 |

## http/oauth.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取AccessToken | POST | `/api/oauth2/token` | `oauth2-token` | 5 | 字段表 | 10-49 |

## http/template.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取模板列表 | GET | `/api/v3/template/list` | `template-list` | 0 | 字段表 | 117-178 |
| 创建模板 | POST | `/api/v3/template/create` | `template-create` | 6 | 字段表 | 179-234 |
| 更新模板 | POST | `/api/v3/template/update` | `template-update` | 7 | 字段表 | 235-290 |
| 删除模板 | POST | `/api/v3/template/delete` | `template-delete` | 1 | 空表 | 291-319 |

## http/thread.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取帖子分区列表 | GET | `/api/v3/category/list` | `category-list` | 1 | 无表 | 90-154 |
| 创建帖子 | POST | `/api/v3/thread/create` | `thread-create` | 6 | 字段表 | 155-234 |
| 评论/回复 | POST | `/api/v3/thread/reply` | `thread-reply` | 4 | 无表 | 235-279 |
| 帖子详情 | GET | `/api/v3/thread/view` | `thread-view` | 2 | 字段表 | 280-363 |
| 帖子列表 | GET | `/api/v3/thread/list` | `thread-list` | 5 | 无表 | 364-457 |
| 帖子/评论/回复删除 | POST | `/api/v3/thread/delete` | `thread-delete` | 3 | 无表 | 458-488 |
| 回复列表 | GET | `/api/v3/thread/post` | `thread-post` | 7 | 字段表 | 489-639 |

## http/user-chat.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取私信聊天会话列表 | GET | `/api/v3/user-chat/list` | `user-chat-list` | 2 | 字段表 | 14-76 |
| 获取私信聊天会话详情 | GET | `/api/v3/user-chat/view` | `user-chat-view` | 1 | 字段表 | 77-131 |
| 创建私信聊天会话 | POST | `/api/v3/user-chat/create` | `user-chat-create` | 1 | 无表 | 132-173 |
| 删除私信聊天会话 | POST | `/api/v3/user-chat/delete` | `user-chat-delete` | 1 | 无表 | 174-203 |

## http/user.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 获取当前用户信息 | GET | `/api/v3/user/me` | `user-me` | 0 | 字段表 | 15-93 |
| 获取目标用户信息 | GET | `/api/v3/user/view` | `user-view` | 2 | 字段表 | 94-171 |
| 下线机器人 | POST | `/api/v3/user/offline` | `user-offline` | 0 | 空表 | 172-198 |
| 上线机器人 | POST | `/api/v3/user/online` | `user-online` | 0 | 空表 | 199-226 |
| 获取在线状态 | GET | `/api/v3/user/get-online-status` | `user-get-online-status` | 0 | 字段表 | 227-261 |

## http/voice.md

| 接口 | 方法 | 地址 | operationId | 参数 | 返回 | 源行 |
| --- | --- | --- | --- | --- | --- | --- |
| 加入语音频道 | POST | `/api/v3/voice/join` | `voice-join` | 5 | 字段表 | 15-84 |
| 获取频道列表 | GET | `/api/v3/voice/list` | `voice-list` | 0 | 字段表 | 85-131 |
| 离开语音频道 | POST | `/api/v3/voice/leave` | `voice-leave` | 1 | 空表 | 132-159 |
| 保持语音连接活跃 | POST | `/api/v3/voice/keep-alive` | `voice-keep-alive` | 1 | 空表 | 160-188 |

