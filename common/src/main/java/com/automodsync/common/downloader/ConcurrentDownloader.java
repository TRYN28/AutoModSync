package com.automodsync.common.downloader;

import com.automodsync.common.manifest.ManifestFileEntry;
import com.automodsync.common.security.HashVerifier;
import com.automodsync.common.security.SecurityPolicy;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class ConcurrentDownloader {

    public interface ProgressListener {
        void onProgress(long downloadedBytes, long totalBytes, double bytesPerSec, String currentFile);
    }

    private final SecurityPolicy securityPolicy;
    private final int concurrency;
    private final int maxRetries;
    private final long maxBytesPerSecond; // 0 = ilimitado
    private final HttpClient http;

    public ConcurrentDownloader(SecurityPolicy securityPolicy, int concurrency, int maxRetries, long maxBytesPerSecond) {
        this.securityPolicy = securityPolicy != null ? securityPolicy : new SecurityPolicy();
        this.concurrency = Math.max(1, concurrency);
        this.maxRetries = Math.max(1, maxRetries);
        this.maxBytesPerSecond = Math.max(0L, maxBytesPerSecond);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public void downloadAll(List<ManifestFileEntry> entries, Path stagingDir, AtomicBoolean cancelled, ProgressListener listener) throws IOException {
        if (entries.isEmpty()) return;
        Files.createDirectories(stagingDir);

        long totalBytes = entries.stream().mapToLong(ManifestFileEntry::getSize).sum();
        AtomicLong downloaded = new AtomicLong(0L);
        long startNs = System.nanoTime();

        ExecutorService pool = Executors.newFixedThreadPool(Math.min(concurrency, entries.size()));
        try {
            List<Future<Void>> futures = new ArrayList<>();
            for (ManifestFileEntry entry : entries) {
                Callable<Void> task = () -> {
                    downloadSingle(entry, stagingDir.resolve(entry.getFileName()), cancelled, delta -> {
                        long cur = downloaded.addAndGet(delta);
                        if (listener != null) {
                            double sec = Math.max(0.05, (System.nanoTime() - startNs) / 1_000_000_000.0);
                            listener.onProgress(cur, totalBytes, cur / sec, entry.getFileName());
                        }
                    });
                    return null;
                };
                futures.add(pool.submit(task));
            }
            for (Future<Void> f : futures) {
                try {
                    f.get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Descarga interrumpida", e);
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof IOException io) throw io;
                    if (e.getCause() instanceof SecurityException se) throw se;
                    throw new IOException("Error en descarga: " + e.getCause().getMessage(), e.getCause());
                }
            }
        } finally {
            pool.shutdownNow();
        }
    }

    public void downloadSingle(ManifestFileEntry entry, Path targetFile, AtomicBoolean cancelled, java.util.function.LongConsumer onBytes) throws IOException {
        if (!securityPolicy.isAllowedDownloadUrl(entry.getDownloadUrl())) {
            throw new SecurityException("URL bloqueada por política de seguridad: " + entry.getDownloadUrl());
        }
        if (entry.getSize() > securityPolicy.getMaxFileSizeBytes()) {
            throw new SecurityException("Archivo excede el tamaño máximo permitido: " + entry.getFileName());
        }
        Files.createDirectories(targetFile.getParent());
        Path partFile = targetFile.resolveSibling(targetFile.getFileName() + ".part");

        IOException lastEx = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            if (cancelled != null && cancelled.get()) {
                throw new IOException("Descarga cancelada por el usuario.");
            }
            try {
                long existing = Files.exists(partFile) ? Files.size(partFile) : 0L;
                HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(entry.getDownloadUrl()))
                        .timeout(Duration.ofSeconds(30))
                        .header("User-Agent", "AutoModSync/1.0")
                        .GET();
                if (existing > 0) {
                    rb.header("Range", "bytes=" + existing + "-");
                }
                HttpResponse<InputStream> resp = http.send(rb.build(), HttpResponse.BodyHandlers.ofInputStream());
                int code = resp.statusCode();
                if (code == 416) {
                    // Range completo ya en .part
                    break;
                }
                if (code != 200 && code != 206) {
                    throw new IOException("HTTP " + code + " descargando " + entry.getFileName());
                }
                boolean append = (code == 206 && existing > 0);
                try (InputStream in = resp.body();
                     OutputStream out = Files.newOutputStream(partFile,
                             append ? new StandardOpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.APPEND}
                                    : new StandardOpenOption[]{StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING})) {
                    byte[] buf = new byte[32 * 1024];
                    int read;
                    while ((read = in.read(buf)) != -1) {
                        if (cancelled != null && cancelled.get()) {
                            throw new IOException("Descarga cancelada por el usuario.");
                        }
                        out.write(buf, 0, read);
                        if (onBytes != null) onBytes.accept(read);
                        if (maxBytesPerSecond > 0) {
                            long sleepMs = (read * 1000L) / maxBytesPerSecond;
                            if (sleepMs > 0) Thread.sleep(Math.min(sleepMs, 200L));
                        }
                    }
                }
                break;
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Descarga interrumpida", e);
            } catch (IOException e) {
                lastEx = e;
                try {
                    Thread.sleep(250L * attempt);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IOException("Reintento interrumpido", ie);
                }
            }
            if (attempt == maxRetries && lastEx != null) throw lastEx;
        }

        if (!HashVerifier.verifySha256(partFile, entry.getSha256())) {
            Files.deleteIfExists(partFile);
            throw new IOException("Hash SHA-256 inválido tras descargar: " + entry.getFileName());
        }
        String lower = entry.getFileName().toLowerCase();
        if (lower.endsWith(".jar") || lower.endsWith(".zip")) {
            SecurityPolicy.verifySafeZipArchive(partFile);
        }
        Files.move(partFile, targetFile, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
    }
}
