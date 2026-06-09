package com.desktopdocshare.server.service;

import com.desktopdocshare.server.dao.UserDao;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserService 单元测试 — 使用内存 SQLite
 */
class UserServiceTest {

    private Connection conn;
    private IUserService userService;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        executeSchema(conn);
        userService = new UserServiceImpl(new UserDao(conn));
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) {
            conn.close();
        }
    }

    @Test
    @DisplayName("注册成功 → 可登录")
    void registerThenLogin() throws Exception {
        int id = userService.register("testuser", "pass123456", "Test Nick");
        assertTrue(id > 0);

        var user = userService.login("testuser", "pass123456");
        assertNotNull(user);
        assertEquals("testuser", user.getUsername());
        assertEquals("Test Nick", user.getNickname());
    }

    @Test
    @DisplayName("注册重复用户名 → 抛出异常")
    void registerDuplicateThrows() throws Exception {
        userService.register("dup", "pass123456", "Dup1");
        assertThrows(IllegalArgumentException.class,
                () -> userService.register("dup", "diffpass", "Dup2"));
    }

    @Test
    @DisplayName("注册空用户名 → 抛出异常")
    void registerEmptyUsernameThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> userService.register("", "pass123456", "Nick"));
    }

    @Test
    @DisplayName("密码少于6位 → 抛出异常")
    void registerShortPasswordThrows() {
        assertThrows(IllegalArgumentException.class,
                () -> userService.register("user", "12345", "Nick"));
    }

    @Test
    @DisplayName("登录错误密码 → null")
    void loginWrongPassword() throws Exception {
        userService.register("user", "correct123", "Nick");
        var result = userService.login("user", "wrongpass");
        assertNull(result);
    }

    @Test
    @DisplayName("登录不存在的用户 → null")
    void loginNonexistentUser() throws Exception {
        var result = userService.login("nobody", "anypass");
        assertNull(result);
    }

    @Test
    @DisplayName("更新状态")
    void updateStatus() throws Exception {
        int id = userService.register("user", "pass123456", "Nick");
        userService.updateStatus(id, 1);
        var user = userService.findById(id);
        assertEquals(1, user.getStatus());
    }

    // ============ 辅助方法 ============

    private void executeSchema(Connection conn) throws Exception {
        com.desktopdocshare.TestSchemaRunner.execute(conn);
    }
}
