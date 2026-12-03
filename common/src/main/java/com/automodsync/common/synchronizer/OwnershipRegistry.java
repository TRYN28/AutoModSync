package com.automodsync.common.synchronizer;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Registro local de propiedad de archivos administrados por AutoModSync.
 * Garantiza que el modo MIRROR nunca elimine mods personales del jugador.
 */
public class OwnershipRegistry {

    public static class OwnedEntry {
        public String id;
        public String relativePath;
        public String sha256;
        public String version;

        public OwnedEntry() {}

        public OwnedEntry(String id, String relativePath, String sha256, String version) {
            this.id = id;
            this.relativePath = relativePath;
            this.sha256 = sha256;
            this.version = version;
        }
    }

    private static class RegistryData {
        String installedPackId;
        String installedPackVersion;
        Map<String, OwnedEntry> entries = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path registryFile;
    private RegistryData data = new RegistryData();

    public OwnershipRegistry(Path instanceRoot) {
        this.registryFile = instanceRoot.resolve(".automodsync").resolve("ownership.json");
    }

    public void load() throws IOException {
        if (Files.exists(registryFile)) {
            String json = Files.readString(registryFile, StandardCharsets.UTF_8);
            RegistryData loaded = GSON.fromJson(json, RegistryData.class);
            if (loaded != null) {
                this.data = loaded;
                if (this.data.entries == null) this.data.entries = new LinkedHashMap<>();
            }
        }
    }

    public void save() throws IOException {
        Files.createDirectories(registryFile.getParent());
        Files.writeString(registryFile, GSON.toJson(data), StandardCharsets.UTF_8);
    }

    public String getInstalledPackId() { return data.installedPackId; }
    public void setInstalledPackId(String packId) { data.installedPackId = packId; }

    public String getInstalledPackVersion() { return data.installedPackVersion; }
    public void setInstalledPackVersion(String packVersion) { data.installedPackVersion = packVersion; }

    public Map<String, OwnedEntry> getEntries() { return data.entries; }

    public boolean isOwnedPath(String relativePath) {
        String norm = relativePath.replace("\\", "/");
        return data.entries.values().stream().anyMatch(e -> norm.equals(e.relativePath));
    }

    public void put(OwnedEntry entry) {
        data.entries.put(entry.id, entry);
    }

    public void removeById(String id) {
        data.entries.remove(id);
    }
}
