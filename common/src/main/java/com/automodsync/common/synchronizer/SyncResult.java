package com.automodsync.common.synchronizer;

import java.util.ArrayList;
import java.util.List;

public class SyncResult {
    private final boolean success;
    private final boolean restartRequired;
    private final int downloadedCount;
    private final int updatedCount;
    private final int removedCount;
    private final String message;
    private final List<String> stagedFiles = new ArrayList<>();

    public SyncResult(boolean success, boolean restartRequired, int downloadedCount, int updatedCount, int removedCount, String message) {
        this.success = success;
        this.restartRequired = restartRequired;
        this.downloadedCount = downloadedCount;
        this.updatedCount = updatedCount;
        this.removedCount = removedCount;
        this.message = message;
    }

    public boolean isSuccess() { return success; }
    public boolean isRestartRequired() { return restartRequired; }
    public int getDownloadedCount() { return downloadedCount; }
    public int getUpdatedCount() { return updatedCount; }
    public int getRemovedCount() { return removedCount; }
    public String getMessage() { return message; }
    public List<String> getStagedFiles() { return stagedFiles; }
}
