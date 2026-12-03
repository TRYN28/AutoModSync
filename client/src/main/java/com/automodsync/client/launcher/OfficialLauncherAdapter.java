package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class OfficialLauncherAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "official"; }
    @Override public String displayName() { return "Minecraft Launcher Oficial"; }

    @Override
    public List<Path> defaultDataDirectories() {
        String home = System.getProperty("user.home", ".");
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) return List.of(LauncherMetadataParser.osAppData().resolve(".minecraft"));
        if (os.contains("mac")) return List.of(LauncherMetadataParser.osAppData().resolve("minecraft"));
        return List.of(Path.of(home, ".minecraft"));
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> list = new ArrayList<>();
        Path profiles = dataDir.resolve("launcher_profiles.json");
        if (!Files.isRegularFile(profiles)) return list;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(profiles, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject profs = root.getAsJsonObject("profiles");
            if (profs != null) {
                for (Map.Entry<String, JsonElement> en : profs.entrySet()) {
                    JsonObject po = en.getValue().getAsJsonObject();
                    String name = po.has("name") && !po.get("name").getAsString().isBlank() ? po.get("name").getAsString() : en.getKey();
                    String lastVer = po.has("lastVersionId") ? po.get("lastVersionId").getAsString() : "unknown";
                    Path gameDir = po.has("gameDir") ? Path.of(po.get("gameDir").getAsString()) : dataDir;
                    String loader = detectLoaderFromVersionId(lastVer);
                    list.add(new InstanceInfo(launcherId(), displayName(), name, gameDir, gameDir.resolve("mods"), lastVer, loader, "*"));
                }
            }
        } catch (Exception ignored) {}
        return list;
    }

    private String detectLoaderFromVersionId(String ver) {
        String l = ver.toLowerCase();
        if (l.contains("fabric")) return "fabric";
        if (l.contains("quilt")) return "quilt";
        if (l.contains("neoforge")) return "neoforge";
        if (l.contains("forge")) return "forge";
        return "vanilla";
    }
}
