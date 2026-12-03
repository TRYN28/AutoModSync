package com.automodsync.tests;

import com.automodsync.admin.AutoModSyncAdminCLI;
import com.automodsync.client.backup.BackupManager;
import com.automodsync.client.connection.PreConnectCoordinator;
import com.automodsync.client.instance.InstanceInfo;
import com.automodsync.client.instance.ServerAssociationStore;
import com.automodsync.client.launcher.LauncherDetector;
import com.automodsync.client.launcher.ModrinthAppAdapter;
import com.automodsync.client.launcher.OfficialLauncherAdapter;
import com.automodsync.client.launcher.PrismLauncherAdapter;
import com.automodsync.common.downloader.ConcurrentDownloader;
import com.automodsync.common.manifest.FileSide;
import com.automodsync.common.manifest.ManifestFileEntry;
import com.automodsync.common.manifest.ManifestParser;
import com.automodsync.common.manifest.ManifestValidator;
import com.automodsync.common.manifest.ModManifest;
import com.automodsync.common.protocol.SyncProtocol;
import com.automodsync.common.repository.StorageProvider;
import com.automodsync.common.security.HashVerifier;
import com.automodsync.common.security.ManifestSigner;
import com.automodsync.common.security.SecurityPolicy;
import com.automodsync.common.synchronizer.SyncEngine;
import com.automodsync.common.synchronizer.SyncMode;
import com.automodsync.common.synchronizer.SyncPlan;
import com.automodsync.common.synchronizer.SyncResult;
import com.automodsync.server.common.ServerHandshakeService;
import com.automodsync.server.common.ServerModpackConfig;
import com.automodsync.server.common.ServerPlatformDetector;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class AutoModSyncTestSuite {

    private static final SecurityPolicy TEST_HTTP_POLICY = new SecurityPolicy(false, Set.of("127.0.0.1", "localhost"), 64 * 1024 * 1024);

    @Test
    void testManifestParsingAndMalformedRejection() {
        assertThrows(IllegalArgumentException.class, () -> ManifestParser.parse("{bad json"));
        assertThrows(IllegalArgumentException.class, () -> ManifestParser.parse(""));
    }

    @Test
    void testEd25519SignatureVerificationAndTamperRejection() throws Exception {
        KeyPair kp = ManifestSigner.generateKeyPair();
        ModManifest m = createBaseManifest("1.0.0");
        ManifestSigner.signWithPublicKey(m, kp);

        assertTrue(ManifestSigner.verify(m, kp.getPublic()));

        m.setPackVersion("9.9.9"); // Manipulación tras firmar
        assertFalse(ManifestSigner.verify(m, kp.getPublic()));
    }

    @Test
    void testSecurityRejectsPathTraversalUnauthorizedUrlAndZipSlip(@TempDir Path tmp) throws Exception {
        SecurityPolicy strict = new SecurityPolicy();
        assertFalse(strict.isAllowedDownloadUrl("http://github.com/a/b.jar"));
        assertFalse(strict.isAllowedDownloadUrl("https://evil.example.com/a.jar"));
        assertTrue(strict.isAllowedDownloadUrl("https://github.com/TRYN28/automodsync-modpack/releases/download/v1/mod.jar"));

        assertThrows(SecurityException.class, () -> SecurityPolicy.resolveSafeTarget(tmp, "mods", "../evil.jar"));
        assertThrows(SecurityException.class, () -> SecurityPolicy.resolveSafeTarget(tmp, "../root", "ok.jar"));

        Path badZip = tmp.resolve("zipslip.zip");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(badZip))) {
            zos.putNextEntry(new ZipEntry("../../evil.class"));
            zos.write("bad".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        assertThrows(SecurityException.class, () -> SecurityPolicy.verifySafeZipArchive(badZip));
    }

    @Test
    void testIncompatibleAutoModSyncVersionRejected() {
        ModManifest m = createBaseManifest("1.0.0");
        m.setMinimumAutoModSyncVersion("2.5.0");
        List<String> errs = ManifestValidator.validate(m, "1.0.0", new SecurityPolicy());
        assertFalse(errs.isEmpty());
    }

    @Test
    void testConcurrentDownloadsRetriesResumeAndMirrorWithPersonalModProtection(@TempDir Path tmp) throws Exception {
        Path instanceDir = tmp.resolve("instance");
        Path modsDir = instanceDir.resolve("mods");
        Files.createDirectories(modsDir);

        // Mod personal del usuario (NO administrado por AutoModSync)
        Path personalMod = modsDir.resolve("my-minimap.jar");
        byte[] personalBytes = createValidJarBytes("minimap.txt", "personal");
        Files.write(personalMod, personalBytes);

        byte[] modABytes = createValidJarBytes("a.txt", "modA-v1");
        byte[] modBBytes = createValidJarBytes("b.txt", "modB-v1");
        byte[] modAV2Bytes = createValidJarBytes("a.txt", "modA-v2-updated");
        byte[] serverOnlyBytes = createValidJarBytes("srv.txt", "server-only");

        AtomicInteger failFirstA = new AtomicInteger(0);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/modA-v1.jar", ex -> {
            if (failFirstA.getAndIncrement() == 0) {
                ex.sendResponseHeaders(500, -1); // Fuerza reintento
                ex.close();
                return;
            }
            sendBytesWithRange(ex, modABytes);
        });
        server.createContext("/modB-v1.jar", ex -> sendBytesWithRange(ex, modBBytes));
        server.createContext("/modA-v2.jar", ex -> sendBytesWithRange(ex, modAV2Bytes));
        server.createContext("/server-only.jar", ex -> sendBytesWithRange(ex, serverOnlyBytes));
        server.start();

        try {
            String base = "http://127.0.0.1:" + server.getAddress().getPort();
            KeyPair kp = ManifestSigner.generateKeyPair();

            ModManifest v1 = createBaseManifest("1.0.0");
            v1.setFiles(List.of(
                    fileEntry("mod-a", "modA.jar", base + "/modA-v1.jar", modABytes, FileSide.BOTH),
                    fileEntry("mod-b", "modB.jar", base + "/modB-v1.jar", modBBytes, FileSide.CLIENT),
                    fileEntry("srv-mod", "serverOnly.jar", base + "/server-only.jar", serverOnlyBytes, FileSide.SERVER)
            ));
            ManifestSigner.signWithPublicKey(v1, kp);

            ConcurrentDownloader dl = new ConcurrentDownloader(TEST_HTTP_POLICY, 2, 3, 0);
            SyncEngine engine = new SyncEngine("1.0.0", TEST_HTTP_POLICY, dl);
            engine.verifyAndValidate(v1, kp.getPublic());

            SyncPlan plan1 = engine.plan(v1, instanceDir, SyncMode.MIRROR);
            assertEquals(2, plan1.getToDownload().size()); // modA + modB (NO serverOnly)
            SyncResult res1 = engine.execute(v1, plan1, instanceDir, false, false, new AtomicBoolean(false), null);
            assertTrue(res1.isSuccess());
            assertTrue(Files.exists(modsDir.resolve("modA.jar")));
            assertTrue(Files.exists(modsDir.resolve("modB.jar")));
            assertFalse(Files.exists(modsDir.resolve("serverOnly.jar")));
            assertTrue(Files.exists(personalMod));

            // Corromper modB.jar y actualizar a v2 (modA cambia, modB se repara, modC? no -> prueba eliminación si se quita modB)
            Files.writeString(modsDir.resolve("modB.jar"), "CORRUPTED");
            ModManifest v2 = createBaseManifest("2.0.0");
            v2.setFiles(List.of(
                    fileEntry("mod-a", "modA.jar", base + "/modA-v2.jar", modAV2Bytes, FileSide.BOTH)
            ));
            ManifestSigner.signWithPublicKey(v2, kp);

            SyncPlan plan2 = engine.plan(v2, instanceDir, SyncMode.MIRROR);
            assertEquals(1, plan2.getToUpdate().size());
            assertEquals(1, plan2.getToRemove().size()); // modB eliminado porque era propiedad del sistema
            SyncResult res2 = engine.execute(v2, plan2, instanceDir, false, false, new AtomicBoolean(false), null);
            assertTrue(res2.isSuccess());
            assertTrue(HashVerifier.verifySha256(modsDir.resolve("modA.jar"), HashVerifier.sha256Hex(modAV2Bytes)));
            assertFalse(Files.exists(modsDir.resolve("modB.jar")));
            assertTrue(Files.exists(personalMod), "El mod personal del jugador debe permanecer intacto en modo MIRROR");
        } finally {
            server.stop(0);
        }
    }

    @Test
    void testStagedUpdatesAndBackupRestore(@TempDir Path tmp) throws Exception {
        Path instanceDir = tmp.resolve("inst");
        Path modsDir = instanceDir.resolve("mods");
        Files.createDirectories(modsDir);
        Path target = modsDir.resolve("loaded.jar");
        byte[] oldBytes = createValidJarBytes("old.txt", "old");
        Files.write(target, oldBytes);

        BackupManager bm = new BackupManager(instanceDir);
        Path bak = bm.createBackup(instanceDir, "pre-sync");
        Files.writeString(target, "broken");
        bm.restoreBackup(bak, instanceDir);
        assertArrayEquals(oldBytes, Files.readAllBytes(target));

        // Staged pending update
        Path pendingMods = instanceDir.resolve(".automodsync").resolve("pending").resolve("mods");
        Files.createDirectories(pendingMods);
        byte[] newBytes = createValidJarBytes("new.txt", "new");
        Files.write(pendingMods.resolve("loaded.jar"), newBytes);

        int applied = SyncEngine.applyPendingUpdates(instanceDir);
        assertEquals(1, applied);
        assertArrayEquals(newBytes, Files.readAllBytes(target));
    }

    @Test
    void testLauncherAndInstanceDetection(@TempDir Path tmp) throws Exception {
        // Prism
        Path prismDir = tmp.resolve("PrismLauncher");
        Path pInst = prismDir.resolve("instances").resolve("MiPack");
        Files.createDirectories(pInst.resolve(".minecraft").resolve("mods"));
        Files.writeString(pInst.resolve("instance.cfg"), "name=Pack Prism\n");
        Files.writeString(pInst.resolve("mmc-pack.json"), """
                {"components":[{"uid":"net.minecraft","version":"1.20.4"},{"uid":"net.fabricmc.fabric-loader","version":"0.16.10"}]}
                """);
        var prismList = new PrismLauncherAdapter().detectInstances(prismDir);
        assertEquals(1, prismList.size());
        assertEquals("fabric", prismList.get(0).loader());
        assertEquals("1.20.4", prismList.get(0).minecraftVersion());

        // Modrinth
        Path modrinthDir = tmp.resolve("ModrinthApp");
        Path mInst = modrinthDir.resolve("profiles").resolve("TestPack");
        Files.createDirectories(mInst);
        Files.writeString(mInst.resolve("profile.json"), """
                {"name":"Modrinth Pack","game_version":"1.21.1","loader":"neoforge","loader_version":"21.1.72"}
                """);
        var modrinthList = new ModrinthAppAdapter().detectInstances(modrinthDir);
        assertEquals(1, modrinthList.size());
        assertEquals("neoforge", modrinthList.get(0).loader());

        // Official
        Path officialDir = tmp.resolve(".minecraft");
        Files.createDirectories(officialDir);
        Files.writeString(officialDir.resolve("launcher_profiles.json"), """
                {"profiles":{"p1":{"name":"Fabric 1.21","lastVersionId":"fabric-loader-0.16.10-1.21.1"}}}
                """);
        var officialList = new OfficialLauncherAdapter().detectInstances(officialDir);
        assertEquals(1, officialList.size());
        assertEquals("fabric", officialList.get(0).loader());

        // Custom manual directory
        InstanceInfo custom = new LauncherDetector().fromCustomDirectory(tmp.resolve("CustomMC"), "1.20.4", "forge", "49.0.30");
        assertEquals("custom", custom.launcherId());
        assertEquals("forge", custom.loader());
    }

    @Test
    void testServerProtocolAndHybridPlatformDetection() {
        var mohist = ServerPlatformDetector.detect("Mohist 1.20.1");
        assertEquals("Mohist", mohist.platformName());
        assertTrue(mohist.hybrid());
        assertEquals("forge", mohist.integratedLoader());

        var banner = ServerPlatformDetector.detect("Banner 1.20.1");
        assertEquals("Banner", banner.platformName());
        assertEquals("fabric", banner.integratedLoader());

        ServerModpackConfig cfg = new ServerModpackConfig();
        cfg.packId = "pajaland";
        cfg.requiredPackVersion = "1.2.0";
        cfg.manifestUrl = "https://raw.githubusercontent.com/TRYN28/automodsync-modpack/main/manifest.json";
        ServerHandshakeService svc = new ServerHandshakeService(mohist, "1.20.1", "47.2.0", cfg);

        SyncProtocol.Packet hello = new SyncProtocol.Packet();
        hello.type = SyncProtocol.MessageType.HELLO;
        byte[] reply = svc.handleIncoming(SyncProtocol.encode(hello));
        SyncProtocol.Packet decoded = SyncProtocol.decode(reply);
        assertEquals(SyncProtocol.MessageType.REQUIREMENTS, decoded.type);
        assertEquals("Mohist", decoded.platform);
        assertEquals("pajaland", decoded.packId);
    }

    @Test
    void testPreConnectCoordinatorAndAdminCLI(@TempDir Path tmp) throws Exception {
        Path keysDir = tmp.resolve("keys");
        AutoModSyncAdminCLI.generateKeys(keysDir);

        Path filesDir = tmp.resolve("pack-files");
        Files.createDirectories(filesDir);
        byte[] jarBytes = createValidJarBytes("hello.txt", "hello-world");
        Files.write(filesDir.resolve("example-mod.jar"), jarBytes);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/releases/example-mod.jar", ex -> sendBytesWithRange(ex, jarBytes));
        Path manifestFile = tmp.resolve("manifest.json");
        String baseHttpsLike = "https://github.com/TRYN28/automodsync-modpack/releases/download/v1";
        AutoModSyncAdminCLI.buildManifest(filesDir, "demo", "Demo Pack", "1.0.0", "1.21.1", "fabric",
                baseHttpsLike, manifestFile, keysDir.resolve("private.key"));
        AutoModSyncAdminCLI.validateManifest(manifestFile, keysDir.resolve("public.key"));

        // Probar PreConnectCoordinator con proveedor local de prueba
        String localBase = "http://127.0.0.1:" + server.getAddress().getPort();
        ModManifest localManifest = ManifestParser.parse(Files.readString(manifestFile));
        localManifest.getFiles().get(0).setDownloadUrl(localBase + "/releases/example-mod.jar");
        KeyPair kp = ManifestSigner.generateKeyPair();
        ManifestSigner.signWithPublicKey(localManifest, kp);
        server.createContext("/manifest.json", ex -> sendBytesWithRange(ex, ManifestParser.toJson(localManifest).getBytes(StandardCharsets.UTF_8)));
        server.start();

        try {
            ServerAssociationStore store = new ServerAssociationStore(tmp.resolve("cfg"));
            ServerAssociationStore.ServerBinding binding = new ServerAssociationStore.ServerBinding();
            binding.serverAddress = "play.pajaland.com";
            binding.manifestUrl = localBase + "/manifest.json";
            binding.trustedPublicKey = ManifestSigner.encodePublicKey(kp.getPublic());
            binding.consentGranted = true;
            store.put(binding);

            InstanceInfo inst = new InstanceInfo("fabric", "Fabric", "Demo", tmp.resolve("mc"), tmp.resolve("mc/mods"), "1.21.1", "fabric", "0.16.10");
            PreConnectCoordinator coord = new PreConnectCoordinator(
                    new SyncEngine("1.0.0", TEST_HTTP_POLICY, new ConcurrentDownloader(TEST_HTTP_POLICY, 2, 2, 0)),
                    store
            );
            StorageProvider mockProvider = new StorageProvider() {
                @Override public String providerId() { return "test"; }
                @Override public ModManifest fetchManifest(Channel channel) { return localManifest; }
                @Override public ModManifest fetchManifestFromUrl(String url) { return localManifest; }
                @Override public List<ReleaseInfo> listReleases() { return List.of(); }
            };

            SyncResult res = coord.synchronizeBeforeConnect("play.pajaland.com", inst, mockProvider, false, null, new AtomicBoolean(false), null);
            assertTrue(res.isSuccess());
            assertEquals(1, res.getDownloadedCount());
            assertTrue(Files.exists(inst.modsDir().resolve("example-mod.jar")));
        } finally {
            server.stop(0);
        }
    }

    private static ModManifest createBaseManifest(String version) {
        ModManifest m = new ModManifest();
        m.setSchemaVersion(ModManifest.CURRENT_SCHEMA_VERSION);
        m.setPackId("test-pack");
        m.setPackName("Test Pack");
        m.setPackVersion(version);
        m.setMinecraftVersion("1.21.1");
        m.setLoader("fabric");
        m.setMinimumAutoModSyncVersion("1.0.0");
        return m;
    }

    private static ManifestFileEntry fileEntry(String id, String name, String url, byte[] data, FileSide side) {
        ManifestFileEntry e = new ManifestFileEntry();
        e.setId(id);
        e.setFileName(name);
        e.setDownloadUrl(url);
        e.setSha256(HashVerifier.sha256Hex(data));
        e.setSize(data.length);
        e.setDestination("mods");
        e.setSide(side);
        return e;
    }

    private static byte[] createValidJarBytes(String entryName, String content) throws IOException {
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(baos)) {
            zos.putNextEntry(new ZipEntry(entryName));
            zos.write(content.getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }
        return baos.toByteArray();
    }

    private static void sendBytesWithRange(com.sun.net.httpserver.HttpExchange ex, byte[] bytes) throws IOException {
        ex.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
