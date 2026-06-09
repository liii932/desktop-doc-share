package com.desktopdocshare.common.protocol;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 客户端连接上下文 — 供 ICommand 处理器使用
 * 由服务端 ClientHandler 实现，通过此接口操作网络连接和会话
 */
public interface ClientHandlerContext {
    /** 获取用户 ID（登录后） */
    Integer getUserId();

    /** 获取会话令牌（登录后） */
    String getToken();

    /** 写入响应帧到客户端 */
    void writeResponse(Response response) throws IOException;

    /** 写入原始二进制帧到客户端（数据通道） */
    void writeBinary(byte[] data) throws IOException;

    /** 获取输入流 */
    InputStream getInputStream();

    /** 获取输出流 */
    OutputStream getOutputStream();

    /** 标记登录（服务端调用） */
    void setAuthenticated(int userId, String token);

    /** 连接是否存活 */
    boolean isAlive();
}
