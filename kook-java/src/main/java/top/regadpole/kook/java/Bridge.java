// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import kotlin.coroutines.Continuation;
import kotlin.coroutines.EmptyCoroutineContext;
import kotlin.jvm.functions.Function1;
import kotlinx.coroutines.BuildersKt;
import kotlinx.coroutines.CoroutineScope;

/**
 * Kotlin 协程与 Java 阻塞/异步世界之间的桥。
 *
 * <p>所有 kook-java 门面都通过它把 {@code suspend} 方法转成普通方法。
 * 不要在外层已经持有协程的线程上调用 {@link #blocking}，那会阻塞调度线程。
 */
public final class Bridge {

    private Bridge() {
    }

    /**
     * 同步等待一个 suspend 调用完成。
     *
     * @param block 形如 {@code cont -> delegate.foo(a, b, cont)}
     */
    public static <T> T blocking(Function1<? super Continuation<? super T>, ? extends Object> block) {
        try {
            return BuildersKt.runBlocking(
                    EmptyCoroutineContext.INSTANCE,
                    (CoroutineScope scope, Continuation<? super T> cont) -> block.invoke(cont));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("interrupted while waiting for coroutine", e);
        }
    }

    /**
     * 把 suspend 调用提交到公共线程池，返回 {@link CompletableFuture}。
     */
    public static <T> CompletableFuture<T> future(
            Function1<? super Continuation<? super T>, ? extends Object> block) {
        return CompletableFuture.supplyAsync(() -> blocking(block));
    }

    /** 把受检异常包成运行时异常，供 Java 侧统一 catch。 */
    public static RuntimeException unwrap(Throwable cause) {
        if (cause instanceof CompletionException && cause.getCause() != null) {
            cause = cause.getCause();
        }
        if (cause instanceof RuntimeException) {
            return (RuntimeException) cause;
        }
        return new RuntimeException(cause);
    }
}
