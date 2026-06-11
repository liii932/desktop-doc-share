package com.desktopdocshare.client.ui;

import com.desktopdocshare.client.core.ClientService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.HashMap;
import java.util.Map;

/**
 * 主界面 — extends JFrame, implements WindowListener（通过 WindowAdapter）
 *
 * 多 Tab 面板容器 + 菜单栏
 */
public class MainFrame extends JFrame {

    private final ClientService clientService;
    private final int userId;
    private final String username;
    private final String nickname;

    private JTabbedPane tabbedPane;
    private JLabel statusBarLabel;
    private FilePanel filePanel;
    private SharePanel sharePanel;
    private ChatPanel chatPanel;
    private DesktopPanel desktopPanel;

    public MainFrame(ClientService clientService, int userId, String username, String nickname) {
        this.clientService = clientService;
        this.userId = userId;
        this.username = username;
        this.nickname = nickname;
        initUI();
    }

    private void initUI() {
        this.setTitle("桌面文档共享与管理系统 - " + this.nickname + " (" + this.username + ")");
        this.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        this.setSize(900, 650);
        this.setMinimumSize(new Dimension(640, 480));

        // 菜单栏
        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu("文件");
        JMenuItem logoutItem = new JMenuItem("注销");
        JMenuItem exitItem = new JMenuItem("退出");

        logoutItem.addActionListener(e -> logout());
        exitItem.addActionListener(e -> exit());

        fileMenu.add(logoutItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);
        menuBar.add(fileMenu);
        this.setJMenuBar(menuBar);

        // Tab 面板
        this.tabbedPane = new JTabbedPane(JTabbedPane.TOP);
        // 后续阶段添加 FilePanel, SharePanel 等
        JPanel welcomePanel = new JPanel(new GridBagLayout());
        JLabel welcomeLabel = new JLabel("欢迎使用桌面文档共享与管理系统", SwingConstants.CENTER);
        welcomeLabel.setFont(new Font("SansSerif", Font.PLAIN, 18));
        welcomePanel.add(welcomeLabel);
        this.tabbedPane.addTab("首页", welcomePanel);

        // 挂载功能面板
        filePanel = new FilePanel(this);
        this.tabbedPane.addTab("文件管理", filePanel);
        sharePanel = new SharePanel(this);
        this.tabbedPane.addTab("分享管理", sharePanel);
        chatPanel = new ChatPanel(this);
        this.tabbedPane.addTab("聊天", chatPanel);
        desktopPanel = new DesktopPanel();
        this.tabbedPane.addTab("桌面共享", desktopPanel);

        this.add(this.tabbedPane, BorderLayout.CENTER);

        // 状态栏
        this.statusBarLabel = new JLabel(" 在线 | " + this.username);
        this.statusBarLabel.setBorder(BorderFactory.createEtchedBorder());
        this.add(this.statusBarLabel, BorderLayout.SOUTH);

        // 窗口关闭监听 (implements WindowListener 通过 WindowAdapter)
        this.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                exit();
            }
        });

        this.setLocationRelativeTo(null);
    }

    /** 显示主界面，并刷新各面板数据 */
    public void showMain() {
        this.setVisible(true);
        // 初始化面板数据
        this.filePanel.refreshFileList();
        this.sharePanel.refreshData();
        // 启动推送监听
        this.clientService.startPushListener(resp -> {
            if ("MESSAGE_PUSH".equals(resp.getCommand()) && resp.isOk()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> data = (Map<String, Object>) resp.getData();
                if (data != null) {
                    this.chatPanel.onMessagePushed(data);
                }
            } else if ("SCREEN_FRAME".equals(resp.getCommand()) && resp.isOk()) {
                @SuppressWarnings("unchecked")
                Map<String, Object> data = (Map<String, Object>) resp.getData();
                if (data != null) {
                    String b64 = (String) data.get("frame_data");
                    if (b64 != null) {
                        byte[] frameData = java.util.Base64.getDecoder().decode(b64);
                        this.desktopPanel.updateFrame(frameData);
                    }
                }
            }
        });
        this.chatPanel.loadFriends();
        // 桌面共享按钮
        this.desktopPanel.getStartButton().addActionListener(e -> startScreenShare());
        this.desktopPanel.getStopButton().addActionListener(e -> stopScreenShare());
        this.desktopPanel.getWatchButton().addActionListener(e -> startWatching());
    }

    // ==================== 桌面共享 ====================

    private com.desktopdocshare.client.core.ScreenCaptureThread screenCaptureThread;

    private void startScreenShare() {
        if (this.desktopPanel.isBroadcasting()) return;
        try {
            this.clientService.sendRequest("SCREEN_START", Map.of("user_id", this.userId));
            this.desktopPanel.setBroadcasting(true);
            this.desktopPanel.setStatus("正在共享桌面...");

            this.screenCaptureThread = new com.desktopdocshare.client.core.ScreenCaptureThread(frameData -> {
                try {
                    // 通过控制通道发送帧
                    String b64 = java.util.Base64.getEncoder().encodeToString(frameData);
                    this.clientService.sendRequest("SCREEN_FRAME", Map.of(
                            "broadcaster_id", this.userId, "frame_data", b64, "frame_size", frameData.length));
                } catch (Exception ignored) {}
            });
            this.screenCaptureThread.setFps(3);
            this.screenCaptureThread.start();
        } catch (Exception e) {
            this.desktopPanel.setStatus("启动失败: " + e.getMessage());
        }
    }

    private void stopScreenShare() {
        if (!this.desktopPanel.isBroadcasting()) return;
        try {
            if (this.screenCaptureThread != null) this.screenCaptureThread.stop();
            this.clientService.sendRequest("SCREEN_STOP", Map.of("user_id", this.userId));
            this.desktopPanel.setBroadcasting(false);
            this.desktopPanel.setStatus("已停止");
        } catch (Exception e) {
            this.desktopPanel.setStatus("停止失败: " + e.getMessage());
        }
    }

    private void startWatching() {
        if (this.desktopPanel.isWatching()) return;
        String text = this.desktopPanel.getTargetIdField().getText().trim();
        if (text.isEmpty()) { this.desktopPanel.setStatus("请输入目标用户ID"); return; }
        try {
            int targetId = Integer.parseInt(text);
            this.clientService.sendRequest("SCREEN_WATCH",
                    Map.of("watcher_id", this.userId, "target_id", targetId));
            this.desktopPanel.setWatching(true);
            this.desktopPanel.setStatus("正在观看用户 " + targetId + " 的屏幕...");
        } catch (Exception e) {
            this.desktopPanel.setStatus("观看失败: " + e.getMessage());
        }
    }

    // ==================== 内部操作 ====================

    private void logout() {
        int choice = JOptionPane.showConfirmDialog(this,
                "确定要注销吗？", "确认", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        // 发送 LOGOUT
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                clientService.sendRequest("LOGOUT", new HashMap<>());
                clientService.disconnect();
                return null;
            }

            @Override
            protected void done() {
                dispose();
                new LoginFrame(new com.desktopdocshare.client.util.ClientConfig()).setVisible(true);
            }
        }.execute();
    }

    private void exit() {
        int choice = JOptionPane.showConfirmDialog(this,
                "确定要退出吗？", "确认", JOptionPane.YES_NO_OPTION);
        if (choice != JOptionPane.YES_OPTION) return;

        try {
            if (this.clientService.isConnected()) {
                this.clientService.sendRequest("LOGOUT", new HashMap<>());
                this.clientService.disconnect();
            }
        } catch (Exception e) { /* ignore */ }
        dispose();
        System.exit(0);
    }

    // ==================== 公共方法（后续阶段使用） ====================

    public void addTab(String title, JPanel panel) {
        this.tabbedPane.addTab(title, panel);
    }

    public void setStatus(String status) {
        SwingUtilities.invokeLater(() -> this.statusBarLabel.setText(" " + status));
    }

    public ClientService getClientService() { return this.clientService; }
    public int getUserId() { return this.userId; }
    public String getUsername() { return this.username; }
}
