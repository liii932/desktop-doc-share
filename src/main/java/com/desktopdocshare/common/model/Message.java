package com.desktopdocshare.common.model;

import java.util.Objects;

/**
 * 聊天消息实体 — 对应数据库 chat_message 表（V2.0）
 * 业务规则（应用层校验）：
 *   - 私聊：toUid != null && circleId == 0
 *   - 群聊：toUid == 0  && circleId > 0
 *   - 不允许两者同时为0或同时非0
 */
public class Message {
    private int id;
    private int fromUid;
    private int toUid;        // 私聊接收方，0 表示群聊
    private int circleId;     // 圈子ID，0 表示私聊
    private String content;
    private int msgType;      // 1:文本
    private int isRead;       // 0:未读 1:已读
    private String createdAt;

    // 关联字段（查询时填充）
    private String fromUsername;
    private String toUsername;

    public Message() {}

    /** 私聊消息构造 */
    public static Message privateMsg(int fromUid, int toUid, String content) {
        Message msg = new Message();
        msg.fromUid = fromUid;
        msg.toUid = toUid;
        msg.circleId = 0;
        msg.content = content;
        msg.msgType = 1;
        return msg;
    }

    /** 群聊消息构造 */
    public static Message groupMsg(int fromUid, int circleId, String content) {
        Message msg = new Message();
        msg.fromUid = fromUid;
        msg.toUid = 0;
        msg.circleId = circleId;
        msg.content = content;
        msg.msgType = 1;
        return msg;
    }

    /** 是否为私聊 */
    public boolean isPrivate() {
        return this.toUid > 0 && this.circleId == 0;
    }

    /** 是否为群聊 */
    public boolean isGroup() {
        return this.toUid == 0 && this.circleId > 0;
    }

    // ---- getters / setters ----

    public int getId() {
        return this.id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getFromUid() {
        return this.fromUid;
    }

    public void setFromUid(int fromUid) {
        this.fromUid = fromUid;
    }

    public int getToUid() {
        return this.toUid;
    }

    public void setToUid(int toUid) {
        this.toUid = toUid;
    }

    public int getCircleId() {
        return this.circleId;
    }

    public void setCircleId(int circleId) {
        this.circleId = circleId;
    }

    public String getContent() {
        return this.content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public int getMsgType() {
        return this.msgType;
    }

    public void setMsgType(int msgType) {
        this.msgType = msgType;
    }

    public int getIsRead() {
        return this.isRead;
    }

    public void setIsRead(int isRead) {
        this.isRead = isRead;
    }

    public String getCreatedAt() {
        return this.createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getFromUsername() {
        return this.fromUsername;
    }

    public void setFromUsername(String fromUsername) {
        this.fromUsername = fromUsername;
    }

    public String getToUsername() {
        return this.toUsername;
    }

    public void setToUsername(String toUsername) {
        this.toUsername = toUsername;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Message message)) return false;
        return this.id == message.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(this.id);
    }

    @Override
    public String toString() {
        return "Message{from=" + this.fromUsername + ", to=" + this.toUsername + ", content='" + this.content + "'}";
    }
}
