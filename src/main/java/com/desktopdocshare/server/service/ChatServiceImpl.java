package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.Message;
import com.desktopdocshare.server.dao.ChatDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 聊天服务实现 — implements IChatService
 */
public class ChatServiceImpl implements IChatService {
    private static final Logger log = LoggerFactory.getLogger(ChatServiceImpl.class);

    private final ChatDao chatDao;

    public ChatServiceImpl(ChatDao chatDao) {
        this.chatDao = chatDao;
    }

    @Override
    public Message send(Message msg) throws Exception {
        int id = this.chatDao.insert(msg);
        msg.setId(id);
        log.info("Chat: {} -> {} : {}", msg.getFromUid(), msg.getToUid(), msg.getContent());
        return msg;
    }

    @Override
    public List<Message> getHistory(int uid1, int uid2, int limit, int offset) throws Exception {
        return this.chatDao.findPrivateHistory(uid1, uid2, limit, offset);
    }

    @Override
    public List<Message> getUnread(int userId) throws Exception {
        return this.chatDao.findUnread(userId);
    }

    @Override
    public void markRead(int toUid, int fromUid) throws Exception {
        this.chatDao.markRead(toUid, fromUid);
    }
}
