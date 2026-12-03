package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;

import java.nio.file.Path;
import java.util.List;

public class MultiMCAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "multimc"; }
    @Override public String displayName() { return "MultiMC"; }

    @Override
    public List<Path> defaultDataDirectories() {
        String home = System.getProperty("user.home", ".");
        return List.of(
                LauncherMetadataParser.osAppData().resolve("MultiMC"),
                Path.of(home, "MultiMC")
        );
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        return PrismLauncherAdapter.scanMmcLike(dataDir, launcherId(), displayName());
    }
}
