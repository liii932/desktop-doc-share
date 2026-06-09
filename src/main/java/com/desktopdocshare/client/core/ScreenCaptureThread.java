package com.desktopdocshare.client.core;

import java.io.OutputStream;
import java.util.function.Consumer;

/**
 * 屏幕捕获线程 — implements Runnable（implements 场景④）
 *
 * 使用 Robot 定时截屏 → JPEG 压缩 → 通过回调推送帧数据。
 * 帧率控制在 2-5 FPS，全帧传输。
 */
public class ScreenCaptureThread implements Runnable {

    private final Consumer<byte[]> frameCallback;
    private volatile boolean running = false;
    private volatile int fps = 3; // 默认 3 FPS

    public ScreenCaptureThread(Consumer<byte[]> frameCallback) {
        this.frameCallback = frameCallback;
    }

    public void setFps(int fps) {
        this.fps = Math.max(1, Math.min(5, fps));
    }

    public void start() {
        this.running = true;
        new Thread(this, "screen-capture").start();
    }

    public void stop() {
        this.running = false;
    }

    @Override
    public void run() {
        while (this.running) {
            try {
                byte[] frame = ScreenDataChannel.captureScreen(0.4f); // JPEG quality 0.4
                this.frameCallback.accept(frame);
                Thread.sleep(1000 / this.fps);
            } catch (Exception e) {
                // 捕获失败时继续
                try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            }
        }
    }
}
