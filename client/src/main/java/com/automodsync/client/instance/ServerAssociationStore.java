package com.automodsync.client.instance;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ServerAssociationStore {

    public static class ServerBinding {
        public String serverAddress;
        public String packId;
        public String manifestUrl;
        public String trustedPublicKey;
        public String instancePath;
        public boolean consentGranted;
        public List<String> syncHistory = new ArrayList<>();
    }

    private static class StoreData {
        Map<String, ServerBinding> bindings = new LinkedHashMap<>();
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private final Path storeFile;
    private StoreData data = new StoreData();

    public ServerAssociationStore(Path configDir) {
        this.storeFile = configDir.resolve("servers.json");
    }

    public void load() throws IOException {
        if (Files.exists(storeFile)) {
            StoreData loaded = GSON.fromJson(Files.readString(storeFile, StandardCharsets.UTF_8), StoreData.class);
            if (loaded != null && loaded.bindings != null) {
                this.data = loaded;
            }
        }
    }

    public void save() throws IOException {
        Files.createDirectories(storeFile.getParent());
        Files.writeString(storeFile, GSON.toJson(data), StandardCharsets.UTF_8);
    }

    public ServerBinding get(String serverAddress) {
        if (serverAddress == null) return null;
        return data.bindings.get(serverAddress.trim().toLowerCase());
    }

    public void put(ServerBinding binding) {
        if (binding == null || binding.serverAddress == null) return;
        data.bindings.put(binding.serverAddress.trim().toLowerCase(), binding);
    }

    public Map<String, ServerBinding> all() {
        return data.bindings;
    }
}
