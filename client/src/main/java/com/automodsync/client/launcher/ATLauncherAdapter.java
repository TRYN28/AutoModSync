package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class ATLauncherAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "atlauncher"; }
    @Override public String displayName() { return "ATLauncher"; }

    @Override
    public List<Path> defaultDataDirectories() {
        return List.of(LauncherMetadataParser.osAppData().resolve("ATLauncher"));
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> out = new ArrayList<>();
        Path instDir = dataDir.resolve("instances");
        if (!Files.isDirectory(instDir)) return out;
        try (var stream = Files.list(instDir)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                Path ij = dir.resolve("instance.json");
                if (!Files.isRegularFile(ij)) continue;
                JsonObject obj = JsonParser.parseString(Files.readString(ij, StandardCharsets.UTF_8)).getAsJsonObject();
                JsonObject launcher = obj.has("launcher") && obj.get("launcher").isJsonObject() ? obj.getAsJsonObject("launcher") : obj;
                String name = launcher.has("name") ? launcher.get("name").getAsString() : dir.getFileName().toString();
                String mc = obj.has("id") ? obj.get("id").getAsString() : "unknown";
                String loader = "vanilla";
                String loaderVer = "*";
                if (launcher.has("loaderVersion") && launcher.get("loaderVersion").isJsonObject()) {
                    JsonObject lv = launcher.getAsJsonObject("loaderVersion");
                    if (lv.has("type")) loader = lv.get("type").getAsString().toLowerCase();
                    if (lv.has("version")) loaderVer = lv.get("version").getAsString();
                }
                out.add(new InstanceInfo(launcherId(), displayName(), name, dir, dir.resolve("mods"), mc, loader, loaderVer));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
