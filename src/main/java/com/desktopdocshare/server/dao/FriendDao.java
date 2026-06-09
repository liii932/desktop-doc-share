package com.desktopdocshare.server.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 好友关系 DAO — 操作 friend_relation 表
 * 不继承 BaseDao（friend_relation 为关联表，无统一实体模型），
 * 但复用其辅助方法风格
 */
public class FriendDao {

    private final Connection conn;

    public FriendDao(Connection conn) {
        this.conn = conn;
    }

    /** 添加好友关系（双向：A加B = B也加A） */
    public void addFriend(int userId, int friendId, int securityLevel) throws SQLException {
        synchronized (BaseDao.WRITE_LOCK) {
            String sql = "INSERT OR IGNORE INTO friend_relation (user_id, friend_id, security_level) VALUES (?, ?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, friendId);
                ps.setInt(3, securityLevel);
                ps.executeUpdate();
            }
            // 双向插入
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, friendId);
                ps.setInt(2, userId);
                ps.setInt(3, securityLevel);
                ps.executeUpdate();
            }
        }
    }

    /** 删除好友关系（双向） */
    public void removeFriend(int userId, int friendId) throws SQLException {
        synchronized (BaseDao.WRITE_LOCK) {
            String sql = "DELETE FROM friend_relation WHERE user_id = ? AND friend_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, userId);
                ps.setInt(2, friendId);
                ps.executeUpdate();
            }
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, friendId);
                ps.setInt(2, userId);
                ps.executeUpdate();
            }
        }
    }

    /** 判断好友关系是否存在 */
    public boolean isFriend(int userId, int otherId) throws SQLException {
        String sql = "SELECT 1 FROM friend_relation WHERE user_id = ? AND friend_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, otherId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** 获取用户的所有好友 ID 列表 */
    public List<Integer> findFriendIds(int userId) throws SQLException {
        List<Integer> ids = new ArrayList<>();
        String sql = "SELECT friend_id FROM friend_relation WHERE user_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ids.add(rs.getInt("friend_id"));
                }
            }
        }
        return ids;
    }

    /** 获取好友的安全级别 */
    public int getSecurityLevel(int userId, int friendId) throws SQLException {
        String sql = "SELECT security_level FROM friend_relation WHERE user_id = ? AND friend_id = ?";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, friendId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt("security_level");
                }
            }
        }
        return 0; // 非好友
    }
}
