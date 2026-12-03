package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class PrismLauncherAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "prism"; }
    @Override public String displayName() { return "Prism Launcher"; }

    @Override
    public List<Path> defaultDataDirectories() {
        return List.of(LauncherMetadataParser.osAppData().resolve("PrismLauncher"));
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        return scanMmcLike(dataDir, launcherId(), displayName());
    }

    static List<InstanceInfo> scanMmcLike(Path dataDir, String id, String display) {
        List<InstanceInfo> out = new ArrayList<>();
        Path instDir = dataDir.resolve("instances");
        if (!Files.isDirectory(instDir)) return out;
        try (var stream = Files.list(instDir)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                Path mmcPack = dir.resolve("mmc-pack.json");
                Path cfg = dir.resolve("instance.cfg");
                if (!Files.isRegularFile(mmcPack) && !Files.isRegularFile(cfg)) continue;
                var meta = LauncherMetadataParser.parseMmcPack(mmcPack);
                String name = LauncherMetadataParser.readInstanceCfgName(cfg, dir.getFileName().toString());
                Path mcDir = LauncherMetadataParser.resolveMinecraftDir(dir);
                out.add(new InstanceInfo(id, display, name, mcDir, mcDir.resolve("mods"), meta.mcVersion(), meta.loader(), meta.loaderVersion()));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
