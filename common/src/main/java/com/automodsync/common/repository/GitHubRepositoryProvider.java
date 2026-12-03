package com.automodsync.common.repository;

import com.automodsync.common.manifest.ManifestParser;
import com.automodsync.common.manifest.ModManifest;
import com.automodsync.common.security.SecurityPolicy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class GitHubRepositoryProvider implements StorageProvider {

    private final String owner;
    private final String repo;
    private final String branch;
    private final Path cacheDir;
    private final SecurityPolicy securityPolicy;
    private final HttpClient http;
    private final int maxRetries;

    public GitHubRepositoryProvider(String owner, String repo, String branch, Path cacheDir, SecurityPolicy securityPolicy) {
        this(owner, repo, branch, cacheDir, securityPolicy, 3);
    }

    public GitHubRepositoryProvider(String owner, String repo, String branch, Path cacheDir, SecurityPolicy securityPolicy, int maxRetries) {
        this.owner = owner;
        this.repo = repo;
        this.branch = (branch == null || branch.isBlank()) ? "main" : branch;
        this.cacheDir = cacheDir;
        this.securityPolicy = securityPolicy != null ? securityPolicy : new SecurityPolicy();
        this.maxRetries = Math.max(1, maxRetries);
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(12))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public String providerId() {
        return "github";
    }

    @Override
    public ModManifest fetchManifest(Channel channel) throws IOException {
        if (channel == Channel.PRERELEASE) {
            for (ReleaseInfo r : listReleases()) {
                if (r.prerelease() && r.manifestAssetUrl() != null) {
                    return fetchManifestFromUrl(r.manifestAssetUrl());
                }
            }
        } else {
            for (ReleaseInfo r : listReleases()) {
                if (!r.prerelease() && r.manifestAssetUrl() != null) {
                    return fetchManifestFromUrl(r.manifestAssetUrl());
                }
            }
        }
        String rawUrl = "https://raw.githubusercontent.com/" + owner + "/" + repo + "/" + branch + "/manifest.json";
        return fetchManifestFromUrl(rawUrl);
    }

    @Override
    public ModManifest fetchManifestFromUrl(String manifestUrl) throws IOException {
        if (!securityPolicy.isAllowedDownloadUrl(manifestUrl)) {
            throw new SecurityException("URL de manifiesto no autorizada: " + manifestUrl);
        }
        String json = httpGetWithRetries(manifestUrl);
        if (cacheDir != null) {
            Files.createDirectories(cacheDir);
            Files.writeString(cacheDir.resolve("manifest-cache.json"), json, StandardCharsets.UTF_8);
        }
        return ManifestParser.parse(json);
    }

    @Override
    public List<ReleaseInfo> listReleases() throws IOException {
        String apiUrl = "https://api.github.com/repos/" + owner + "/" + repo + "/releases";
        if (!securityPolicy.isAllowedDownloadUrl(apiUrl)) {
            return List.of();
        }
        String json = httpGetWithRetries(apiUrl);
        List<ReleaseInfo> releases = new ArrayList<>();
        JsonArray arr = JsonParser.parseString(json).getAsJsonArray();
        for (JsonElement el : arr) {
            JsonObject obj = el.getAsJsonObject();
            String tag = obj.has("tag_name") ? obj.get("tag_name").getAsString() : "";
            String name = obj.has("name") && !obj.get("name").isJsonNull() ? obj.get("name").getAsString() : tag;
            boolean pre = obj.has("prerelease") && obj.get("prerelease").getAsBoolean();
            String pub = obj.has("published_at") && !obj.get("published_at").isJsonNull() ? obj.get("published_at").getAsString() : "";
            String manifestAsset = null;
            if (obj.has("assets") && obj.get("assets").isJsonArray()) {
                for (JsonElement a : obj.get("assets").getAsJsonArray()) {
                    JsonObject ao = a.getAsJsonObject();
                    String aname = ao.has("name") ? ao.get("name").getAsString() : "";
                    if ("manifest.json".equalsIgnoreCase(aname)) {
                        manifestAsset = ao.get("browser_download_url").getAsString();
                        break;
                    }
                }
            }
            releases.add(new ReleaseInfo(tag, name, pre, pub, manifestAsset));
        }
        return releases;
    }

    private String httpGetWithRetries(String url) throws IOException {
        IOException lastEx = null;
        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                HttpRequest req = HttpRequest.newBuilder(URI.create(url))
                        .timeout(Duration.ofSeconds(20))
                        .header("User-Agent", "AutoModSync/1.0")
                        .header("Accept", "application/json")
                        .GET()
                        .build();
                HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
                if (resp.statusCode() >= 200 && resp.statusCode() < 300) {
                    return resp.body();
                }
                lastEx = new IOException("HTTP " + resp.statusCode() + " al consultar " + url);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Consulta HTTP interrumpida", e);
            } catch (IOException e) {
                lastEx = e;
            }
            try {
                Thread.sleep(300L * attempt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IOException("Reintento interrumpido", e);
            }
        }
        throw lastEx != null ? lastEx : new IOException("Error desconocido al consultar " + url);
    }
}
