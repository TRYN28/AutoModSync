package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class FLauncherAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "flauncher"; }
    @Override public String displayName() { return "FLauncher"; }

    @Override
    public List<Path> defaultDataDirectories() {
        return List.of(LauncherMetadataParser.osAppData().resolve("FLauncher"));
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> out = new ArrayList<>();
        Path instDir = dataDir.resolve("instances");
        if (!Files.isDirectory(instDir)) return out;
        try (var stream = Files.list(instDir)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                Path mcDir = LauncherMetadataParser.resolveMinecraftDir(dir);
                out.add(new InstanceInfo(launcherId(), displayName(), dir.getFileName().toString(), mcDir, mcDir.resolve("mods"), "unknown", "unknown", "*"));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
