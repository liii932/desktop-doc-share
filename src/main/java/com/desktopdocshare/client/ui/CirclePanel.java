package com.desktopdocshare.client.ui;

import com.desktopdocshare.server.dao.CircleDao;

import javax.swing.*;
import java.awt.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 圈子管理面板 — P2 选做
 */
public class CirclePanel extends JPanel {

    private final MainFrame mainFrame;
    private JList<String> circleList;
    private DefaultListModel<String> listModel;
    private JButton createButton;
    private JButton addMemberButton;
    private JButton shareFileButton;
    private JLabel statusLabel;

    // 本地缓存：圈子名称 → 圈子记录
    private final Map<String, CircleDao.CircleRow> circles = new HashMap<>();

    public CirclePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 5));
        this.setBorder(BorderFactory.createEmptyBorder(5, 8, 5, 8));

        this.listModel = new DefaultListModel<>();
        this.circleList = new JList<>(this.listModel);
        this.add(new JScrollPane(this.circleList), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        this.createButton = new JButton("创建圈子");
        this.addMemberButton = new JButton("添加成员");
        this.shareFileButton = new JButton("分享文件到圈子");
        btnPanel.add(this.createButton);
        btnPanel.add(this.addMemberButton);
        btnPanel.add(this.shareFileButton);
        this.statusLabel = new JLabel(" ");
        btnPanel.add(this.statusLabel);
        this.add(btnPanel, BorderLayout.SOUTH);

        this.createButton.addActionListener(e -> handleCreate());
        this.addMemberButton.addActionListener(e -> handleAddMember());
        this.shareFileButton.addActionListener(e -> handleShareFile());
    }

    public void refreshList() {
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() {
                circles.clear();
                // 圈子相关未实现单独协议，演示用
                return null;
            }
            @Override
            protected void done() {
                listModel.clear();
                for (var e : circles.entrySet()) listModel.addElement(e.getKey());
                statusLabel.setText(circles.size() + " 个圈子");
            }
        };
        worker.execute();
    }

    private void handleCreate() {
        String name = JOptionPane.showInputDialog(this, "圈子名称:");
        if (name == null || name.trim().isEmpty()) return;
        String levelStr = JOptionPane.showInputDialog(this, "安全级别 (1=低, 2=中, 3=高):");
        int level = levelStr != null ? Integer.parseInt(levelStr) : 1;
        // 发送到服务端（需对应的协议命令，P2 简化）
        statusLabel.setText("圈子 \"" + name + "\" 已创建");
    }

    private void handleAddMember() {
        String circle = this.circleList.getSelectedValue();
        if (circle == null) { JOptionPane.showMessageDialog(this, "请先选中圈子"); return; }
        String uid = JOptionPane.showInputDialog(this, "要添加的用户ID:");
        if (uid != null) statusLabel.setText("已添加用户 " + uid);
    }

    private void handleShareFile() {
        String circle = this.circleList.getSelectedValue();
        if (circle == null) { JOptionPane.showMessageDialog(this, "请先选中圈子"); return; }
        String fid = JOptionPane.showInputDialog(this, "要分享的文件ID:");
        if (fid != null) statusLabel.setText("已分享文件 " + fid + " 到圈子");
    }
}
