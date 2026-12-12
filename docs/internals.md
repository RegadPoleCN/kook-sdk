# 协议内幕

本篇记录 WebSocket 网关与 Webhook 的内部行为：状态机、心跳、重连、sn 重排、zlib、事件判别与丢失记账。理解这些内容有助于排查线上问题；日常开发只需阅读[网关与 Webhook](gateway-webhook.md)。

[返回文档索引](README.md)

## 网关连接状态机

`KookGateway` 的内部状态与公开的 `GatewayState` 一一对应：

```
Idle
  └─ start()
      └─ FetchingGateway ──失败──> 指数退避重试（2s 起，封顶 60s）
            └─ Connecting(attempt)
                  └─ Handshaking
                        ├─ 成功 ──> Connected(sessionId)
                        └─ 失败 ──> 退避后重试（resumeAttempt 计数）
Connected
  ├─ 正常 stop() ──> Stopped
  ├─ RECONNECT 信令 ──> 全量重连
  ├─ 心跳/PONG 超时 ──> 尝试 RESUME，最多 2 次
  └─ 其他结束原因 ──> 按是否可 resume 分流
```

外层循环每次重新连接前都调用 `client.gateway.index(compress ? 1 : 0)` 取最新的 WebSocket 地址，而不是缓存第一次的地址。

## 握手

连接 URL 的查询参数：

| 参数 | 何时出现 | 说明 |
| --- | --- | --- |
| `compress` | 总是 | `1` 表示压缩，`0` 表示明文 |
| `token` | 总是 | Bot token |
| `resume` | 仅重连 | 固定 `1` |
| `sn` | 仅重连 | 最后收到的 sn |
| `session_id` | 仅重连 | 上一次的 session id |

参数名使用下划线形式；实现同时容忍 `sessionId` 拼写。

握手流程：

1. 建立 WebSocket，等待 open，超时 `handshakeTimeout`（默认 6 秒）。
2. 等待 HELLO 信令，超时同样为 6 秒。
3. HELLO 的 `resultCode != 0` 或 `sessionId` 为空 → 拒绝握手。
4. 握手期间收到非 HELLO 信令 → 失败。
5. 成功后进入 `Connected(sessionId)`。

握手拒绝码的处理：

- `40101`、`40102`：token 非法/失效，直接 `Failed`，不再重试。
- `40103`：连接过期，重新取网关地址后重连。

## 心跳与 PONG 看门狗

- 心跳协程每 `heartbeatInterval`（默认 30 秒）± `heartbeatJitterSeconds`（默认 5 秒）发送一次 PING。
- PING 内容为 `{"s":2,"sn":<lastReceived>}`。
- 看门狗每秒检查一次：如果距离上次 PING 已超过 `pongTimeout`（默认 6 秒）且期间没有收到 PONG，进入补发流程。

补发流程：

1. 立即补发一次 PING；
2. 等待 2 秒；
3. 仍无 PONG，再补发一次 PING；
4. 等待 4 秒；
5. 仍无 PONG，标记 `pongTimedOut=true`，关闭 socket，主循环返回 `PongTimeout`。

两次补发是为了避开一次瞬时网络抖动；连续三次无响应才判定连接死亡。

## 重连与 RESUME 预算

`KookGateway` 区分三种结束原因：

| 结束原因 | 行为 |
| --- | --- |
| `Reconnect` 信令 | 清空 session 状态，标记不可 resume，直接进入下一轮全量重连 |
| `PongTimeout` / `Closed` / `Failed` 且允许 resume | 先等 8 秒，再 resume 一次；仍失败等 16 秒，再 resume 一次 |
| 两次 resume 都失败，或明确不可 resume | `snTracker.reset()`，重新取地址，指数退避后全量重连 |

全量重连的退避公式：

```
delay = min(2000ms * 2^(attempt - 1), 60000ms)
```

即 2s、4s、8s、16s、32s、60s、60s…… 无限重试，直到 `stop()`。

握手失败也走指数退避，但 `resumeAttempt` 会递增；超过 2 次后放弃 resume，改为全量重连。

## 帧解码与 zlib

收到的帧分两种：

- 文本帧：直接按 UTF-8 解析。
- 二进制帧：`compression=false` 时按 UTF-8；`compression=true` 时先做 zlib 解压。

`ZlibDecompressor` 的关键行为：

1. 第一帧先尝试标准 zlib（RFC 1950，带头部）。
2. 若第一帧解压抛 `DataFormatException`，且尚未成功解过任何帧，切换到裸 deflate（`Inflater(true)`）重试。
3. 一旦成功解过帧，后续再出错**不重试**，直接抛给调用方；调用方把整个 session 作废并重连。
4. 每次解压前调用 `Inflater.reset()`，避免帧间状态污染。
5. 解压失败记 `DECODE_FAILED`，事件不会进入队列。

这个“首帧探测 + 成功后不再切模式”的策略，是为了兼容不同 KOOK 节点可能返回带头或不带头 zlib 的历史行为，同时避免在坏帧上反复猜测。

## 信令

网关信令是 JSON 对象，`s` 字段为信令码：

| 码 | 名称 | 作用 |
| --- | --- | --- |
| 0 | EVENT | 业务事件 |
| 1 | HELLO | 握手响应 |
| 2 | PING | 心跳 |
| 3 | PONG | 心跳响应 |
| 4 | RESUME | 恢复会话 |
| 5 | RECONNECT | 服务端要求重连 |
| 6 | RESUME_ACK | 恢复成功 |

客户端发送的格式：

```json
{"s":2,"sn":123}
{"s":4,"sn":123}
```

`GatewaySignal` 解析失败时返回 `null`，由主循环忽略该帧，不抛异常。

## sn 与乱序

`SnTracker` 是网关正确性的核心。它的语义是 **at-most-once**：事件最多交付一次，绝不重复，但可能因空洞、队列满或 session 重建而丢失。

算法：

- `lastReceived` 初始为 0；每交付一个事件推进到该事件的 sn。
- `sn <= 0`：直接交付，不参与排序、不推进水位。
- `sn <= lastReceived`：重复帧，丢弃。
- `sn == lastReceived + 1`：交付，并连带消费 `pending` 中连续的后续帧。
- `sn > lastReceived + 1`：产生 `LostRange(lastReceived+1 .. sn-1)`，帧暂存到 `pending`。
- `pending` 超过 `pendingSnLimit`（默认 512）：丢弃最旧帧；如果最旧帧大于 `lastReceived+1`，把水位推进到 `oldest-1`，避免永久卡住。
- `reset()`：清空 pending，返回被丢弃的帧，水位归零。
- `clearPending()`：只清暂存，保留水位。

重要语义：

- `SN_GAP` 在发现空洞时立即记录，即使后续帧补上也不撤回。台账是“曾经观察到空洞”的事实记录，不是最终丢失清单。
- 由于 at-most-once，resume 之后重复帧会被丢弃，不会重复触发 handler。
- `resumeSn` 取当前水位，不取 pending 中最大值；这是为了避免把未交付的帧误报为已收到。

## 有界队列与背压

网关读循环只负责解码和入队，不执行用户 handler：

```
WebSocket 读循环（单线程）
  → 解码
  → SnTracker
  → Channel<QueuedEvent>（容量 eventQueueCapacity，默认 2048）
  → consumerCount 个消费者（默认 64，虚拟线程）
  → handler（带 handlerTimeout）
```

溢出策略：

- `SHED`（默认）：`trySend` 失败即丢弃，记 `QUEUE_OVERFLOW`。读循环永不停滞，代价是丢事件。
- `BLOCK`：`send` 挂起等待空位，形成背压。慢 handler 会拖慢读循环，但绝不丢事件。

消费者数量是并发上限；超过 64 个慢 handler 时，第 65 个事件只能在队列里排队，队列满后按策略处理。

handler 执行：

- 默认 `withTimeout(handlerTimeout)`，超时记 `HANDLER_TIMEOUT`。
- `interruptibleHandlers=true` 时使用 `runInterruptible { runBlocking { onEvent(...) } }`，可打断阻塞调用（如 `Thread.sleep`）。
- 其他异常记 `HANDLER_ERROR`，不影响其他事件。

## 停止与排空

`KookGateway.stop()` 的顺序是固定的：

1. 关闭当前 session；
2. 取消 session 协程并等待结束；
3. 关闭事件队列（不再接收新事件）；
4. 在 `shutdownGrace`（默认 5 秒）内等待消费者排空；
5. 仍未排空的事件逐条记 `SHUTDOWN_DISCARD`；
6. 取消消费者与汇总协程；
7. 移除 JVM shutdown hook；
8. 状态置为 `Stopped`。

`close()` 是快速路径：不等待排空、不保证 `StopReport` 完整，适合进程退出前的兜底。需要可审计的停止结果时用 `stop()`。

## EventJournal 三种实现

| 实现 | 适用场景 | 行为 |
| --- | --- | --- |
| `EventJournal.ringBuffer(capacity)` | 默认/短期诊断 | 最近 N 条（默认 1024），内存环形缓冲，完整计数 |
| `EventJournal.appending(file, capacity)` | 需要事后审计 | 独立守护线程写 TSV，队列满时只计数 |
| `CallbackEventJournal` | 接入自定义监控 | 装饰器，逐条回调，同步执行且吞异常 |

输出通道：

- `losses`：热流，逐条推送；
- `onEventLoss`：逐条回调；
- `stop()` / `close()`：`drain()` 写 WARN，并放进 `StopReport`；
- 周期汇总：每 `lossSummaryInterval`（默认 60 秒）按原因打一条 WARN，只在有丢失时输出；
- JVM shutdown hook：best-effort，最多逐条打印 50 条。

SIGKILL、OOM、断电等场景无法执行任何收尾逻辑，因此完整审计必须用 `appending` 落盘。

## Webhook 处理顺序

`WebhookHandler.handle(body)` 的顺序是硬约束，不能调换：

1. **解压**（`compressor=true` 时）：失败 → `Invalid("zlib 解压失败")`。
2. **解密**：解析 `{"encrypt": "..."}`；存在 `encrypt` 且配置了 `encryptKey` 时解密，失败 → `Invalid`。
3. **JSON 解析**：失败 → `Invalid("JSON 解析失败")`。
4. **取 `d` 字段**：缺失 → `Invalid("缺少 d 字段")`。
5. **challenge 回显**：`d.channel_type == "WEBHOOK_CHALLENGE"` 时直接返回 `Challenge(d.challenge)`，缺 `challenge` → `Invalid`。
6. **verify_token 校验**：不匹配 → `Invalid`。
7. **sn 去重**：重复 → `Duplicate`。
8. **事件解码**：`EventDecoder.decode(d, sn)` → `Events(listOf(event))`。

为什么顺序不能换：

- 必须先解压再解析，否则拿到的是压缩字节；
- 必须先回显 challenge 再校验 verify_token，因为 KOOK 的地址验证请求不带业务事件，且 challenge 请求本身是合法握手；
- 必须先校验再解码，避免伪造请求触发昂贵的事件解析；
- 必须先校验再 sn 去重，避免攻击者用重复 sn 探测水位。

整个 `handle` 由 `synchronized(lock)` 保护，可被多个 HTTP 线程并发调用。

### AES 解密细节

`WebhookDecryptor` 的步骤与常见误区：

1. 对 `encrypt` 字段做 Base64 解码，得到原始字节。
2. 原始字节前 16 字节是 IV——按**字节**截取，不是按字符串截取。
3. 剩余部分再做一次 Base64 解码，得到密文。
4. 密钥为 `encryptKey` 的 UTF-8 字节，补 NUL 到 32 字节；超长截断。
5. 使用 `AES/CBC/PKCS5Padding` 解密。
6. 任何异常返回 `null`，由上层转为 `Invalid`。

### sn 去重规则

`SnDeduplicator` 的行为：

- `sn <= 0`：不参与去重，直接放行；
- 首次收到：记录并放行；
- `lastSn == 65535 && sn == 1`：允许回绕并更新；
- `sn <= lastSn`：判重；
- 否则更新水位并放行。

### JDK 适配器

`JdkWebhookAdapter` 只负责 HTTP 状态码与回调时机：

| 结果 | HTTP 状态 | 回调 |
| --- | --- | --- |
| `Challenge` | 200 | 返回 `challenge` 文本 |
| `Events` | 200 | 先响应 200，再回调 `onEvents` |
| `Duplicate` | 200 | 无 |
| `Invalid` | 400 | 无 |
| 异常 | 500 | 无 |

## 事件判别

`EventDecoder` 使用 KOOK 的 `s` 与 `d.type` 字段判别：

- `s == 0` 才是业务事件；其他信令不走事件解码。
- `d.type == 255`：系统事件，进入 `extra.type` 的 34 个分支。
- `d.type` ∈ `{1, 2, 3, 4, 9, 10, 12}`：7 种消息事件的判别值。
- 其他类型（包括 `type == 8`）：`UnknownEvent`，保留原始 JSON，不丢字段。

这种分层判别让“新增事件类型”不会导致解析崩溃：未知类型永远有 `UnknownEvent` 兜底。

---

版本说明：本文面向 `0.1.x`，协议行为可能随上游调整。
