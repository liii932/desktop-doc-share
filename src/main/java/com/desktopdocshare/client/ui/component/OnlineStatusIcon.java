package com.desktopdocshare.client.ui.component;

import javax.swing.*;
import java.awt.*;

/**
 * 在线状态图标组件
 */
public class OnlineStatusIcon extends JLabel {

    private boolean online;

    public OnlineStatusIcon() {
        this(false);
    }

    public OnlineStatusIcon(boolean online) {
        setOnline(online);
        this.setFont(new Font("SansSerif", Font.BOLD, 12));
    }

    public void setOnline(boolean online) {
        this.online = online;
        if (online) {
            this.setText("● 在线");
            this.setForeground(new Color(0, 150, 0));
        } else {
            this.setText("○ 离线");
            this.setForeground(Color.GRAY);
        }
    }

    public boolean isOnline() {
        return this.online;
    }
}
