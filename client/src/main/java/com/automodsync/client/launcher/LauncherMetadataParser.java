package com.automodsync.client.launcher;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

final class LauncherMetadataParser {

    record LoaderMeta(String mcVersion, String loader, String loaderVersion) {}

    private LauncherMetadataParser() {}

    static Path osAppData() {
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) return Path.of(appData);
        String home = System.getProperty("user.home", ".");
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("mac")) return Path.of(home, "Library", "Application Support");
        return Path.of(home, ".local", "share");
    }

    static LoaderMeta parseMmcPack(Path mmcPackFile) {
        if (!Files.isRegularFile(mmcPackFile)) return new LoaderMeta("unknown", "unknown", "*");
        try {
            JsonObject root = JsonParser.parseString(Files.readString(mmcPackFile, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonArray comps = root.getAsJsonArray("components");
            String mc = "unknown";
            String loader = "vanilla";
            String loaderVer = "*";
            if (comps != null) {
                for (JsonElement el : comps) {
                    JsonObject c = el.getAsJsonObject();
                    String uid = c.has("uid") ? c.get("uid").getAsString() : "";
                    String ver = c.has("version") ? c.get("version").getAsString() : "*";
                    switch (uid) {
                        case "net.minecraft" -> mc = ver;
                        case "net.fabricmc.fabric-loader" -> { loader = "fabric"; loaderVer = ver; }
                        case "org.quiltmc.quilt-loader" -> { loader = "quilt"; loaderVer = ver; }
                        case "net.minecraftforge" -> { loader = "forge"; loaderVer = ver; }
                        case "net.neoforged" -> { loader = "neoforge"; loaderVer = ver; }
                    }
                }
            }
            return new LoaderMeta(mc, loader, loaderVer);
        } catch (Exception e) {
            return new LoaderMeta("unknown", "unknown", "*");
        }
    }

    static String readInstanceCfgName(Path cfgFile, String fallback) {
        if (!Files.isRegularFile(cfgFile)) return fallback;
        try {
            for (String line : Files.readAllLines(cfgFile, StandardCharsets.UTF_8)) {
                if (line.startsWith("name=")) {
                    String val = line.substring(5).trim();
                    if (!val.isEmpty()) return val;
                }
            }
        } catch (IOException ignored) {}
        return fallback;
    }

    static Path resolveMinecraftDir(Path instanceDir) {
        Path dotMc = instanceDir.resolve(".minecraft");
        if (Files.isDirectory(dotMc)) return dotMc;
        Path mc = instanceDir.resolve("minecraft");
        if (Files.isDirectory(mc)) return mc;
        return instanceDir;
    }
}
