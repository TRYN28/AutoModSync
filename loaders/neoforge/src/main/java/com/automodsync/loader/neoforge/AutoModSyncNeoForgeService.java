package com.automodsync.loader.neoforge;

import com.automodsync.common.synchronizer.SyncEngine;
import cpw.mods.modlauncher.api.IEnvironment;
import cpw.mods.modlauncher.api.ITransformationService;
import cpw.mods.modlauncher.api.ITransformer;

import java.nio.file.Path;
import java.util.List;
import java.util.Set;

public class AutoModSyncNeoForgeService implements ITransformationService {

    @Override
    public String name() {
        return "automodsync_neoforge";
    }

    @Override
    public void initialize(IEnvironment environment) {
        Path gameDir = environment.getProperty(IEnvironment.Keys.GAMEDIR.get()).orElse(Path.of("."));
        try {
            int applied = SyncEngine.applyPendingUpdates(gameDir);
            if (applied > 0) {
                System.out.println("[AutoModSync/NeoForge] Aplicadas " + applied + " actualizaciones pendientes antes del arranque.");
            }
        } catch (Exception e) {
            System.err.println("[AutoModSync/NeoForge] Error aplicando actualizaciones pendientes: " + e.getMessage());
        }
    }

    @Override
    public void onLoad(IEnvironment env, Set<String> otherServices) {}

    @Override
    public List<ITransformer> transformers() {
        return List.of();
    }
}
