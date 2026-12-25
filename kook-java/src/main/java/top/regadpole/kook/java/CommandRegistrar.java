// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import top.regadpole.kook.framework.command.CommandRegistry;

/** 命令注册块。 */
@FunctionalInterface
public interface CommandRegistrar {

    void register(CommandRegistry registry);
}
