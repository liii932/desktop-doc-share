package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.FileInfo;

import java.util.List;

/**
 * 文件服务接口
 */
public interface IFileService {

    /** 上传准备：创建文件记录，返回 fileId 和传输令牌 */
    FileInfo prepareUpload(int ownerId, String filename, long fileSize, String fileType, String md5) throws Exception;

    /** 下载准备：获取文件信息 + 传输令牌 */
    FileInfo prepareDownload(int userId, int fileId) throws Exception;

    /** 获取可访问文件列表 */
    List<FileInfo> listFiles(int userId) throws Exception;

    /** 删除文件（仅 owner） */
    void deleteFile(int userId, int fileId) throws Exception;

    /** 获取文件存储路径 */
    String getStorePath(int fileId) throws Exception;
}
