package com.desktopdocshare.web;

import com.desktopdocshare.common.model.User;
import com.desktopdocshare.common.util.SecurityUtil;
import com.desktopdocshare.server.core.ISessionManager;
import com.desktopdocshare.server.service.IUserService;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Web 认证 API 处理器
 *
 * POST /api/auth/login    → 登录，返回 token
 * POST /api/auth/register → 注册
 * POST /api/auth/logout   → 登出
 * GET  /api/auth/me       → 获取当前用户信息
 */
public class WebAuthHandler {
    private final IUserService userService;
    private final ISessionManager sessionManager;
    private final Gson gson = new Gson();

    public WebAuthHandler(IUserService userService, ISessionManager sessionManager) {
        this.userService = userService;
        this.sessionManager = sessionManager;
    }

    public void handle(HttpExchange exchange, String path, String method) throws Exception {
        if (WebServer.handleCors(exchange)) return;

        switch (path) {
            case "/api/auth/login" -> {
                if ("POST".equals(method)) handleLogin(exchange);
                else WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
            case "/api/auth/register" -> {
                if ("POST".equals(method)) handleRegister(exchange);
                else WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
            case "/api/auth/logout" -> {
                if ("POST".equals(method)) handleLogout(exchange);
                else WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
            case "/api/auth/me" -> {
                if ("GET".equals(method)) handleMe(exchange);
                else WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
            }
            default -> WebServer.sendJson(exchange, 404, "{\"error\":\"Unknown auth endpoint\"}");
        }
    }

    // ==================== 登录 ====================

    private void handleLogin(HttpExchange exchange) throws Exception {
        Map<String, Object> body = parseBody(exchange);
        String username = (String) body.get("username");
        String password = (String) body.get("password");

        if (username == null || password == null) {
            WebServer.sendJson(exchange, 400, "{\"error\":\"用户名和密码不能为空\"}");
            return;
        }

        User user = this.userService.login(username, password);
        if (user == null) {
            WebServer.sendJson(exchange, 401, "{\"error\":\"用户名或密码错误\"}");
            return;
        }

        String token = this.sessionManager.createSession(user.getId());
        this.userService.updateStatus(user.getId(), 1);

        Map<String, Object> resp = new HashMap<>();
        resp.put("token", token);
        resp.put("user_id", user.getId());
        resp.put("username", user.getUsername());
        resp.put("nickname", user.getNickname());
        WebServer.sendJson(exchange, 200, gson.toJson(resp));
    }

    // ==================== 注册 ====================

    private void handleRegister(HttpExchange exchange) throws Exception {
        Map<String, Object> body = parseBody(exchange);
        String username = (String) body.get("username");
        String password = (String) body.get("password");
        String nickname = (String) body.getOrDefault("nickname", username);

        if (username == null || password == null) {
            WebServer.sendJson(exchange, 400, "{\"error\":\"用户名和密码不能为空\"}");
            return;
        }
        if (password.length() < 6) {
            WebServer.sendJson(exchange, 400, "{\"error\":\"密码不能少于6位\"}");
            return;
        }

        try {
            int userId = this.userService.register(username, password, nickname);
            Map<String, Object> resp = new HashMap<>();
            resp.put("user_id", userId);
            resp.put("username", username);
            WebServer.sendJson(exchange, 200, gson.toJson(resp));
        } catch (IllegalArgumentException e) {
            WebServer.sendJson(exchange, 400, "{\"error\":\"" + e.getMessage() + "\"}");
        }
    }

    // ==================== 登出 ====================

    private void handleLogout(HttpExchange exchange) throws Exception {
        String token = extractToken(exchange);
        if (token != null) {
            Integer uid = this.sessionManager.getUserId(token);
            if (uid != null) this.userService.updateStatus(uid, 0);
            this.sessionManager.destroy(token);
        }
        WebServer.sendJson(exchange, 200, "{\"ok\":true}");
    }

    // ==================== 当前用户 ====================

    private void handleMe(HttpExchange exchange) throws Exception {
        String token = extractToken(exchange);
        if (token == null || !this.sessionManager.validate(token)) {
            WebServer.sendJson(exchange, 401, "{\"error\":\"未登录\"}");
            return;
        }
        Integer uid = this.sessionManager.getUserId(token);
        User user = this.userService.findById(uid);
        Map<String, Object> resp = new HashMap<>();
        resp.put("user_id", user.getId());
        resp.put("username", user.getUsername());
        resp.put("nickname", user.getNickname());
        WebServer.sendJson(exchange, 200, gson.toJson(resp));
    }

    // ==================== 工具 ====================

    private Map<String, Object> parseBody(HttpExchange exchange) throws IOException {
        String body;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                exchange.getRequestBody(), StandardCharsets.UTF_8))) {
            body = reader.lines().collect(Collectors.joining());
        }
        if (body.isEmpty()) return Map.of();
        return gson.fromJson(body, Map.class);
    }

    private String extractToken(HttpExchange exchange) {
        // 从 Authorization: Bearer xxx 头提取
        String auth = exchange.getRequestHeaders().getFirst("Authorization");
        if (auth != null && auth.startsWith("Bearer ")) {
            return auth.substring(7);
        }
        return null;
    }
}
