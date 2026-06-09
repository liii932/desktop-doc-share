package com.desktopdocshare.server.service;

import com.desktopdocshare.server.dao.FriendDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

/**
 * 好友服务实现 — implements IFriendService
 */
public class FriendServiceImpl implements IFriendService {
    private static final Logger log = LoggerFactory.getLogger(FriendServiceImpl.class);

    private final FriendDao friendDao;

    public FriendServiceImpl(FriendDao friendDao) {
        this.friendDao = friendDao;
    }

    @Override
    public void addFriend(int userId, int friendId, int securityLevel) throws Exception {
        if (userId == friendId) {
            throw new IllegalArgumentException("不能添加自己为好友");
        }
        this.friendDao.addFriend(userId, friendId, securityLevel);
        log.info("Friend added: {} <-> {}, level={}", userId, friendId, securityLevel);
    }

    @Override
    public void removeFriend(int userId, int friendId) throws Exception {
        this.friendDao.removeFriend(userId, friendId);
        log.info("Friend removed: {} <-> {}", userId, friendId);
    }

    @Override
    public boolean isFriend(int userId, int otherId) throws Exception {
        return this.friendDao.isFriend(userId, otherId);
    }

    @Override
    public List<Integer> getFriendIds(int userId) throws Exception {
        return this.friendDao.findFriendIds(userId);
    }

    @Override
    public int getSecurityLevel(int userId, int friendId) throws Exception {
        return this.friendDao.getSecurityLevel(userId, friendId);
    }
}
