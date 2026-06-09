package com.desktopdocshare.server;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.client.util.ClientConfig;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.core.ServerMain;
import org.junit.jupiter.api.*;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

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
        Thread.sleep(600);
    }

    @Test
    @DisplayName("聊天实时收发")
    void chatOnlineRealTime() throws Exception {
        ClientService clientA = new ClientService(new ClientConfig("127.0.0.1", TEST_PORT));
        clientA.connect();
        clientA.sendRequest("REGISTER", Map.of("username", "chat_a2", "password", "test123456", "nickname", "A"));
        Response loginA = clientA.sendRequest("LOGIN", Map.of("username", "chat_a2", "password", "test123456"));
        String tokenA = loginA.getToken();
        int uidA = ((Number) loginA.getData().get("user_id")).intValue();
        clientA.setSessionToken(tokenA);

        ClientService clientB = new ClientService(new ClientConfig("127.0.0.1", TEST_PORT));
        clientB.connect();
        clientB.sendRequest("REGISTER", Map.of("username", "chat_b2", "password", "test123456", "nickname", "B"));
        Response loginB = clientB.sendRequest("LOGIN", Map.of("username", "chat_b2", "password", "test123456"));
        String tokenB = loginB.getToken();
        int uidB = ((Number) loginB.getData().get("user_id")).intValue();
        clientB.setSessionToken(tokenB);

        clientA.sendRequest("FRIEND_ADD", Map.of("user_id", uidA, "friend_id", uidB, "security_level", 1));

        CountDownLatch latch = new CountDownLatch(1);
        AtomicReference<Map<String, Object>> received = new AtomicReference<>();
        clientA.startPushListener(resp -> {
            if ("MESSAGE_PUSH".equals(resp.getCommand()) && resp.isOk()) {
                received.set(resp.getData());
                latch.countDown();
            }
        });

        clientB.sendRequest("CHAT_SEND", Map.of("from_uid", uidB, "to_uid", uidA, "content", "Hello from B2!"));

        boolean delivered = latch.await(3, TimeUnit.SECONDS);
        assertTrue(delivered, "消息应在3秒内推送到A");
        Map<String, Object> pushData = received.get();
        assertNotNull(pushData);
        assertEquals("Hello from B2!", pushData.get("content"));

        // 历史
        Response hist = clientA.sendRequest("CHAT_HISTORY",
                Map.of("uid1", uidA, "uid2", uidB, "limit", 10, "offset", 0));
        assertTrue(hist.isOk());
        @SuppressWarnings("unchecked")
        java.util.List<?> msgs = (java.util.List<?>) hist.getData().get("messages");
        assertNotNull(msgs);

        clientA.sendRequest("LOGOUT", new HashMap<>());
        clientB.sendRequest("LOGOUT", new HashMap<>());
        clientA.disconnect();
        clientB.disconnect();
    }
}
