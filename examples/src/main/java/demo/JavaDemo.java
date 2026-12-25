// SPDX-License-Identifier: AGPL-3.0-or-later

package demo;

import top.regadpole.kook.event.TextMessageEvent;
import top.regadpole.kook.framework.command.CommandBuilder;
import top.regadpole.kook.java.Commands;
import top.regadpole.kook.java.Contexts;
import top.regadpole.kook.java.KookBot;

/**
 * 最小可运行的 Java bot（走 kook-java 阻塞式门面）。
 *
 * 运行前设置环境变量 KOOK_TOKEN，然后：
 *   ./gradlew -p examples runJava
 */
public final class JavaDemo {

    private JavaDemo() {
    }

    public static void main(String[] args) throws Exception {
        String token = System.getenv("KOOK_TOKEN");
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("请先设置环境变量 KOOK_TOKEN");
        }

        KookBot bot = KookBot.builder()
                .token(token)
                .compression(true)
                .build();

        bot.onTextMessage((TextMessageEvent event) ->
                System.out.println("收到消息: " + event.getBase().getContent()));

        bot.commands(registry -> {
            CommandBuilder ping = Commands.command(registry, "ping");
            ping.setDescription("延迟检测");
            Commands.execute(ping, context -> Contexts.reply(context, "pong"));
        });

        bot.startBlocking();
        System.out.println("已启动");

        Runtime.getRuntime().addShutdownHook(new Thread(bot::stopBlocking));
        Thread.currentThread().join();
    }
}
