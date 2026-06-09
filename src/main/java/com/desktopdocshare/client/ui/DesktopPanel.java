package com.desktopdocshare.client.ui;

import com.desktopdocshare.client.core.ScreenDataChannel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.image.BufferedImage;

/**
 * 桌面共享面板 — extends JPanel, implements MouseListener（extends 场景④ + implements 场景②）
 *
 * 覆盖 paintComponent 渲染远端桌面帧。
 */
public class DesktopPanel extends JPanel implements MouseListener {

    private BufferedImage currentFrame;
    private JLabel statusLabel;
    private JButton startButton;
    private JButton stopButton;
    private JButton watchButton;
    private JTextField targetIdField;
    private volatile boolean watching = false;
    private volatile boolean broadcasting = false;
    private JPanel displayArea;

    public DesktopPanel() {
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 5));
        this.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        // 控制面板
        JPanel controlPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        this.startButton = new JButton("开始共享");
        this.stopButton = new JButton("停止共享");
        this.watchButton = new JButton("观看");
        this.targetIdField = new JTextField(5);
        controlPanel.add(new JLabel("目标用户ID:"));
        controlPanel.add(this.targetIdField);
        controlPanel.add(this.watchButton);
        controlPanel.add(this.startButton);
        controlPanel.add(this.stopButton);
        this.statusLabel = new JLabel("就绪");
        controlPanel.add(this.statusLabel);
        this.add(controlPanel, BorderLayout.NORTH);

        // 帧显示区
        this.displayArea = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int pw = this.getWidth();
                int ph = this.getHeight();
                if (currentFrame != null) {
                    int iw = currentFrame.getWidth();
                    int ih = currentFrame.getHeight();
                    double scale = Math.min((double) pw / iw, (double) ph / ih);
                    int dw = (int) (iw * scale);
                    int dh = (int) (ih * scale);
                    int dx = (pw - dw) / 2;
                    int dy = (ph - dh) / 2;
                    g.drawImage(currentFrame, dx, dy, dw, dh, null);
                } else {
                    g.setColor(Color.GRAY);
                    g.drawString("等待桌面共享帧...", pw / 2 - 50, ph / 2);
                }
            }
        };
        this.displayArea.setBackground(Color.BLACK);
        this.displayArea.setPreferredSize(new Dimension(640, 480));
        this.add(this.displayArea, BorderLayout.CENTER);
        this.displayArea.addMouseListener(this);
    }

    // ==================== 帧更新 ====================

    public void updateFrame(byte[] frameData) {
        if (frameData == null) return;
        try {
            this.currentFrame = ScreenDataChannel.decodeFrame(frameData);
            this.displayArea.repaint();
        } catch (Exception e) {
            this.statusLabel.setText("帧解码失败: " + e.getMessage());
        }
    }

    // ==================== 状态 ====================

    public void setBroadcasting(boolean v) { this.broadcasting = v; }
    public boolean isBroadcasting() { return this.broadcasting; }
    public void setWatching(boolean v) { this.watching = v; }
    public boolean isWatching() { return this.watching; }
    public void setStatus(String s) { this.statusLabel.setText(s); }

    // ==================== 按钮引用 ====================

    public JButton getStartButton() { return this.startButton; }
    public JButton getStopButton() { return this.stopButton; }
    public JButton getWatchButton() { return this.watchButton; }
    public JTextField getTargetIdField() { return this.targetIdField; }

    // ==================== MouseListener ====================

    @Override public void mouseClicked(MouseEvent e) {}
    @Override public void mousePressed(MouseEvent e) {}
    @Override public void mouseReleased(MouseEvent e) {}
    @Override public void mouseEntered(MouseEvent e) {}
    @Override public void mouseExited(MouseEvent e) {}
}
