package top.regadpole.kook.java.api;

import top.regadpole.kook.java.Bridge;
import top.regadpole.kook.http.api.GameActivityRequest;
import top.regadpole.kook.model.Game;
import top.regadpole.kook.model.KookPage;

/**
 * GameApi 的 Java 门面。所有 Kotlin suspend 方法都包装为阻塞调用。
 */
public final class GameApi {

    private final top.regadpole.kook.http.api.GameApi delegate;

    public GameApi(top.regadpole.kook.http.api.GameApi delegate) {
        this.delegate = delegate;
    }

    public top.regadpole.kook.http.api.GameApi delegate() {
        return delegate;
    }

    public KookPage<Game> list(String type) {
        return Bridge.blocking(cont -> delegate.list(type, cont));
    }

    public void create(String name, String icon) {
        Bridge.blocking(cont -> {
            delegate.create(name, icon, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void update(int id, String name, String icon) {
        Bridge.blocking(cont -> {
            delegate.update(id, name, icon, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void delete(int id) {
        Bridge.blocking(cont -> {
            delegate.delete(id, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void activity(GameActivityRequest request) {
        Bridge.blocking(cont -> {
            delegate.activity(request, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

    public void deleteActivity(int dataType) {
        Bridge.blocking(cont -> {
            delegate.deleteActivity(dataType, cont);
            return kotlin.Unit.INSTANCE;
        });
    }

}
