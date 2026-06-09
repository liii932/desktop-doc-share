package com.desktopdocshare.client.ui;

import com.desktopdocshare.common.model.FileInfo;
import com.desktopdocshare.common.protocol.IFileTransferListener;
import com.desktopdocshare.common.util.FileUtil;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.awt.event.ActionListener;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * 文件管理面板 — extends JPanel, implements IFileTransferListener（extends 场景④ + implements 场景⑨）
 *
 * 文件列表 + 上传/下载按钮 + 进度回调
 * 覆盖 paintComponent() 用于自定义绘制（当前使用默认但后续可扩展）
 */
public class FilePanel extends JPanel implements IFileTransferListener {

    private final MainFrame mainFrame;
    private JTable fileTable;
    private FileTableModel tableModel;
    private JButton uploadButton;
    private JButton downloadButton;
    private JButton deleteButton;
    private JButton refreshButton;
    private JLabel statusLabel;

    /** 当前用户可访问的文件列表 */
    private List<FileInfo> files = new ArrayList<>();

    /** 进度回调（供外部设置） */
    private BiConsumer<String, Integer> onProgressCallback;

    public FilePanel(MainFrame mainFrame) {
        this.mainFrame = mainFrame;
        initUI();
    }

    private void initUI() {
        this.setLayout(new BorderLayout(5, 5));
        this.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        // 表格
        this.tableModel = new FileTableModel(this.files);
        this.fileTable = new JTable(this.tableModel);
        this.fileTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        this.fileTable.getColumnModel().getColumn(0).setPreferredWidth(40);   // ID
        this.fileTable.getColumnModel().getColumn(1).setPreferredWidth(200);  // 文件名
        this.fileTable.getColumnModel().getColumn(2).setPreferredWidth(80);   // 大小
        this.fileTable.getColumnModel().getColumn(3).setPreferredWidth(60);   // 类型
        JScrollPane scrollPane = new JScrollPane(this.fileTable);
        this.add(scrollPane, BorderLayout.CENTER);

        // 按钮面板
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));

        this.uploadButton = new JButton("上传文件");
        this.downloadButton = new JButton("下载选中");
        this.deleteButton = new JButton("删除选中");
        this.refreshButton = new JButton("刷新列表");

        buttonPanel.add(this.uploadButton);
        buttonPanel.add(this.downloadButton);
        buttonPanel.add(this.deleteButton);
        buttonPanel.add(this.refreshButton);

        this.statusLabel = new JLabel("就绪");
        buttonPanel.add(this.statusLabel);

        this.add(buttonPanel, BorderLayout.SOUTH);

        // 事件绑定 (this 注册监听器)
        this.uploadButton.addActionListener(e -> this.handleUpload());
        this.downloadButton.addActionListener(e -> this.handleDownload());
        this.deleteButton.addActionListener(e -> this.handleDelete());
        this.refreshButton.addActionListener(e -> this.refreshFileList());
    }

    // ==================== 文件列表刷新 ====================

    public void refreshFileList() {
        this.statusLabel.setText("加载中...");
        SwingWorker<List<FileInfo>, Void> worker = new SwingWorker<>() {
            @Override
            protected List<FileInfo> doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("FILE_LIST",
                        Map.of("user_id", mainFrame.getUserId()));
                if (!resp.isOk()) return List.of();

                List<Map<String, Object>> rawList = (List<Map<String, Object>>) resp.getData().get("files");
                List<FileInfo> result = new ArrayList<>();
                for (Map<String, Object> item : rawList) {
                    FileInfo f = new FileInfo();
                    f.setId(((Number) item.get("id")).intValue());
                    f.setOwnerId(((Number) item.get("owner_id")).intValue());
                    f.setFilename((String) item.get("filename"));
                    f.setFileSize(((Number) item.get("file_size")).longValue());
                    f.setFileType((String) item.get("file_type"));
                    f.setMd5((String) item.get("md5"));
                    result.add(f);
                }
                return result;
            }

            @Override
            protected void done() {
                try {
                    files.clear();
                    files.addAll(get());
                    tableModel.fireTableDataChanged();
                    statusLabel.setText("共 " + files.size() + " 个文件");
                } catch (Exception e) {
                    statusLabel.setText("加载失败: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }

    // ==================== 上传 ====================

    private void handleUpload() {
        JFileChooser chooser = new JFileChooser();
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        this.statusLabel.setText("正在上传: " + file.getName() + "...");

        FileUploadWorker worker = new FileUploadWorker(
                this.mainFrame.getClientService(),
                file,
                this.mainFrame.getUserId(),
                progress -> SwingUtilities.invokeLater(() ->
                        this.statusLabel.setText("上传 " + file.getName() + ": " + progress + "%")),
                (success, msg) -> SwingUtilities.invokeLater(() -> {
                    this.statusLabel.setText(success ? "上传成功" : "上传失败: " + msg);
                    this.refreshFileList();
                })
        );
        worker.execute();
    }

    // ==================== 下载 ====================

    private void handleDownload() {
        int selectedRow = this.fileTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "请先选中一个文件");
            return;
        }
        FileInfo info = this.files.get(selectedRow);

        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File(info.getFilename()));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File destFile = chooser.getSelectedFile();
        this.statusLabel.setText("正在下载: " + info.getFilename() + "...");

        FileDownloadWorker worker = new FileDownloadWorker(
                this.mainFrame.getClientService(),
                info,
                destFile,
                progress -> SwingUtilities.invokeLater(() ->
                        this.statusLabel.setText("下载 " + info.getFilename() + ": " + progress + "%")),
                (success, msg) -> SwingUtilities.invokeLater(() ->
                        this.statusLabel.setText(success ? "下载成功" : "下载失败: " + msg))
        );
        worker.execute();
    }

    // ==================== 删除 ====================

    private void handleDelete() {
        int selectedRow = this.fileTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "请先选中一个文件");
            return;
        }
        FileInfo info = this.files.get(selectedRow);
        if (info.getOwnerId() != this.mainFrame.getUserId()) {
            JOptionPane.showMessageDialog(this, "只能删除自己上传的文件");
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "确定删除 \"" + info.getFilename() + "\" 吗？", "确认删除", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;

        SwingWorker<Boolean, Void> worker = new SwingWorker<>() {
            @Override
            protected Boolean doInBackground() throws Exception {
                var resp = mainFrame.getClientService().sendRequest("FILE_DELETE",
                        Map.of("user_id", mainFrame.getUserId(), "file_id", info.getId()));
                return resp.isOk();
            }

            @Override
            protected void done() {
                try {
                    if (get()) {
                        statusLabel.setText("删除成功");
                        refreshFileList();
                    } else {
                        statusLabel.setText("删除失败");
                    }
                } catch (Exception e) {
                    statusLabel.setText("删除失败: " + e.getMessage());
                }
            }
        };
        worker.execute();
    }

    // ==================== IFileTransferListener ====================

    @Override
    public void onProgress(String fileId, long transferred, long total) {
        int pct = (int) (transferred * 100 / total);
        SwingUtilities.invokeLater(() ->
                this.statusLabel.setText("传输进度: " + pct + "% (" +
                        FileUtil.formatSize(transferred) + " / " + FileUtil.formatSize(total) + ")"));
    }

    @Override
    public void onComplete(String fileId, boolean success) {
        SwingUtilities.invokeLater(() -> {
            this.statusLabel.setText(success ? "传输完成" : "传输失败");
            this.refreshFileList();
        });
    }

    @Override
    public void onError(String fileId, String error) {
        SwingUtilities.invokeLater(() ->
                this.statusLabel.setText("传输出错: " + error));
    }

    // ==================== 内部 TableModel ====================

    private static class FileTableModel extends AbstractTableModel {
        private final List<FileInfo> files;
        private final String[] columns = {"ID", "文件名", "大小", "类型"};

        FileTableModel(List<FileInfo> files) { this.files = files; }

        @Override public int getRowCount() { return files.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int col) { return columns[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            FileInfo f = files.get(row);
            return switch (col) {
                case 0 -> f.getId();
                case 1 -> f.getFilename();
                case 2 -> FileUtil.formatSize(f.getFileSize());
                case 3 -> f.getFileType();
                default -> "";
            };
        }
    }
}
