package com.desktopdocshare.server.dao;

import org.junit.jupiter.api.*;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * FileDao 单元测试
 */
class FileDaoTest {

    private Connection conn;
    private FileDao fileDao;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        executeSchema(conn);
        fileDao = new FileDao(conn);
        userDao = new UserDao(conn);

        // 插入测试用户
        var user = new com.desktopdocshare.common.model.User("test", "hash", "salt", "Test");
        userDao.insert(user);
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) conn.close();
    }

    @Test
    @DisplayName("插入文件 → 按ID查询")
    void insertAndFindById() throws Exception {
        var file = createFileInfo(1, "test.txt", 1024, "txt", "/data/test.txt", "abc123");
        int id = fileDao.insert(file);
        assertTrue(id > 0);

        var found = fileDao.findById(id);
        assertNotNull(found);
        assertEquals("test.txt", found.getFilename());
        assertEquals(1024L, found.getFileSize());
    }

    @Test
    @DisplayName("按 owner 查询")
    void findByOwner() throws Exception {
        fileDao.insert(createFileInfo(1, "file1.txt", 100, "txt", "/p1", "md5_1"));
        fileDao.insert(createFileInfo(1, "file2.txt", 200, "txt", "/p2", "md5_2"));

        List<com.desktopdocshare.common.model.FileInfo> list = fileDao.findByOwner(1);
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("查询全部文件")
    void findAllFiles() throws Exception {
        fileDao.insert(createFileInfo(1, "a.txt", 512, "txt", "/pa", "ma"));
        fileDao.insert(createFileInfo(1, "b.txt", 256, "txt", "/pb", "mb"));

        assertEquals(2, fileDao.findAll().size());
    }

    @Test
    @DisplayName("删除文件")
    void deleteById() throws Exception {
        int id = fileDao.insert(createFileInfo(1, "del.txt", 0, "txt", "/d", "x"));
        fileDao.deleteById(id);
        assertNull(fileDao.findById(id));
    }

    // ============ helper ============

    private com.desktopdocshare.common.model.FileInfo createFileInfo(
            int ownerId, String name, long size, String type, String path, String md5) {
        return new com.desktopdocshare.common.model.FileInfo(ownerId, name, size, type, path, md5);
    }

    private void executeSchema(Connection conn) throws Exception {
        com.desktopdocshare.TestSchemaRunner.execute(conn);
    }
}
