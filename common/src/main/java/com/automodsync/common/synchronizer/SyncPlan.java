package com.automodsync.common.synchronizer;

import com.automodsync.common.manifest.ManifestFileEntry;

import java.util.ArrayList;
import java.util.List;

public class SyncPlan {
    private final String packId;
    private final String packVersion;
    private final List<ManifestFileEntry> toDownload = new ArrayList<>();
    private final List<ManifestFileEntry> toUpdate = new ArrayList<>();
    private final List<OwnershipRegistry.OwnedEntry> toRemove = new ArrayList<>();
    private final List<ManifestFileEntry> unchanged = new ArrayList<>();
    private final List<String> externalConflicts = new ArrayList<>();

    public SyncPlan(String packId, String packVersion) {
        this.packId = packId;
        this.packVersion = packVersion;
    }

    public String getPackId() { return packId; }
    public String getPackVersion() { return packVersion; }
    public List<ManifestFileEntry> getToDownload() { return toDownload; }
    public List<ManifestFileEntry> getToUpdate() { return toUpdate; }
    public List<OwnershipRegistry.OwnedEntry> getToRemove() { return toRemove; }
    public List<ManifestFileEntry> getUnchanged() { return unchanged; }
    public List<String> getExternalConflicts() { return externalConflicts; }

    public long getTotalDownloadBytes() {
        long sum = 0;
        for (ManifestFileEntry e : toDownload) sum += e.getSize();
        for (ManifestFileEntry e : toUpdate) sum += e.getSize();
        return sum;
    }

    public boolean hasChanges() {
        return !toDownload.isEmpty() || !toUpdate.isEmpty() || !toRemove.isEmpty();
    }
}
