package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.Message;

import java.util.List;

/**
 * 聊天服务接口
 */
public interface IChatService {
    /** 发送消息并返回消息实体 */
    Message send(Message msg) throws Exception;

    /** 拉取两人之间的历史消息（分页） */
    List<Message> getHistory(int uid1, int uid2, int limit, int offset) throws Exception;

    /** 拉取未读消息 */
    List<Message> getUnread(int userId) throws Exception;

    /** 标记已读 */
    void markRead(int toUid, int fromUid) throws Exception;
}
