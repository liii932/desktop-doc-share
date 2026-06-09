package com.desktopdocshare.server.service;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import com.desktopdocshare.server.dao.FileDao;
import com.desktopdocshare.server.dao.UserDao;
import java.io.*;
import java.net.URL;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.stream.Collectors;

class FileServiceTest {

    private Connection conn;
    private IFileService fileService;
    private File tempDir;

    @BeforeEach
    void setUp() throws Exception {
        conn = DriverManager.getConnection("jdbc:sqlite::memory:");
        executeSchema(conn);

        var userDao = new UserDao(conn);
        userDao.insert(new com.desktopdocshare.common.model.User("u", "h", "s", "n"));

        tempDir = new File("target/test-files-" + System.currentTimeMillis());
        tempDir.mkdirs();

        fileService = new FileServiceImpl(new FileDao(conn), tempDir.getAbsolutePath());
    }

    @AfterEach
    void tearDown() throws Exception {
        if (conn != null && !conn.isClosed()) conn.close();
        if (tempDir != null) deleteDir(tempDir);
    }

    @Test
    @DisplayName("上传准备成功 → 返回 fileId")
    void prepareUpload() throws Exception {
        var info = fileService.prepareUpload(1, "test.dat", 10240, "dat", "abc_md5");
        assertNotNull(info);
        assertTrue(info.getId() > 0);
        assertEquals("test.dat", info.getFilename());
    }

    @Test
    @DisplayName("文件列表（无分享 → 仅自己的）")
    void listOwnFiles() throws Exception {
        fileService.prepareUpload(1, "a.dat", 100, "dat", "ma");
        fileService.prepareUpload(1, "b.dat", 200, "dat", "mb");

        var list = fileService.listFiles(1);
        assertEquals(2, list.size());
    }

    @Test
    @DisplayName("删除自己的文件")
    void deleteOwnFile() throws Exception {
        var info = fileService.prepareUpload(1, "del.dat", 512, "dat", "xx");
        fileService.deleteFile(1, info.getId());
        assertNull(new FileDao(conn).findById(info.getId()));
    }

    @Test
    @DisplayName("删除他人文件 → IllegalArgumentException")
    void deleteOtherFileThrows() throws Exception {
        var info = fileService.prepareUpload(1, "keep.dat", 256, "dat", "yy");
        assertThrows(IllegalArgumentException.class,
                () -> fileService.deleteFile(2, info.getId()));
    }

    @Test
    @DisplayName("下载准备：文件存在 → 返回信息")
    void prepareDownload() throws Exception {
        var info = fileService.prepareUpload(1, "dl.dat", 2048, "dat", "md5_dl");
        var dl = fileService.prepareDownload(1, info.getId());
        assertEquals("dl.dat", dl.getFilename());
    }

    @Test
    @DisplayName("下载准备：文件不存在 → IllegalArgumentException")
    void prepareDownloadNotFound() {
        assertThrows(IllegalArgumentException.class,
                () -> fileService.prepareDownload(1, 9999));
    }

    // ============ helpers ============

    private void executeSchema(Connection conn) throws Exception {
        com.desktopdocshare.TestSchemaRunner.execute(conn);
    }

    private void deleteDir(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) f.delete();
        }
        dir.delete();
    }
}
