package com.desktopdocshare.server.dao;

import com.desktopdocshare.common.model.FileInfo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 文件 DAO — extends BaseDao<FileInfo>
 */
public class FileDao extends BaseDao<FileInfo> {

    public FileDao(Connection conn) {
        super(conn);
    }

    @Override
    protected String tableName() {
        return "file_info";
    }

    @Override
    protected FileInfo rowToEntity(ResultSet rs) throws SQLException {
        FileInfo f = new FileInfo();
        f.setId(rs.getInt("id"));
        f.setOwnerId(rs.getInt("owner_id"));
        f.setFilename(rs.getString("filename"));
        f.setFileSize(rs.getLong("file_size"));
        f.setFileType(rs.getString("file_type"));
        f.setStorePath(rs.getString("store_path"));
        f.setMd5(rs.getString("md5"));
        f.setCreatedAt(rs.getString("created_at"));
        return f;
    }

    // ==================== 插入 ====================

    /** 插入文件记录，返回自增 ID */
    public int insert(FileInfo file) throws SQLException {
        String sql = "INSERT INTO file_info (owner_id, filename, file_size, file_type, store_path, md5) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        return this.insert(sql,
                file.getOwnerId(),
                file.getFilename(),
                file.getFileSize(),
                file.getFileType(),
                file.getStorePath(),
                file.getMd5()
        );
    }

    // ==================== 查询 ====================

    /** 按 owner 查询文件列表 */
    public List<FileInfo> findByOwner(int ownerId) throws SQLException {
        return this.findAllBy("owner_id = ?", ownerId);
    }

    /** 查询用户可访问的所有文件（自己的 + 分享给他的） */
    public List<FileInfo> findAccessible(int userId) throws SQLException {
        String sql = """
            SELECT DISTINCT fi.* FROM file_info fi
            LEFT JOIN file_share fs ON fi.id = fs.file_id
            WHERE fi.owner_id = ?
               OR (fs.to_uid = ? AND fs.permission >= 1)
            ORDER BY fi.id DESC
            """;
        List<FileInfo> list = new ArrayList<>();
        try (PreparedStatement ps = this.connection().prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(this.rowToEntity(rs));
                }
            }
        }
        return list;
    }
}
