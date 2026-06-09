package com.desktopdocshare.server;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.client.util.ClientConfig;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.core.ServerMain;
import org.junit.jupiter.api.*;

import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

/**
 * V2.0 聊天集成测试 — 验证 CHAT_SEND → CHAT_HISTORY 链路
 */
class V2ChatIntegrationTest {

    private static Thread serverThread;
    private static final int TEST_PORT = 18889;

    @BeforeAll
    static void startServer() throws Exception {
        serverThread = new Thread(() -> {
            try { new ServerMain(TEST_PORT).start(); } catch (Exception e) {}
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(800);
    }

    @Test
    @DisplayName("聊天收发 + 历史验证")
    void chatSendAndHistory() throws Exception {
        ClientAndUid a = connect("ca5", "A");
        ClientAndUid b = connect("cb5", "B");

        // 加好友
        Response f = a.client.sendRequest("FRIEND_ADD",
                Map.of("user_id", a.uid, "friend_id", b.uid, "security_level", 1));
        assertTrue(f.isOk(), "加好友应成功: " + f.getErrorMessage());

        // B 发消息给 A
        Response s = b.client.sendRequest("CHAT_SEND",
                Map.of("from_uid", b.uid, "to_uid", a.uid, "content", "Hello from B!"));
        assertTrue(s.isOk(), "发送应成功: " + s.getErrorMessage());

        // A 拉取历史（验证消息已落库）
        Response h = a.client.sendRequest("CHAT_HISTORY",
                Map.of("uid1", a.uid, "uid2", b.uid, "limit", 10, "offset", 0));
        assertTrue(h.isOk(), "历史请求应成功: " + h.getErrorMessage());
        assertNotNull(h.getData(), "data 不应为 null");

        @SuppressWarnings("unchecked")
        List<?> msgs = (List<?>) h.getData().get("messages");
        assertNotNull(msgs, "messages 不应为 null");
        assertFalse(msgs.isEmpty(), "应至少有一条消息");
        Map<String, Object> m = (Map<String, Object>) msgs.get(0);
        assertEquals("Hello from B!", m.get("content"));

        // 清理
        a.client.sendRequest("LOGOUT", new HashMap<>());
        b.client.sendRequest("LOGOUT", new HashMap<>());
        a.client.disconnect();
        b.client.disconnect();
    }

    // === helpers ===

    record ClientAndUid(ClientService client, int uid) {}

    static ClientAndUid connect(String username, String nick) throws Exception {
        ClientService c = new ClientService(new ClientConfig("127.0.0.1", TEST_PORT));
        c.connect();
        Response reg = c.sendRequest("REGISTER",
                Map.of("username", username, "password", "test123456", "nickname", nick));
        assertTrue(reg.isOk(), "注册失败: " + reg.getErrorMessage());
        int uid = ((Number) reg.getData().get("user_id")).intValue();

        Response login = c.sendRequest("LOGIN",
                Map.of("username", username, "password", "test123456"));
        assertTrue(login.isOk(), "登录失败: " + login.getErrorMessage());
        c.setSessionToken(login.getToken());
        return new ClientAndUid(c, uid);
    }
}
