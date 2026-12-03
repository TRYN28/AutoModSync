package com.automodsync.common.manifest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonSyntaxException;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;

public final class ManifestParser {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private ManifestParser() {}

    public static ModManifest parse(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("El manifiesto JSON está vacío.");
        }
        try {
            ModManifest manifest = GSON.fromJson(json, ModManifest.class);
            if (manifest == null) {
                throw new IllegalArgumentException("El manifiesto JSON es nulo.");
            }
            return manifest;
        } catch (JsonSyntaxException e) {
            throw new IllegalArgumentException("Manifiesto JSON malformado: " + e.getMessage(), e);
        }
    }

    public static String toJson(ModManifest manifest) {
        return GSON.toJson(manifest);
    }

    /**
     * Serialización canónica sin el bloque de firmas para firmar y verificar determinísticamente.
     */
    public static byte[] canonicalSigningPayload(ModManifest manifest) {
        ModManifest copy = new ModManifest();
        copy.setSchemaVersion(manifest.getSchemaVersion());
        copy.setPackId(manifest.getPackId());
        copy.setPackName(manifest.getPackName());
        copy.setPackVersion(manifest.getPackVersion());
        copy.setDescription(manifest.getDescription());
        copy.setMinecraftVersion(manifest.getMinecraftVersion());
        copy.setLoader(manifest.getLoader());
        copy.setLoaderVersion(manifest.getLoaderVersion());
        copy.setMinimumAutoModSyncVersion(manifest.getMinimumAutoModSyncVersion());
        copy.setFiles(manifest.getFiles());
        copy.setDependencies(manifest.getDependencies());
        copy.setCompatibility(manifest.getCompatibility());
        copy.setSignatures(new LinkedHashMap<>());
        return COMPACT.toJson(copy).getBytes(StandardCharsets.UTF_8);
    }
}
