# AutoModSync

Sistema universal de distribución, instalación, actualización y sincronización automática de mods para Minecraft Java Edition.

## Módulos del Proyecto

- **`common`**: Núcleo independiente (`ModManifest`, `ManifestValidator`, `HashVerifier` SHA-256, `ManifestSigner` Ed25519, `SecurityPolicy`, `StorageProvider`, `GitHubRepositoryProvider`, `ConcurrentDownloader`, `SyncEngine` con modo `MIRROR` y `OwnershipRegistry`, `SyncProtocol`).
- **`client`**: Detección de instancias y launchers (`Official`, `Prism`, `MultiMC`, `Modrinth`, `CurseForge`, `ATLauncher`, `GDLauncher`, `FLauncher`, directorio personalizado), `BackupManager`, `PreConnectCoordinator`, `SelfUpdater`, e interfaz gráfica Swing con iconos vectoriales (`AutoModSyncFrame`).
- **`loaders:loader-fabric`**: Integración real para Fabric Loader (`PreLaunchEntrypoint` + `ClientModInitializer`).
- **`loaders:loader-quilt`**: Integración real para Quilt Loader (`PreLaunchEntrypoint` + `init`).
- **`server:server-common` y `server:server-bukkit`**: Integración opcional para servidores Paper/Spigot e híbridos (`Mohist`, `Magma`, `Arclight`, `Banner`) mediante canal `automodsync:sync`.
- **`administration`**: Herramienta CLI (`AutoModSyncAdminCLI`) para generación de claves Ed25519, cálculo automático de SHA-256, generación y validación de `manifest.json`.
- **`tests`**: Suite automatizada JUnit 5.

## Compilación y Pruebas

```bash
./gradlew build test
```
