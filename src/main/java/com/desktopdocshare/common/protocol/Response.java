package com.desktopdocshare.common.protocol;

import java.util.Map;

/**
 * 响应消息 (S→C)
 * 始终包含 version / command / seq / status / error_code / error_message / token / data
 */
public class Response {
    private String version;
    private String command;
    private int seq;
    private String status;       // "OK" 或 "ERROR"
    private int errorCode;
    private String errorMessage;
    private String token;
    private Map<String, Object> data;

    public Response() {
        this.version = "1.0";
    }

    /** 从请求构建成功响应 */
    public static Response ok(Request req) {
        Response resp = new Response();
        resp.command = req.getCommand();
        resp.seq = req.getSeq();
        resp.status = "OK";
        resp.errorCode = 0;
        resp.errorMessage = "";
        resp.token = req.getToken();
        return resp;
    }

    /** 从请求构建成功响应（带 data） */
    public static Response ok(Request req, Map<String, Object> data) {
        Response resp = ok(req);
        resp.data = data;
        return resp;
    }

    /** 从请求构建错误响应 */
    public static Response error(Request req, int errorCode, String errorMessage) {
        Response resp = new Response();
        resp.command = req.getCommand();
        resp.seq = req.getSeq();
        resp.status = "ERROR";
        resp.errorCode = errorCode;
        resp.errorMessage = errorMessage;
        resp.token = req.getToken();
        return resp;
    }

    /** 服务端主动推送（无请求对应） */
    public static Response push(String command, Map<String, Object> data) {
        Response resp = new Response();
        resp.version = "1.0";
        resp.command = command;
        resp.status = "OK";
        resp.errorCode = 0;
        resp.data = data;
        return resp;
    }

    public boolean isOk() {
        return "OK".equals(this.status);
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

    public String getStatus() {
        return this.status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getErrorCode() {
        return this.errorCode;
    }

    public void setErrorCode(int errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return this.errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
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
        return "Response{command=" + this.command + ", status=" + this.status + ", errorCode=" + this.errorCode + "}";
    }
}
