package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.User;

/**
 * 用户服务接口 — 注册 / 登录 / 查询
 */
public interface IUserService {
    /**
     * 注册新用户
     * @return 新用户 ID
     * @throws RuntimeException 用户名已存在或参数非法
     */
    int register(String username, String password, String nickname) throws Exception;

    /**
     * 登录验证
     * @return 用户实体（null 表示失败）
     */
    User login(String username, String password) throws Exception;

    /** 按 ID 查询用户 */
    User findById(int userId) throws Exception;

    /** 按用户名查询用户 */
    User findByUsername(String username) throws Exception;

    /** 更新在线状态 */
    void updateStatus(int userId, int status) throws Exception;

    /** 更新个人资料 */
    void updateProfile(int userId, String nickname, String avatarPath) throws Exception;
}
