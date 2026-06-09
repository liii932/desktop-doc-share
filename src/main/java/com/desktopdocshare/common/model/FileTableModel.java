package com.desktopdocshare.common.model;

import com.desktopdocshare.common.util.FileUtil;

import javax.swing.table.AbstractTableModel;
import java.util.List;

/**
 * 文件列表表格模型 — implements TableModel（通过 extends AbstractTableModel）（implements 场景⑩）
 */
public class FileTableModel extends AbstractTableModel {
    private final List<FileInfo> files;
    private final String[] columns = {"ID", "文件名", "大小", "类型"};

    public FileTableModel(List<FileInfo> files) {
        this.files = files;
    }

    @Override
    public int getRowCount() {
        return this.files.size();
    }

    @Override
    public int getColumnCount() {
        return this.columns.length;
    }

    @Override
    public String getColumnName(int col) {
        return this.columns[col];
    }

    @Override
    public Object getValueAt(int row, int col) {
        FileInfo f = this.files.get(row);
        return switch (col) {
            case 0 -> f.getId();
            case 1 -> f.getFilename();
            case 2 -> FileUtil.formatSize(f.getFileSize());
            case 3 -> f.getFileType();
            default -> "";
        };
    }

    public FileInfo getFileAt(int row) {
        return this.files.get(row);
    }

    public void updateData(List<FileInfo> newFiles) {
        this.files.clear();
        this.files.addAll(newFiles);
        this.fireTableDataChanged();
    }
}
