package com.automodsync.client.backup;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;

public class BackupManager {

    private final Path backupsRoot;

    public BackupManager(Path instanceRoot) {
        this.backupsRoot = instanceRoot.resolve(".automodsync").resolve("backups");
    }

    public Path createBackup(Path instanceRoot, String label) throws IOException {
        Path dest = backupsRoot.resolve(Instant.now().toEpochMilli() + "-" + label.replaceAll("[^a-zA-Z0-9_-]", "_"));
        Files.createDirectories(dest);
        for (String sub : List.of("mods", "config")) {
            Path src = instanceRoot.resolve(sub);
            if (Files.isDirectory(src)) {
                copyDirectory(src, dest.resolve(sub));
            }
        }
        return dest;
    }

    public void restoreBackup(Path backupDir, Path instanceRoot) throws IOException {
        if (!Files.isDirectory(backupDir)) {
            throw new IOException("Respaldo no encontrado: " + backupDir);
        }
        for (String sub : List.of("mods", "config")) {
            Path src = backupDir.resolve(sub);
            if (Files.isDirectory(src)) {
                copyDirectory(src, instanceRoot.resolve(sub));
            }
        }
    }

    public List<Path> listBackups() throws IOException {
        if (!Files.isDirectory(backupsRoot)) return List.of();
        try (var stream = Files.list(backupsRoot)) {
            return stream.filter(Files::isDirectory)
                    .sorted(Comparator.comparing(Path::getFileName).reversed())
                    .toList();
        }
    }

    private static void copyDirectory(Path src, Path dst) throws IOException {
        try (var walk = Files.walk(src)) {
            for (Path p : walk.toList()) {
                Path rel = src.relativize(p);
                Path target = dst.resolve(rel);
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.createDirectories(target.getParent());
                    Files.copy(p, target, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }
}
