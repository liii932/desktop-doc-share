package com.desktopdocshare.common.protocol;

/**
 * 命令枚举 — 定义客户端与服务端之间的所有命令
 */
public enum Command {
    // ===== V1.0 =====
    REGISTER,
    LOGIN,
    LOGOUT,
    FILE_LIST,
    FILE_UPLOAD_REQ,
    FILE_UPLOAD_CHUNK,    // 数据通道
    FILE_UPLOAD_DONE,
    FILE_DOWNLOAD_REQ,
    FILE_DOWNLOAD_CHUNK,  // 数据通道
    FILE_DELETE,
    SHARE_CREATE,
    SHARE_REVOKE,
    SHARE_LIST,
    FRIEND_ADD,
    FRIEND_REMOVE,
    FRIEND_LIST,
    HEARTBEAT,

    // ===== V2.0 =====
    CHAT_SEND,
    MESSAGE_PUSH,         // S→C
    CHAT_HISTORY,
    SCREEN_START,
    SCREEN_STOP,
    SCREEN_FRAME,         // S→C 数据通道
    SCREEN_WATCH,
    SCREEN_UNWATCH;

    /** 是否为数据通道命令（二进制传输，不走JSON） */
    public boolean isDataChannel() {
        return this == FILE_UPLOAD_CHUNK
            || this == FILE_DOWNLOAD_CHUNK
            || this == SCREEN_FRAME;
    }

    /** 是否为服务端主动推送 */
    public boolean isServerPush() {
        return this == MESSAGE_PUSH || this == SCREEN_FRAME || this == FILE_DOWNLOAD_CHUNK;
    }
}
