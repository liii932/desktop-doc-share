package com.desktopdocshare.common.protocol;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * PacketCodec 单元测试 — TLV 编解码正确性
 */
class PacketCodecTest {

    @Test
    @DisplayName("编码后解码 → 内容一致")
    void encodeDecodeRoundTrip() throws Exception {
        String original = "{\"command\":\"LOGIN\",\"data\":{\"username\":\"test\"}}";
        byte[] frame = PacketCodec.encode(original);
        byte[] decoded = PacketCodec.decode(new ByteArrayInputStream(frame));
        String result = new String(decoded);
        assertEquals(original, result);
    }

    @Test
    @DisplayName("空字符串帧")
    void emptyBody() throws Exception {
        byte[] frame = PacketCodec.encode("{}");
        byte[] decoded = PacketCodec.decode(new ByteArrayInputStream(frame));
        assertEquals("{}", new String(decoded));
    }

    @Test
    @DisplayName("空帧（长度=0）")
    void zeroLengthFrame() throws Exception {
        byte[] frame = PacketCodec.encode(new byte[0]);
        byte[] decoded = PacketCodec.decode(new ByteArrayInputStream(frame));
        assertEquals(0, decoded.length);
    }

    @Test
    @DisplayName("大消息（100KB 模拟文件元信息批量）")
    void largeMessage() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 100_000; i++) {
            sb.append('a');
        }
        String largeJson = "{\"text\":\"" + sb + "\"}";
        byte[] frame = PacketCodec.encode(largeJson);
        byte[] decoded = PacketCodec.decode(new ByteArrayInputStream(frame));
        assertEquals(largeJson, new String(decoded));
    }

    @Test
    @DisplayName("二进制数据编码/解码")
    void binaryData() throws Exception {
        byte[] data = new byte[64 * 1024]; // 64KB
        for (int i = 0; i < data.length; i++) data[i] = (byte) (i % 256);
        byte[] frame = PacketCodec.encode(data);
        byte[] decoded = PacketCodec.decode(new ByteArrayInputStream(frame));
        assertArrayEquals(data, decoded);
    }

    @Test
    @DisplayName("粘包拆分：流中有多个连续帧")
    void multipleFramesInStream() throws Exception {
        String msg1 = "{\"cmd\":\"A\"}";
        String msg2 = "{\"cmd\":\"B\"}";
        byte[] frame1 = PacketCodec.encode(msg1);
        byte[] frame2 = PacketCodec.encode(msg2);

        // 拼接为一个流
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        bos.write(frame1);
        bos.write(frame2);
        InputStream in = new ByteArrayInputStream(bos.toByteArray());

        byte[] decoded1 = PacketCodec.decode(in);
        byte[] decoded2 = PacketCodec.decode(in);
        assertEquals(msg1, new String(decoded1));
        assertEquals(msg2, new String(decoded2));
    }

    @Test
    @DisplayName("超长帧 → 抛出 ProtocolException")
    void exceedsMaxLength() {
        // 构造一个声称长度超过 MAX 的帧
        byte[] lenBytes = new byte[]{
            (byte) ((PacketCodec.MAX_FRAME_LENGTH + 1) >> 24),
            (byte) ((PacketCodec.MAX_FRAME_LENGTH + 1) >> 16),
            (byte) ((PacketCodec.MAX_FRAME_LENGTH + 1) >> 8),
            (byte) ((PacketCodec.MAX_FRAME_LENGTH + 1))
        };
        InputStream in = new ByteArrayInputStream(lenBytes);
        assertThrows(ProtocolException.class, () -> PacketCodec.decode(in));
    }

    @Test
    @DisplayName("EOF 在长度前缀处 → 返回 null")
    void eofDuringLengthPrefix() throws Exception {
        InputStream in = new ByteArrayInputStream(new byte[0]);
        assertNull(PacketCodec.decode(in));
    }

    @Test
    @DisplayName("EOF 在消息体中间 → 抛出 ProtocolException")
    void eofDuringBody() {
        byte[] lenBytes = new byte[]{0, 0, 0, 10}; // 声称 10 字节
        byte[] body = new byte[3];                  // 但只有 3 字节
        byte[] combined = new byte[7];
        System.arraycopy(lenBytes, 0, combined, 0, 4);
        System.arraycopy(body, 0, combined, 4, 3);
        InputStream in = new ByteArrayInputStream(combined);
        assertThrows(ProtocolException.class, () -> PacketCodec.decode(in));
    }

    @Test
    @DisplayName("流式写入 → 流式读取")
    void streamWriteAndRead() throws Exception {
        String json = "{\"test\":true}";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        PacketCodec.encode(bos, json.getBytes());

        ByteArrayInputStream bis = new ByteArrayInputStream(bos.toByteArray());
        byte[] decoded = PacketCodec.decode(bis);
        assertEquals(json, new String(decoded));
    }

    @Test
    @DisplayName("decodeAsString 便捷方法")
    void decodeAsStringMethod() throws Exception {
        String input = "{\"hello\":\"world\"}";
        byte[] frame = PacketCodec.encode(input);
        String result = PacketCodec.decodeAsString(new ByteArrayInputStream(frame));
        assertEquals(input, result);
    }
}
