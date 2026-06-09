package com.desktopdocshare.server.service;

import com.desktopdocshare.common.protocol.IPermissionProvider;
import com.desktopdocshare.server.dao.FileDao;
import com.desktopdocshare.server.dao.ShareDao;

import java.sql.Connection;

/**
 * 默认权限判定 — implements IPermissionProvider
 *
 * 规则：文件 owner 有全部权限；分享记录中 permission≥1 可读，≥2 可下载。
 */
public class DefaultPermissionProvider implements IPermissionProvider {

    private final FileDao fileDao;
    private final ShareDao shareDao;

    public DefaultPermissionProvider(Connection conn) {
        this.fileDao = new FileDao(conn);
        this.shareDao = new ShareDao(conn);
    }

    public DefaultPermissionProvider(FileDao fileDao, ShareDao shareDao) {
        this.fileDao = fileDao;
        this.shareDao = shareDao;
    }

    @Override
    public boolean canRead(int userId, int fileId) {
        try {
            // owner 有全部权限
            var file = this.fileDao.findById(fileId);
            if (file != null && file.getOwnerId() == userId) return true;

            // 检查分享权限
            int perm = this.shareDao.getPermission(userId, fileId);
            return perm >= 1;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public boolean canDownload(int userId, int fileId) {
        try {
            var file = this.fileDao.findById(fileId);
            if (file != null && file.getOwnerId() == userId) return true;

            int perm = this.shareDao.getPermission(userId, fileId);
            return perm >= 2;
        } catch (Exception e) {
            return false;
        }
    }
}
