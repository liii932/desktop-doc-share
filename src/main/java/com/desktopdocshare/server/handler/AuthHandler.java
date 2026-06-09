package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.model.User;
import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.core.ISessionManager;
import com.desktopdocshare.server.service.IUserService;

import java.util.HashMap;
import java.util.Map;

/**
 * 认证处理器 — extends AbstractHandler（extends 场景②）
 *
 * 处理 REGISTER / LOGIN / LOGOUT / HEARTBEAT
 */
public class AuthHandler extends AbstractHandler {
    private final IUserService userService;
    private final ISessionManager sessionManager;

    public AuthHandler(IUserService userService, ISessionManager sessionManager) {
        this.userService = userService;
        this.sessionManager = sessionManager;
    }

    @Override
    public String getCommandName() {
        // 此 Handler 注册为多个命令的入口，由 PacketDispatcher 按 command 名分发
        // 实际使用时每种命令注册一次
        return "__auth__";
    }

    @Override
    protected Response doHandle(Request request, ClientHandlerContext context) throws Exception {
        return switch (request.getCommand()) {
            case "REGISTER" -> this.handleRegister(request);
            case "LOGIN"    -> this.handleLogin(request, context);
            case "LOGOUT"   -> this.handleLogout(request, context);
            case "HEARTBEAT"-> this.handleHeartbeat(request);
            default -> null; // 不应到达
        };
    }

    // ==================== 注册 ====================

    private Response handleRegister(Request request) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) {
            throw new IllegalArgumentException("缺少注册信息");
        }
        String username = (String) data.get("username");
        String password = (String) data.get("password");
        String nickname = (String) data.getOrDefault("nickname", username);

        int userId = this.userService.register(username, password, nickname);

        Map<String, Object> result = new HashMap<>();
        result.put("user_id", userId);
        result.put("username", username);

        return Response.ok(request, result);
    }

    // ==================== 登录 ====================

    private Response handleLogin(Request request, ClientHandlerContext context) throws Exception {
        Map<String, Object> data = request.getData();
        if (data == null) {
            throw new IllegalArgumentException("缺少登录信息");
        }
        String username = (String) data.get("username");
        String password = (String) data.get("password");

        User user = this.userService.login(username, password);
        if (user == null) {
            return Response.error(request, 2101, "用户名或密码错误");
        }

        // 创建 session
        String token = this.sessionManager.createSession(user.getId());
        context.setAuthenticated(user.getId(), token);

        // 更新在线状态
        this.userService.updateStatus(user.getId(), 1);

        Map<String, Object> result = new HashMap<>();
        result.put("user_id", user.getId());
        result.put("username", user.getUsername());
        result.put("nickname", user.getNickname());

        Response response = Response.ok(request, result);
        response.setToken(token); // 同时设置 Response 的 token 字段
        return response;
    }

    // ==================== 登出 ====================

    private Response handleLogout(Request request, ClientHandlerContext context) throws Exception {
        String token = request.getToken();
        Integer userId = this.sessionManager.getUserId(token);

        if (userId != null) {
            this.userService.updateStatus(userId, 0); // 离线
            this.sessionManager.destroy(token);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("message", "已登出");
        return Response.ok(request, result);
    }

    // ==================== 心跳 ====================

    private Response handleHeartbeat(Request request) throws Exception {
        Map<String, Object> result = new HashMap<>();
        result.put("timestamp", System.currentTimeMillis());
        return Response.ok(request, result);
    }
}
