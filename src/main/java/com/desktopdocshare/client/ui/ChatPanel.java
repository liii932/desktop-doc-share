package com.desktopdocshare.client.ui;

import com.desktopdocshare.common.model.Message;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.util.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 聊天面板 — extends JPanel, implements ActionListener
 */
public class ChatPanel extends JPanel implements ActionListener {

    private final MainFrame mainFrame;
    private JTextPane messageArea;
    private StyledDocument doc;
    private JTextField inputField;
    private JButton sendButton;
    private JComboBox<String> friendCombo;
    private JLabel statusLabel;

    /** 当前聊天对象 ID */
    private int currentChatUid = -1;
    /** 好友列表 {id → username} */
    private final Map<Integer, String> friendMap = new LinkedHashMap<>();

    public ChatPanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 5));
        this.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        // 好友选择
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("聊天对象:"));
        this.friendCombo = new JComboBox<>();
        this.friendCombo.setPreferredSize(new Dimension(150, 25));
        this.friendCombo.addActionListener(e -> {
            int idx = this.friendCombo.getSelectedIndex();
            if (idx >= 0) {
                this.currentChatUid = getSelectedFriendId();
                loadHistory();
            }
        });
        topPanel.add(this.friendCombo);
        this.add(topPanel, BorderLayout.NORTH);

        // 消息显示区
        this.messageArea = new JTextPane();
        this.messageArea.setEditable(false);
        this.doc = this.messageArea.getStyledDocument();
        JScrollPane scrollPane = new JScrollPane(this.messageArea);
        scrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS);
        this.add(scrollPane, BorderLayout.CENTER);

        // 输入区
        JPanel bottomPanel = new JPanel(new BorderLayout(5, 0));
        this.inputField = new JTextField();
        this.inputField.addActionListener(this); // 回车发送
        bottomPanel.add(this.inputField, BorderLayout.CENTER);

        this.sendButton = new JButton("发送");
        this.sendButton.addActionListener(this);
        bottomPanel.add(this.sendButton, BorderLayout.EAST);

        this.statusLabel = new JLabel("就绪");
        bottomPanel.add(this.statusLabel, BorderLayout.SOUTH);
        this.add(bottomPanel, BorderLayout.SOUTH);
    }

    // ==================== 公共方法 ====================

    /** 加载好友列表到下拉框 */
    public void loadFriends() {
        SwingWorker<Map<Integer, String>, Void> worker = new SwingWorker<>() {
            @Override
            protected Map<Integer, String> doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("FRIEND_LIST",
                        Map.of("user_id", mainFrame.getUserId()));
                Map<Integer, String> result = new LinkedHashMap<>();
                if (resp.isOk()) {
                    List<Integer> ids = (List<Integer>) resp.getData().get("friend_ids");
                    for (int id : ids) result.put(id, "用户" + id);
                }
                return result;
            }
            @Override
            protected void done() {
                try {
                    friendMap.clear();
                    friendMap.putAll(get());
                    friendCombo.removeAllItems();
                    for (String name : friendMap.values()) friendCombo.addItem(name);
                    statusLabel.setText("好友 " + friendMap.size() + " 人");
                } catch (Exception ignored) {}
            }
        };
        worker.execute();
    }

    /** 收到推送消息（由 ClientService 回调） */
    public void onMessagePushed(Map<String, Object> pushData) {
        int fromUid = ((Number) pushData.get("from_uid")).intValue();
        String content = (String) pushData.get("content");
        SwingUtilities.invokeLater(() -> {
            appendMessage(fromUid == mainFrame.getUserId() ? "我" : friendMap.getOrDefault(fromUid, "UID:" + fromUid), content);
            if (fromUid == currentChatUid) loadHistory();
        });
    }

    // ==================== 内部 ====================

    private void loadHistory() {
        if (currentChatUid <= 0) return;
        SwingWorker<java.util.List<Map<String, Object>>, Void> worker = new SwingWorker<>() {
            @Override
            protected java.util.List<Map<String, Object>> doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("CHAT_HISTORY",
                        Map.of("uid1", mainFrame.getUserId(), "uid2", currentChatUid, "limit", 50, "offset", 0));
                return resp.isOk() ? (java.util.List<Map<String, Object>>) resp.getData().get("messages") : List.of();
            }
            @Override
            protected void done() {
                try {
                    clearMessages();
                    var list = get();
                    for (var m : list) {
                        int from = ((Number) m.get("from_uid")).intValue();
                        String name = from == mainFrame.getUserId() ? "我" : friendMap.getOrDefault(from, "UID:" + from);
                        appendMessage(name, (String) m.get("content"));
                    }
                    scrollToBottom();
                } catch (Exception ignored) {}
            }
        };
        worker.execute();
    }

    private void sendMessage() {
        String text = this.inputField.getText().trim();
        if (text.isEmpty() || currentChatUid <= 0) return;

        this.inputField.setText("");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("CHAT_SEND",
                        Map.of("from_uid", mainFrame.getUserId(), "to_uid", currentChatUid, "content", text));
                return null;
            }
            @Override
            protected void done() {
                appendMessage("我", text);
                scrollToBottom();
            }
        };
        worker.execute();
    }

    private void appendMessage(String sender, String content) {
        try {
            StyleConstants.setBold(doc.getStyle(StyleContext.DEFAULT_STYLE), true);
            doc.insertString(doc.getLength(), sender + ": ", null);
            StyleConstants.setBold(doc.getStyle(StyleContext.DEFAULT_STYLE), false);
            doc.insertString(doc.getLength(), content + "\n", null);
        } catch (BadLocationException ignored) {}
    }

    private void clearMessages() {
        try { doc.remove(0, doc.getLength()); } catch (BadLocationException ignored) {}
    }

    private void scrollToBottom() {
        this.messageArea.setCaretPosition(doc.getLength());
    }

    private int getSelectedFriendId() {
        int idx = friendCombo.getSelectedIndex();
        int i = 0;
        for (int id : friendMap.keySet()) {
            if (i == idx) return id;
            i++;
        }
        return -1;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == this.sendButton || e.getSource() == this.inputField) {
            sendMessage();
        }
    }
}
