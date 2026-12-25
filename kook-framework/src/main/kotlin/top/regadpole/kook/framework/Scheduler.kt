// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.framework

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * 轻量调度器。
 *
 * 基于 [CoroutineScope] + `delay`，只提供两种语义：
 * - [scheduleAtFixedDelay]：上一次跑完再等固定间隔（默认，适合会慢的任务）
 * - [scheduleAtFixedRate]：按固定节拍触发，不等待上一次完成
 *
 * 刻意不做 KookBC 那种 tick 计数 + 任务 ID 管理：
 * 协程的 [Job] 本身就是取消句柄，再包一层只会让用户多记一个 id。
 *
 * 所有任务都在**调用方给的 scope** 上跑，停止 bot 时随 scope 一起取消。
 */
public class Scheduler(@PublishedApi internal val scope: CoroutineScope) {

    /** 已注册任务的句柄。 */
    public class Task internal constructor(private val job: Job) : AutoCloseable {
        /** 是否还在跑。 */
        public val active: Boolean get() = job.isActive

        /** 取消任务。 */
        public fun cancel() {
            job.cancel()
        }

        override fun close(): Unit = cancel()
    }

    /**
     * 固定延迟：任务结束后等 [delay] 再跑下一次。
     *
     * @param initialDelay 第一次触发前的等待，默认等于 [delay]
     */
    public fun scheduleAtFixedDelay(
        delay: Duration,
        initialDelay: Duration = delay,
        block: suspend () -> Unit,
    ): Task {
        require(delay.isPositive()) { "固定延迟必须是正数，当前是 " + delay }
        val job = scope.launch {
            delay(initialDelay.inWholeMilliseconds)
            while (isActive) {
                block()
                delay(delay.inWholeMilliseconds)
            }
        }
        return Task(job)
    }

    /**
     * 固定频率：按节拍触发，**不等待上一次完成**。
     *
     * 上一次跑得比周期长时会重叠执行，需要互斥请自己加 [kotlinx.coroutines.sync.Mutex]。
     */
    public fun scheduleAtFixedRate(
        period: Duration,
        initialDelay: Duration = period,
        block: suspend () -> Unit,
    ): Task {
        require(period.isPositive()) { "固定周期必须是正数，当前是 " + period }
        val job = scope.launch {
            delay(initialDelay.inWholeMilliseconds)
            var next = System.nanoTime()
            val periodNanos = period.inWholeMilliseconds * 1_000_000L
            while (isActive) {
                next += periodNanos
                block()
                val waitNanos = next - System.nanoTime()
                if (waitNanos > 0) delay(waitNanos / 1_000_000L)
            }
        }
        return Task(job)
    }

    /** 延迟一次。 */
    public fun scheduleOnce(delay: Duration, block: suspend () -> Unit): Task {
        val job = scope.launch {
            if (delay.inWholeMilliseconds > 0) delay(delay.inWholeMilliseconds)
            block()
        }
        return Task(job)
    }
}

/**
 * 极简 cron 支持。
 *
 * 只解析 5 段标准格式：`分 时 日 月 周`，每段支持 `*`、数字、`a,b` 列表、`a-b` 范围、
 * 星号步进（如 5 分钟一次）与范围步进（如 a-b/n）。**不支持** 秒、问号、L、W、# 这些扩展语法。
 *
 * 这样做的理由：bot 的定时任务 99% 是「每天 9 点」「每周一 10 点」，
 * 引入完整的 cron 库（几百 KB）不划算，而支持太多语法又会让用户以为都能用。
 * 需要更强表达力时直接用 [Scheduler.scheduleAtFixedDelay]。
 */
public class CronExpression(expression: String) {

    private val fields: List<Set<Int>>

    init {
        val parts = expression.trim().split(Regex("\\s+"))
        require(parts.size == 5) {
            "cron 表达式必须是 5 段（分 时 日 月 周），当前是 " + parts.size + " 段：" + expression
        }
        fields = listOf(
            parse(parts[0], 0, 59, "分"),
            parse(parts[1], 0, 23, "时"),
            parse(parts[2], 1, 31, "日"),
            parse(parts[3], 1, 12, "月"),
            parse(parts[4], 0, 6, "周"),
        )
    }

    /** 某个时刻是否匹配。 */
    public fun matches(time: java.time.ZonedDateTime): Boolean =
        fields[0].contains(time.minute) &&
            fields[1].contains(time.hour) &&
            fields[2].contains(time.dayOfMonth) &&
            fields[3].contains(time.monthValue) &&
            // cron 的周日是 0，java.time 的周日是 7。
            fields[4].contains(time.dayOfWeek.value % 7)

    /**
     * 从 [from] 之后开始，找下一个匹配的时刻（按分钟前进）。
     *
     * 最多往前找 366 天，找不到返回 null（说明表达式不可能命中，比如 `0 0 30 2 *`）。
     */
    public fun next(from: java.time.ZonedDateTime): java.time.ZonedDateTime? {
        var cursor = from.plusMinutes(1).withSecond(0).withNano(0)
        var guard = 0
        while (guard < 366 * 24 * 60) {
            if (matches(cursor)) return cursor
            cursor = cursor.plusMinutes(1)
            guard++
        }
        return null
    }

    private fun parse(field: String, min: Int, max: Int, label: String): Set<Int> {
        val result = sortedSetOf<Int>()
        for (piece in field.split(",")) {
            val part = piece.trim()
            require(part.isNotEmpty()) { label + "段有空项" }
            val step = if ("/" in part) {
                val halves = part.split("/", limit = 2)
                val parsed = halves[1].toIntOrNull()
                require(parsed != null && parsed > 0) { label + "段的步进非法：" + part }
                parsed
            } else {
                1
            }
            val rangePart = part.substringBefore("/")
            val low: Int
            val high: Int
            when {
                rangePart == "*" -> {
                    low = min
                    high = max
                }
                "-" in rangePart -> {
                    val halves = rangePart.split("-", limit = 2)
                    low = halves[0].toIntOrNull() ?: error(label + "段的下界非法：" + part)
                    high = halves[1].toIntOrNull() ?: error(label + "段的上界非法：" + part)
                }
                else -> {
                    low = rangePart.toIntOrNull() ?: error(label + "段的取值非法：" + part)
                    // 单值带步进时按 `n/n` 理解为「从 n 到上界」。
                    high = if (step > 1) max else low
                }
            }
            require(low in min..max && high in min..max && low <= high) {
                label + "段超出范围 " + min + ".." + max + "：" + part
            }
            var value = low
            while (value <= high) {
                result.add(value)
                value += step
            }
        }
        return result
    }
}

/** 用 cron 表达式定时触发。 */
public fun Scheduler.scheduleCron(
    expression: String,
    zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    block: suspend () -> Unit,
): Scheduler.Task {
    val cron = CronExpression(expression)
    val job = this.scope.launch {
        while (isActive) {
            val now = java.time.ZonedDateTime.now(zone)
            val next = cron.next(now) ?: break
            val waitMillis = java.time.Duration.between(now, next).toMillis()
            if (waitMillis > 0) delay(waitMillis)
            block()
            // 防止同一分钟重复触发：至少等 1 秒。
            delay(1_000L)
        }
    }
    return Scheduler.Task(job)
}
