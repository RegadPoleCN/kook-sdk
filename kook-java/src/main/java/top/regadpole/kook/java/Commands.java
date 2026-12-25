// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlin.jvm.functions.Function1;
import kotlin.jvm.functions.Function2;
import top.regadpole.kook.framework.command.CommandBuilder;
import top.regadpole.kook.framework.command.CommandContext;
import top.regadpole.kook.framework.command.CommandRegistry;

/**
 * 命令注册的 Java 助手。
 *
 * <pre>{@code
 * bot.commands(registry -> Commands.command(registry, "ping")
 *         .setDescription("延迟检测")
 *         .execute(context -> Contexts.reply(context, "pong")));
 * }</pre>
 */
public final class Commands {

    private Commands() {
    }

    /** 声明一个命令并返回它的 builder。 */
    public static CommandBuilder command(CommandRegistry registry, String name) {
        final CommandBuilder[] holder = new CommandBuilder[1];
        registry.command(name, (Function1<CommandBuilder, Unit>) builder -> {
            holder[0] = builder;
            return Unit.INSTANCE;
        });
        return holder[0];
    }

    /** 给 builder 设置命令体。 */
    public static void execute(CommandBuilder builder, CommandBody body) {
        Function2<CommandContext, Continuation<? super Unit>, Object> handler = (context, cont) -> {
            try {
                body.execute(context);
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
            return Unit.INSTANCE;
        };
        builder.execute(handler);
    }
}
