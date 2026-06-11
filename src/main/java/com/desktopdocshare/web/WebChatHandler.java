package com.desktopdocshare.web;

import com.desktopdocshare.common.model.Message;
import com.desktopdocshare.server.core.ServerMain;
import com.desktopdocshare.server.service.IChatService;
import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Web 聊天 API 处理器
 *
 * POST /api/chat/send    → 发送消息 {to_uid, content}
 * GET  /api/chat/history → 拉取历史 ?uid=xxx&limit=50
 */
public class WebChatHandler {
    private final ServerMain serverMain;
    private final Gson gson = new Gson();

    public WebChatHandler(ServerMain serverMain) {
        this.serverMain = serverMain;
    }

    public void handle(HttpExchange exchange, String path, String method) throws Exception {
        if (WebServer.handleCors(exchange)) return;

        if (path.equals("/api/chat/send") && "POST".equals(method)) {
            handleSend(exchange);
        } else if (path.startsWith("/api/chat/history") && "GET".equals(method)) {
            handleHistory(exchange);
        } else {
            WebServer.sendJson(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
        }
    }

    private void handleSend(HttpExchange exchange) throws Exception {
        String body;
        try (BufferedReader r = new BufferedReader(new InputStreamReader(exchange.getRequestBody()))) {
            body = r.lines().collect(Collectors.joining());
        }
        Map<String, Object> data = gson.fromJson(body, Map.class);
        int fromUid = ((Number) data.get("from_uid")).intValue();
        int toUid = ((Number) data.get("to_uid")).intValue();
        String content = (String) data.get("content");

        IChatService chatService = serverMain.getChatService();
        if (chatService == null) {
            WebServer.sendJson(exchange, 500, "{\"error\":\"聊天服务未就绪\"}");
            return;
        }

        Message msg = Message.privateMsg(fromUid, toUid, content);
        chatService.send(msg);

        // 实时推送（如果在线）
        var onlineUsers = this.serverMain.getOnlineUsers();
        var target = onlineUsers.get(toUid);
        if (target != null && target.isAlive()) {
            Map<String, Object> push = new HashMap<>();
            push.put("from_uid", fromUid);
            push.put("to_uid", toUid);
            push.put("content", content);
            push.put("msg_id", msg.getId());
            target.writeResponse(com.desktopdocshare.common.protocol.Response.push("MESSAGE_PUSH", push));
        }

        WebServer.sendJson(exchange, 200, gson.toJson(Map.of("msg_id", msg.getId(), "ok", true)));
    }

    private void handleHistory(HttpExchange exchange) throws Exception {
        Map<String, String> params = parseQuery(exchange.getRequestURI().getQuery());
        int uid1 = Integer.parseInt(params.getOrDefault("uid1", "0"));
        int uid2 = Integer.parseInt(params.getOrDefault("uid2", "0"));
        int limit = Integer.parseInt(params.getOrDefault("limit", "50"));

        IChatService chatService = serverMain.getChatService();
        if (chatService == null) {
            WebServer.sendJson(exchange, 500, "{\"error\":\"聊天服务未就绪\"}");
            return;
        }

        List<Message> list = chatService.getHistory(uid1, uid2, limit, 0);
        List<Map<String, Object>> msgs = new ArrayList<>();
        for (Message m : list) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("from_uid", m.getFromUid());
            item.put("to_uid", m.getToUid());
            item.put("content", m.getContent());
            item.put("created_at", m.getCreatedAt());
            msgs.add(item);
        }
        WebServer.sendJson(exchange, 200, gson.toJson(Map.of("messages", msgs)));
    }

    private Map<String, String> parseQuery(String query) {
        Map<String, String> map = new HashMap<>();
        if (query == null) return map;
        for (String pair : query.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2) map.put(kv[0], java.net.URLDecoder.decode(kv[1], java.nio.charset.StandardCharsets.UTF_8));
        }
        return map;
    }
}
