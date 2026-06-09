package com.desktopdocshare.client.ui.component;

import javax.swing.*;
import java.awt.*;

/**
 * 文件传输进度条组件
 */
public class FileTransferProgressBar extends JPanel {
    private JProgressBar progressBar;
    private JLabel fileNameLabel;
    private JLabel statusLabel;

    public FileTransferProgressBar() {
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 2));
        this.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.LIGHT_GRAY),
                BorderFactory.createEmptyBorder(5, 8, 5, 8)));

        this.fileNameLabel = new JLabel("未选择文件");
        this.add(this.fileNameLabel, BorderLayout.NORTH);

        this.progressBar = new JProgressBar(0, 100);
        this.progressBar.setStringPainted(true);
        this.add(this.progressBar, BorderLayout.CENTER);

        this.statusLabel = new JLabel(" ");
        this.statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        this.add(this.statusLabel, BorderLayout.SOUTH);
    }

    public void setFileName(String name) {
        this.fileNameLabel.setText(name);
    }

    public void setProgress(int percent) {
        this.progressBar.setValue(percent);
        this.progressBar.setString(percent + "%");
    }

    public void setStatus(String text) {
        this.statusLabel.setText(text);
    }

    public void reset() {
        this.progressBar.setValue(0);
        this.progressBar.setString("0%");
        this.fileNameLabel.setText("未选择文件");
        this.statusLabel.setText(" ");
    }
}
