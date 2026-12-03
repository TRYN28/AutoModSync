package com.automodsync.common.manifest;

import java.util.ArrayList;
import java.util.List;

public class ManifestFileEntry {
    private String id;
    private String fileName;
    private String downloadUrl;
    private String sha256;
    private long size;
    private String destination = "mods";
    private FileSide side = FileSide.BOTH;
    private boolean required = true;
    private List<String> dependencies = new ArrayList<>();
    private String version = "1.0.0";
    private InstallationPolicy installationPolicy = InstallationPolicy.REQUIRED_MIRROR;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }

    public String getSha256() { return sha256; }
    public void setSha256(String sha256) { this.sha256 = sha256; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public String getDestination() { return destination; }
    public void setDestination(String destination) { this.destination = destination; }

    public FileSide getSide() { return side; }
    public void setSide(FileSide side) { this.side = side; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }

    public List<String> getDependencies() { return dependencies; }
    public void setDependencies(List<String> dependencies) { this.dependencies = dependencies != null ? dependencies : new ArrayList<>(); }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public InstallationPolicy getInstallationPolicy() { return installationPolicy; }
    public void setInstallationPolicy(InstallationPolicy installationPolicy) {
        this.installationPolicy = installationPolicy != null ? installationPolicy : InstallationPolicy.REQUIRED_MIRROR;
    }
}
