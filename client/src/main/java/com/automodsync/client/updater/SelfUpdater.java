package com.automodsync.client.updater;

import com.automodsync.common.downloader.ConcurrentDownloader;
import com.automodsync.common.manifest.ManifestFileEntry;
import com.automodsync.common.manifest.ManifestValidator;
import com.automodsync.common.manifest.ModManifest;

import java.io.IOException;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicBoolean;

public class SelfUpdater {

    public boolean requiresSelfUpdate(String currentVersion, ModManifest manifest) {
        if (manifest.getMinimumAutoModSyncVersion() == null || manifest.getMinimumAutoModSyncVersion().isBlank()) {
            return false;
        }
        return ManifestValidator.compareVersions(currentVersion, manifest.getMinimumAutoModSyncVersion()) < 0;
    }

    /**
     * Prepara una actualización de AutoModSync en .automodsync/pending sin sobrescribir el JAR en ejecución.
     */
    public Path stageSelfUpdate(ConcurrentDownloader downloader, ManifestFileEntry selfEntry, Path instanceRoot, AtomicBoolean cancelled) throws IOException {
        Path pendingTarget = instanceRoot.resolve(".automodsync").resolve("pending").resolve("mods").resolve(selfEntry.getFileName());
        downloader.downloadSingle(selfEntry, pendingTarget, cancelled, null);
        return pendingTarget;
    }
}
