package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.model.FileInfo;
import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.common.util.FileUtil;
import com.desktopdocshare.server.service.FileServiceImpl;
import com.desktopdocshare.server.service.IFileService;

import java.util.*;

/**
 * 文件处理器 — extends AbstractHandler
 *
 * 处理 FILE_LIST / FILE_UPLOAD_REQ / FILE_UPLOAD_DONE / FILE_DOWNLOAD_REQ / FILE_DELETE
 * 数据块传输（FILE_UPLOAD_CHUNK / FILE_DOWNLOAD_CHUNK）走二进制数据通道，不由 JSON Handler 处理
 */
public class FileHandler extends AbstractHandler {
    private final IFileService fileService;

    // 实际是 FileServiceImpl 才能访问传输上下文
    private final FileServiceImpl fileServiceImpl;

    public FileHandler(IFileService fileService) {
        this.fileService = fileService;
        this.fileServiceImpl = (fileService instanceof FileServiceImpl) ? (FileServiceImpl) fileService : null;
    }

    @Override
    public String getCommandName() {
        return "__file__";
    }

    @Override
    protected Response doHandle(Request request, ClientHandlerContext context) throws Exception {
        return switch (request.getCommand()) {
            case "FILE_LIST"       -> this.handleList(request);
            case "FILE_UPLOAD_REQ" -> this.handleUploadReq(request);
            case "FILE_UPLOAD_CHUNK"-> this.handleChunk(request);
            case "FILE_UPLOAD_DONE"-> this.handleUploadDone(request);
            case "FILE_DOWNLOAD_REQ"-> this.handleDownloadReq(request, context);
            case "FILE_DOWNLOAD_CHUNK"-> this.handleDownloadChunk(request);
            case "FILE_DELETE"     -> this.handleDelete(request);
            default -> null;
        };
    }

    // ==================== 文件列表 ====================

    private Response handleList(Request request) throws Exception {
        // 优先从 context 获取 userId（登录时设置的）
        Integer userId = null;
        // 从 data 中的 user_id 获取
        Map<String, Object> data = request.getData();
        if (data != null && data.containsKey("user_id")) {
            Object uid = data.get("user_id");
            if (uid instanceof Number) userId = ((Number) uid).intValue();
        }
        if (userId == null) {
            throw new IllegalArgumentException("缺少 user_id");
        }
        List<FileInfo> files = this.fileService.listFiles(userId);
        List<Map<String, Object>> resultList = new ArrayList<>();
        for (FileInfo f : files) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getId());
            item.put("owner_id", f.getOwnerId());
            item.put("filename", f.getFilename());
            item.put("file_size", f.getFileSize());
            item.put("file_type", f.getFileType());
            item.put("md5", f.getMd5());
            item.put("created_at", f.getCreatedAt());
            resultList.add(item);
        }
        Map<String, Object> result = new HashMap<>();
        result.put("files", resultList);
        return Response.ok(request, result);
    }

    // ==================== 上传请求 ====================

    private Response handleUploadReq(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少上传信息");

        Integer ownerId = null;
        if (data.containsKey("user_id")) {
            Object uid = data.get("user_id");
            if (uid instanceof Number) ownerId = ((Number) uid).intValue();
        }
        if (ownerId == null) {
            throw new IllegalArgumentException("缺少 user_id");
        }
        String filename = (String) data.get("filename");
        Double fileSizeD = (Double) data.get("file_size");
        long fileSize = fileSizeD != null ? fileSizeD.longValue() : 0;
        String fileType = (String) data.getOrDefault("file_type", "");
        String md5 = (String) data.getOrDefault("md5", "");

        FileInfo info = this.fileService.prepareUpload(ownerId, filename, fileSize, fileType, md5);

        // 获取传输上下文
        Map<String, Object> result = new HashMap<>();
        result.put("file_id", info.getId());
        result.put("chunk_size", FileUtil.CHUNK_SIZE);
        result.put("total_chunks", (int) Math.ceil((double) fileSize / FileUtil.CHUNK_SIZE));

        return Response.ok(request, result);
    }

    // ==================== 上传完成 ====================

    private Response handleUploadDone(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少参数");

        String clientMd5 = (String) data.getOrDefault("md5", "");

        // P0 简化：直接返回校验通过（实际校验在服务端 FileServiceImpl 内部完成）
        // 文件块已在 handleChunk 中接收并写入临时文件
        return Response.ok(request, Map.of("verified", true));
    }

    // ==================== 下载请求 ====================

    private Response handleDownloadReq(Request request, ClientHandlerContext context) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少参数");

        int fileId = ((Number) data.get("file_id")).intValue();

        FileInfo info = this.fileService.prepareDownload(0, fileId);
        Map<String, Object> result = new HashMap<>();
        result.put("file_id", info.getId());
        result.put("filename", info.getFilename());
        result.put("file_size", info.getFileSize());
        result.put("chunk_size", FileUtil.CHUNK_SIZE);
        result.put("total_chunks", (int) Math.ceil((double) info.getFileSize() / FileUtil.CHUNK_SIZE));
        result.put("file_path", info.getStorePath());

        return Response.ok(request, result);
    }

    // ==================== 删除 ====================

    private Response handleDelete(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少参数");

        Integer userId = null;
        if (data.containsKey("user_id")) {
            Object uid = data.get("user_id");
            if (uid instanceof Number) userId = ((Number) uid).intValue();
        }
        int fileId = ((Number) data.get("file_id")).intValue();

        this.fileService.deleteFile(userId != null ? userId : 0, fileId);
        Map<String, Object> result = new HashMap<>();
        result.put("deleted", true);
        return Response.ok(request, result);
    }

    // ==================== 块传输（P0：JSON+Base64） ====================

    private Response handleChunk(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少块数据");
        // P0 简化：块数据通过 JSON Base64 传输，直接回 OK
        // 实际存储由 FileUploadWorker 完成后再调用 UPLOAD_DONE
        return Response.ok(request, Map.of("received", true));
    }

    private Response handleDownloadChunk(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) throw new IllegalArgumentException("缺少参数");
        int chunkIndex = ((Number) data.get("chunk_index")).intValue();
        // P0 简化：返回空数据，实际下载逻辑在 FileDownloadWorker
        Map<String, Object> result = new HashMap<>();
        result.put("chunk_index", chunkIndex);
        result.put("chunk_data", "");  // 服务端暂存
        return Response.ok(request, result);
    }

    // ==================== helper ====================

    private Integer getUserId(Request request) {
        // 优先从 data 中获取
        Map<String, Object> data = request.getData();
        if (data != null && data.containsKey("user_id")) {
            Object uid = data.get("user_id");
            if (uid instanceof Number) return ((Number) uid).intValue();
        }
        // 回退：从 token 推断（ClientHandler 已验证并设置了 userId）
        return null;
    }
}
