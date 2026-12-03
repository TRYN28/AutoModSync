package com.automodsync.client.connection;

import com.automodsync.client.instance.InstanceInfo;
import com.automodsync.client.instance.ServerAssociationStore;
import com.automodsync.common.downloader.ConcurrentDownloader;
import com.automodsync.common.manifest.ModManifest;
import com.automodsync.common.repository.StorageProvider;
import com.automodsync.common.security.ManifestSigner;
import com.automodsync.common.synchronizer.SyncEngine;
import com.automodsync.common.synchronizer.SyncMode;
import com.automodsync.common.synchronizer.SyncPlan;
import com.automodsync.common.synchronizer.SyncResult;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicBoolean;

public class PreConnectCoordinator {

    public interface ConsentHandler {
        boolean requestConsent(ServerAssociationStore.ServerBinding binding, ModManifest manifest, SyncPlan plan);
    }

    private final SyncEngine syncEngine;
    private final ServerAssociationStore associationStore;

    public PreConnectCoordinator(SyncEngine syncEngine, ServerAssociationStore associationStore) {
        this.syncEngine = syncEngine;
        this.associationStore = associationStore;
    }

    public SyncResult synchronizeBeforeConnect(
            String serverAddress,
            InstanceInfo instance,
            StorageProvider provider,
            boolean deferLoadedJars,
            ConsentHandler consentHandler,
            AtomicBoolean cancelled,
            ConcurrentDownloader.ProgressListener progressListener
    ) throws IOException, GeneralSecurityException {
        ServerAssociationStore.ServerBinding binding = associationStore.get(serverAddress);
        if (binding == null || binding.manifestUrl == null || binding.manifestUrl.isBlank()) {
            throw new IllegalStateException("Servidor sin repositorio autorizado asociado: " + serverAddress);
        }

        ModManifest manifest = provider.fetchManifestFromUrl(binding.manifestUrl);
        PublicKey trustedKey = (binding.trustedPublicKey != null && !binding.trustedPublicKey.isBlank())
                ? ManifestSigner.decodePublicKey(binding.trustedPublicKey)
                : null;
        syncEngine.verifyAndValidate(manifest, trustedKey);

        if (instance.minecraftVersion() != null && !"unknown".equalsIgnoreCase(instance.minecraftVersion())
                && !instance.minecraftVersion().contains(manifest.getMinecraftVersion())) {
            throw new IllegalStateException("Versión de Minecraft incompatible: instancia=" + instance.minecraftVersion()
                    + ", modpack=" + manifest.getMinecraftVersion());
        }

        SyncPlan plan = syncEngine.plan(manifest, instance.rootDir(), SyncMode.MIRROR);
        if (!binding.consentGranted || !plan.getExternalConflicts().isEmpty()) {
            if (consentHandler == null || !consentHandler.requestConsent(binding, manifest, plan)) {
                throw new SecurityException("Sincronización rechazada por el usuario.");
            }
            binding.consentGranted = true;
        }

        SyncResult result = syncEngine.execute(manifest, plan, instance.rootDir(), true, deferLoadedJars, cancelled, progressListener);
        binding.syncHistory.add(Instant.now() + " | " + manifest.getPackVersion() + " | +"
                + result.getDownloadedCount() + " ~" + result.getUpdatedCount() + " -" + result.getRemovedCount());
        associationStore.save();
        return result;
    }
}
