package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ModrinthAppAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "modrinth"; }
    @Override public String displayName() { return "Modrinth App"; }

    @Override
    public List<Path> defaultDataDirectories() {
        return List.of(LauncherMetadataParser.osAppData().resolve("ModrinthApp"));
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> out = new ArrayList<>();
        Path profiles = dataDir.resolve("profiles");
        if (!Files.isDirectory(profiles)) return out;
        try (var stream = Files.list(profiles)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                String name = dir.getFileName().toString();
                String mc = "unknown", loader = "unknown", loaderVer = "*";
                Path pj = dir.resolve("profile.json");
                if (Files.isRegularFile(pj)) {
                    JsonObject obj = JsonParser.parseString(Files.readString(pj, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (obj.has("name")) name = obj.get("name").getAsString();
                    if (obj.has("game_version")) mc = obj.get("game_version").getAsString();
                    if (obj.has("loader")) loader = obj.get("loader").getAsString();
                    if (obj.has("loader_version")) loaderVer = obj.get("loader_version").getAsString();
                }
                out.add(new InstanceInfo(launcherId(), displayName(), name, dir, dir.resolve("mods"), mc, loader, loaderVer));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
