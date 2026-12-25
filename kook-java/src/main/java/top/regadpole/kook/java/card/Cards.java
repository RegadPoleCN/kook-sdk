// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.card;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import top.regadpole.kook.card.ActionGroupModule;
import top.regadpole.kook.card.AudioModule;
import top.regadpole.kook.card.ButtonElement;
import top.regadpole.kook.card.Card;
import top.regadpole.kook.card.CardElement;
import top.regadpole.kook.card.CardMessage;
import top.regadpole.kook.card.CardModule;
import top.regadpole.kook.card.ContainerModule;
import top.regadpole.kook.card.ContextModule;
import top.regadpole.kook.card.CountdownMode;
import top.regadpole.kook.card.CountdownModule;
import top.regadpole.kook.card.DividerModule;
import top.regadpole.kook.card.FileModule;
import top.regadpole.kook.card.HeaderModule;
import top.regadpole.kook.card.ImageElement;
import top.regadpole.kook.card.ImageGroupModule;
import top.regadpole.kook.card.InviteModule;
import top.regadpole.kook.card.KMarkdownElement;
import top.regadpole.kook.card.ParagraphElement;
import top.regadpole.kook.card.PlainTextElement;
import top.regadpole.kook.card.SectionMode;
import top.regadpole.kook.card.SectionModule;
import top.regadpole.kook.card.Size;
import top.regadpole.kook.card.Theme;
import top.regadpole.kook.card.VideoModule;

/**
 * 卡片 DSL 的 Java 版本。
 *
 * Kotlin 那边是带接收者的 lambda（cardMessage { card { ... } }），Java 里没有这层语法糖，
 * 所以这里给两层：静态工厂 {@link #header} 等负责拼模块，{@link CardBuilder} 负责拼卡片。
 *
 * 所有校验仍在 Kotlin 侧（CardMessage 的 init），这里只做搬运，不重复实现规则。
 *
 * <pre>{@code
 * CardMessage msg = Cards.message(
 *     new CardBuilder()
 *         .header("服务器状态")
 *         .section(Cards.kmarkdown("**在线**: 12 人"))
 *         .divider()
 *         .build()
 * );
 * }</pre>
 */
public final class Cards {

    private Cards() {
    }

    /** 组装一条卡片消息。参数个数即为卡片数，上限 5 张由 Kotlin 侧校验。 */
    public static CardMessage message(Card... cards) {
        return new CardMessage(Arrays.asList(cards));
    }

    /** 组装一条卡片消息。 */
    public static CardMessage message(List<Card> cards) {
        return new CardMessage(new ArrayList<>(cards));
    }

    // ---- 模块 ----

    /** header 模块。 */
    public static HeaderModule header(String text) {
        return new HeaderModule(new PlainTextElement(text, true));
    }

    /** header 模块，可关闭 emoji 解析。 */
    public static HeaderModule header(String text, boolean emoji) {
        return new HeaderModule(new PlainTextElement(text, emoji));
    }

    /** section 模块，右侧无 accessory。 */
    public static SectionModule section(CardElement text) {
        return new SectionModule(text, SectionMode.RIGHT, null);
    }

    /** section 模块，带右侧 accessory（通常是一个 button 或 image）。 */
    public static SectionModule section(CardElement text, CardElement accessory) {
        return new SectionModule(text, SectionMode.RIGHT, accessory);
    }

    /** divider 模块。 */
    public static DividerModule divider() {
        return DividerModule.INSTANCE;
    }

    /** 图片组模块。 */
    public static ImageGroupModule imageGroup(ImageElement... images) {
        return new ImageGroupModule(Arrays.asList(images));
    }

    /** 大图容器模块。 */
    public static ContainerModule container(ImageElement... images) {
        return new ContainerModule(Arrays.asList(images));
    }

    /** 交互按钮组模块（最多 4 个，Kotlin 侧校验）。 */
    public static ActionGroupModule actionGroup(ButtonElement... buttons) {
        return new ActionGroupModule(Arrays.asList(buttons));
    }

    /** 备注模块（最多 10 个元素，Kotlin 侧校验）。 */
    public static ContextModule context(CardElement... elements) {
        return new ContextModule(Arrays.asList(elements));
    }

    /** 文件模块。 */
    public static FileModule file(String src) {
        return new FileModule(src, "");
    }

    /** 文件模块，带标题。 */
    public static FileModule file(String src, String title) {
        return new FileModule(src, title);
    }

    /** 音频模块。 */
    public static AudioModule audio(String src, String title) {
        return new AudioModule(src, title, null);
    }

    /** 音频模块，带封面。 */
    public static AudioModule audio(String src, String title, String cover) {
        return new AudioModule(src, title, cover);
    }

    /** 视频模块。 */
    public static VideoModule video(String src) {
        return new VideoModule(src, "");
    }

    /** 视频模块，带标题。 */
    public static VideoModule video(String src, String title) {
        return new VideoModule(src, title);
    }

    /** 倒计时模块。 */
    public static CountdownModule countdown(long endTimeMillis) {
        return new CountdownModule(endTimeMillis, CountdownMode.DAY, null);
    }

    /** 倒计时模块，指定模式与起始时间。 */
    public static CountdownModule countdown(long endTimeMillis, CountdownMode mode, Long startTimeMillis) {
        return new CountdownModule(endTimeMillis, mode, startTimeMillis);
    }

    /** 邀请模块。 */
    public static InviteModule invite(String code) {
        return new InviteModule(code);
    }

    // ---- 元素 ----

    /** 纯文本元素。 */
    public static PlainTextElement plainText(String content) {
        return new PlainTextElement(content, true);
    }

    /** 纯文本元素，可关闭 emoji 解析。 */
    public static PlainTextElement plainText(String content, boolean emoji) {
        return new PlainTextElement(content, emoji);
    }

    /** KMarkdown 元素。 */
    public static KMarkdownElement kmarkdown(String content) {
        return new KMarkdownElement(content);
    }

    /** 图片元素。 */
    public static ImageElement image(String src) {
        return new ImageElement(src, "", null, false, null);
    }

    /** 图片元素，可指定尺寸与圆形。 */
    public static ImageElement image(String src, String alt, Size size, boolean circle) {
        return new ImageElement(src, alt, size, circle, null);
    }

    /** 按钮元素。 */
    public static ButtonElement button(String text, String value) {
        return new ButtonElement(new PlainTextElement(text, true), value, Theme.PRIMARY, "");
    }

    /** 按钮元素，指定主题。 */
    public static ButtonElement button(String text, String value, Theme theme) {
        return new ButtonElement(new PlainTextElement(text, true), value, theme, "");
    }

    /** 按钮元素，指定主题与回调值。 */
    public static ButtonElement button(String text, String value, Theme theme, String click) {
        return new ButtonElement(new PlainTextElement(text, true), value, theme, click);
    }

    /** 多列文本元素。 */
    public static ParagraphElement paragraph(CardElement... fields) {
        return new ParagraphElement(1, Arrays.asList(fields));
    }

    /** 多列文本元素，指定列数。 */
    public static ParagraphElement paragraph(int cols, CardElement... fields) {
        return new ParagraphElement(cols, Arrays.asList(fields));
    }

    /** 模块列表转数组，方便 [CardBuilder] 内部使用。 */
    static List<CardModule> modules(CardModule... modules) {
        return Arrays.asList(modules);
    }
}
