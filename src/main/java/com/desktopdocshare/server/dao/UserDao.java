package com.desktopdocshare.server.dao;

import com.desktopdocshare.common.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 用户 DAO — extends BaseDao<User>
 */
public class UserDao extends BaseDao<User> {

    public UserDao(Connection conn) {
        super(conn);
    }

    @Override
    protected String tableName() {
        return "user";
    }

    @Override
    protected User rowToEntity(ResultSet rs) throws SQLException {
        User u = new User();
        u.setId(rs.getInt("id"));
        u.setUsername(rs.getString("username"));
        u.setPasswordHash(rs.getString("password_hash"));
        u.setSalt(rs.getString("salt"));
        u.setNickname(rs.getString("nickname"));
        u.setAvatarPath(rs.getString("avatar_path"));
        u.setStatus(rs.getInt("status"));
        u.setCreatedAt(rs.getString("created_at"));
        return u;
    }

    // ==================== 扩展查询 ====================

    /** 按用户名查询 */
    public User findByUsername(String username) throws SQLException {
        return this.findOneBy("username = ?", username);
    }

    /** 按在线状态查询 */
    public java.util.List<User> findByStatus(int status) throws SQLException {
        return this.findAllBy("status = ?", status);
    }

    // ==================== 插入 ====================

    /** 插入新用户，返回自增 ID */
    public int insert(User user) throws SQLException {
        String sql = "INSERT INTO user (username, password_hash, salt, nickname, avatar_path, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        return this.insert(sql,
                user.getUsername(),
                user.getPasswordHash(),
                user.getSalt(),
                user.getNickname(),
                user.getAvatarPath(),
                0  // 默认离线
        );
    }

    // ==================== 更新 ====================

    /** 更新在线状态 */
    public int updateStatus(int userId, int status) throws SQLException {
        return this.update("UPDATE user SET status = ? WHERE id = ?", status, userId);
    }

    /** 更新昵称和头像 */
    public int updateProfile(int userId, String nickname, String avatarPath) throws SQLException {
        return this.update("UPDATE user SET nickname = ?, avatar_path = ? WHERE id = ?",
                nickname, avatarPath, userId);
    }
}
