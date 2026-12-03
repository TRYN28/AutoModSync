package com.automodsync.loader.fabric;

import com.automodsync.client.instance.InstanceInfo;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public class AutoModSyncFabricClient implements ClientModInitializer {

    private static InstanceInfo activeInstance;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        Path gameDir = loader.getGameDir();
        String mcVer = loader.getModContainer("minecraft")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");
        String loaderVer = loader.getModContainer("fabricloader")
                .map(c -> c.getMetadata().getVersion().getFriendlyString())
                .orElse("*");

        activeInstance = new InstanceInfo("fabric", "Fabric Loader", gameDir.getFileName().toString(),
                gameDir, gameDir.resolve("mods"), mcVer, "fabric", loaderVer);
        System.out.println("[AutoModSync/Fabric] Inicializado | MC=" + mcVer + " | FabricLoader=" + loaderVer);
    }

    public static InstanceInfo getActiveInstance() {
        return activeInstance;
    }
}
