package com.desktopdocshare.client.ui;

import com.desktopdocshare.common.model.ShareRecord;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 分享管理面板 — extends JPanel（extends 场景④）
 *
 * 分享列表 + 创建分享对话框 + 好友管理
 */
public class SharePanel extends JPanel {

    private final MainFrame mainFrame;
    private JTable shareTable;
    private ShareTableModel tableModel;
    private JComboBox<String> viewFilter;
    private JButton createButton;
    private JButton revokeButton;
    private JButton addFriendButton;
    private JLabel statusLabel;

    private List<ShareRecord> myShares = new ArrayList<>();
    private List<ShareRecord> sharedToMe = new ArrayList<>();

    public SharePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 5));
        this.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // 过滤选择
        this.viewFilter = new JComboBox<>(new String[]{"分享给我的", "我分享的"});
        this.viewFilter.addActionListener(e -> refreshTable());
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("查看:"));
        topPanel.add(this.viewFilter);
        this.add(topPanel, BorderLayout.NORTH);

        // 表格
        this.tableModel = new ShareTableModel();
        this.shareTable = new JTable(this.tableModel);
        this.shareTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        JScrollPane scrollPane = new JScrollPane(this.shareTable);
        this.add(scrollPane, BorderLayout.CENTER);

        // 按钮
        this.createButton = new JButton("创建分享");
        this.revokeButton = new JButton("撤销分享");
        this.addFriendButton = new JButton("添加好友");

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        btnPanel.add(this.createButton);
        btnPanel.add(this.revokeButton);
        btnPanel.add(this.addFriendButton);

        this.statusLabel = new JLabel("就绪");
        btnPanel.add(this.statusLabel);
        this.add(btnPanel, BorderLayout.SOUTH);

        // 事件
        this.createButton.addActionListener(e -> showCreateShareDialog());
        this.revokeButton.addActionListener(e -> handleRevoke());
        this.addFriendButton.addActionListener(e -> showAddFriendDialog());
    }

    public void refreshData() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("SHARE_LIST",
                        Map.of("user_id", mainFrame.getUserId()));
                if (resp.isOk()) {
                    Map<String, Object> data = resp.getData();
                    myShares = parseShareList((List<Map<String, Object>>) data.get("my_shares"));
                    sharedToMe = parseShareList((List<Map<String, Object>>) data.get("shared_to_me"));
                }
                return null;
            }

            @Override
            protected void done() {
                refreshTable();
            }
        };
        worker.execute();
    }

    // ==================== 内部操作 ====================

    private void refreshTable() {
        List<ShareRecord> list = this.viewFilter.getSelectedIndex() == 0 ? sharedToMe : myShares;
        tableModel.setData(list);
        statusLabel.setText("共 " + list.size() + " 条记录");
    }

    private void showCreateShareDialog() {
        JDialog dialog = new JDialog(SwingUtilities.getWindowAncestor(this), "创建分享", Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(5, 8, 5, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(new JLabel("文件ID:"), gbc);
        JTextField fileIdField = new JTextField(10);
        gbc.gridx = 1; dialog.add(fileIdField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        dialog.add(new JLabel("分享给(用户ID):"), gbc);
        JTextField toUidField = new JTextField(10);
        gbc.gridx = 1; dialog.add(toUidField, gbc);

        gbc.gridx = 0; gbc.gridy++;
        dialog.add(new JLabel("权限:"), gbc);
        JComboBox<String> permBox = new JComboBox<>(new String[]{"只读(1)", "可下载(2)"});
        gbc.gridx = 1; dialog.add(permBox, gbc);

        gbc.gridx = 0; gbc.gridy++; gbc.gridwidth = 2;
        JButton confirmBtn = new JButton("确认分享");
        confirmBtn.addActionListener(e -> {
            try {
                int fileId = Integer.parseInt(fileIdField.getText().trim());
                int toUid = Integer.parseInt(toUidField.getText().trim());
                int perm = permBox.getSelectedIndex() + 1;

                new SwingWorker<Boolean, Void>() {
                    @Override
                    protected Boolean doInBackground() throws Exception {
                        var resp = mainFrame.getClientService().sendRequest("SHARE_CREATE", Map.of(
                                "file_id", fileId, "from_uid", mainFrame.getUserId(),
                                "to_uid", toUid, "permission", perm));
                        return resp.isOk();
                    }
                    @Override
                    protected void done() {
                        try { if (get()) { statusLabel.setText("分享成功"); refreshData(); dialog.dispose(); }
                              else statusLabel.setText("分享失败"); } catch (Exception ex) { statusLabel.setText("错误: " + ex.getMessage()); }
                    }
                }.execute();
            } catch (NumberFormatException ex) {
                statusLabel.setText("请输入有效数字");
            }
        });
        dialog.add(confirmBtn, gbc);

        dialog.pack();
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void handleRevoke() {
        int row = this.shareTable.getSelectedRow();
        if (row < 0) { JOptionPane.showMessageDialog(this, "请先选中一条分享"); return; }
        List<ShareRecord> list = this.viewFilter.getSelectedIndex() == 0 ? sharedToMe : myShares;
        ShareRecord r = list.get(row);

        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("SHARE_REVOKE",
                        Map.of("share_id", r.getId(), "user_id", mainFrame.getUserId()));
                return resp.isOk();
            }
            @Override
            protected void done() {
                try { if (get()) { statusLabel.setText("已撤销"); refreshData(); }
                      else statusLabel.setText("撤销失败"); } catch (Exception ex) { statusLabel.setText("错误: " + ex.getMessage()); }
            }
        }.execute();
    }

    private void showAddFriendDialog() {
        String input = JOptionPane.showInputDialog(this, "输入好友用户ID:");
        if (input == null || input.trim().isEmpty()) return;
        try {
            int friendId = Integer.parseInt(input.trim());
            new SwingWorker<Boolean, Void>() {
                @Override
                protected Boolean doInBackground() throws Exception {
                    var resp = mainFrame.getClientService().sendRequest("FRIEND_ADD",
                            Map.of("user_id", mainFrame.getUserId(), "friend_id", friendId, "security_level", 1));
                    return resp.isOk();
                }
                @Override
                protected void done() {
                    try { statusLabel.setText(get() ? "添加成功" : "添加失败"); } catch (Exception ex) { statusLabel.setText("错误: " + ex.getMessage()); }
                }
            }.execute();
        } catch (NumberFormatException ex) {
            statusLabel.setText("请输入有效数字");
        }
    }

    // ==================== helper ====================

    private List<ShareRecord> parseShareList(List<Map<String, Object>> raw) {
        List<ShareRecord> result = new ArrayList<>();
        if (raw == null) return result;
        for (Map<String, Object> item : raw) {
            ShareRecord r = new ShareRecord();
            r.setId(((Number) item.get("id")).intValue());
            r.setFileId(((Number) item.get("file_id")).intValue());
            r.setFromUid(((Number) item.get("from_uid")).intValue());
            Object toUid = item.get("to_uid");
            r.setToUid(toUid instanceof Number ? ((Number) toUid).intValue() : null);
            r.setPermission(((Number) item.get("permission")).intValue());
            r.setFilename((String) item.get("filename"));
            r.setFromUsername((String) item.get("from_username"));
            r.setToUsername((String) item.get("to_username"));
            r.setCreatedAt((String) item.get("created_at"));
            result.add(r);
        }
        return result;
    }

    // ==================== 内部 TableModel ====================

    private static class ShareTableModel extends AbstractTableModel {
        private List<ShareRecord> data = new ArrayList<>();
        private final String[] cols = {"ID", "文件名", "分享者", "接收者", "权限"};

        void setData(List<ShareRecord> d) { this.data = d; this.fireTableDataChanged(); }

        @Override public int getRowCount() { return data.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int c) { return cols[c]; }

        @Override
        public Object getValueAt(int row, int col) {
            ShareRecord r = data.get(row);
            return switch (col) {
                case 0 -> r.getId();
                case 1 -> r.getFilename();
                case 2 -> r.getFromUsername() != null ? r.getFromUsername() : "UID:" + r.getFromUid();
                case 3 -> r.getToUid() != null ? (r.getToUsername() != null ? r.getToUsername() : "UID:" + r.getToUid()) : "陌生人";
                case 4 -> r.getPermissionDesc();
                default -> "";
            };
        }
    }
}
