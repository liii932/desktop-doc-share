package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.FileInfo;
import com.desktopdocshare.common.util.FileUtil;
import com.desktopdocshare.common.util.SecurityUtil;
import com.desktopdocshare.server.dao.FileDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 文件服务实现 — implements IFileService
 */
public class FileServiceImpl implements IFileService {
    private static final Logger log = LoggerFactory.getLogger(FileServiceImpl.class);

    private final FileDao fileDao;
    private final String baseDir;

    /** 活跃的传输令牌 → 传输上下文 (fileId, 总块数, 大小) */
    private final ConcurrentHashMap<String, TransferContext> activeTransfers = new ConcurrentHashMap<>();

    public FileServiceImpl(FileDao fileDao, String baseDir) {
        this.fileDao = fileDao;
        this.baseDir = baseDir;
    }

    // ==================== 上传 ====================

    @Override
    public FileInfo prepareUpload(int ownerId, String filename, long fileSize, String fileType, String md5) throws Exception {
        // 创建存储目录
        File ownerDir = new File(this.baseDir + File.separator + ownerId);
        FileUtil.ensureDir(ownerDir);

        // 构造存储路径
        String storePath = FileUtil.storePath(this.baseDir, ownerId, filename);

        // 创建临时文件
        File tempFile = new File(storePath + ".tmp");
        tempFile.createNewFile();

        // 插入数据库记录
        FileInfo info = new FileInfo(ownerId, filename, fileSize, fileType, storePath, md5);
        int fileId = this.fileDao.insert(info);
        info.setId(fileId);

        // 创建传输上下文
        int totalChunks = (int) Math.ceil((double) fileSize / FileUtil.CHUNK_SIZE);
        String token = SecurityUtil.generateToken();
        this.activeTransfers.put(token, new TransferContext(fileId, totalChunks, fileSize, storePath));

        log.info("Upload prepared: fileId={}, chunks={}, token={}", fileId, totalChunks, token.substring(0, 8));
        return info;
    }

    /** 获取传输上下文 */
    public TransferContext getTransfer(String token) {
        return this.activeTransfers.get(token);
    }

    /** 完成上传：校验 MD5 */
    public boolean finishUpload(String token, String clientMd5) throws Exception {
        TransferContext ctx = this.activeTransfers.remove(token);
        if (ctx == null) throw new IllegalArgumentException("无效的传输令牌");

        File file = new File(ctx.storePath);
        String serverMd5 = FileUtil.md5File(file);

        if (clientMd5.equalsIgnoreCase(serverMd5)) {
            // 更名：移除 .tmp
            File tmpFile = new File(ctx.storePath + ".tmp");
            if (tmpFile.exists()) tmpFile.delete();
            log.info("Upload verified: fileId={}, md5={}", ctx.fileId, serverMd5);
            return true;
        } else {
            // 校验失败，删除
            file.delete();
            this.fileDao.deleteById(ctx.fileId);
            log.warn("Upload MD5 mismatch: fileId={}, client={}, server={}", ctx.fileId, clientMd5, serverMd5);
            return false;
        }
    }

    // ==================== 下载 ====================

    @Override
    public FileInfo prepareDownload(int userId, int fileId) throws Exception {
        FileInfo info = this.fileDao.findById(fileId);
        if (info == null) throw new IllegalArgumentException("文件不存在");
        // 权限检查由 Handler 层完成（调用 IPermissionProvider）
        return info;
    }

    // ==================== 列表 ====================

    @Override
    public List<FileInfo> listFiles(int userId) throws Exception {
        return this.fileDao.findAccessible(userId);
    }

    // ==================== 删除 ====================

    @Override
    public void deleteFile(int userId, int fileId) throws Exception {
        FileInfo info = this.fileDao.findById(fileId);
        if (info == null) throw new IllegalArgumentException("文件不存在");
        if (info.getOwnerId() != userId) throw new IllegalArgumentException("无权删除他人文件");

        // 删除物理文件
        File file = new File(info.getStorePath());
        if (file.exists()) file.delete();

        // 删除数据库记录
        this.fileDao.deleteById(fileId);
        log.info("File deleted: id={}, path={}", fileId, info.getStorePath());
    }

    @Override
    public String getStorePath(int fileId) throws Exception {
        FileInfo info = this.fileDao.findById(fileId);
        return info != null ? info.getStorePath() : null;
    }

    // ==================== 内部类型 ====================

    /** 传输上下文 */
    public static class TransferContext {
        public final int fileId;
        public final int totalChunks;
        public final long fileSize;
        public final String storePath;

        TransferContext(int fileId, int totalChunks, long fileSize, String storePath) {
            this.fileId = fileId;
            this.totalChunks = totalChunks;
            this.fileSize = fileSize;
            this.storePath = storePath;
        }
    }
}
