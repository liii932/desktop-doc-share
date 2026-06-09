package com.desktopdocshare.client.ui;

import com.desktopdocshare.client.core.ClientService;
import com.desktopdocshare.common.model.FileInfo;
import com.desktopdocshare.common.protocol.Response;
import com.desktopdocshare.common.util.FileUtil;

import javax.swing.*;
import java.io.*;
import java.nio.file.Files;
import java.util.Base64;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * 文件下载 Worker — extends SwingWorker<Void, Integer>（extends 场景⑥）
 *
 * 后台分块下载，不阻塞 EDT。
 */
public class FileDownloadWorker extends SwingWorker<Void, Integer> {
    private final ClientService clientService;
    private final FileInfo fileInfo;
    private final File destFile;
    private final Consumer<Integer> progressCallback;
    private final BiConsumer<Boolean, String> doneCallback;

    public FileDownloadWorker(ClientService clientService, FileInfo fileInfo, File destFile,
                              Consumer<Integer> progressCallback,
                              BiConsumer<Boolean, String> doneCallback) {
        this.clientService = clientService;
        this.fileInfo = fileInfo;
        this.destFile = destFile;
        this.progressCallback = progressCallback;
        this.doneCallback = doneCallback;
    }

    @Override
    protected Void doInBackground() throws Exception {
        // 1. 下载请求（控制通道）
        publish(0);
        Response resp = this.clientService.sendRequest("FILE_DOWNLOAD_REQ", Map.of(
                "file_id", this.fileInfo.getId()
        ));

        if (!resp.isOk()) {
            this.doneCallback.accept(false, resp.getErrorMessage());
            return null;
        }

        Map<String, Object> data = (Map<String, Object>) resp.getData();
        int totalChunks = ((Number) data.get("total_chunks")).intValue();

        // 2. 逐块接收
        // P0 阶段：逐块请求（每次一个 FILE_DOWNLOAD_CHUNK 请求）
        // 后续优化：使用独立数据通道流式传输
        File tempFile = new File(this.destFile.getAbsolutePath() + ".dl");
        try {
            for (int i = 0; i < totalChunks; i++) {
                if (isCancelled()) {
                    doneCallback.accept(false, "已取消");
                    return null;
                }

                Response chunkResp = this.clientService.sendRequest("FILE_DOWNLOAD_CHUNK", Map.of(
                        "file_id", this.fileInfo.getId(),
                        "chunk_index", i
                ));

                if (!chunkResp.isOk()) {
                    doneCallback.accept(false, "块" + i + "下载失败: " + chunkResp.getErrorMessage());
                    return null;
                }

                String b64 = (String) chunkResp.getData().get("chunk_data");
                byte[] chunk = Base64.getDecoder().decode(b64);
                FileUtil.writeChunk(tempFile, i, chunk);

                int pct = (int) ((i + 1L) * 100 / totalChunks);
                publish(pct);
                progressCallback.accept(pct);
            }

            // 3. 移动到目标路径
            if (this.destFile.exists()) this.destFile.delete();
            Files.move(tempFile.toPath(), this.destFile.toPath());

            // 4. 校验 MD5
            String serverMd5 = this.fileInfo.getMd5();
            String localMd5 = FileUtil.md5File(this.destFile);
            if (!serverMd5.isEmpty() && !localMd5.equalsIgnoreCase(serverMd5)) {
                this.destFile.delete();
                doneCallback.accept(false, "MD5 校验失败");
                return null;
            }

            doneCallback.accept(true, null);
        } catch (Exception e) {
            tempFile.delete();
            doneCallback.accept(false, e.getMessage());
        }

        return null;
    }

    @Override
    protected void done() {
        // doneCallback 已在 doInBackground 调用
    }
}
