package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class LauncherDetector {

    private final List<LauncherAdapter> adapters = new ArrayList<>();

    public LauncherDetector() {
        adapters.add(new OfficialLauncherAdapter());
        adapters.add(new PrismLauncherAdapter());
        adapters.add(new MultiMCAdapter());
        adapters.add(new ModrinthAppAdapter());
        adapters.add(new CurseForgeAdapter());
        adapters.add(new ATLauncherAdapter());
        adapters.add(new GDLauncherAdapter());
        adapters.add(new FLauncherAdapter());
    }

    public void registerAdapter(LauncherAdapter adapter) {
        adapters.add(adapter);
    }

    public List<LauncherAdapter> getAdapters() {
        return List.copyOf(adapters);
    }

    public List<InstanceInfo> detectAll() {
        List<InstanceInfo> found = new ArrayList<>();
        for (LauncherAdapter adapter : adapters) {
            for (Path dir : adapter.defaultDataDirectories()) {
                if (Files.isDirectory(dir)) {
                    found.addAll(adapter.detectInstances(dir));
                }
            }
        }
        return found;
    }

    public InstanceInfo fromCustomDirectory(Path instanceDir, String mcVersion, String loader, String loaderVersion) {
        Path mcDir = LauncherMetadataParser.resolveMinecraftDir(instanceDir);
        return new InstanceInfo(
                "custom",
                "Instalación Personalizada",
                mcDir.getFileName().toString(),
                mcDir,
                mcDir.resolve("mods"),
                mcVersion != null ? mcVersion : "unknown",
                loader != null ? loader : "unknown",
                loaderVersion != null ? loaderVersion : "*"
        );
    }
}
