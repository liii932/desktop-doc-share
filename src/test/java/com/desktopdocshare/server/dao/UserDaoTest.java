package com.desktopdocshare.server.dao;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.*;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserDao 单元测试 — 使用内存 SQLite
 */
class UserDaoTest {

    private Connection conn;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        // 执行建表脚本
        executeSchema(conn);
        userDao = new UserDao(conn);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) {
            conn.close();
        }
    }

    // ============ 测试用例 ============

    @Test
    @DisplayName("插入用户 → 按 ID 查询")
    void insertAndFindById() throws Exception {
        int id = insertTestUser("zhangsan", "hash123", "salt123");
        assertTrue(id > 0);

        var user = userDao.findById(id);
        assertNotNull(user);
        assertEquals("zhangsan", user.getUsername());
        assertEquals("hash123", user.getPasswordHash());
    }

    @Test
    @DisplayName("按用户名查询")
    void findByUsername() throws Exception {
        insertTestUser("lisi", "hash456", "salt456");

        var user = userDao.findByUsername("lisi");
        assertNotNull(user);
        assertEquals("lisi", user.getUsername());
    }

    @Test
    @DisplayName("查询不存在的用户 → null")
    void findByUsernameNotFound() throws Exception {
        var user = userDao.findByUsername("nobody");
        assertNull(user);
    }

    @Test
    @DisplayName("查询全部用户")
    void findAll() throws Exception {
        insertTestUser("user1", "h1", "s1");
        insertTestUser("user2", "h2", "s2");
        insertTestUser("user3", "h3", "s3");

        List<?> users = userDao.findAll();
        assertEquals(3, users.size());
    }

    @Test
    @DisplayName("删除用户")
    void deleteById() throws Exception {
        int id = insertTestUser("to_delete", "h", "s");
        assertNotNull(userDao.findById(id));

        userDao.deleteById(id);
        assertNull(userDao.findById(id));
    }

    @Test
    @DisplayName("更新在线状态")
    void updateStatus() throws Exception {
        int id = insertTestUser("user", "h", "s");
        assertEquals(0, userDao.findById(id).getStatus()); // 默认离线

        userDao.updateStatus(id, 1);
        assertEquals(1, userDao.findById(id).getStatus());
    }

    @Test
    @DisplayName("插入重复用户名 → SQLException")
    void insertDuplicateUsername() {
        assertDoesNotThrow(() -> insertTestUser("dup", "h1", "s1"));
        assertThrows(Exception.class, () -> insertTestUser("dup", "h2", "s2"));
    }

    // ============ 辅助方法 ============

    private int insertTestUser(String username, String passwordHash, String salt) throws Exception {
        var user = new com.desktopdocshare.common.model.User(username, passwordHash, salt, username + "_nick");
        return userDao.insert(user);
    }

    private void executeSchema(Connection conn) throws Exception {
        com.desktopdocshare.TestSchemaRunner.execute(conn);
    }
}
