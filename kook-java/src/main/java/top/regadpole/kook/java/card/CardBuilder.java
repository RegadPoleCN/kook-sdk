// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.card;

import java.util.ArrayList;
import java.util.List;
import top.regadpole.kook.card.ActionGroupModule;
import top.regadpole.kook.card.AudioModule;
import top.regadpole.kook.card.ButtonElement;
import top.regadpole.kook.card.Card;
import top.regadpole.kook.card.CardElement;
import top.regadpole.kook.card.CardModule;
import top.regadpole.kook.card.ContainerModule;
import top.regadpole.kook.card.ContextModule;
import top.regadpole.kook.card.CountdownModule;
import top.regadpole.kook.card.FileModule;
import top.regadpole.kook.card.ImageElement;
import top.regadpole.kook.card.ImageGroupModule;
import top.regadpole.kook.card.InviteModule;
import top.regadpole.kook.card.SectionModule;
import top.regadpole.kook.card.Size;
import top.regadpole.kook.card.Theme;
import top.regadpole.kook.card.VideoModule;

/**
 * 一张卡片的 Java Builder。
 *
 * <pre>{@code
 * Card card = new CardBuilder()
 *     .header("服务器状态")
 *     .section(Cards.kmarkdown("**在线**: 12 人"), Cards.button("刷新", "refresh", Theme.SUCCESS))
 *     .divider()
 *     .context(Cards.plainText("更新于 12:00"))
 *     .theme(Theme.PRIMARY)
 *     .size(Size.LG)
 *     .build();
 * }</pre>
 */
public final class CardBuilder {

    private final List<CardModule> modules = new ArrayList<>();
    private Theme theme = Theme.PRIMARY;
    private Size size = Size.LG;
    private String color;

    public CardBuilder() {
    }

    /** 追加任意模块。 */
    public CardBuilder add(CardModule module) {
        this.modules.add(module);
        return this;
    }

    /** 追加 header 模块。 */
    public CardBuilder header(String text) {
        return add(Cards.header(text));
    }

    /** 追加 section 模块。 */
    public CardBuilder section(CardElement text) {
        return add(Cards.section(text));
    }

    /** 追加带 accessory 的 section 模块。 */
    public CardBuilder section(CardElement text, CardElement accessory) {
        return add(Cards.section(text, accessory));
    }

    /** 追加 divider 模块。 */
    public CardBuilder divider() {
        return add(Cards.divider());
    }

    /** 追加图片组模块。 */
    public CardBuilder imageGroup(ImageElement... images) {
        return add(Cards.imageGroup(images));
    }

    /** 追加大图容器模块。 */
    public CardBuilder container(ImageElement... images) {
        return add(Cards.container(images));
    }

    /** 追加按钮组模块。 */
    public CardBuilder actionGroup(ButtonElement... buttons) {
        return add(Cards.actionGroup(buttons));
    }

    /** 追加备注模块。 */
    public CardBuilder context(CardElement... elements) {
        return add(Cards.context(elements));
    }

    /** 追加文件模块。 */
    public CardBuilder file(String src) {
        return add(Cards.file(src));
    }

    /** 追加文件模块。 */
    public CardBuilder file(String src, String title) {
        return add(Cards.file(src, title));
    }

    /** 追加音频模块。 */
    public CardBuilder audio(String src, String title) {
        return add(Cards.audio(src, title));
    }

    /** 追加视频模块。 */
    public CardBuilder video(String src) {
        return add(Cards.video(src));
    }

    /** 追加倒计时模块。 */
    public CardBuilder countdown(long endTimeMillis) {
        return add(Cards.countdown(endTimeMillis));
    }

    /** 追加邀请模块。 */
    public CardBuilder invite(String code) {
        return add(Cards.invite(code));
    }

    /** 主题。 */
    public CardBuilder theme(Theme theme) {
        this.theme = theme;
        return this;
    }

    /** 尺寸。 */
    public CardBuilder size(Size size) {
        this.size = size;
        return this;
    }

    /** 左侧色条颜色，形如 `#FF0000`。 */
    public CardBuilder color(String color) {
        this.color = color;
        return this;
    }

    /** 当前已添加的模块数，用于在超限前自行截断。 */
    public int moduleCount() {
        return modules.size();
    }

    /** 构建卡片。模块总数的上限由 CardMessage 在组装时统一校验。 */
    public Card build() {
        return new Card(new ArrayList<>(modules), theme, size, color);
    }
}
