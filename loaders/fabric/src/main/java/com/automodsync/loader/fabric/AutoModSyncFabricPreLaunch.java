package com.automodsync.loader.fabric;

import com.automodsync.common.synchronizer.SyncEngine;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.nio.file.Path;

public class AutoModSyncFabricPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch() {
        Path gameDir = FabricLoader.getInstance().getGameDir();
        try {
            int applied = SyncEngine.applyPendingUpdates(gameDir);
            if (applied > 0) {
                System.out.println("[AutoModSync/Fabric] Aplicadas " + applied + " actualizaciones pendientes antes del arranque.");
            }
        } catch (Exception e) {
            System.err.println("[AutoModSync/Fabric] Error aplicando actualizaciones pendientes: " + e.getMessage());
        }
    }
}
