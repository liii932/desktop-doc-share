package com.desktopdocshare.common.protocol;

/**
 * 文件传输监听器接口 — V1.0 定义，V2.0 复用（implements 场景⑨）
 */
public interface IFileTransferListener {
    /** 进度更新 */
    void onProgress(String fileId, long transferred, long total);

    /** 传输完成 */
    void onComplete(String fileId, boolean success);

    /** 传输出错 */
    void onError(String fileId, String error);
}
