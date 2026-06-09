package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.model.Message;
import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.core.SessionManager;
import com.desktopdocshare.server.service.IChatService;

import java.util.*;

/**
 * 聊天处理器 — extends AbstractHandler
 *
 * 处理 CHAT_SEND / CHAT_HISTORY，并通过 SessionManager 查找在线用户实现 MESSAGE_PUSH
 */
public class ChatHandler extends AbstractHandler {
    private final IChatService chatService;
    private final SessionManager sessionManager;

    // 在线用户 → ClientHandlerContext 映射（用于实时推送）
    private final Map<Integer, ClientHandlerContext> onlineUsers;

    public ChatHandler(IChatService chatService, SessionManager sessionManager, Map<Integer, ClientHandlerContext> onlineUsers) {
        this.chatService = chatService;
        this.sessionManager = sessionManager;
        this.onlineUsers = onlineUsers;
    }

    @Override
    public String getCommandName() {
        return "__chat__";
    }

    @Override
    protected Response doHandle(Request request, ClientHandlerContext context) throws Exception {
        // 注册当前用户为在线
        Integer uid = context.getUserId();
        if (uid != null && uid > 0) {
            this.onlineUsers.put(uid, context);
        }

        return switch (request.getCommand()) {
            case "CHAT_SEND"    -> handleSend(request, context);
            case "CHAT_HISTORY" -> handleHistory(request);
            default -> null;
        };
    }

    // ==================== 发送消息 + 推送 ====================

    private Response handleSend(Request request, ClientHandlerContext context) throws Exception {
        Map<String, Object> d = request.getData();
        int fromUid = ((Number) d.get("from_uid")).intValue();
        int toUid = ((Number) d.get("to_uid")).intValue();
        String content = (String) d.get("content");

        Message msg = Message.privateMsg(fromUid, toUid, content);
        this.chatService.send(msg);

        // 构建响应给发送者
        Map<String, Object> result = new HashMap<>();
        result.put("msg_id", msg.getId());
        result.put("content", content);

        // 实时推送给接收者（如果在线）
        ClientHandlerContext targetCtx = this.onlineUsers.get(toUid);
        if (targetCtx != null && targetCtx.isAlive()) {
            try {
                Map<String, Object> pushData = new HashMap<>();
                pushData.put("from_uid", fromUid);
                pushData.put("to_uid", toUid);
                pushData.put("content", content);
                pushData.put("msg_id", msg.getId());
                pushData.put("created_at", msg.getCreatedAt() != null ? msg.getCreatedAt() : "");

                Response push = Response.push("MESSAGE_PUSH", pushData);
                targetCtx.writeResponse(push);
            } catch (Exception e) {
                log.warn("Failed to push to uid={}: {}", toUid, e.getMessage());
            }
        }

        return Response.ok(request, result);
    }

    // ==================== 历史 ====================

    private Response handleHistory(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int uid1 = ((Number) d.get("uid1")).intValue();
        int uid2 = ((Number) d.get("uid2")).intValue();
        int limit = ((Number) d.getOrDefault("limit", 50)).intValue();
        int offset = ((Number) d.getOrDefault("offset", 0)).intValue();

        List<Message> list = this.chatService.getHistory(uid1, uid2, limit, offset);

        // 标记已读
        if (list.size() > offset) {
            this.chatService.markRead(uid1, uid2);
        }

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

        Map<String, Object> result = new HashMap<>();
        result.put("messages", msgs);
        log.debug("History for {}<->{}: {} messages", uid1, uid2, msgs.size());
        return Response.ok(request, result);
    }
}
