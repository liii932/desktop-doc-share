package com.desktopdocshare.common.model;

import java.util.Objects;

/**
 * 文件信息实体 — 对应数据库 file_info 表
 */
public class FileInfo {
    private int id;
    private int ownerId;
    private String filename;
    private long fileSize;        // SQLite INTEGER → Java long
    private String fileType;
    private String storePath;     // 服务器端存储路径
    private String md5;
    private String createdAt;

    public FileInfo() {}

    public FileInfo(int ownerId, String filename, long fileSize, String fileType, String storePath, String md5) {
        this.ownerId = ownerId;
        this.filename = filename;
        this.fileSize = fileSize;
        this.fileType = fileType;
        this.storePath = storePath;
        this.md5 = md5;
    }

    // ---- getters / setters ----

    public int getId() {
        return this.id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getOwnerId() {
        return this.ownerId;
    }

    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public String getFilename() {
        return this.filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public long getFileSize() {
        return this.fileSize;
    }

    public void setFileSize(long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return this.fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getStorePath() {
        return this.storePath;
    }

    public void setStorePath(String storePath) {
        this.storePath = storePath;
    }

    public String getMd5() {
        return this.md5;
    }

    public void setMd5(String md5) {
        this.md5 = md5;
    }

    public String getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof FileInfo fileInfo)) return false;
        return this.id == fileInfo.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    @Override
    public String toString() {
        return "FileInfo{id=" + this.id + ", filename='" + this.filename + "', size=" + this.fileSize + "}";
    }
}
