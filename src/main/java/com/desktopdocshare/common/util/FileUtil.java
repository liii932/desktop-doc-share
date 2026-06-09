package com.desktopdocshare.common.util;

import java.io.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * 文件工具类 — 分块读取/重组、路径处理
 */
public class FileUtil {

    /** 文件分块大小：64KB */
    public static final int CHUNK_SIZE = 64 * 1024;

    private FileUtil() {}

    // ==================== 分块读取 ====================

    /** 从文件中读取指定块（0-based 索引） */
    public static byte[] readChunk(File file, int chunkIndex) throws IOException {
        long offset = (long) chunkIndex * CHUNK_SIZE;
        if (offset >= file.length()) {
            return new byte[0];
        }
        int size = (int) Math.min(CHUNK_SIZE, file.length() - offset);

        byte[] buffer = new byte[size];
        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(offset);
            raf.readFully(buffer);
        }
        return buffer;
    }

    /** 获取文件总块数 */
    public static int totalChunks(File file) {
        return (int) Math.ceil((double) file.length() / CHUNK_SIZE);
    }

    // ==================== 文件重组 ====================

    /** 将分块写入目标文件（续写模式） */
    public static void writeChunk(File file, int chunkIndex, byte[] data) throws IOException {
        long offset = (long) chunkIndex * CHUNK_SIZE;
        try (RandomAccessFile raf = new RandomAccessFile(file, "rw")) {
            raf.seek(offset);
            raf.write(data);
        }
    }

    // ==================== 文件 MD5 ====================

    /** 计算整个文件的 MD5 */
    public static String md5File(File file) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            try (FileInputStream fis = new FileInputStream(file)) {
                byte[] buf = new byte[8192];
                int read;
                while ((read = fis.read(buf)) != -1) {
                    md.update(buf, 0, read);
                }
            }
            return bytesToHex(md.digest());
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 not available", e);
        }
    }

    // ==================== 文件路径辅助 ====================

    /** 创建目录（不存在则创建） */
    public static void ensureDir(File dir) throws IOException {
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IOException("Failed to create directory: " + dir.getAbsolutePath());
        }
    }

    /** 从全路径中提取文件扩展名 */
    public static String extension(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot > 0 ? filename.substring(dot + 1).toLowerCase() : "";
    }

    /** 构造服务器端文件存储路径：baseDir/ownerId/timestamp_filename */
    public static String storePath(String baseDir, int ownerId, String originalFilename) {
        String safeName = System.currentTimeMillis() + "_" + new File(originalFilename).getName();
        return baseDir + File.separator + ownerId + File.separator + safeName;
    }

    /** 格式化文件大小（人类可读） */
    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
    }

    // ==================== 内部工具 ====================

    private static final char[] HEX = "0123456789abcdef".toCharArray();

    private static String bytesToHex(byte[] bytes) {
        char[] hex = new char[bytes.length * 2];
        for (int i = 0; i < bytes.length; i++) {
            int v = bytes[i] & 0xFF;
            hex[i * 2] = HEX[v >>> 4];
            hex[i * 2 + 1] = HEX[v & 0x0F];
        }
        return new String(hex);
    }
}
