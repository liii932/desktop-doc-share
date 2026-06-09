package com.desktopdocshare.server.core;

import com.desktopdocshare.common.util.SecurityUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 会话管理器 — implements ISessionManager
 *
 * 内存中维护 token → userId 映射，线程安全。
 */
public class SessionManager implements ISessionManager {
    private static final Logger log = LoggerFactory.getLogger(SessionManager.class);

    /** token → userId */
    private final ConcurrentHashMap<String, Integer> sessions = new ConcurrentHashMap<>();
    /** userId → token（反向索引，防止重复登录） */
    private final ConcurrentHashMap<Integer, String> userTokens = new ConcurrentHashMap<>();

    @Override
    public String createSession(int userId) {
        // 如已有旧 session，先销毁
        String oldToken = this.userTokens.get(userId);
        if (oldToken != null) {
            this.sessions.remove(oldToken);
        }

        String token = SecurityUtil.generateToken();
        this.sessions.put(token, userId);
        this.userTokens.put(userId, token);
        log.info("Session created: userId={}, token={}", userId, token);
        return token;
    }

    @Override
    public Integer getUserId(String token) {
        if (token == null || token.isEmpty()) return null;
        return this.sessions.get(token);
    }

    @Override
    public boolean validate(String token) {
        return this.sessions.containsKey(token);
    }

    @Override
    public void destroy(String token) {
        Integer userId = this.sessions.remove(token);
        if (userId != null) {
            this.userTokens.remove(userId);
            log.info("Session destroyed: userId={}", userId);
        }
    }

    @Override
    public void cleanup() {
        // 内存 session 无过期机制，依靠心跳和显式 logout 清理
        // P0 实现用简单的 TTL 可在此扩展
    }
}
