package com.desktopdocshare.common.protocol;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 请求消息 (C→S)
 */
public class Request {
    private static final AtomicInteger SEQ = new AtomicInteger(0);

    private String version;
    private String command;
    private int seq;
    private String token;
    private Map<String, Object> data;

    public Request() {
        this.version = "1.0";
        this.seq = SEQ.incrementAndGet();
    }

    public Request(String command, String token, Map<String, Object> data) {
        this();
        this.command = command;
        this.token = token;
        this.data = data;
    }

    // ---- getters / setters ----

    public String getVersion() {
        return this.version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getCommand() {
        return this.command;
    }

    public void setCommand(String command) {
        this.command = command;
    }

    public int getSeq() {
        return this.seq;
    }

    public void setSeq(int seq) {
        this.seq = seq;
    }

    public String getToken() {
        return this.token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public Map<String, Object> getData() {
        return this.data;
    }

    public void setData(Map<String, Object> data) {
        this.data = data;
    }

    @Override
    public String toString() {
        return "Request{command=" + this.command + ", seq=" + this.seq + "}";
    }
}
