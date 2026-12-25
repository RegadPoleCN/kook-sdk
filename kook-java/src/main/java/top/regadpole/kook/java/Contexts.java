// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import top.regadpole.kook.card.CardMessage;
import top.regadpole.kook.framework.command.CommandContext;
import top.regadpole.kook.model.MsgRef;

/**
 * {@link CommandContext} 的阻塞式助手。
 *
 * <p>Kotlin 侧是 {@code suspend fun reply(...)}，Java 里必须显式传 Continuation，
 * 所以命令体统一用 {@link CommandBody} 并从这里发消息。
 */
public final class Contexts {

    private Contexts() {
    }

    /** 回复纯文本。 */
    public static MsgRef reply(CommandContext ctx, String text) {
        return Bridge.blocking(cont -> ctx.reply(text, cont));
    }

    /** 回复卡片消息。 */
    public static MsgRef reply(CommandContext ctx, CardMessage card) {
        return Bridge.blocking(cont -> ctx.reply(card, cont));
    }

    /** 取参数。未提供该参数时返回 null。 */
    public static Object arg(CommandContext ctx, String name) {
        return ctx.get(name);
    }

    /** 取字符串参数。 */
    public static String stringArg(CommandContext ctx, String name) {
        Object value = ctx.get(name);
        return value == null ? null : value.toString();
    }
}
