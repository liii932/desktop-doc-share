package com.desktopdocshare.client.ui;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.client.util.ClientConfig;
import com.desktopdocshare.common.protocol.Response;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 登录界面 — extends JFrame, implements ActionListener
 *
 * extends 场景③ + implements 场景①
 */
public class LoginFrame extends JFrame implements ActionListener {
    private static final String TITLE = "桌面文档共享与管理系统 - 登录";

    private final ClientConfig config;

    // UI 组件
    private JTextField usernameField;
    private JPasswordField passwordField;
    private JTextField nicknameField;
    private JButton loginButton;
    private JButton registerButton;
    private JLabel statusLabel;

    // 客户端服务
    private ClientService clientService;

    public LoginFrame(ClientConfig config) {
        this.config = config;
        initUI();
    }

    private void initUI() {
        // 设置 this (JFrame 子类) 属性
        this.setTitle(TITLE);
        this.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        this.setResizable(false);

        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 10, 5, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // 标题
        gbc.gridx = 0; gbc.gridy = 0; gbc.gridwidth = 2;
        JLabel titleLabel = new JLabel("用户登录", SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 20));
        panel.add(titleLabel, gbc);

        // 用户名
        gbc.gridy++; gbc.gridwidth = 1;
        panel.add(new JLabel("用户名:"), gbc);
        gbc.gridx = 1;
        this.usernameField = new JTextField(15);
        panel.add(this.usernameField, gbc);

        // 密码
        gbc.gridx = 0; gbc.gridy++;
        panel.add(new JLabel("密码:"), gbc);
        gbc.gridx = 1;
        this.passwordField = new JPasswordField(15);
        panel.add(this.passwordField, gbc);

        // 昵称（注册用）
        gbc.gridx = 0; gbc.gridy++;
        panel.add(new JLabel("昵称(注册):"), gbc);
        gbc.gridx = 1;
        this.nicknameField = new JTextField(15);
        panel.add(this.nicknameField, gbc);

        // 按钮
        gbc.gridx = 0; gbc.gridy++; gbc.gridwidth = 2;
        JPanel buttonPanel = new JPanel();
        this.loginButton = new JButton("登录");
        this.registerButton = new JButton("注册");
        buttonPanel.add(this.loginButton);
        buttonPanel.add(this.registerButton);
        panel.add(buttonPanel, gbc);

        // 状态标签
        gbc.gridy++;
        this.statusLabel = new JLabel(" ", SwingConstants.CENTER);
        this.statusLabel.setForeground(Color.RED);
        panel.add(this.statusLabel, gbc);

        // 注册监听器 (this)
        this.loginButton.addActionListener(this);
        this.registerButton.addActionListener(this);
        this.passwordField.addActionListener(this); // 回车触发登录

        this.add(panel);
        this.pack();
        this.setLocationRelativeTo(null); // 居中
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        Object source = e.getSource();
        if (source == this.loginButton || source == this.passwordField) {
            this.handleLogin();
        } else if (source == this.registerButton) {
            this.handleRegister();
        }
    }

    // ==================== 登录 ====================

    private void handleLogin() {
        String username = this.usernameField.getText().trim();
        String password = new String(this.passwordField.getPassword());

        if (username.isEmpty() || password.isEmpty()) {
            this.setStatus("用户名和密码不能为空");
            return;
        }

        this.disableInput(true);
        new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                if (clientService == null || !clientService.isConnected()) {
                    clientService = new ClientService(config);
                    clientService.connect();
                }
                Map<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);
                return clientService.sendRequest("LOGIN", data);
            }

            @Override
            protected void done() {
                disableInput(false);
                try {
                    Response resp = get();
                    if (resp.isOk()) {
                        clientService.setSessionToken(resp.getToken());
                        // 延迟到 dispatch thread 再关闭 LoginFrame
                        SwingUtilities.invokeLater(() -> onLoginSuccess(resp));
                    } else {
                        setStatus(resp.getErrorMessage() != null ? resp.getErrorMessage() : "登录失败");
                    }
                } catch (Exception ex) {
                    setStatus("连接失败: " + ex.getMessage());
                    if (clientService != null) clientService.disconnect();
                    clientService = null;
                }
            }
        }.execute();
    }

    // ==================== 注册 ====================

    private void handleRegister() {
        String username = this.usernameField.getText().trim();
        String password = new String(this.passwordField.getPassword());
        String nickname = this.nicknameField.getText().trim();

        if (username.isEmpty() || password.isEmpty()) {
            this.setStatus("用户名和密码不能为空");
            return;
        }
        if (password.length() < 6) {
            this.setStatus("密码不能少于6位");
            return;
        }

        this.disableInput(true);
        new SwingWorker<Response, Void>() {
            @Override
            protected Response doInBackground() throws Exception {
                if (clientService == null || !clientService.isConnected()) {
                    clientService = new ClientService(config);
                    clientService.connect();
                }
                Map<String, Object> data = new HashMap<>();
                data.put("username", username);
                data.put("password", password);
                data.put("nickname", nickname.isEmpty() ? username : nickname);
                return clientService.sendRequest("REGISTER", data);
            }

            @Override
            protected void done() {
                disableInput(false);
                try {
                    Response resp = get();
                    if (resp.isOk()) {
                        setStatus("注册成功，请登录");
                        setStatusColor(Color.GREEN.darker());
                        // 自动填充并登录
                        SwingUtilities.invokeLater(() -> handleLogin());
                    } else {
                        setStatus(resp.getErrorMessage() != null ? resp.getErrorMessage() : "注册失败");
                        setStatusColor(Color.RED);
                    }
                } catch (Exception ex) {
                    setStatus("连接失败: " + ex.getMessage());
                    if (clientService != null) clientService.disconnect();
                    clientService = null;
                }
            }
        }.execute();
    }

    // ==================== 辅助 ====================

    private void onLoginSuccess(Response resp) {
        Map<String, Object> data = resp.getData();
        if (data == null) {
            // 极端情况：响应无 data
            return;
        }
        String username = (String) data.get("username");
        String nickname = (String) data.get("nickname");
        Object userIdObj = data.get("user_id");
        int userId = userIdObj instanceof Number ? ((Number) userIdObj).intValue() : 0;

        // 打开主界面
        this.dispose();
        SwingUtilities.invokeLater(() -> {
            MainFrame mf = new MainFrame(clientService, userId,
                    username != null ? username : "",
                    nickname != null ? nickname : username);
            mf.showMain();
        });
    }

    private void setStatus(String message) {
        this.statusLabel.setText(message);
        this.statusLabel.setForeground(Color.RED);
    }

    private void setStatusColor(Color color) {
        this.statusLabel.setForeground(color);
    }

    private void disableInput(boolean disabled) {
        this.usernameField.setEnabled(!disabled);
        this.passwordField.setEnabled(!disabled);
        this.nicknameField.setEnabled(!disabled);
        this.loginButton.setEnabled(!disabled);
        this.registerButton.setEnabled(!disabled);
    }

    /** 启动登录界面 */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LoginFrame(new ClientConfig()).setVisible(true));
    }
}
