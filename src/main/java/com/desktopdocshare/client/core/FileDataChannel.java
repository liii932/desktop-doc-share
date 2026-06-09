package com.desktopdocshare.client.core;

import com.desktopdocshare.common.protocol.PacketCodec;
import com.desktopdocshare.common.util.FileUtil;

import java.io.*;

/**
 * 文件数据通道 — implements IDataChannel
 *
 * 实现文件块二进制传输：
 * 协议格式: [4字节传输令牌(int)] [4字节块序号(int)] [4字节数据长度(int)] [数据体]
 */
public class FileDataChannel implements IDataChannel {
    private final InputStream in;
    private final OutputStream out;
    private final String transferToken;
    private volatile boolean open = true;

    public FileDataChannel(InputStream in, OutputStream out, String transferToken) {
        this.in = in;
        this.out = out;
        this.transferToken = transferToken;
    }

    /**
     * 发送一个文件块（客户端上传）
     * @param chunkIndex 块序号（0-based）
     * @param data 块数据
     */
    public void sendChunk(int chunkIndex, byte[] data) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(12 + data.length);
        DataOutputStream dos = new DataOutputStream(bos);

        // 传输令牌（4 字节 hash code，简化）
        dos.writeInt(this.transferToken.hashCode());
        // 块序号
        dos.writeInt(chunkIndex);
        // 数据长度
        dos.writeInt(data.length);
        dos.write(data);
        dos.flush();

        byte[] frame = bos.toByteArray();
        PacketCodec.encode(this.out, frame);
    }

    @Override
    public void send(byte[] data, int offset, int length) throws IOException {
        PacketCodec.encode(this.out, data);
    }

    @Override
    public byte[] receive() throws IOException {
        return PacketCodec.decode(this.in);
    }

    @Override
    public boolean isOpen() {
        return this.open;
    }

    @Override
    public void close() {
        this.open = false;
    }

    // ==================== 工厂方法 ====================

    /** 从文件读取指定块并发送 */
    public void sendFileChunk(File file, int chunkIndex) throws IOException {
        byte[] data = FileUtil.readChunk(file, chunkIndex);
        this.sendChunk(chunkIndex, data);
    }

    /** 接收一个块并写入文件 */
    public int receiveFileChunk(File file, int chunkIndex) throws IOException {
        byte[] frame = PacketCodec.decode(this.in);
        if (frame == null) return -1;

        // 解析帧头
        java.nio.ByteBuffer buf = java.nio.ByteBuffer.wrap(frame);
        int tokenHash = buf.getInt();
        int index = buf.getInt();
        int dataLen = buf.getInt();
        byte[] data = new byte[dataLen];
        buf.get(data);

        if (index != chunkIndex) {
            throw new IOException("Chunk mismatch: expected " + chunkIndex + ", got " + index);
        }

        FileUtil.writeChunk(file, index, data);
        return index;
    }
}
