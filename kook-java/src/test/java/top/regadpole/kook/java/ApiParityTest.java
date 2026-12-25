// SPDX-License-Identifier: AGPL-3.0-or-later

package top.regadpole.kook.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/**
 * Java 门面与 Kotlin 端点层的覆盖率强制测试。
 *
 * 门面是手写/生成的镜像层，最容易出的问题是「Kotlin 加了方法，Java 忘了补」。
 * 这个测试用反射逐对比方法名与参数个数，漏一个就红。
 *
 * 只比名字与 arity，不比类型：类型映射（Int -> int/Integer、List<T> -> List<T>）
 * 由生成器负责，比类型会让测试变成生成器的复读机，反而看不出遗漏。
 */
class ApiParityTest {

    /** Kotlin 端点层的 21 个类。 */
    private static final String KOTLIN_PKG = "top.regadpole.kook.http.api.";
    private static final String JAVA_PKG = "top.regadpole.kook.java.api.";

    private static final String[] APIS = {
        "AssetApi", "BadgeApi", "BlacklistApi", "ChannelApi", "ChannelUserApi",
        "DirectMessageApi", "FriendApi", "GameApi", "GatewayApi", "GuildApi",
        "GuildEmojiApi", "GuildRoleApi", "IntimacyApi", "InviteApi", "MessageApi",
        "OAuthApi", "TemplateApi", "ThreadApi", "UserApi", "UserChatApi", "VoiceApi",
    };

    @Test
    void everyKotlinApiHasAJavaFacade() throws Exception {
        for (String name : APIS) {
            Class<?> kotlinApi = Class.forName(KOTLIN_PKG + name);
            Class<?> javaFacade = Class.forName(JAVA_PKG + name);
            assertNotNull(kotlinApi);
            assertNotNull(javaFacade);
        }
    }

    @Test
    void everyKotlinMethodIsMirrored() throws Exception {
        List<String> missing = new ArrayList<>();
        for (String name : APIS) {
            Class<?> kotlinApi = Class.forName(KOTLIN_PKG + name);
            Class<?> javaFacade = Class.forName(JAVA_PKG + name);

            Set<String> javaSigs = new TreeSet<>();
            for (Method m : javaFacade.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers())) continue;
                if (m.getName().equals("delegate")) continue;
                javaSigs.add(signature(m));
            }

            for (Method m : kotlinApi.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers())) continue;
                if (m.isSynthetic()) continue;
                if (m.getName().contains("$")) continue;
                // suspend 方法在 JVM 上多一个 Continuation 参数，门面里去掉它。
                boolean suspend = hasContinuation(m);
                if (!suspend) continue;
                String expected = m.getName() + "/" + (m.getParameterCount() - 1);
                if (!javaSigs.contains(expected)) {
                    missing.add(name + "." + expected);
                }
            }
        }
        assertTrue(missing.isEmpty(), "Java 门面缺少这些方法：" + missing);
    }

    @Test
    void everyJavaMethodExistsOnKotlinSide() throws Exception {
        List<String> extra = new ArrayList<>();
        for (String name : APIS) {
            Class<?> kotlinApi = Class.forName(KOTLIN_PKG + name);
            Class<?> javaFacade = Class.forName(JAVA_PKG + name);

            Set<String> kotlinSigs = new TreeSet<>();
            for (Method m : kotlinApi.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers())) continue;
                if (m.isSynthetic()) continue;
                if (m.getName().contains("$")) continue;
                if (!hasContinuation(m)) continue;
                kotlinSigs.add(m.getName() + "/" + (m.getParameterCount() - 1));
            }

            for (Method m : javaFacade.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers())) continue;
                if (m.getName().equals("delegate")) continue;
                if (!kotlinSigs.contains(signature(m))) {
                    extra.add(name + "." + signature(m));
                }
            }
        }
        assertTrue(extra.isEmpty(), "Java 门面多出这些 Kotlin 侧不存在的方法：" + extra);
    }

    @Test
    void javaFacadeCountMatchesDesign() throws Exception {
        int total = 0;
        for (String name : APIS) {
            Class<?> javaFacade = Class.forName(JAVA_PKG + name);
            for (Method m : javaFacade.getDeclaredMethods()) {
                if (!Modifier.isPublic(m.getModifiers())) continue;
                if (m.getName().equals("delegate")) continue;
                total++;
            }
        }
        // 102 个端点全部覆盖。
        assertEquals(102, total, "Java 门面的公开方法总数应与 102 个端点一致");
    }

    @Test
    void requestBuildersCoverEveryRequestType() throws Exception {
        // 36 个公开请求对象，每个都必须有 Builder。
        String[] requests = {
            "BlacklistCreateRequest", "ChannelCreateRequest", "ChannelListQuery",
            "ChannelRoleCreateRequest", "ChannelRoleUpdateRequest", "ChannelUpdateRequest",
            "DirectMessageCreateRequest", "DirectMessageListQuery", "DirectMessageUpdateRequest",
            "FriendRequestBody", "GameActivityRequest", "GuildBoostHistoryQuery",
            "GuildListQuery", "GuildRoleCreateRequest", "GuildRoleUpdateRequest",
            "GuildUserListQuery", "IntimacyUpdateRequest", "InviteCreateRequest",
            "InviteDeleteRequest", "InviteListQuery", "InviteeQuery", "JoinedChannelQuery",
            "MessageCreateRequest", "MessageListQuery", "MessageUpdateRequest",
            "OAuthTokenRequest", "PipeMsgRequest", "TemplateCreateRequest",
            "TemplateUpdateRequest", "ThreadCreateRequest", "ThreadDeleteRequest",
            "ThreadListQuery", "ThreadPostQuery", "ThreadReplyRequest",
            "ThreadViewQuery", "VoiceJoinRequest",
        };
        List<String> missing = new ArrayList<>();
        for (String name : requests) {
            try {
                Class.forName("top.regadpole.kook.java.request.Kook" + name);
            } catch (ClassNotFoundException e) {
                missing.add(name);
            }
        }
        assertTrue(missing.isEmpty(), "缺少这些请求对象的 Builder：" + missing);
        assertEquals(36, requests.length);
    }

    private static boolean hasContinuation(Method m) {
        Class<?>[] params = m.getParameterTypes();
        return params.length > 0 && params[params.length - 1].getName().equals("kotlin.coroutines.Continuation");
    }

    private static String signature(Method m) {
        return m.getName() + "/" + m.getParameterCount();
    }
}
