package com.automodsync.admin;

import com.automodsync.common.manifest.FileSide;
import com.automodsync.common.manifest.InstallationPolicy;
import com.automodsync.common.manifest.ManifestFileEntry;
import com.automodsync.common.manifest.ManifestParser;
import com.automodsync.common.manifest.ManifestValidator;
import com.automodsync.common.manifest.ModManifest;
import com.automodsync.common.security.HashVerifier;
import com.automodsync.common.security.ManifestSigner;
import com.automodsync.common.security.SecurityPolicy;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.ArrayList;
import java.util.List;

public class AutoModSyncAdminCLI {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            return;
        }
        switch (args[0].toLowerCase()) {
            case "keygen" -> {
                if (args.length < 2) { printUsage(); return; }
                generateKeys(Path.of(args[1]));
            }
            case "build-manifest" -> {
                if (args.length < 7) { printUsage(); return; }
                Path filesDir = Path.of(args[1]);
                String packId = args[2];
                String packVersion = args[3];
                String mcVersion = args[4];
                String loader = args[5];
                String baseUrl = args[6];
                Path outManifest = Path.of(args.length >= 8 ? args[7] : "manifest.json");
                Path privKeyPath = args.length >= 9 ? Path.of(args[8]) : null;
                buildManifest(filesDir, packId, packId, packVersion, mcVersion, loader, baseUrl, outManifest, privKeyPath);
            }
            case "validate" -> {
                if (args.length < 2) { printUsage(); return; }
                Path manifestPath = Path.of(args[1]);
                Path pubKeyPath = args.length >= 3 ? Path.of(args[2]) : null;
                validateManifest(manifestPath, pubKeyPath);
            }
            default -> printUsage();
        }
    }

    public static void generateKeys(Path outDir) throws IOException, GeneralSecurityException {
        Files.createDirectories(outDir);
        KeyPair kp = ManifestSigner.generateKeyPair();
        Files.writeString(outDir.resolve("public.key"), ManifestSigner.encodePublicKey(kp.getPublic()), StandardCharsets.UTF_8);
        Files.writeString(outDir.resolve("private.key"), ManifestSigner.encodePrivateKey(kp.getPrivate()), StandardCharsets.UTF_8);
        System.out.println("Claves Ed25519 generadas en: " + outDir.toAbsolutePath());
    }

    public static ModManifest buildManifest(
            Path filesDir,
            String packId,
            String packName,
            String packVersion,
            String mcVersion,
            String loader,
            String baseDownloadUrl,
            Path outManifest,
            Path privateKeyFile
    ) throws IOException, GeneralSecurityException {
        ModManifest manifest = new ModManifest();
        manifest.setSchemaVersion(ModManifest.CURRENT_SCHEMA_VERSION);
        manifest.setPackId(packId);
        manifest.setPackName(packName);
        manifest.setPackVersion(packVersion);
        manifest.setMinecraftVersion(mcVersion);
        manifest.setLoader(loader);
        manifest.setMinimumAutoModSyncVersion("1.0.0");

        String base = baseDownloadUrl.endsWith("/") ? baseDownloadUrl : baseDownloadUrl + "/";
        List<ManifestFileEntry> entries = new ArrayList<>();
        if (Files.isDirectory(filesDir)) {
            try (var walk = Files.walk(filesDir)) {
                for (Path p : walk.filter(Files::isRegularFile).sorted().toList()) {
                    String name = p.getFileName().toString();
                    String rel = filesDir.relativize(p).toString().replace("\\", "/");
                    String dest = rel.startsWith("config/") ? "config"
                            : (rel.startsWith("resourcepacks/") ? "resourcepacks" : "mods");
                    FileSide side = "config".equals(dest) ? FileSide.CONFIG
                            : ("resourcepacks".equals(dest) ? FileSide.RESOURCE : FileSide.BOTH);

                    ManifestFileEntry e = new ManifestFileEntry();
                    e.setId(name.replaceAll("[^a-zA-Z0-9._-]", "_").toLowerCase());
                    e.setFileName(name);
                    e.setDownloadUrl(base + name);
                    e.setSha256(HashVerifier.sha256Hex(p));
                    e.setSize(Files.size(p));
                    e.setDestination(dest);
                    e.setSide(side);
                    e.setRequired(true);
                    e.setVersion(packVersion);
                    e.setInstallationPolicy(InstallationPolicy.REQUIRED_MIRROR);
                    entries.add(e);
                }
            }
        }
        manifest.setFiles(entries);

        if (privateKeyFile != null && Files.isRegularFile(privateKeyFile)) {
            PrivateKey priv = ManifestSigner.decodePrivateKey(Files.readString(privateKeyFile, StandardCharsets.UTF_8));
            ManifestSigner.sign(manifest, priv);
        }

        ManifestValidator.validateOrThrow(manifest, "1.0.0", new SecurityPolicy());
        if (outManifest.getParent() != null) Files.createDirectories(outManifest.getParent());
        Files.writeString(outManifest, ManifestParser.toJson(manifest), StandardCharsets.UTF_8);
        return manifest;
    }

    public static void validateManifest(Path manifestPath, Path publicKeyPath) throws IOException, GeneralSecurityException {
        ModManifest manifest = ManifestParser.parse(Files.readString(manifestPath, StandardCharsets.UTF_8));
        ManifestValidator.validateOrThrow(manifest, "1.0.0", new SecurityPolicy());
        if (publicKeyPath != null && Files.isRegularFile(publicKeyPath)) {
            PublicKey pub = ManifestSigner.decodePublicKey(Files.readString(publicKeyPath, StandardCharsets.UTF_8));
            if (!ManifestSigner.verify(manifest, pub)) {
                throw new SecurityException("Firma Ed25519 inválida para " + manifestPath);
            }
        }
        System.out.println("Manifiesto válido: " + manifest.getPackId() + " v" + manifest.getPackVersion()
                + " (" + manifest.getFiles().size() + " archivos)");
    }

    private static void printUsage() {
        System.out.println("AutoModSync Admin CLI:");
        System.out.println("  keygen <outDir>");
        System.out.println("  build-manifest <filesDir> <packId> <packVersion> <mcVersion> <loader> <baseHttpsUrl> [outManifest] [privateKey]");
        System.out.println("  validate <manifest.json> [public.key]");
    }
}
