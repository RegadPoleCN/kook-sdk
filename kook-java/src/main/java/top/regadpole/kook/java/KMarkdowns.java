// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import top.regadpole.kook.kmarkdown.KMarkdown;

/**
 * KMarkdown 的 Java 入口。
 *
 * Kotlin 侧是 `object KMarkdown`，实例方法在 Java 里要写成 `KMarkdown.INSTANCE.escape(...)`，
 * 太啰嗦；这里给一层静态转发，方法语义与 Kotlin 侧完全一致。
 *
 * 注意 [escape] 只转义**用户输入片段**。不要把已经拼好的 KMarkdown 整段丢进来，
 * 否则 `(met)123456(met)` 这类占位符会被转成纯文本，提及就失效了。
 */
public final class KMarkdowns {

    private KMarkdowns() {
    }

    /** 转义用户输入里的 KMarkdown 控制字符。 */
    public static String escape(String raw) {
        return KMarkdown.INSTANCE.escape(raw);
    }

    /** 提及用户：`(met)id(met)`。 */
    public static String mentionUser(String userId) {
        return KMarkdown.INSTANCE.mentionUser(userId);
    }

    /** 提及所有人：`(met)all(met)`。 */
    public static String mentionAll() {
        return KMarkdown.INSTANCE.mentionAll();
    }

    /** 提及在线成员：`(met)here(met)`。 */
    public static String mentionHere() {
        return KMarkdown.INSTANCE.mentionHere();
    }

    /** 提及角色：`(rol)id(rol)`。 */
    public static String mentionRole(String roleId) {
        return KMarkdown.INSTANCE.mentionRole(roleId);
    }

    /** 频道链接：`(chn)id(chn)`。 */
    public static String channel(String channelId) {
        return KMarkdown.INSTANCE.channel(channelId);
    }

    /** 表情：`:name:`。 */
    public static String emoji(String name) {
        return KMarkdown.INSTANCE.emoji(name);
    }

    /** 服务器自定义表情：`(emj)name(emj)[id]`。 */
    public static String guildEmoji(String name, String id) {
        return KMarkdown.INSTANCE.guildEmoji(name, id);
    }

    /** 下划线。 */
    public static String underline(String text) {
        return KMarkdown.INSTANCE.underline(text);
    }

    /** 剧透（黑条）。 */
    public static String spoiler(String text) {
        return KMarkdown.INSTANCE.spoiler(text);
    }

    /** 彩色文字。 */
    public static String font(String text, String theme) {
        return KMarkdown.INSTANCE.font(text, theme);
    }

    /** 行内代码。 */
    public static String inlineCode(String code) {
        return KMarkdown.INSTANCE.inlineCode(code);
    }

    /** 代码块，无语言标注。 */
    public static String codeBlock(String code) {
        return KMarkdown.INSTANCE.codeBlock(code, "");
    }

    /** 代码块，带语言标注。 */
    public static String codeBlock(String code, String language) {
        return KMarkdown.INSTANCE.codeBlock(code, language);
    }

    /** 链接。只接受 http/https，其它协议会被 Kotlin 侧拒绝。 */
    public static String link(String text, String url) {
        return KMarkdown.INSTANCE.link(text, url);
    }
}
