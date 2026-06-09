package com.desktopdocshare.server.core;

/**
 * 会话管理接口 — 预留扩展
 */
public interface ISessionManager {
    /** 创建会话，返回 token */
    String createSession(int userId);

    /** 根据 token 获取 userId */
    Integer getUserId(String token);

    /** 验证 token 有效性 */
    boolean validate(String token);

    /** 销毁会话 */
    void destroy(String token);

    /** 清理所有过期会话（定时调用） */
    void cleanup();
}
