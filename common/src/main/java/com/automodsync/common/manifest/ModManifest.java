package com.automodsync.common.manifest;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ModManifest {
    public static final int CURRENT_SCHEMA_VERSION = 1;

    private int schemaVersion = CURRENT_SCHEMA_VERSION;
    private String packId;
    private String packName;
    private String packVersion;
    private String description = "";
    private String minecraftVersion;
    private String loader;
    private String loaderVersion = "*";
    private String minimumAutoModSyncVersion = "1.0.0";
    private List<ManifestFileEntry> files = new ArrayList<>();
    private List<String> dependencies = new ArrayList<>();
    private Map<String, String> compatibility = new LinkedHashMap<>();
    private Map<String, String> signatures = new LinkedHashMap<>();

    public int getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(int schemaVersion) { this.schemaVersion = schemaVersion; }

    public String getPackId() { return packId; }
    public void setPackId(String packId) { this.packId = packId; }

    public String getPackName() { return packName; }
    public void setPackName(String packName) { this.packName = packName; }

    public String getPackVersion() { return packVersion; }
    public void setPackVersion(String packVersion) { this.packVersion = packVersion; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getMinecraftVersion() { return minecraftVersion; }
    public void setMinecraftVersion(String minecraftVersion) { this.minecraftVersion = minecraftVersion; }

    public String getLoader() { return loader; }
    public void setLoader(String loader) { this.loader = loader; }

    public String getLoaderVersion() { return loaderVersion; }
    public void setLoaderVersion(String loaderVersion) { this.loaderVersion = loaderVersion; }

    public String getMinimumAutoModSyncVersion() { return minimumAutoModSyncVersion; }
    public void setMinimumAutoModSyncVersion(String minimumAutoModSyncVersion) { this.minimumAutoModSyncVersion = minimumAutoModSyncVersion; }

    public List<ManifestFileEntry> getFiles() { return files; }
    public void setFiles(List<ManifestFileEntry> files) { this.files = files != null ? files : new ArrayList<>(); }

    public List<String> getDependencies() { return dependencies; }
    public void setDependencies(List<String> dependencies) { this.dependencies = dependencies != null ? dependencies : new ArrayList<>(); }

    public Map<String, String> getCompatibility() { return compatibility; }
    public void setCompatibility(Map<String, String> compatibility) { this.compatibility = compatibility != null ? compatibility : new LinkedHashMap<>(); }

    public Map<String, String> getSignatures() { return signatures; }
    public void setSignatures(Map<String, String> signatures) { this.signatures = signatures != null ? signatures : new LinkedHashMap<>(); }
}
