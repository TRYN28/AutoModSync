package com.automodsync.common.manifest;

import com.automodsync.common.security.SecurityPolicy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ManifestValidator {

    private ManifestValidator() {}

    public static List<String> validate(ModManifest manifest, String currentAutoModSyncVersion, SecurityPolicy policy) {
        List<String> errors = new ArrayList<>();
        if (manifest == null) {
            errors.add("Manifiesto nulo.");
            return errors;
        }
        if (manifest.getSchemaVersion() <= 0 || manifest.getSchemaVersion() > ModManifest.CURRENT_SCHEMA_VERSION) {
            errors.add("schemaVersion no soportado: " + manifest.getSchemaVersion());
        }
        if (isBlank(manifest.getPackId())) errors.add("packId obligatorio.");
        if (isBlank(manifest.getPackName())) errors.add("packName obligatorio.");
        if (isBlank(manifest.getPackVersion())) errors.add("packVersion obligatorio.");
        if (isBlank(manifest.getMinecraftVersion())) errors.add("minecraftVersion obligatorio.");
        if (isBlank(manifest.getLoader())) errors.add("loader obligatorio.");

        if (!isBlank(manifest.getMinimumAutoModSyncVersion()) && !isBlank(currentAutoModSyncVersion)) {
            if (compareVersions(currentAutoModSyncVersion, manifest.getMinimumAutoModSyncVersion()) < 0) {
                errors.add("Se requiere AutoModSync >= " + manifest.getMinimumAutoModSyncVersion()
                        + " (actual: " + currentAutoModSyncVersion + ")");
            }
        }

        if (manifest.getFiles() == null) {
            errors.add("La lista de files es nula.");
            return errors;
        }

        Set<String> seenIds = new HashSet<>();
        for (ManifestFileEntry f : manifest.getFiles()) {
            if (f == null) {
                errors.add("Entrada de archivo nula.");
                continue;
            }
            if (isBlank(f.getId())) {
                errors.add("Archivo sin id.");
            } else if (!seenIds.add(f.getId())) {
                errors.add("ID de archivo duplicado: " + f.getId());
            }
            if (!SecurityPolicy.isSafeRelativeName(f.getFileName())) {
                errors.add("Nombre de archivo inseguro: " + f.getFileName());
            }
            if (!SecurityPolicy.isSafeDestination(f.getDestination())) {
                errors.add("Destino inseguro: " + f.getDestination());
            }
            if (f.getSha256() == null || !f.getSha256().matches("^[a-fA-F0-9]{64}$")) {
                errors.add("SHA-256 inválido para " + f.getId());
            }
            if (f.getSize() < 0 || (policy != null && f.getSize() > policy.getMaxFileSizeBytes())) {
                errors.add("Tamaño fuera de límite para " + f.getId() + ": " + f.getSize());
            }
            if (policy != null && !policy.isAllowedDownloadUrl(f.getDownloadUrl())) {
                errors.add("URL no autorizada o insegura para " + f.getId() + ": " + f.getDownloadUrl());
            }
        }

        for (ManifestFileEntry f : manifest.getFiles()) {
            if (f != null && f.getDependencies() != null) {
                for (String dep : f.getDependencies()) {
                    if (!seenIds.contains(dep)) {
                        errors.add("Dependencia faltante '" + dep + "' requerida por " + f.getId());
                    }
                }
            }
        }
        return errors;
    }

    public static void validateOrThrow(ModManifest manifest, String currentAutoModSyncVersion, SecurityPolicy policy) {
        List<String> errs = validate(manifest, currentAutoModSyncVersion, policy);
        if (!errs.isEmpty()) {
            throw new IllegalArgumentException("Manifiesto inválido: " + String.join("; ", errs));
        }
    }

    public static int compareVersions(String a, String b) {
        String[] pa = a.replaceAll("[^0-9.]", "").split("\\.");
        String[] pb = b.replaceAll("[^0-9.]", "").split("\\.");
        int len = Math.max(pa.length, pb.length);
        for (int i = 0; i < len; i++) {
            int va = (i < pa.length && !pa[i].isEmpty()) ? Integer.parseInt(pa[i]) : 0;
            int vb = (i < pb.length && !pb[i].isEmpty()) ? Integer.parseInt(pb[i]) : 0;
            if (va != vb) return Integer.compare(va, vb);
        }
        return 0;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
