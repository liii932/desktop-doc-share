package com.desktopdocshare.client.ui;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.common.util.FileUtil;

import javax.swing.*;
import java.io.*;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

/**
 * 文件上传 Worker — extends SwingWorker<Void, Integer>（extends 场景⑥）
 *
 * 后台分块上传，不阻塞 EDT。
 * 通过 progress 回调推送进度，通过 doneCallback 通知结果。
 */
public class FileUploadWorker extends SwingWorker<Void, Integer> {
    private final ClientService clientService;
    private final File file;
    private final int ownerId;
    private final Consumer<Integer> progressCallback;
    private final BiConsumer<Boolean, String> doneCallback;

    public FileUploadWorker(ClientService clientService, File file, int ownerId,
                            Consumer<Integer> progressCallback,
                            BiConsumer<Boolean, String> doneCallback) {
        this.clientService = clientService;
        this.file = file;
        this.ownerId = ownerId;
        this.progressCallback = progressCallback;
        this.doneCallback = doneCallback;
    }

    @Override
    protected Void doInBackground() throws Exception {
        String md5;
        try {
            md5 = FileUtil.md5File(this.file);
        } catch (Exception e) {
            this.doneCallback.accept(false, "无法计算文件MD5: " + e.getMessage());
            return null;
        }

        String filename = this.file.getName();
        long fileSize = this.file.length();
        String fileType = FileUtil.extension(filename);

        // 1. 上传请求（控制通道）
        publish(0);
        Response resp = this.clientService.sendRequest("FILE_UPLOAD_REQ", Map.of(
                "user_id", this.ownerId,
                "filename", filename,
                "file_size", fileSize,
                "file_type", fileType,
                "md5", md5
        ));

        if (!resp.isOk()) {
            this.doneCallback.accept(false, resp.getErrorMessage());
            return null;
        }

        Map<String, Object> data = (Map<String, Object>) resp.getData();
        int totalChunks = ((Number) data.get("total_chunks")).intValue();
        int chunkSize = FileUtil.CHUNK_SIZE;

        // 2. 逐块发送（数据通道简化为通过控制通道 JSON + Base64 传输）
        // P0 阶段：通过控制通道传输小文件块
        // 后续优化：使用独立数据通道
        try (FileInputStream fis = new FileInputStream(this.file)) {
            byte[] buf = new byte[chunkSize];
            for (int i = 0; i < totalChunks; i++) {
                if (isCancelled()) {
                    this.doneCallback.accept(false, "已取消");
                    return null;
                }

                int read = fis.read(buf);
                byte[] chunk = read == chunkSize ? buf : java.util.Arrays.copyOf(buf, read);

                // 通过控制通道传输（Base64 编码）
                String b64 = java.util.Base64.getEncoder().encodeToString(chunk);
                Response chunkResp = this.clientService.sendRequest("FILE_UPLOAD_CHUNK", Map.of(
                        "chunk_index", i,
                        "chunk_data", b64,
                        "chunk_size", read
                ));

                if (!chunkResp.isOk()) {
                    this.doneCallback.accept(false, "块" + i + "传输失败: " + chunkResp.getErrorMessage());
                    return null;
                }

                int pct = (int) ((i + 1L) * 100 / totalChunks);
                publish(pct);
                this.progressCallback.accept(pct);
            }
        }

        // 3. 上传完成确认
        Response doneResp = this.clientService.sendRequest("FILE_UPLOAD_DONE", Map.of(
                "md5", md5
        ));

        if (doneResp.isOk()) {
            Boolean verified = (Boolean) doneResp.getData().get("verified");
            this.doneCallback.accept(verified != null && verified, verified != null && verified ? null : "MD5校验失败");
        } else {
            this.doneCallback.accept(false, doneResp.getErrorMessage());
        }

        return null;
    }

    @Override
    protected void process(java.util.List<Integer> chunks) {
        // publish 在 EDT 调用
    }

    @Override
    protected void done() {
        // doneCallback 已在 doInBackground 中调用
    }
}
