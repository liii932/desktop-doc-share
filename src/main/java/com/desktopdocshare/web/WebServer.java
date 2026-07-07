package com.desktopdocshare.web;

import com.desktopdocshare.server.core.ServerMain;
import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;

/**
 * HTTP Web 服务 — 浏览器访问入口
 *
 * 内嵌 JDK HttpServer，端口 8080。
 * REST API 路由 + 静态文件 serve
 */
public class WebServer {
    private static final Logger log = LoggerFactory.getLogger(WebServer.class);

    private final HttpServer server;
    private final WebAuthHandler authHandler;
    private final WebFileHandler fileHandler;
    private final WebChatHandler chatHandler;

    public WebServer(int port, ServerMain serverMain) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress(port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(4));

        this.authHandler = new WebAuthHandler(serverMain.getUserService(), serverMain.getSessionManager());
        this.fileHandler = new WebFileHandler(serverMain.getFileService(), serverMain.getUserService(),
                serverMain.getShareService(), serverMain.getSessionManager());
        this.chatHandler = new WebChatHandler(serverMain);

        // 路由注册
        this.server.createContext("/", new StaticFileHandler());

        // API 路由 — 使用路径前缀分派
        this.server.createContext("/api/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            String method = exchange.getRequestMethod();
            log.info("API: {} {}", method, path);

            try {
                if (path.startsWith("/api/auth/")) {
                    this.authHandler.handle(exchange, path, method);
                } else if (path.startsWith("/api/files/")) {
                    this.fileHandler.handle(exchange, path, method);
                } else if (path.startsWith("/api/chat/")) {
                    this.chatHandler.handle(exchange, path, method);
                } else {
                    sendJson(exchange, 404, "{\"error\":\"Not Found\"}");
                }
            } catch (Exception e) {
                log.error("API error: {} {} - {}", method, path, e.getMessage(), e);
                sendJson(exchange, 500, "{\"error\":\"" + e.getMessage() + "\"}");
            }
        });

        log.info("WebServer initialized on port {}", port);
    }

    public void start() {
        this.server.start();
        log.info("Web UI available at http://localhost:{}", this.server.getAddress().getPort());
    }

    public void stop() {
        this.server.stop(1);
    }

    // ==================== 工具方法 ====================

    static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
        log.debug("  -> {} {} bytes", status, bytes.length);
    }

    static void sendHtml(HttpExchange exchange, int status, String html) throws IOException {
        byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** 处理 CORS 预检 */
    static boolean handleCors(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type, Authorization");
        if ("OPTIONS".equals(exchange.getRequestMethod())) {
            try {
                exchange.sendResponseHeaders(204, -1);
            } catch (IOException e) { /* ignore */ }
            return true;
        }
        return false;
    }
}
