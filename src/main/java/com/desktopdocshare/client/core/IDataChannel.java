package com.desktopdocshare.client.core;

import java.io.IOException;

/**
 * 数据通道接口 — V1.0 定义，V2.0 桌面共享复用（implements 场景⑥）
 *
 * 用于传输二进制数据（文件块 / 屏幕帧），与控制通道（JSON）分离。
 */
public interface IDataChannel {
    /** 发送二进制数据块 */
    void send(byte[] data, int offset, int length) throws IOException;

    /** 从数据通道接收一个完整帧 */
    byte[] receive() throws IOException;

    /** 通道是否可用 */
    boolean isOpen();

    /** 关闭通道 */
    void close();
}
