package com.desktopdocshare.server.service;

import java.util.List;

/**
 * 好友服务接口
 */
public interface IFriendService {
    /** 添加好友 */
    void addFriend(int userId, int friendId, int securityLevel) throws Exception;

    /** 删除好友 */
    void removeFriend(int userId, int friendId) throws Exception;

    /** 判断是否为好友 */
    boolean isFriend(int userId, int otherId) throws Exception;

    /** 获取好友 ID 列表 */
    List<Integer> getFriendIds(int userId) throws Exception;

    /** 获取安全级别 */
    int getSecurityLevel(int userId, int friendId) throws Exception;
}
