package com.automodsync.common.repository;

import com.automodsync.common.manifest.ModManifest;

import java.io.IOException;
import java.util.List;

public interface StorageProvider {

    enum Channel {
        STABLE,
        PRERELEASE
    }

    record ReleaseInfo(String tagName, String name, boolean prerelease, String publishedAt, String manifestAssetUrl) {}

    String providerId();

    ModManifest fetchManifest(Channel channel) throws IOException;

    ModManifest fetchManifestFromUrl(String manifestUrl) throws IOException;

    List<ReleaseInfo> listReleases() throws IOException;
}
