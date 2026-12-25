// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import top.regadpole.kook.framework.command.CommandContext;

/**
 * Java 侧的命令体。
 *
 * <p>发消息用 {@link Contexts#reply(CommandContext, String)}，不要在命令体里手动传 Continuation。
 */
@FunctionalInterface
public interface CommandBody {

    void execute(CommandContext context) throws Exception;
}
