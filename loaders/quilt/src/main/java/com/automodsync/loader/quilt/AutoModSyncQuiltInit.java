package com.automodsync.loader.quilt;

import com.automodsync.client.instance.InstanceInfo;
import org.quiltmc.loader.api.ModContainer;
import org.quiltmc.loader.api.QuiltLoader;

import java.nio.file.Path;

public class AutoModSyncQuiltInit {

    private static InstanceInfo activeInstance;

    public static void init() {
        Path gameDir = QuiltLoader.getGameDir();
        String mcVer = QuiltLoader.getModContainer("minecraft")
                .map(c -> c.metadata().version().raw())
                .orElse("unknown");
        String loaderVer = QuiltLoader.getModContainer("quilt_loader")
                .map(c -> c.metadata().version().raw())
                .orElse("*");

        activeInstance = new InstanceInfo("quilt", "Quilt Loader", gameDir.getFileName().toString(),
                gameDir, gameDir.resolve("mods"), mcVer, "quilt", loaderVer);
        System.out.println("[AutoModSync/Quilt] Inicializado | MC=" + mcVer + " | QuiltLoader=" + loaderVer);
    }

    public static InstanceInfo getActiveInstance() {
        return activeInstance;
    }
}
