package com.desktopdocshare.web;

import com.desktopdocshare.common.model.FileInfo;
import com.desktopdocshare.common.util.FileUtil;
import com.desktopdocshare.common.util.SecurityUtil;
import com.desktopdocshare.server.core.ISessionManager;
import com.desktopdocshare.server.service.IFileService;
import com.desktopdocshare.server.service.IShareService;
import com.desktopdocshare.server.service.IUserService;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Web 文件 API 处理器
 *
 * GET  /api/files/list       → 文件列表
 * POST /api/files/upload     → 上传文件 (multipart 简化：JSON base64)
 * GET  /api/files/download   → 下载文件 (id=xxx)
 * DELETE /api/files/delete   → 删除文件 (id=xxx)
 */
public class WebFileHandler {
    private final IFileService fileService;
    private final IUserService userService;
    private final IShareService shareService;
    private final ISessionManager sessionManager;
    private final Gson gson = new Gson();

    public WebFileHandler(IFileService fileService, IUserService userService, IShareService shareService,
                          ISessionManager sessionManager) {
        this.fileService = fileService;
        this.userService = userService;
        this.shareService = shareService;
        this.sessionManager = sessionManager;
    }

    public void handle(HttpExchange exchange, String path, String method) throws Exception {
        if (WebServer.handleCors(exchange)) return;

        if (path.equals("/api/files/list") && "GET".equals(method)) {
            handleList(exchange);
        } else if (path.equals("/api/files/upload") && "POST".equals(method)) {
            handleUpload(exchange);
        } else if (path.startsWith("/api/files/download") && "GET".equals(method)) {
            handleDownload(exchange);
        } else if (path.equals("/api/files/share") && "POST".equals(method)) {
            handleShare(exchange);
        } else if (path.equals("/api/files/delete") && "DELETE".equals(method)) {
            handleDelete(exchange);
        } else {
            WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
        }
    }

    // ==================== 列表 ====================

    private void handleList(HttpExchange exchange) throws Exception {
        Integer userId = extractUserId(exchange);
        if (userId == null) { WebServer.sendJson(exchange, 401, "{\"error\":\"未登录\"}"); return; }

        List<FileInfo> files = this.fileService.listFiles(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (FileInfo f : files) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", f.getId());
            item.put("owner_id", f.getOwnerId());
            item.put("filename", f.getFilename());
            item.put("file_size", f.getFileSize());
            item.put("file_type", f.getFileType());
            item.put("size_display", FileUtil.formatSize(f.getFileSize()));
            item.put("created_at", f.getCreatedAt());
            result.add(item);
        }
        WebServer.sendJson(exchange, 200, gson.toJson(Map.of("files", result)));
    }

    // ==================== 上传 ====================

    private void handleUpload(HttpExchange exchange) throws Exception {
        Integer userId = extractUserId(exchange);
        if (userId == null) { WebServer.sendJson(exchange, 401, "{\"error\":\"未登录\"}"); return; }

        // 解析 JSON body: { filename, file_size, file_type, file_data (base64) }
        String body;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(exchange.getRequestBody()))) {
            body = r.lines().collect(Collectors.joining());
        }
        Map<String, Object> data = gson.fromJson(body, Map.class);
        String filename = (String) data.get("filename");
        double fileSize = ((Number) data.get("file_size")).doubleValue();
        String fileType = (String) data.getOrDefault("file_type", "");
        String b64 = (String) data.get("file_data");

        if (filename == null || b64 == null) {
            WebServer.sendJson(exchange, 400, "{\"error\":\"缺少文件名或数据\"}");
            return;
        }

        byte[] fileData = Base64.getDecoder().decode(b64);
        String md5 = SecurityUtil.md5(fileData);

        // 预处理上传
        FileInfo info = this.fileService.prepareUpload(userId, filename, fileData.length, fileType, md5);

        // 直接写入文件
        File file = new File(info.getStorePath());
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(fileData);
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("file_id", info.getId());
        resp.put("filename", filename);
        resp.put("file_size", fileData.length);
        WebServer.sendJson(exchange, 200, gson.toJson(resp));
    }

    // ==================== 分享 ====================

    private void handleShare(HttpExchange exchange) throws Exception {
        Integer userId = extractUserId(exchange);
        if (userId == null) { WebServer.sendJson(exchange, 401, "{\"error\":\"未登录\"}"); return; }

        String body;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            body = r.lines().collect(Collectors.joining());
        }
        Map<String, Object> data = gson.fromJson(body, Map.class);
        int fileId = ((Number) data.get("file_id")).intValue();
        int toUid = ((Number) data.get("to_uid")).intValue();
        int permission = ((Number) data.getOrDefault("permission", 2)).intValue();

        FileInfo info = this.fileService.prepareDownload(userId, fileId);
        if (info.getOwnerId() != userId) {
            WebServer.sendJson(exchange, 403, "{\"error\":\"只能分享自己上传的文件\"}");
            return;
        }

        var record = this.shareService.share(fileId, userId, toUid, permission);
        Map<String, Object> resp = new HashMap<>();
        resp.put("share_id", record.getId());
        resp.put("file_id", fileId);
        resp.put("to_uid", toUid);
        resp.put("permission", permission);
        WebServer.sendJson(exchange, 200, gson.toJson(resp));
    }

    // ==================== 下载 ====================

    private void handleDownload(HttpExchange exchange) throws Exception {
        // GET /api/files/download?id=xxx
        String query = exchange.getRequestURI().getQuery();
        Map<String, String> params = parseQuery(query);
        int fileId = Integer.parseInt(params.getOrDefault("id", "0"));
        if (fileId == 0) { WebServer.sendJson(exchange, 400, "{\"error\":\"缺少 id\"}"); return; }

        FileInfo info = this.fileService.prepareDownload(0, fileId);
        File file = new File(info.getStorePath());
        if (!file.exists()) { WebServer.sendJson(exchange, 404, "{\"error\":\"文件不存在\"}"); return; }

        byte[] data = Files.readAllBytes(file.toPath());
        exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
        exchange.getResponseHeaders().set("Content-Disposition",
                "attachment; filename*=UTF-8''" + URLDecoder.decode(info.getFilename(), StandardCharsets.UTF_8));
        exchange.sendResponseHeaders(200, data.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(data);
        }
    }

    // ==================== 删除 ====================

    private void handleDelete(HttpExchange exchange) throws Exception {
        Integer userId = extractUserId(exchange);
        if (userId == null) { WebServer.sendJson(exchange, 401, "{\"error\":\"未登录\"}"); return; }

        String body;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(exchange.getRequestBody()))) {
            body = r.lines().collect(Collectors.joining());
        }
        Map<String, Object> data = gson.fromJson(body, Map.class);
        int fileId = ((Number) data.get("id")).intValue();

        this.fileService.deleteFile(userId, fileId);
        WebServer.sendJson(exchange, 200, "{\"ok\":true}");
    }

    // ==================== 工具 ====================

    private Integer extractUserId(HttpExchange exchange) {
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            String token = auth.substring(7);
            if (this.sessionManager.validate(token)) {
                return this.sessionManager.getUserId(token);
            }
        }
        return null;
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }
}
