package com.desktopdocshare.client.ui.component;

import com.desktopdocshare.common.model.User;

import javax.swing.*;
import java.awt.*;

/**
 * 好友列表自定义渲染器
 */
public class FriendListCellRenderer extends JLabel implements ListCellRenderer<User> {

    public FriendListCellRenderer() {
        this.setOpaque(true);
    }

    @Override
    public Component getListCellRendererComponent(
            JList<? extends User> list, User user, int index,
            boolean isSelected, boolean cellHasFocus) {

        String display = user.getNickname() != null && !user.getNickname().isEmpty()
                ? user.getNickname() + " (" + user.getUsername() + ")"
                : user.getUsername();

        String statusIcon = user.getStatus() == 1 ? "●" : "○";
        String statusText = user.getStatus() == 1 ? "在线" : "离线";
        Color statusColor = user.getStatus() == 1 ? new Color(0, 150, 0) : Color.GRAY;

        this.setText(statusIcon + " " + display + "  [" + statusText + "]");
        this.setForeground(statusColor);

        if (isSelected) {
            this.setBackground(list.getSelectionBackground());
            this.setForeground(list.getSelectionForeground());
        } else {
            this.setBackground(list.getBackground());
        }

        this.setBorder(BorderFactory.createEmptyBorder(2, 8, 2, 8));
        return this;
    }
}
