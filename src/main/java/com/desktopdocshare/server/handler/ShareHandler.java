package com.desktopdocshare.server.handler;

import com.desktopdocshare.common.model.ShareRecord;
import com.desktopdocshare.common.protocol.ClientHandlerContext;
import com.desktopdocshare.common.protocol.Request;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.server.service.IFriendService;
import com.desktopdocshare.server.service.IShareService;

import java.util.*;

/**
 * 分享与好友处理器 — extends AbstractHandler
 *
 * 处理 SHARE_CREATE / SHARE_REVOKE / SHARE_LIST / FRIEND_ADD / FRIEND_REMOVE / FRIEND_LIST
 */
public class ShareHandler extends AbstractHandler {
    private final IShareService shareService;
    private final IFriendService friendService;

    public ShareHandler(IShareService shareService, IFriendService friendService) {
        this.shareService = shareService;
        this.friendService = friendService;
    }

    @Override
    public String getCommandName() {
        return "__share__";
    }

    @Override
    protected Response doHandle(Request request, ClientHandlerContext context) throws Exception {
        return switch (request.getCommand()) {
            case "SHARE_CREATE"  -> handleCreate(request);
            case "SHARE_REVOKE"  -> handleRevoke(request);
            case "SHARE_LIST"    -> handleList(request);
            case "FRIEND_ADD"    -> handleFriendAdd(request);
            case "FRIEND_REMOVE" -> handleFriendRemove(request);
            case "FRIEND_LIST"   -> handleFriendList(request);
            default -> null;
        };
    }

    // ==================== 分享 ====================

    private Response handleCreate(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int fileId = ((Number) d.get("file_id")).intValue();
        int fromUid = ((Number) d.get("from_uid")).intValue();
        int toUid = ((Number) d.get("to_uid")).intValue();
        int permission = ((Number) d.getOrDefault("permission", 1)).intValue();

        ShareRecord record = this.shareService.share(fileId, fromUid, toUid, permission);

        Map<String, Object> result = new HashMap<>();
        result.put("share_id", record.getId());
        result.put("file_id", fileId);
        result.put("permission", permission);
        return Response.ok(request, result);
    }

    private Response handleRevoke(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int shareId = ((Number) d.get("share_id")).intValue();
        int userId = ((Number) d.get("user_id")).intValue();

        this.shareService.revoke(shareId, userId);

        Map<String, Object> result = new HashMap<>();
        result.put("revoked", true);
        return Response.ok(request, result);
    }

    private Response handleList(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int userId = ((Number) d.get("user_id")).intValue();

        List<ShareRecord> myShares = this.shareService.myShares(userId);
        List<ShareRecord> toMe = this.shareService.sharedToMe(userId);

        List<Map<String, Object>> myList = shareRecordToMapList(myShares);
        List<Map<String, Object>> toMeList = shareRecordToMapList(toMe);

        Map<String, Object> result = new HashMap<>();
        result.put("my_shares", myList);
        result.put("shared_to_me", toMeList);
        return Response.ok(request, result);
    }

    // ==================== 好友 ====================

    private Response handleFriendAdd(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int userId = ((Number) d.get("user_id")).intValue();
        int friendId = ((Number) d.get("friend_id")).intValue();
        int level = ((Number) d.getOrDefault("security_level", 1)).intValue();

        this.friendService.addFriend(userId, friendId, level);

        Map<String, Object> result = new HashMap<>();
        result.put("added", true);
        return Response.ok(request, result);
    }

    private Response handleFriendRemove(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int userId = ((Number) d.get("user_id")).intValue();
        int friendId = ((Number) d.get("friend_id")).intValue();

        this.friendService.removeFriend(userId, friendId);

        Map<String, Object> result = new HashMap<>();
        result.put("removed", true);
        return Response.ok(request, result);
    }

    private Response handleFriendList(Request request) throws Exception {
        Map<String, Object> d = request.getData();
        int userId = ((Number) d.get("user_id")).intValue();

        List<Integer> friendIds = this.friendService.getFriendIds(userId);
        Map<String, Object> result = new HashMap<>();
        result.put("friend_ids", friendIds);
        return Response.ok(request, result);
    }

    // ==================== helper ====================

    private List<Map<String, Object>> shareRecordToMapList(List<ShareRecord> records) {
        List<Map<String, Object>> list = new ArrayList<>();
        for (ShareRecord r : records) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", r.getId());
            item.put("file_id", r.getFileId());
            item.put("filename", r.getFilename() != null ? r.getFilename() : "");
            item.put("from_uid", r.getFromUid());
            item.put("to_uid", r.getToUid());
            item.put("permission", r.getPermission());
            item.put("from_username", r.getFromUsername() != null ? r.getFromUsername() : "");
            item.put("to_username", r.getToUsername() != null ? r.getToUsername() : "");
            item.put("created_at", r.getCreatedAt());
            list.add(item);
        }
        return list;
    }
}
