package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.ShareRecord;

import java.util.List;

/**
 * 分享服务接口
 */
public interface IShareService {
    /** 创建分享 */
    ShareRecord share(int fileId, int fromUid, int toUid, int permission) throws Exception;

    /** 撤销分享 */
    void revoke(int shareId, int userId) throws Exception;

    /** 我分享的文件列表 */
    List<ShareRecord> myShares(int userId) throws Exception;

    /** 分享给我的文件列表 */
    List<ShareRecord> sharedToMe(int userId) throws Exception;

    /** 检查用户对文件的权限：-1 无权限，1 只读，2 可下载 */
    int getPermission(int userId, int fileId) throws Exception;
}
