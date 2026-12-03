package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class GDLauncherAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "gdlauncher"; }
    @Override public String displayName() { return "GDLauncher"; }

    @Override
    public List<Path> defaultDataDirectories() {
        return List.of(
                LauncherMetadataParser.osAppData().resolve("gdlauncher_next"),
                LauncherMetadataParser.osAppData().resolve("gdlauncher_carbon")
        );
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> out = new ArrayList<>();
        Path instDir = dataDir.resolve("instances");
        if (!Files.isDirectory(instDir)) return out;
        try (var stream = Files.list(instDir)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                String name = dir.getFileName().toString();
                String mc = "unknown", loader = "unknown", loaderVer = "*";
                Path cfg = dir.resolve("config.json");
                if (Files.isRegularFile(cfg)) {
                    JsonObject obj = JsonParser.parseString(Files.readString(cfg, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (obj.has("loader") && obj.get("loader").isJsonObject()) {
                        JsonObject l = obj.getAsJsonObject("loader");
                        if (l.has("mcVersion")) mc = l.get("mcVersion").getAsString();
                        if (l.has("loaderType")) loader = l.get("loaderType").getAsString().toLowerCase();
                        if (l.has("loaderVersion")) loaderVer = l.get("loaderVersion").getAsString();
                    }
                }
                out.add(new InstanceInfo(launcherId(), displayName(), name, dir, dir.resolve("mods"), mc, loader, loaderVer));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
