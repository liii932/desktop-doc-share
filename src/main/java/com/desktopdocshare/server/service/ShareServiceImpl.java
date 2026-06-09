package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.ShareRecord;
import com.desktopdocshare.server.dao.ShareDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 分享服务实现 — implements IShareService
 */
public class ShareServiceImpl implements IShareService {
    private static final Logger log = LoggerFactory.getLogger(ShareServiceImpl.class);

    private final ShareDao shareDao;

    public ShareServiceImpl(ShareDao shareDao) {
        this.shareDao = shareDao;
    }

    @Override
    public ShareRecord share(int fileId, int fromUid, int toUid, int permission) throws Exception {
        if (fromUid == toUid) throw new IllegalArgumentException("不能分享给自己");
        if (permission < 1 || permission > 2) throw new IllegalArgumentException("权限值仅支持 1(只读) 或 2(可下载)");

        // 检查是否已分享
        ShareRecord existing = this.shareDao.findByFileAndUser(fileId, toUid);
        if (existing != null) throw new IllegalArgumentException("已分享给该用户");

        ShareRecord record = new ShareRecord(fileId, fromUid, toUid, permission);
        int id = this.shareDao.insert(record);
        record.setId(id);

        log.info("Share created: fileId={}, from={}, to={}, permission={}", fileId, fromUid, toUid, permission);
        return record;
    }

    @Override
    public void revoke(int shareId, int userId) throws Exception {
        ShareRecord record = this.shareDao.findById(shareId);
        if (record == null) throw new IllegalArgumentException("分享记录不存在");
        if (record.getFromUid() != userId) throw new IllegalArgumentException("只能撤销自己的分享");
        this.shareDao.revoke(shareId);
        log.info("Share revoked: id={}", shareId);
    }

    @Override
    public List<ShareRecord> myShares(int userId) throws Exception {
        return this.shareDao.findByFromUser(userId);
    }

    @Override
    public List<ShareRecord> sharedToMe(int userId) throws Exception {
        return this.shareDao.findByToUser(userId);
    }

    @Override
    public int getPermission(int userId, int fileId) throws Exception {
        return this.shareDao.getPermission(userId, fileId);
    }
}
