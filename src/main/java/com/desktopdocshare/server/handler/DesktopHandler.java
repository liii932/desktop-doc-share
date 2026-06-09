package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 桌面共享处理器 — extends AbstractHandler
 *
 * 处理 SCREEN_START / SCREEN_STOP / SCREEN_WATCH / SCREEN_UNWATCH / SCREEN_FRAME 转发
 *
 * 职责：
 * - 记录谁在屏幕共享（broadcaster Map）
 * - 记录谁在观看谁（watchers Map）
 * - 收到 SCREEN_FRAME 时转发给所有观众
 */
public class DesktopHandler extends AbstractHandler {

    /** 正在共享的用户 ID → ClientHandlerContext */
    private final Map<Integer, ClientHandlerContext> broadcasters = new ConcurrentHashMap<>();

    /** 正在共享的用户 ID → 观众 ID 集合 */
    private final Map<Integer, Set<Integer>> watchers = new ConcurrentHashMap<>();

    /** 观众 ID → 其 ClientHandlerContext（用于帧转发） */
    private final Map<Integer, ClientHandlerContext> onlineUsers;

    public DesktopHandler(Map<Integer, ClientHandlerContext> onlineUsers) {
        this.onlineUsers = onlineUsers;
    }

    @Override
    public String getCommandName() {
        return "__desktop__";
    }

    @Override
    protected Response doHandle(Request request, ClientHandlerContext context) throws Exception {
        return switch (request.getCommand()) {
            case "SCREEN_START"    -> handleStart(request, context);
            case "SCREEN_STOP"     -> handleStop(request, context);
            case "SCREEN_WATCH"    -> handleWatch(request);
            case "SCREEN_UNWATCH"  -> handleUnwatch(request);
            case "SCREEN_FRAME"    -> null; // 帧推送不在 JSON 通道处理
            default -> null;
        };
    }

    // ==================== 开始共享 ====================

    private Response handleStart(Request request, ClientHandlerContext context) {
        Integer uid = context.getUserId();
        if (uid == null) throw new IllegalArgumentException("未登录");

        this.broadcasters.put(uid, context);
        this.watchers.put(uid, ConcurrentHashMap.newKeySet());
        log.info("Screen share started by userId={}", uid);

        Map<String, Object> result = new HashMap<>();
        result.put("started", true);
        result.put("broadcaster_id", uid);
        return Response.ok(request, result);
    }

    // ==================== 停止共享 ====================

    private Response handleStop(Request request, ClientHandlerContext context) {
        Integer uid = context.getUserId();
        if (uid == null) return Response.ok(request, Map.of("stopped", true));

        this.broadcasters.remove(uid);
        this.watchers.remove(uid);
        log.info("Screen share stopped by userId={}", uid);

        return Response.ok(request, Map.of("stopped", true));
    }

    // ==================== 观看 ====================

    private Response handleWatch(Request request) {
        Map<String, Object> d = request.getData();
        int watcherId = ((Number) d.get("watcher_id")).intValue();
        int targetId = ((Number) d.get("target_id")).intValue();

        Set<Integer> set = this.watchers.computeIfAbsent(targetId, k -> ConcurrentHashMap.newKeySet());
        set.add(watcherId);
        log.info("User {} watching {}", watcherId, targetId);

        return Response.ok(request, Map.of("watching", targetId));
    }

    // ==================== 取消观看 ====================

    private Response handleUnwatch(Request request) {
        Map<String, Object> d = request.getData();
        int watcherId = ((Number) d.get("watcher_id")).intValue();
        int targetId = ((Number) d.get("target_id")).intValue();

        Set<Integer> set = this.watchers.get(targetId);
        if (set != null) set.remove(watcherId);
        log.info("User {} stopped watching {}", watcherId, targetId);

        return Response.ok(request, Map.of("unwatched", true));
    }

    // ==================== 帧转发（由服务端主动调用） ====================

    /** 将一帧转发给所有观众（通过控制通道推送 SCREEN_FRAME） */
    public void forwardFrame(int broadcasterId, byte[] frameData) {
        Set<Integer> viewerIds = this.watchers.get(broadcasterId);
        if (viewerIds == null || viewerIds.isEmpty()) return;

        for (int viewerId : viewerIds) {
            ClientHandlerContext viewerCtx = this.onlineUsers.get(viewerId);
            if (viewerCtx != null && viewerCtx.isAlive()) {
                try {
                    Map<String, Object> data = new HashMap<>();
                    data.put("broadcaster_id", broadcasterId);
                    data.put("frame_data", Base64.getEncoder().encodeToString(frameData));
                    data.put("frame_size", frameData.length);

                    Response push = Response.push("SCREEN_FRAME", data);
                    viewerCtx.writeResponse(push);
                } catch (Exception e) {
                    log.warn("Failed to forward frame to viewer {}", viewerId, e.getMessage());
                }
            }
        }
    }
}
