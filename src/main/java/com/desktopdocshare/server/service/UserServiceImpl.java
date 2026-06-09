package com.desktopdocshare.server.service;

import com.desktopdocshare.common.model.User;
import com.desktopdocshare.common.util.SecurityUtil;
import com.desktopdocshare.server.dao.UserDao;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 用户服务实现 — implements IUserService
 */
public class UserServiceImpl implements IUserService {
    private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class);

    private final UserDao userDao;

    public UserServiceImpl(UserDao userDao) {
        this.userDao = userDao;
    }

    @Override
    public int register(String username, String password, String nickname) throws Exception {
        // 参数校验
        if (username == null || username.trim().isEmpty()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("密码不能少于6位");
        }
        username = username.trim();

        // 检查重复
        User existing = this.userDao.findByUsername(username);
        if (existing != null) {
            throw new IllegalArgumentException("用户名已存在");
        }

        // 加密存储
        String salt = SecurityUtil.generateSalt();
        String passwordHash = SecurityUtil.hash(password, salt);

        User user = new User(username, passwordHash, salt, nickname != null ? nickname : username);
        int id = this.userDao.insert(user);
        log.info("User registered: id={}, username={}", id, username);
        return id;
    }

    @Override
    public User login(String username, String password) throws Exception {
        User user = this.userDao.findByUsername(username);
        if (user == null) {
            log.debug("Login failed: username '{}' not found", username);
            return null;
        }

        String expectedHash = SecurityUtil.hash(password, user.getSalt());
        if (!expectedHash.equals(user.getPasswordHash())) {
            log.debug("Login failed: password mismatch for '{}'", username);
            return null;
        }

        log.info("User logged in: id={}, username={}", user.getId(), username);
        return user;
    }

    @Override
    public User findById(int userId) throws Exception {
        return this.userDao.findById(userId);
    }

    @Override
    public User findByUsername(String username) throws Exception {
        return this.userDao.findByUsername(username);
    }

    @Override
    public void updateStatus(int userId, int status) throws Exception {
        this.userDao.updateStatus(userId, status);
    }

    @Override
    public void updateProfile(int userId, String nickname, String avatarPath) throws Exception {
        this.userDao.updateProfile(userId, nickname, avatarPath);
    }
}
