package com.desktopdocshare.server.dao;

import com.desktopdocshare.common.model.ShareRecord;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 分享记录 DAO — extends BaseDao<ShareRecord>
 */
public class ShareDao extends BaseDao<ShareRecord> {

    public ShareDao(Connection conn) {
        super(conn);
    }

    @Override
    protected String tableName() {
        return "file_share";
    }

    @Override
    protected ShareRecord rowToEntity(ResultSet rs) throws SQLException {
        ShareRecord sr = new ShareRecord();
        sr.setId(rs.getInt("id"));
        sr.setFileId(rs.getInt("file_id"));
        sr.setFromUid(rs.getInt("from_uid"));
        int toUid = rs.getInt("to_uid");
        sr.setToUid(rs.wasNull() ? null : toUid);
        sr.setPermission(rs.getInt("permission"));
        sr.setShareLink(rs.getString("share_link"));
        sr.setExpireTime(rs.getString("expire_time"));
        sr.setCreatedAt(rs.getString("created_at"));
        return sr;
    }

    // ==================== 插入 ====================

    public int insert(ShareRecord record) throws SQLException {
        String sql = "INSERT INTO file_share (file_id, from_uid, to_uid, permission) VALUES (?, ?, ?, ?)";
        return this.insert(sql,
                record.getFileId(),
                record.getFromUid(),
                record.getToUid(),
                record.getPermission()
        );
    }

    // ==================== 查询 ====================

    /** 查询"我分享的"记录（带文件名和接收者用户名） */
    public List<ShareRecord> findByFromUser(int userId) throws SQLException {
        String sql = """
            SELECT fs.*, fi.filename, u.username as to_username
            FROM file_share fs
            JOIN file_info fi ON fs.file_id = fi.id
            LEFT JOIN user u ON fs.to_uid = u.id
            WHERE fs.from_uid = ?
            ORDER BY fs.id DESC
            """;
        return queryWithJoin(sql, userId);
    }

    /** 查询"分享给我的"记录（带文件名和分享者用户名） */
    public List<ShareRecord> findByToUser(int userId) throws SQLException {
        String sql = """
            SELECT fs.*, fi.filename, u.username as from_username
            FROM file_share fs
            JOIN file_info fi ON fs.file_id = fi.id
            JOIN user u ON fs.from_uid = u.id
            WHERE fs.to_uid = ?
            ORDER BY fs.id DESC
            """;
        return queryWithJoin(sql, userId);
    }

    /** 查询某个文件的分享记录 */
    public ShareRecord findByFileAndUser(int fileId, int toUid) throws SQLException {
        return this.findOneBy("file_id = ? AND to_uid = ?", fileId, toUid);
    }

    /** 撤销分享 */
    public int revoke(int shareId) throws SQLException {
        return this.deleteById(shareId);
    }

    /** 检查用户对文件的访问权限（≥1 即可读，≥2 可下载） */
    public int getPermission(int userId, int fileId) throws SQLException {
        String sql = "SELECT permission FROM file_share WHERE file_id = ? AND to_uid = ? LIMIT 1";
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setInt(1, fileId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("permission");
            }
        }
        return -1; // 无权限
    }

    // ==================== helper ====================

    private List<ShareRecord> queryWithJoin(String sql, int param) throws SQLException {
        List<ShareRecord> list = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setInt(1, param);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ShareRecord sr = this.rowToEntity(rs);
                    try { sr.setFilename(rs.getString("filename")); } catch (Exception e) { /* ignore */ }
                    try { sr.setFromUsername(rs.getString("from_username")); } catch (Exception e) { /* ignore */ }
                    try { sr.setToUsername(rs.getString("to_username")); } catch (Exception e) { /* ignore */ }
                    list.add(sr);
                }
            }
        }
        return list;
    }
}
