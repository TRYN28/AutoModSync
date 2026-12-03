package com.automodsync.common.security;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public class SecurityPolicy {

    public static final long DEFAULT_MAX_FILE_SIZE = 256L * 1024L * 1024L; // 256 MB

    private static final Set<String> DEFAULT_ALLOWED_HOSTS = Set.of(
            "github.com",
            "api.github.com",
            "raw.githubusercontent.com",
            "objects.githubusercontent.com",
            "release-assets.githubusercontent.com"
    );

    private final boolean requireHttps;
    private final Set<String> allowedHosts;
    private final long maxFileSizeBytes;

    public SecurityPolicy() {
        this(true, DEFAULT_ALLOWED_HOSTS, DEFAULT_MAX_FILE_SIZE);
    }

    public SecurityPolicy(boolean requireHttps, Set<String> allowedHosts, long maxFileSizeBytes) {
        this.requireHttps = requireHttps;
        this.allowedHosts = allowedHosts;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }

    public boolean isAllowedDownloadUrl(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) return false;
        try {
            URI uri = URI.create(rawUrl.trim());
            String scheme = uri.getScheme();
            if (scheme == null) return false;
            if (requireHttps && !"https".equalsIgnoreCase(scheme)) return false;
            if (!requireHttps && !"http".equalsIgnoreCase(scheme) && !"https".equalsIgnoreCase(scheme)) return false;

            String host = uri.getHost();
            if (host == null || host.isBlank()) return false;
            String lower = host.toLowerCase();
            if (allowedHosts == null || allowedHosts.isEmpty()) return true;
            return allowedHosts.contains(lower) || allowedHosts.stream().anyMatch(h -> lower.endsWith("." + h));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isSafeRelativeName(String fileName) {
        if (fileName == null || fileName.isBlank()) return false;
        if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\") || fileName.contains("\0")) {
            return false;
        }
        return !fileName.equals(".") && !fileName.startsWith("~");
    }

    public static boolean isSafeDestination(String destination) {
        if (destination == null || destination.isBlank()) return false;
        if (destination.startsWith("/") || destination.startsWith("\\") || destination.contains(":")) return false;
        if (destination.contains("..") || destination.contains("\0")) return false;
        return Set.of("mods", "config", "resourcepacks", "shaderpacks").contains(destination);
    }

    public static Path resolveSafeTarget(Path instanceRoot, String destination, String fileName) {
        if (!isSafeDestination(destination) || !isSafeRelativeName(fileName)) {
            throw new SecurityException("Ruta bloqueada por seguridad: " + destination + "/" + fileName);
        }
        Path base = instanceRoot.toAbsolutePath().normalize();
        Path destDir = base.resolve(destination).normalize();
        if (!destDir.startsWith(base)) {
            throw new SecurityException("Path Traversal detectado en destino: " + destination);
        }
        if (Files.exists(destDir) && Files.isSymbolicLink(destDir)) {
            throw new SecurityException("Enlace simbólico peligroso detectado: " + destDir);
        }
        Path target = destDir.resolve(fileName).normalize();
        if (!target.startsWith(destDir)) {
            throw new SecurityException("Path Traversal detectado en archivo: " + fileName);
        }
        if (Files.exists(target) && Files.isSymbolicLink(target)) {
            throw new SecurityException("Enlace simbólico peligroso detectado en archivo: " + target);
        }
        return target;
    }

    public static void verifySafeZipArchive(Path archivePath) throws IOException {
        try (ZipFile zip = new ZipFile(archivePath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (name.contains("..") || name.startsWith("/") || name.startsWith("\\") || name.contains(":")) {
                    throw new SecurityException("Zip-Slip detectado en archivo comprimido: " + name);
                }
            }
        }
    }
}
