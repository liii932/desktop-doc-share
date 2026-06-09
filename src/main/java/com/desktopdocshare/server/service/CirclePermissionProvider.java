package com.desktopdocshare.server.service;

import com.desktopdocshare.common.protocol.IPermissionProvider;
import com.desktopdocshare.server.dao.CircleDao;
import com.desktopdocshare.server.dao.FileDao;
import com.desktopdocshare.server.dao.ShareDao;

import java.sql.Connection;
import java.util.List;

/**
 * 圈子权限判定 — implements IPermissionProvider（implements 场景⑧）
 *
 * 在默认权限判定基础上，叠加圈子安全级别。
 * 用户如果属于某个圈子且该圈子有访问文件权限，则按圈子安全级别降级判定。
 */
public class CirclePermissionProvider implements IPermissionProvider {

    private final FileDao fileDao;
    private final ShareDao shareDao;
    private final CircleDao circleDao;

    public CirclePermissionProvider(Connection conn) {
        this.fileDao = new FileDao(conn);
        this.shareDao = new ShareDao(conn);
        this.circleDao = new CircleDao(conn);
    }

    @Override
    public boolean canRead(int userId, int fileId) {
        try {
            // owner 有全部权限
            var file = this.fileDao.findById(fileId);
            if (file != null && file.getOwnerId() == userId) return true;

            // 个人分享权限
            int perm = this.shareDao.getPermission(userId, fileId);
            if (perm >= 1) return true;

            // 圈子权限：用户所属任何圈子中有该文件即可
            List<Integer> circles = this.circleDao.circlesOf(userId);
            for (int cid : circles) {
                List<Integer> circleFiles = this.circleDao.getCircleFiles(cid);
                if (circleFiles.contains(fileId)) return true;
            }
            return false;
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
            if (perm >= 2) return true;

            // 圈子权限 + 安全级别 ≥ 2
            List<Integer> circles = this.circleDao.circlesOf(userId);
            for (int cid : circles) {
                int level = this.circleDao.getSecurityLevel(cid);
                if (level >= 2) {
                    List<Integer> circleFiles = this.circleDao.getCircleFiles(cid);
                    if (circleFiles.contains(fileId)) return true;
                }
            }
            return false;
        } catch (Exception e) {
            return false;
        }
    }
}
