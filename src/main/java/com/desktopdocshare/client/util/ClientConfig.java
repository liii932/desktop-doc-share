package com.desktopdocshare.client.util;

/**
 * 客户端配置
 */
public class ClientConfig {
    private String serverHost;
    private int serverPort;
    private int heartbeatIntervalMs;
    private int connectTimeoutMs;

    public ClientConfig() {
        this.serverHost = "127.0.0.1";
        this.serverPort = 8888;
        this.heartbeatIntervalMs = 30_000;  // 30秒
        this.connectTimeoutMs = 5_000;       // 5秒
    }

    public ClientConfig(String serverHost, int serverPort) {
        this();
        this.serverHost = serverHost;
        this.serverPort = serverPort;
    }

    // ---- getters / setters ----

    public String getServerHost() {
        return this.serverHost;
    }

    public void setServerHost(String serverHost) {
        this.serverHost = serverHost;
    }

    public int getServerPort() {
        return this.serverPort;
    }

    public void setServerPort(int serverPort) {
        this.serverPort = serverPort;
    }

    public int getHeartbeatIntervalMs() {
        return this.heartbeatIntervalMs;
    }

    public void setHeartbeatIntervalMs(int heartbeatIntervalMs) {
        this.heartbeatIntervalMs = heartbeatIntervalMs;
    }

    public int getConnectTimeoutMs() {
        return this.connectTimeoutMs;
    }

    public void setConnectTimeoutMs(int connectTimeoutMs) {
        this.connectTimeoutMs = connectTimeoutMs;
    }
}
