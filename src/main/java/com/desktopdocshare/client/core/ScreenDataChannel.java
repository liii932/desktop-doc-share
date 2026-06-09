package com.desktopdocshare.client.core;

import com.desktopdocshare.common.protocol.PacketCodec;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * 屏幕帧数据通道 — implements IDataChannel（implements 场景⑥）
 *
 * 通过控制通道传输 JPEG 编码的屏幕帧，每帧以 TLV 分帧包装。
 * 2-5 FPS 全帧传输，JPEG quality 0.3-0.5。
 */
public class ScreenDataChannel implements IDataChannel {
    private final InputStream in;
    private final OutputStream out;
    private volatile boolean open = true;

    public ScreenDataChannel(InputStream in, OutputStream out) {
        this.in = in;
        this.out = out;
    }

    @Override
    public void send(byte[] data, int offset, int length) throws IOException {
        byte[] payload = new byte[length - offset];
        System.arraycopy(data, offset, payload, 0, length - offset);
        PacketCodec.encode(this.out, payload);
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

    // ==================== 屏幕帧专用 ====================

    /** 捕获屏幕并编码为 JPEG */
    public static byte[] captureScreen(float quality) throws Exception {
        Rectangle screen = new Rectangle(Toolkit.getDefaultToolkit().getScreenSize());
        Robot robot = new Robot();
        BufferedImage image = robot.createScreenCapture(screen);

        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        // 手动 JPEG 压缩
        javax.imageio.IIOImage iioImage = new javax.imageio.IIOImage(image, null, null);
        javax.imageio.ImageWriteParam param = ImageIO.getImageWritersByFormatName("jpeg").next().getDefaultWriteParam();
        param.setCompressionMode(javax.imageio.ImageWriteParam.MODE_EXPLICIT);
        param.setCompressionQuality(quality);

        try (javax.imageio.stream.ImageOutputStream ios = ImageIO.createImageOutputStream(bos)) {
            var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            writer.setOutput(ios);
            writer.write(null, iioImage, param);
            writer.dispose();
        }
        return bos.toByteArray();
    }

    /** 接收一帧并解码为 BufferedImage */
    public static BufferedImage decodeFrame(byte[] data) throws IOException {
        if (data == null || data.length == 0) return null;
        return ImageIO.read(new java.io.ByteArrayInputStream(data));
    }
}
