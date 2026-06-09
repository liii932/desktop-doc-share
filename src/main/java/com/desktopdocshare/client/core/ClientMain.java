package com.desktopdocshare.client.core;

import com.desktopdocshare.client.ui.LoginFrame;
import com.desktopdocshare.client.util.ClientConfig;

import javax.swing.*;

/**
 * 客户端入口
 */
public class ClientMain {

    public static void main(String[] args) {
        // Windows L&F
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception e) {
            // fallback to default
        }

        ClientConfig config = new ClientConfig();
        if (args.length >= 2) {
            config.setServerHost(args[0]);
            config.setServerPort(Integer.parseInt(args[1]));
        }

        final ClientConfig finalConfig = config;
        SwingUtilities.invokeLater(() -> {
            LoginFrame loginFrame = new LoginFrame(finalConfig);
            loginFrame.setVisible(true);
        });
    }
}
