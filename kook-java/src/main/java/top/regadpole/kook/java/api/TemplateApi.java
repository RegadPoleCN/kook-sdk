// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.TemplateCreateRequest;
import top.regadpole.kook.http.api.TemplateResult;
import top.regadpole.kook.http.api.TemplateUpdateRequest;
import top.regadpole.kook.model.KookPage;
import top.regadpole.kook.model.Template;

/**
 * TemplateApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class TemplateApi {

    private final top.regadpole.kook.http.api.TemplateApi delegate;

    public TemplateApi(top.regadpole.kook.http.api.TemplateApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.TemplateApi delegate() {
        return delegate;
    }

    public KookPage<Template> list() {
        return Bridge.blocking(cont -> delegate.list(cont));
    }

    public TemplateResult create(TemplateCreateRequest request) {
        return Bridge.blocking(cont -> delegate.create(request, cont));
    }

    public TemplateResult update(TemplateUpdateRequest request) {
        return Bridge.blocking(cont -> delegate.update(request, cont));
    }

    public void delete(String id) {
        Bridge.blocking(cont -> {
            delegate.delete(id, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
