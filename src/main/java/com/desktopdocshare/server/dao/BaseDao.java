package com.desktopdocshare.server.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * 泛型 DAO 基类 — extends 场景①
 *
 * 封装 SQLite JDBC 通用 CRUD 操作，子类通过泛型继承获得增删改查能力。
 * 子类可覆盖 #rowToEntity() / #entityToParams() 来定义映射逻辑，
 * 也可直接使用基类提供的方法。
 *
 * @param <T> 实体类型
 */
public abstract class BaseDao<T> {

    /** SQLite 单写锁，所有写操作串行化 */
    protected static final Object WRITE_LOCK = new Object();

    protected final Connection conn;

    protected BaseDao(Connection conn) {
        this.conn = conn;
    }

    // ==================== 子类实现 ====================

    /** 将 ResultSet 当前行映射为实体 */
    protected abstract T rowToEntity(ResultSet rs) throws SQLException;

    /** 获取表名 */
    protected abstract String tableName();

    // ==================== 通用 CRUD ====================

    /** 按 ID 查询 */
    public T findById(int id) throws SQLException {
        String sql = "SELECT * FROM " + this.tableName() + " WHERE id = ?";
        try (PreparedStatement ps = this.conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return this.rowToEntity(rs);
                }
            }
        }
        return null;
    }

    /** 查询全部 */
    public List<T> findAll() throws SQLException {
        List<T> list = new ArrayList<>();
        String sql = "SELECT * FROM " + this.tableName() + " ORDER BY id DESC";
        try (Statement stmt = this.conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(this.rowToEntity(rs));
            }
        }
        return list;
    }

    /** 按条件查询 */
    public List<T> findAllBy(String whereClause, Object... params) throws SQLException {
        List<T> list = new ArrayList<>();
        String sql = "SELECT * FROM " + this.tableName() + " WHERE " + whereClause + " ORDER BY id DESC";
        try (PreparedStatement ps = this.conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(this.rowToEntity(rs));
                }
            }
        }
        return list;
    }

    /** 按条件查询单个 */
    public T findOneBy(String whereClause, Object... params) throws SQLException {
        String sql = "SELECT * FROM " + this.tableName() + " WHERE " + whereClause + " LIMIT 1";
        try (PreparedStatement ps = this.conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return this.rowToEntity(rs);
                }
            }
        }
        return null;
    }

    // ==================== 通用 INSERT / UPDATE / DELETE ====================

    /**
     * 执行 INSERT，返回自增主键。
     * 子类覆盖 #insertParams() 提供参数。
     */
    protected int insert(String sql, Object... params) throws SQLException {
        synchronized (WRITE_LOCK) {
            try (PreparedStatement ps = this.conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                ps.executeUpdate();
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
        }
        throw new SQLException("Insert failed, no generated key returned");
    }

    /** 执行 UPDATE / DELETE */
    protected int update(String sql, Object... params) throws SQLException {
        synchronized (WRITE_LOCK) {
            try (PreparedStatement ps = this.conn.prepareStatement(sql)) {
                for (int i = 0; i < params.length; i++) {
                    ps.setObject(i + 1, params[i]);
                }
                return ps.executeUpdate();
            }
        }
    }

    /** 按 ID 删除 */
    public int deleteById(int id) throws SQLException {
        return this.update("DELETE FROM " + this.tableName() + " WHERE id = ?", id);
    }

    /** 行数 */
    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + this.tableName();
        try (Statement stmt = this.conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        }
        return 0;
    }

    /** 获取连接（供子类复杂查询使用） */
    protected Connection connection() {
        return this.conn;
    }
}
