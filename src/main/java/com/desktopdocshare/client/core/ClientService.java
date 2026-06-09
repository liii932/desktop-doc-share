package com.desktopdocshare.client.core;

import com.desktopdocshare.client.util.ClientConfig;
import com.desktopdocshare.common.protocol.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.*;
import java.net.Socket;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * 客户端网络通信服务
 *
 * 负责 Socket 连接、收发 Request/Response、心跳定时器。
 * 接收到的服务端推送消息通过 listener 回调。
 */
public class ClientService {
    private static final Logger log = LoggerFactory.getLogger(ClientService.class);

    private final ClientConfig config;
    private Socket socket;
    private InputStream in;
    private OutputStream out;
    private String sessionToken;
    private volatile boolean connected = false;

    /** 推送消息监听器（S→C，如 MESSAGE_PUSH） */
    private Consumer<Response> pushListener;

    /** 心跳定时器 */
    private ScheduledExecutorService heartbeatTimer;

    public ClientService(ClientConfig config) {
        this.config = config;
    }

    // ==================== 连接管理 ====================

    /** 建立连接 */
    public void connect() throws IOException {
        log.info("Connecting to {}:{}...", this.config.getServerHost(), this.config.getServerPort());
        this.socket = new Socket(this.config.getServerHost(), this.config.getServerPort());
        this.in = this.socket.getInputStream();
        this.out = this.socket.getOutputStream();
        this.connected = true;

        // 启动心跳
        this.heartbeatTimer = Executors.newSingleThreadScheduledExecutor();
        this.heartbeatTimer.scheduleAtFixedRate(this::sendHeartbeat,
                30, 30, TimeUnit.SECONDS);

        log.info("Connected to server");
    }

    /** 断开连接 */
    public void disconnect() {
        this.connected = false;
        if (this.heartbeatTimer != null) {
            this.heartbeatTimer.shutdownNow();
        }
        try { if (this.socket != null) this.socket.close(); } catch (IOException e) { /* ignore */ }
        log.info("Disconnected");
    }

    public boolean isConnected() {
        return this.connected && this.socket != null && this.socket.isConnected();
    }

    // ==================== 请求/响应 ====================

    /**
     * 发送请求，同步等待响应。
     * 同时检查是否有推送消息在响应前到达
     */
    public Response sendRequest(String command, Map<String, Object> data) throws IOException {
        Request request = new Request(command, this.sessionToken, data);
        String json = JsonUtil.toJson(request);
        log.debug("Send: {}", json);
        byte[] frame = PacketCodec.encode(json);
        synchronized (this.out) {
            this.out.write(frame);
            this.out.flush();
        }

        // 循环读取，跳过服务端推送帧，直到收到请求的响应
        int expectedSeq = request.getSeq();
        while (true) {
            String respJson = PacketCodec.decodeAsString(this.in);
            if (respJson == null) {
                this.connected = false;
                throw new IOException("Connection closed by server");
            }
            log.debug("Recv: {}", respJson);
            Response resp = JsonUtil.fromJson(respJson, Response.class);
            if (resp == null) continue;

            // 推送帧 → 交给 listener，继续等待
            if (resp.getCommand() != null && Command.valueOf(resp.getCommand()).isServerPush()) {
                if (this.pushListener != null) {
                    this.pushListener.accept(resp);
                }
                continue;
            }

            // 响应帧 → 返回
            return resp;
        }
    }

    // ==================== 心跳 ====================

    private void sendHeartbeat() {
        if (!this.connected) return;
        try {
            Request req = new Request("HEARTBEAT", this.sessionToken, null);
            byte[] frame = PacketCodec.encode(JsonUtil.toJson(req));
            synchronized (this.out) {
                this.out.write(frame);
                this.out.flush();
            }
            log.trace("Heartbeat sent");
        } catch (IOException e) {
            log.warn("Heartbeat failed", e);
            this.connected = false;
        }
    }

    // ==================== 推送监听 ====================

    /** 设置推送消息回调 */
    public void setPushListener(Consumer<Response> listener) {
        this.pushListener = listener;
    }

    // ==================== token 管理 ====================

    public void setSessionToken(String token) {
        this.sessionToken = token;
    }

    public String getSessionToken() {
        return this.sessionToken;
    }

    /** 异步启动推送消息监听线程（登录后调用） */
    public void startPushListener(Consumer<Response> listener) {
        this.pushListener = listener;
        Thread t = new Thread(() -> {
            while (this.connected) {
                try {
                    String json = PacketCodec.decodeAsString(this.in);
                    if (json == null) break;
                    Response resp = JsonUtil.fromJson(json, Response.class);
                    if (resp != null && listener != null) {
                        listener.accept(resp);
                    }
                } catch (Exception e) {
                    if (this.connected) log.warn("Push listener error: {}", e.getMessage());
                    break;
                }
            }
        }, "push-listener");
        t.setDaemon(true);
        t.start();
    }
}
