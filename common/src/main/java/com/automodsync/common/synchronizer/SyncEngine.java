package com.automodsync.common.synchronizer;

import com.automodsync.common.downloader.ConcurrentDownloader;
import com.automodsync.common.manifest.InstallationPolicy;
import com.automodsync.common.manifest.ManifestFileEntry;
import com.automodsync.common.manifest.ManifestValidator;
import com.automodsync.common.manifest.ModManifest;
import com.automodsync.common.security.HashVerifier;
import com.automodsync.common.security.ManifestSigner;
import com.automodsync.common.security.SecurityPolicy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

public class SyncEngine {

    private final String autoModSyncVersion;
    private final SecurityPolicy securityPolicy;
    private final ConcurrentDownloader downloader;

    public SyncEngine(String autoModSyncVersion, SecurityPolicy securityPolicy, ConcurrentDownloader downloader) {
        this.autoModSyncVersion = autoModSyncVersion;
        this.securityPolicy = securityPolicy != null ? securityPolicy : new SecurityPolicy();
        this.downloader = downloader != null ? downloader : new ConcurrentDownloader(this.securityPolicy, 4, 3, 0);
    }

    public void verifyAndValidate(ModManifest manifest, PublicKey trustedPublicKey) throws GeneralSecurityException {
        if (trustedPublicKey != null && !ManifestSigner.verify(manifest, trustedPublicKey)) {
            throw new SecurityException("Firma digital Ed25519 del manifiesto inválida o ausente.");
        }
        ManifestValidator.validateOrThrow(manifest, autoModSyncVersion, securityPolicy);
    }

    public SyncPlan plan(ModManifest manifest, Path instanceRoot, SyncMode mode) throws IOException {
        OwnershipRegistry registry = new OwnershipRegistry(instanceRoot);
        registry.load();

        SyncPlan plan = new SyncPlan(manifest.getPackId(), manifest.getPackVersion());
        Set<String> activeClientIds = new HashSet<>();

        for (ManifestFileEntry entry : manifest.getFiles()) {
            if (!entry.getSide().isClientApplicable()) {
                continue; // Nunca descargar mods exclusivos de SERVER
            }
            activeClientIds.add(entry.getId());
            String relPath = entry.getDestination() + "/" + entry.getFileName();
            Path target = SecurityPolicy.resolveSafeTarget(instanceRoot, entry.getDestination(), entry.getFileName());

            if (!Files.exists(target)) {
                plan.getToDownload().add(entry);
            } else {
                boolean matches = HashVerifier.verifySha256(target, entry.getSha256());
                if (matches) {
                    plan.getUnchanged().add(entry);
                } else {
                    if (entry.getInstallationPolicy() == InstallationPolicy.ONCE) {
                        plan.getUnchanged().add(entry);
                    } else {
                        if (!registry.isOwnedPath(relPath)) {
                            plan.getExternalConflicts().add(relPath);
                        }
                        plan.getToUpdate().add(entry);
                    }
                }
            }
        }

        if (mode == SyncMode.MIRROR) {
            for (OwnershipRegistry.OwnedEntry owned : registry.getEntries().values()) {
                if (!activeClientIds.contains(owned.id)) {
                    plan.getToRemove().add(owned);
                }
            }
        }
        return plan;
    }

    public SyncResult execute(
            ModManifest manifest,
            SyncPlan plan,
            Path instanceRoot,
            boolean authorizeExternalOverwrite,
            boolean deferLoadedJars,
            AtomicBoolean cancelled,
            ConcurrentDownloader.ProgressListener listener
    ) throws IOException {
        if (!plan.getExternalConflicts().isEmpty() && !authorizeExternalOverwrite) {
            throw new SecurityException("Archivos externos en conflicto requieren autorización: " + String.join(", ", plan.getExternalConflicts()));
        }

        OwnershipRegistry registry = new OwnershipRegistry(instanceRoot);
        registry.load();

        Path metaDir = instanceRoot.resolve(".automodsync");
        Path stagingDir = metaDir.resolve("staging");
        Path pendingDir = metaDir.resolve("pending");
        Path backupDir = metaDir.resolve("backups").resolve(String.valueOf(Instant.now().toEpochMilli()));

        List<ManifestFileEntry> downloads = new ArrayList<>();
        downloads.addAll(plan.getToDownload());
        downloads.addAll(plan.getToUpdate());

        downloader.downloadAll(downloads, stagingDir, cancelled, listener);

        List<RollbackAction> rollback = new ArrayList<>();
        List<String> staged = new ArrayList<>();
        boolean restartRequired = false;

        try {
            for (ManifestFileEntry unchanged : plan.getUnchanged()) {
                String rel = unchanged.getDestination() + "/" + unchanged.getFileName();
                registry.put(new OwnershipRegistry.OwnedEntry(unchanged.getId(), rel, unchanged.getSha256(), unchanged.getVersion()));
            }

            for (ManifestFileEntry entry : downloads) {
                Path stagedFile = stagingDir.resolve(entry.getFileName());
                Path target = SecurityPolicy.resolveSafeTarget(instanceRoot, entry.getDestination(), entry.getFileName());
                String rel = entry.getDestination() + "/" + entry.getFileName();

                boolean mustDefer = deferLoadedJars && "mods".equals(entry.getDestination()) && entry.getFileName().toLowerCase().endsWith(".jar")
                        && (Files.exists(target) || entry.getInstallationPolicy() == InstallationPolicy.STAGED_ON_RESTART);

                if (mustDefer) {
                    Files.createDirectories(pendingDir.resolve(entry.getDestination()));
                    Path pendingTarget = pendingDir.resolve(entry.getDestination()).resolve(entry.getFileName());
                    Files.move(stagedFile, pendingTarget, StandardCopyOption.REPLACE_EXISTING);
                    staged.add(rel);
                    restartRequired = true;
                } else {
                    Files.createDirectories(target.getParent());
                    if (Files.exists(target)) {
                        Path bak = backupDir.resolve(rel);
                        Files.createDirectories(bak.getParent());
                        Files.copy(target, bak, StandardCopyOption.REPLACE_EXISTING);
                        rollback.add(new RollbackAction(target, bak, true));
                    } else {
                        rollback.add(new RollbackAction(target, null, false));
                    }
                    Files.move(stagedFile, target, StandardCopyOption.REPLACE_EXISTING);
                    if ("mods".equals(entry.getDestination())) {
                        restartRequired = true;
                    }
                }
                registry.put(new OwnershipRegistry.OwnedEntry(entry.getId(), rel, entry.getSha256(), entry.getVersion()));
            }

            for (OwnershipRegistry.OwnedEntry rem : plan.getToRemove()) {
                Path target = instanceRoot.resolve(rem.relativePath).normalize();
                if (!target.startsWith(instanceRoot.toAbsolutePath().normalize())) {
                    continue;
                }
                if (Files.exists(target)) {
                    if (deferLoadedJars && rem.relativePath.startsWith("mods/")) {
                        Files.createDirectories(pendingDir);
                        Files.writeString(pendingDir.resolve("delete.list"),
                                rem.relativePath + System.lineSeparator(),
                                java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND);
                        restartRequired = true;
                    } else {
                        Path bak = backupDir.resolve(rem.relativePath);
                        Files.createDirectories(bak.getParent());
                        Files.copy(target, bak, StandardCopyOption.REPLACE_EXISTING);
                        rollback.add(new RollbackAction(target, bak, true));
                        Files.deleteIfExists(target);
                    }
                }
                registry.removeById(rem.id);
            }

            registry.setInstalledPackId(manifest.getPackId());
            registry.setInstalledPackVersion(manifest.getPackVersion());
            registry.save();

            SyncResult res = new SyncResult(true, restartRequired,
                    plan.getToDownload().size(), plan.getToUpdate().size(), plan.getToRemove().size(),
                    "Sincronización completada.");
            res.getStagedFiles().addAll(staged);
            return res;
        } catch (Exception ex) {
            // Rollback transaccional ante cualquier fallo
            for (int i = rollback.size() - 1; i >= 0; i--) {
                RollbackAction act = rollback.get(i);
                try {
                    if (act.existedBefore && act.backupFile != null && Files.exists(act.backupFile)) {
                        Files.copy(act.backupFile, act.target, StandardCopyOption.REPLACE_EXISTING);
                    } else {
                        Files.deleteIfExists(act.target);
                    }
                } catch (IOException ignored) {}
            }
            if (ex instanceof IOException io) throw io;
            if (ex instanceof RuntimeException re) throw re;
            throw new IOException("Error aplicando sincronización (rollback ejecutado): " + ex.getMessage(), ex);
        }
    }

    public static int applyPendingUpdates(Path instanceRoot) throws IOException {
        Path pendingDir = instanceRoot.resolve(".automodsync").resolve("pending");
        if (!Files.exists(pendingDir)) return 0;
        int applied = 0;

        Path deleteList = pendingDir.resolve("delete.list");
        if (Files.exists(deleteList)) {
            for (String line : Files.readAllLines(deleteList)) {
                String rel = line.trim();
                if (rel.isEmpty() || rel.contains("..")) continue;
                Path target = instanceRoot.resolve(rel).normalize();
                if (target.startsWith(instanceRoot.toAbsolutePath().normalize()) && Files.deleteIfExists(target)) {
                    applied++;
                }
            }
            Files.deleteIfExists(deleteList);
        }

        for (String dest : List.of("mods", "config", "resourcepacks", "shaderpacks")) {
            Path sub = pendingDir.resolve(dest);
            if (!Files.isDirectory(sub)) continue;
            try (var stream = Files.list(sub)) {
                for (Path p : stream.toList()) {
                    if (Files.isRegularFile(p)) {
                        Path target = SecurityPolicy.resolveSafeTarget(instanceRoot, dest, p.getFileName().toString());
                        Files.createDirectories(target.getParent());
                        Files.move(p, target, StandardCopyOption.REPLACE_EXISTING);
                        applied++;
                    }
                }
            }
        }
        return applied;
    }

    private record RollbackAction(Path target, Path backupFile, boolean existedBefore) {}
}
