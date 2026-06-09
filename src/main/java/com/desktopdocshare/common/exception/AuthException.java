package com.desktopdocshare.common.exception;

/**
 * 认证异常 — extends Exception（extends 场景⑤）
 */
public class AuthException extends Exception {
    private final int errorCode;

    public AuthException(int errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return this.errorCode;
    }
}
