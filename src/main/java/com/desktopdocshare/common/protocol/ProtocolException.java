package com.desktopdocshare.common.protocol;

import java.io.IOException;

/**
 * 协议异常 — extends IOException（间接 extends Exception 场景⑤）
 */
public class ProtocolException extends IOException {
    private final int errorCode;

    public ProtocolException(int errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public ProtocolException(int errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return this.errorCode;
    }
}
