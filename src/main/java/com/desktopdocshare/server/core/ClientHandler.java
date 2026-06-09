package com.desktopdocshare.server.core;

import com.desktopdocshare.common.protocol.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.Map;

/**
 * 客户端连接处理器 — implements Runnable（implements 场景④）
 *
 * 每个客户端连接一个实例，在独立线程中运行。
 * 实现了 ClientHandlerContext，供 ICommand 处理器操作网络连接。
 */
public class ClientHandler implements Runnable, ClientHandlerContext {
    private static final Logger log = LoggerFactory.getLogger(ClientHandler.class);

    private final Socket socket;
    private final ServerMain server;
    private final InputStream in;
    private final OutputStream out;

    private Integer userId;
    private String token;
    private volatile boolean alive = true;

    public ClientHandler(Socket socket, ServerMain server) throws IOException {
        this.socket = socket;
        this.server = server;
        this.in = socket.getInputStream();
        this.out = socket.getOutputStream();
    }

    @Override
    public void run() {
        log.debug("ClientHandler started for {}", socket.getRemoteSocketAddress());
        try {
            while (this.alive && !Thread.currentThread().isInterrupted()) {
                // 读取一个 JSON 帧（控制通道）
                String json = PacketCodec.decodeAsString(this.in);
                if (json == null) break; // EOF

                log.debug("Received: {}", json);

                // 解析为 Request
                Request request = JsonUtil.fromJson(json, Request.class);
                if (request == null) continue;

                // token 验证（除 REGISTER / LOGIN 外）
                if (!isAuthRequired(request.getCommand())) {
                    // 不验证
                } else if (this.server.getSessionManager().validate(request.getToken())) {
                    // 验证通过，自动填充 userId
                    Integer uid = this.server.getSessionManager().getUserId(request.getToken());
                    if (uid != null && this.userId == null) {
                        this.setAuthenticated(uid, request.getToken());
                    }
                } else {
                    Response errorResp = Response.error(request, 2001, "未登录或会话已过期");
                    this.writeResponse(errorResp);
                    continue;
                }

                // 分发处理
                try {
                    this.server.getDispatcher().dispatch(request, this);

                    // 处理完认证命令后，在线用户注册
                    if ("LOGIN".equals(request.getCommand()) && this.userId != null) {
                        this.server.getOnlineUsers().put(this.userId, this);
                    }
                } catch (Exception e) {
                    log.error("Dispatch error for command={}", request.getCommand(), e);
                    this.writeResponse(Response.error(request, 5000, "服务端内部错误: " + e.getMessage()));
                }
            }
        } catch (ProtocolException e) {
            log.error("Protocol error for {}: {}", socket.getRemoteSocketAddress(), e.getMessage());
        } catch (IOException e) {
            if (this.alive) {
                log.debug("Connection lost for {}: {}", socket.getRemoteSocketAddress(), e.getMessage());
            }
        } finally {
            this.alive = false;
            close();
        }
    }

    // ==================== ClientHandlerContext 实现 ====================

    @Override
    public Integer getUserId() {
        return this.userId;
    }

    @Override
    public String getToken() {
        return this.token;
    }

    @Override
    public void writeResponse(Response response) throws IOException {
        String json = JsonUtil.toJson(response);
        log.debug("Sending: {}", json);
        byte[] frame = PacketCodec.encode(json);
        synchronized (this.out) {
            this.out.write(frame);
            this.out.flush();
        }
    }

    @Override
    public void writeBinary(byte[] data) throws IOException {
        byte[] frame = PacketCodec.encode(data);
        synchronized (this.out) {
            this.out.write(frame);
            this.out.flush();
        }
    }

    @Override
    public InputStream getInputStream() {
        return this.in;
    }

    @Override
    public OutputStream getOutputStream() {
        return this.out;
    }

    @Override
    public void setAuthenticated(int userId, String token) {
        this.userId = userId;
        this.token = token;
    }

    @Override
    public boolean isAlive() {
        return this.alive && !this.socket.isClosed();
    }

    // ==================== 内部方法 ====================

    private void close() {
        try {
            if (this.token != null) {
                this.server.getSessionManager().destroy(this.token);
            }
            this.socket.close();
        } catch (IOException e) { /* ignore */ }
        log.info("Client disconnected: {}", socket.getRemoteSocketAddress());
    }

    /**
     * 是否需要登录验证
     */
    private boolean isAuthRequired(String command) {
        return !"REGISTER".equals(command) && !"LOGIN".equals(command);
    }
}
