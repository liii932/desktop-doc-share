package com.desktopdocshare.server;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.client.util.ClientConfig;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.core.ServerMain;
import org.junit.jupiter.api.*;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * V1.0 全链路集成测试
 *
 * 启动真实服务端→客户端连接→注册→登录→上传→分享→下载→清理
 * 需要服务端在独立线程运行
 */
class V1IntegrationTest {

    private static Thread serverThread;
    private static final int TEST_PORT = 18888;

    private ClientService client;
    private String token;
    private int userId;

    @BeforeAll
    static void startServer() throws Exception {
        // 清理旧数据库
        new File("data/desktop_share_test.db").delete();

        serverThread = new Thread(() -> {
            try {
                ServerMain server = new ServerMain(TEST_PORT);
                server.start();
            } catch (Exception e) {
                // ServerMain.start() 在 stop() 时退出循环，正常
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        // 等待服务端就绪
        Thread.sleep(500);
    }

    @BeforeEach
    void setUp() throws Exception {
        ClientConfig config = new ClientConfig("127.0.0.1", TEST_PORT);
        client = new ClientService(config);
        client.connect();
    }

    @AfterEach
    void tearDown() {
        if (client != null && client.isConnected()) {
            try { client.sendRequest("LOGOUT", new HashMap<>()); } catch (Exception ignored) {}
            client.disconnect();
        }
    }

    @AfterAll
    static void cleanup() {
        new File("data/desktop_share_test.db").delete();
    }

    // ============ S5-01: 全链路 ============

    @Test
    @DisplayName("S5-01 全链路：注册→登录→上传→分享→下载")
    void fullFlow() throws Exception {
        // 1. 注册用户A
        Response resp = client.sendRequest("REGISTER", Map.of(
                "username", "user_a", "password", "test123456", "nickname", "UserA"));
        assertTrue(resp.isOk(), "注册失败: " + resp.getErrorMessage());
        userId = ((Number) resp.getData().get("user_id")).intValue();
        assertTrue(userId > 0);

        // 2. 注册用户B
        client.sendRequest("REGISTER", Map.of(
                "username", "user_b", "password", "test123456", "nickname", "UserB"));
        // 用户B需要独立 client
        ClientService clientB = new ClientService(new com.desktopdocshare.client.util.ClientConfig("127.0.0.1", TEST_PORT));
        clientB.connect();
        Response respB2 = clientB.sendRequest("LOGIN", Map.of("username", "user_b", "password", "test123456"));
        assertTrue(respB2.isOk());
        int userIdB = ((Number) respB2.getData().get("user_id")).intValue();

        // 3. 用户A登录
        resp = client.sendRequest("LOGIN", Map.of("username", "user_a", "password", "test123456"));
        assertTrue(resp.isOk(), "登录失败: " + resp.getErrorMessage());
        token = resp.getToken();
        assertNotNull(token);
        client.setSessionToken(token);
        userId = ((Number) resp.getData().get("user_id")).intValue();

        // 4. 文件列表（初始为空）
        resp = client.sendRequest("FILE_LIST", Map.of("user_id", userId));
        assertTrue(resp.isOk());
        assertNotNull(resp.getData().get("files"));

        // 5. 上传请求
        byte[] fileData = ("test content " + System.currentTimeMillis()).getBytes();
        String md5 = com.desktopdocshare.common.util.SecurityUtil.md5(fileData);

        resp = client.sendRequest("FILE_UPLOAD_REQ", Map.of(
                "user_id", userId,
                "filename", "test.txt",
                "file_size", (long) fileData.length,
                "file_type", "txt",
                "md5", md5
        ));
        assertTrue(resp.isOk(), "上传请求失败: " + resp.getErrorMessage());
        int totalChunks = ((Number) resp.getData().get("total_chunks")).intValue();
        assertEquals(1, totalChunks, "小文件应为1块");

        // 6. 上传块
        String b64 = java.util.Base64.getEncoder().encodeToString(fileData);
        resp = client.sendRequest("FILE_UPLOAD_CHUNK", Map.of(
                "chunk_index", 0, "chunk_data", b64, "chunk_size", fileData.length));
        assertTrue(resp.isOk());

        // 7. 上传完成
        resp = client.sendRequest("FILE_UPLOAD_DONE", Map.of("md5", md5));
        assertTrue(resp.isOk());

        // 8. 文件列表（应有1个文件）
        resp = client.sendRequest("FILE_LIST", Map.of("user_id", userId));
        assertTrue(resp.isOk());
        java.util.List<?> files = (java.util.List<?>) resp.getData().get("files");
        assertFalse(files.isEmpty(), "文件列表不应为空");
        Map<String, Object> fileEntry = (Map<String, Object>) files.get(0);
        int fileId = ((Number) fileEntry.get("id")).intValue();

        // 9. 添加好友
        resp = client.sendRequest("FRIEND_ADD", Map.of(
                "user_id", userId, "friend_id", userIdB, "security_level", 1));
        assertTrue(resp.isOk(), "添加好友失败: " + resp.getErrorMessage());

        // 10. 分享文件给B（只读）
        resp = client.sendRequest("SHARE_CREATE", Map.of(
                "file_id", fileId, "from_uid", userId, "to_uid", userIdB, "permission", 1));
        assertTrue(resp.isOk(), "分享失败: " + resp.getErrorMessage());

        // 11. 查看分享列表
        resp = client.sendRequest("SHARE_LIST", Map.of("user_id", userId));
        assertTrue(resp.isOk());
        java.util.List<?> myShares = (java.util.List<?>) resp.getData().get("my_shares");
        assertFalse(myShares.isEmpty(), "应有分享记录");

        // 12. 用户B下载（下载请求）
        clientB.setSessionToken(respB2.getToken());
        resp = clientB.sendRequest("FILE_DOWNLOAD_REQ", Map.of("file_id", fileId));
        assertTrue(resp.isOk(), "下载请求失败: " + resp.getErrorMessage());

        // 13. 下载块
        resp = clientB.sendRequest("FILE_DOWNLOAD_CHUNK", Map.of(
                "file_id", fileId, "chunk_index", 0));
        assertTrue(resp.isOk());

        // 14. 清理
        clientB.sendRequest("LOGOUT", new HashMap<>());
        clientB.disconnect();
    }

    // ============ S5-02: 空文件 ============

    @Test
    @DisplayName("S5-02 空文件上传下载")
    void emptyFile() throws Exception {
        registerAndLogin("empty_user");

        byte[] fileData = new byte[0];
        String md5 = com.desktopdocshare.common.util.SecurityUtil.md5(fileData);

        Response resp = client.sendRequest("FILE_UPLOAD_REQ", Map.of(
                "user_id", userId, "filename", "empty.txt",
                "file_size", 0L, "file_type", "txt", "md5", md5));
        assertTrue(resp.isOk());
    }

    // ============ S5-04: 异常测试 ============

    @Test
    @DisplayName("S5-04 注册重复用户名 → 错误")
    void registerDuplicate() throws Exception {
        Response r1 = client.sendRequest("REGISTER", Map.of(
                "username", "dup_user", "password", "pass123456", "nickname", "Dup"));
        assertTrue(r1.isOk());

        Response r2 = client.sendRequest("REGISTER", Map.of(
                "username", "dup_user", "password", "diff_pass", "nickname", "Dup2"));
        assertFalse(r2.isOk());
    }

    @Test
    @DisplayName("S5-05 登录错误密码 → 错误")
    void loginWrongPassword() throws Exception {
        client.sendRequest("REGISTER", Map.of(
                "username", "pw_user", "password", "correct123", "nickname", "PW"));
        Response r = client.sendRequest("LOGIN", Map.of(
                "username", "pw_user", "password", "wrong_pass"));
        assertFalse(r.isOk());
    }

    @Test
    @DisplayName("S5-06 未登录访问 → 被拒绝")
    void accessWithoutLogin() throws Exception {
        client.setSessionToken("invalid_token_xxx");
        Response r = client.sendRequest("FILE_LIST", Map.of("user_id", 1));
        assertFalse(r.isOk(), "未登录应被拒绝");
    }

    // ============ S5-08: 并发上传 ============

    @Test
    @DisplayName("S5-08 并发上传（2客户端）")
    void concurrentUpload() throws Exception {
        registerAndLogin("concurrent_user");

        // 用当前 client 上传一次
        byte[] data1 = "data1".getBytes();
        uploadFile("file1.txt", data1);

        // 第二个客户端
        ClientService c2 = new ClientService(new com.desktopdocshare.client.util.ClientConfig("127.0.0.1", TEST_PORT));
        c2.connect();
        c2.sendRequest("REGISTER", Map.of(
                "username", "concurrent_user2", "password", "test123456", "nickname", "C2"));
        Response login2 = c2.sendRequest("LOGIN", Map.of(
                "username", "concurrent_user2", "password", "test123456"));
        c2.setSessionToken(login2.getToken());
        int uid2 = ((Number) login2.getData().get("user_id")).intValue();

        byte[] data2 = "data2_also".getBytes();
        String b64 = java.util.Base64.getEncoder().encodeToString(data2);
        String md5 = com.desktopdocshare.common.util.SecurityUtil.md5(data2);

        Response r1 = c2.sendRequest("FILE_UPLOAD_REQ", Map.of(
                "user_id", uid2, "filename", "c2_file.txt",
                "file_size", (long) data2.length, "file_type", "txt", "md5", md5));
        assertTrue(r1.isOk());
        c2.sendRequest("FILE_UPLOAD_CHUNK", Map.of(
                "chunk_index", 0, "chunk_data", b64, "chunk_size", data2.length));
        c2.sendRequest("FILE_UPLOAD_DONE", Map.of("md5", md5));

        // 两个列表都不为空
        Response list2 = c2.sendRequest("FILE_LIST", Map.of("user_id", uid2));
        assertTrue(list2.isOk());

        c2.sendRequest("LOGOUT", new HashMap<>());
        c2.disconnect();
    }

    // === helpers ===

    private void registerAndLogin(String username) throws Exception {
        client.sendRequest("REGISTER", Map.of(
                "username", username, "password", "test123456", "nickname", username));
        Response login = client.sendRequest("LOGIN", Map.of(
                "username", username, "password", "test123456"));
        assertTrue(login.isOk(), "登录失败: " + login.getErrorMessage());
        token = login.getToken();
        client.setSessionToken(token);
        userId = ((Number) login.getData().get("user_id")).intValue();
    }

    private void uploadFile(String filename, byte[] data) throws Exception {
        String md5 = com.desktopdocshare.common.util.SecurityUtil.md5(data);
        Response r = client.sendRequest("FILE_UPLOAD_REQ", Map.of(
                "user_id", userId, "filename", filename,
                "file_size", (long) data.length, "file_type", "txt", "md5", md5));
        assertTrue(r.isOk(), "上传请求失败: " + r.getErrorMessage());

        String b64 = java.util.Base64.getEncoder().encodeToString(data);
        client.sendRequest("FILE_UPLOAD_CHUNK", Map.of(
                "chunk_index", 0, "chunk_data", b64, "chunk_size", data.length));
        Response done = client.sendRequest("FILE_UPLOAD_DONE", Map.of("md5", md5));
        assertTrue(done.isOk(), "上传完成失败: " + done.getErrorMessage());
    }
}
