package com.desktopdocshare.server.dao;

import com.desktopdocshare.common.model.Message;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 聊天消息 DAO — extends BaseDao<Message>
 */
public class ChatDao extends BaseDao<Message> {

    public ChatDao(Connection conn) {
        super(conn);
    }

    @Override
    protected String tableName() {
        return "chat_message";
    }

    @Override
    protected Message rowToEntity(ResultSet rs) throws SQLException {
        Message msg = new Message();
        msg.setId(rs.getInt("id"));
        msg.setFromUid(rs.getInt("from_uid"));
        msg.setToUid(rs.getInt("to_uid"));
        msg.setCircleId(rs.getInt("circle_id"));
        msg.setContent(rs.getString("content"));
        msg.setMsgType(rs.getInt("msg_type"));
        msg.setIsRead(rs.getInt("is_read"));
        msg.setCreatedAt(rs.getString("created_at"));
        return msg;
    }

    // ==================== 插入 ====================

    public int insert(Message msg) throws SQLException {
        String sql = "INSERT INTO chat_message (from_uid, to_uid, circle_id, content, msg_type) VALUES (?, ?, ?, ?, ?)";
        return this.insert(sql, msg.getFromUid(), msg.getToUid(), msg.getCircleId(), msg.getContent(), msg.getMsgType());
    }

    // ==================== 查询 ====================

    /** 两人之间的历史消息（分页，按时间升序） */
    public List<Message> findPrivateHistory(int uid1, int uid2, int limit, int offset) throws SQLException {
        String sql = """
            SELECT m.*, u1.username as from_username, u2.username as to_username
            FROM chat_message m
            JOIN user u1 ON m.from_uid = u1.id
            LEFT JOIN user u2 ON m.to_uid = u2.id
            WHERE (m.from_uid = ? AND m.to_uid = ?)
               OR (m.from_uid = ? AND m.to_uid = ?)
            ORDER BY m.created_at DESC
            LIMIT ? OFFSET ?
            """;
        return queryWithJoin(sql, uid1, uid2, uid2, uid1, limit, offset);
    }

    /** 未读消息 */
    public List<Message> findUnread(int toUid) throws SQLException {
        String sql = """
            SELECT m.*, u.username as from_username
            FROM chat_message m JOIN user u ON m.from_uid = u.id
            WHERE m.to_uid = ? AND m.is_read = 0 AND m.circle_id = 0
            ORDER BY m.created_at ASC
            """;
        return queryWithJoin(sql, toUid);
    }

    /** 标记已读 */
    public void markRead(int toUid, int fromUid) throws SQLException {
        String sql = "UPDATE chat_message SET is_read = 1 WHERE to_uid = ? AND from_uid = ? AND is_read = 0";
        synchronized (WRITE_LOCK) {
            try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
                ps.setInt(1, toUid);
                ps.setInt(2, fromUid);
                ps.executeUpdate();
            }
        }
    }

    // ==================== helper ====================

    private List<Message> queryWithJoin(String sql, Object... params) throws SQLException {
        List<Message> list = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) ps.setObject(i + 1, params[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Message msg = this.rowToEntity(rs);
                    try { msg.setFromUsername(rs.getString("from_username")); } catch (Exception ignored) {}
                    try { msg.setToUsername(rs.getString("to_username")); } catch (Exception ignored) {}
                    list.add(msg);
                }
            }
        }
        return list;
    }
}
