package com.desktopdocshare.common.protocol;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;

/**
 * 数据包编解码器 — TLV 分帧
 *
 * 帧格式: [4字节消息长度(int, 大端序)] [消息体(UTF-8 JSON 或原始二进制)]
 *
 * 控制通道：消息体 = JSON 的 UTF-8 字节
 * 数据通道：消息体 = 原始二进制（文件块 / 屏幕帧）
 */
public class PacketCodec {

    /** 最大消息长度 50MB（防止恶意超大长度） */
    public static final int MAX_FRAME_LENGTH = 50 * 1024 * 1024;

    private PacketCodec() {}

    // ==================== 编码 ====================

    /** 将 JSON 字符串编码为帧字节数组 */
    public static byte[] encode(String json) {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        return pack(body);
    }

    /** 将字节数组编码为帧 */
    public static byte[] encode(byte[] body) {
        return pack(body);
    }

    /** 将帧写入输出流 */
    public static void encode(OutputStream out, byte[] body) throws IOException {
        byte[] lenBytes = ByteBuffer.allocate(4).putInt(body.length).array();
        out.write(lenBytes);
        out.write(body);
        out.flush();
    }

    // ==================== 解码 ====================

    /** 从输入流读取一个完整帧（阻塞直到长度前缀到达并读完完整帧，或超时） */
    public static byte[] decode(InputStream in) throws IOException {
        // 1. 读取 4 字节长度前缀
        byte[] lenBytes = readFully(in, 4);
        if (lenBytes == null) return null; // EOF

        int length = ByteBuffer.wrap(lenBytes).getInt();

        if (length < 0 || length > MAX_FRAME_LENGTH) {
            throw new ProtocolException(1001, "Invalid frame length: " + length);
        }

        if (length == 0) {
            return new byte[0]; // 空帧（如心跳）
        }

        // 2. 读取消息体
        byte[] body = readFully(in, length);
        if (body == null) {
            throw new ProtocolException(1002, "Unexpected EOF while reading frame body");
        }

        return body;
    }

    /** 解码为 JSON 字符串 */
    public static String decodeAsString(InputStream in) throws IOException {
        byte[] body = decode(in);
        return body != null ? new String(body, StandardCharsets.UTF_8) : null;
    }

    // ==================== 辅助方法 ====================

    private static byte[] pack(byte[] body) {
        ByteBuffer buffer = ByteBuffer.allocate(4 + body.length);
        buffer.putInt(body.length);
        buffer.put(body);
        return buffer.array();
    }

    /**
     * 从输入流中精确读取指定字节数
     * @return 字节数组，如果到达 EOF 则返回 null
     */
    static byte[] readFully(InputStream in, int length) throws IOException {
        byte[] buf = new byte[length];
        int offset = 0;
        while (offset < length) {
            int read = in.read(buf, offset, length - offset);
            if (read == -1) {
                if (offset == 0) return null; // 正常 EOF
                throw new ProtocolException(1002, "Unexpected EOF: expected " + length + " bytes, got " + offset);
            }
            offset += read;
        }
        return buf;
    }

    /**
     * 从输入流中读取所有剩余字节并拼成一个完整帧（用于数据通道接收）
     * 返回 ByteArrayOutputStream 可用于后续读取
     */
    public static ByteArrayOutputStream decodeToStream(InputStream in, int length) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(length);
        byte[] buf = new byte[8192];
        int remaining = length;
        while (remaining > 0) {
            int toRead = Math.min(buf.length, remaining);
            int read = in.read(buf, 0, toRead);
            if (read == -1) break;
            bos.write(buf, 0, read);
            remaining -= read;
        }
        return bos;
    }
}
