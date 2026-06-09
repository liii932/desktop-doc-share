package com.desktopdocshare.common.model;

import java.util.Objects;

/**
 * 分享记录实体 — 对应数据库 file_share 表
 */
public class ShareRecord {
    private int id;
    private int fileId;
    private int fromUid;
    private Integer toUid;       // NULL 表示陌生人链接分享
    private int permission;      // 1:只读 2:可下载
    private String shareLink;    // 分享链接（P2）
    private String expireTime;
    private String createdAt;

    // 关联字段（查询时填充，不直接入库）
    private String filename;     // 来自 file_info
    private String fromUsername; // 来自 user
    private String toUsername;   // 来自 user

    public ShareRecord() {}

    public ShareRecord(int fileId, int fromUid, Integer toUid, int permission) {
        this.fileId = fileId;
        this.fromUid = fromUid;
        this.toUid = toUid;
        this.permission = permission;
    }

    // ---- getters / setters ----

    public int getId() {
        return this.id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getFileId() {
        return this.fileId;
    }

    public void setFileId(int fileId) {
        this.fileId = fileId;
    }

    public int getFromUid() {
        return this.fromUid;
    }

    public void setFromUid(int fromUid) {
        this.fromUid = fromUid;
    }

    public Integer getToUid() {
        return this.toUid;
    }

    public void setToUid(Integer toUid) {
        this.toUid = toUid;
    }

    public int getPermission() {
        return this.permission;
    }

    public void setPermission(int permission) {
        this.permission = permission;
    }

    public String getShareLink() {
        return this.shareLink;
    }

    public void setShareLink(String shareLink) {
        this.shareLink = shareLink;
    }

    public String getExpireTime() {
        return this.expireTime;
    }

    public void setExpireTime(String expireTime) {
        this.expireTime = expireTime;
    }

    public String getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    // 关联字段

    public String getFilename() {
        return this.filename;
    }

    public void setFilename(String filename) {
        this.filename = filename;
    }

    public String getFromUsername() {
        return this.fromUsername;
    }

    public void setFromUsername(String fromUsername) {
        this.fromUsername = fromUsername;
    }

    public String getToUsername() {
        return this.toUsername;
    }

    public void setToUsername(String toUsername) {
        this.toUsername = toUsername;
    }

    /** 权限描述 */
    public String getPermissionDesc() {
        return switch (this.permission) {
            case 1 -> "只读";
            case 2 -> "可下载";
            default -> "未知";
        };
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof ShareRecord that)) return false;
        return this.id == that.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    @Override
    public String toString() {
        return "ShareRecord{id=" + this.id + ", file=" + this.filename + ", permission=" + this.getPermissionDesc() + "}";
    }
}
