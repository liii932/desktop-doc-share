package com.desktopdocshare.common.protocol;

/**
 * 权限判定接口 — V1.0 定义，V2.0 圈子安全级别叠加（implements 场景⑧）
 */
public interface IPermissionProvider {
    /** 是否可读 */
    boolean canRead(int userId, int fileId);

    /** 是否可下载 */
    boolean canDownload(int userId, int fileId);
}
