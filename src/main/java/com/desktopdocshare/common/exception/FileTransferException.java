package com.desktopdocshare.common.exception;

/**
 * 文件传输异常 — extends IOException（间接 extends Exception）
 */
public class FileTransferException extends java.io.IOException {
    private final int errorCode;

    public FileTransferException(int errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public FileTransferException(int errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return this.errorCode;
    }
}
