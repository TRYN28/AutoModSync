package com.automodsync.client.launcher;

import com.automodsync.client.instance.InstanceInfo;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class CurseForgeAdapter implements LauncherAdapter {
    @Override public String launcherId() { return "curseforge"; }
    @Override public String displayName() { return "CurseForge App"; }

    @Override
    public List<Path> defaultDataDirectories() {
        String home = System.getProperty("user.home", ".");
        return List.of(
                Path.of(home, "curseforge", "minecraft"),
                LauncherMetadataParser.osAppData().resolve("CurseForge")
        );
    }

    @Override
    public List<InstanceInfo> detectInstances(Path dataDir) {
        List<InstanceInfo> out = new ArrayList<>();
        Path instDir = dataDir.resolve("Instances");
        if (!Files.isDirectory(instDir)) return out;
        try (var stream = Files.list(instDir)) {
            for (Path dir : stream.toList()) {
                if (!Files.isDirectory(dir)) continue;
                String name = dir.getFileName().toString();
                String mc = "unknown", loader = "unknown", loaderVer = "*";
                Path meta = dir.resolve("minecraftinstance.json");
                if (Files.isRegularFile(meta)) {
                    JsonObject obj = JsonParser.parseString(Files.readString(meta, StandardCharsets.UTF_8)).getAsJsonObject();
                    if (obj.has("name")) name = obj.get("name").getAsString();
                    if (obj.has("gameVersion")) mc = obj.get("gameVersion").getAsString();
                    if (obj.has("baseModLoader") && obj.get("baseModLoader").isJsonObject()) {
                        JsonObject bml = obj.getAsJsonObject("baseModLoader");
                        String bname = bml.has("name") ? bml.get("name").getAsString().toLowerCase() : "";
                        if (bname.contains("neoforge")) loader = "neoforge";
                        else if (bname.contains("forge")) loader = "forge";
                        else if (bname.contains("fabric")) loader = "fabric";
                        else if (bname.contains("quilt")) loader = "quilt";
                        if (bml.has("forgeVersion")) loaderVer = bml.get("forgeVersion").getAsString();
                    }
                }
                out.add(new InstanceInfo(launcherId(), displayName(), name, dir, dir.resolve("mods"), mc, loader, loaderVer));
            }
        } catch (Exception ignored) {}
        return out;
    }
}
