package com.automodsync.loader.quilt;

import com.automodsync.common.synchronizer.SyncEngine;
import org.quiltmc.loader.api.ModContainer;
import org.quiltmc.loader.api.QuiltLoader;
import org.quiltmc.loader.api.entrypoint.PreLaunchEntrypoint;

import java.nio.file.Path;

public class AutoModSyncQuiltPreLaunch implements PreLaunchEntrypoint {
    @Override
    public void onPreLaunch(ModContainer mod) {
        Path gameDir = QuiltLoader.getGameDir();
        try {
            int applied = SyncEngine.applyPendingUpdates(gameDir);
            if (applied > 0) {
                System.out.println("[AutoModSync/Quilt] Aplicadas " + applied + " actualizaciones pendientes.");
            }
        } catch (Exception e) {
            System.err.println("[AutoModSync/Quilt] Error aplicando actualizaciones pendientes: " + e.getMessage());
        }
    }
}
