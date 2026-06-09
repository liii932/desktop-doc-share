package com.desktopdocshare.server.dao;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 圈子 DAO — 操作 circle / circle_member / circle_file 三表
 * 圈子为关联对象，不使用 BaseDao<T> 继承，直接 JDBC 操作
 */
public class CircleDao {

    private final Connection conn;

    public CircleDao(Connection conn) {
        this.conn = conn;
    }

    // ==================== 圈子 CRUD ====================

    public int createCircle(String name, int ownerId, int securityLevel) throws SQLException {
        String sql = "INSERT INTO circle (name, owner_id, security_level) VALUES (?, ?, ?)";
        try (var ps = conn.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setInt(2, ownerId);
            ps.setInt(3, securityLevel);
            ps.executeUpdate();
            try (var rs = ps.getGeneratedKeys()) {
                if (rs.next()) return rs.getInt(1);
            }
        }
        throw new SQLException("Create circle failed");
    }

    public record CircleRow(int id, String name, int ownerId, int securityLevel, String createdAt) {}

    public List<CircleRow> findByOwner(int ownerId) throws SQLException {
        List<CircleRow> list = new ArrayList<>();
        String sql = "SELECT * FROM circle WHERE owner_id = ? ORDER BY id DESC";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, ownerId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(new CircleRow(rs.getInt("id"), rs.getString("name"),
                            rs.getInt("owner_id"), rs.getInt("security_level"), rs.getString("created_at")));
                }
            }
        }
        return list;
    }

    public void deleteCircle(int circleId, int ownerId) throws SQLException {
        synchronized (BaseDao.WRITE_LOCK) {
            // 级联删除成员和文件
            conn.prepareStatement("DELETE FROM circle_file WHERE circle_id = " + circleId).executeUpdate();
            conn.prepareStatement("DELETE FROM circle_member WHERE circle_id = " + circleId).executeUpdate();
            try (var ps = conn.prepareStatement("DELETE FROM circle WHERE id = ? AND owner_id = ?")) {
                ps.setInt(1, circleId);
                ps.setInt(2, ownerId);
                ps.executeUpdate();
            }
        }
    }

    // ==================== 成员 ====================

    public void addMember(int circleId, int userId, int role) throws SQLException {
        String sql = "INSERT OR IGNORE INTO circle_member (circle_id, user_id, role) VALUES (?, ?, ?)";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            ps.setInt(2, userId);
            ps.setInt(3, role);
            ps.executeUpdate();
        }
    }

    public void removeMember(int circleId, int userId) throws SQLException {
        String sql = "DELETE FROM circle_member WHERE circle_id = ? AND user_id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public List<Integer> getMemberIds(int circleId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT user_id FROM circle_member WHERE circle_id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("user_id"));
            }
        }
        return ids;
    }

    /** 用户所属圈子列表 */
    public List<Integer> circlesOf(int userId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT circle_id FROM circle_member WHERE user_id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("circle_id"));
            }
        }
        return ids;
    }

    // ==================== 圈子文件 ====================

    public void shareFile(int circleId, int fileId, int sharedBy) throws SQLException {
        String sql = "INSERT OR IGNORE INTO circle_file (circle_id, file_id, shared_by) VALUES (?, ?, ?)";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            ps.setInt(2, fileId);
            ps.setInt(3, sharedBy);
            ps.executeUpdate();
        }
    }

    public List<Integer> getCircleFiles(int circleId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT file_id FROM circle_file WHERE circle_id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            try (var rs = ps.executeQuery()) {
                while (rs.next()) ids.add(rs.getInt("file_id"));
            }
        }
        return ids;
    }

    /** 获取圈子安全级别 */
    public int getSecurityLevel(int circleId) throws SQLException {
        String sql = "SELECT security_level FROM circle WHERE id = ?";
        try (var ps = conn.prepareStatement(sql)) {
            ps.setInt(1, circleId);
            try (var rs = ps.executeQuery()) {
                if (rs.next()) return rs.getInt("security_level");
            }
        }
        return 0;
    }
}
