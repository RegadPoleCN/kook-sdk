// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

/**
 * Java 侧的事件回调。
 *
 * <p>Kotlin 的 {@code suspend (T) -> Unit} 在 Java 里是双参 {@code Function2}，
 * 直接写 lambda 不可读，所以这里收敛成单参函数式接口。
 */
@FunctionalInterface
public interface EventCallback<T> {

    void on(T event) throws Exception;
}
