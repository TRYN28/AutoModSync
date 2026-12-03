# Matriz de Compatibilidad Verificada — AutoModSync 1.0.0

## Mod Loaders
| Loader | Estado | Módulo | API / Entrypoint Verificado | Notas |
|---|---|---|---|---|
| **Fabric** | Compilado y verificado | `loaders:loader-fabric` | `net.fabricmc:fabric-loader:0.16.10` (`PreLaunchEntrypoint`, `ClientModInitializer`) | Aplica actualizaciones pendientes en `preLaunch` |
| **Quilt** | Compilado y verificado | `loaders:loader-quilt` | `org.quiltmc:quilt-loader:0.27.1` (`PreLaunchEntrypoint(ModContainer)`) | Aplica actualizaciones pendientes en `pre_launch` |
| **Forge / NeoForge** | Pendiente de toolchain MDK/NeoGradle | — | Detectado en `LauncherDetector` y `ServerPlatformDetector` | Requiere plugin Gradle dedicado (`ForgeGradle`/`ModDevGradle`) para compilación de mod nativo; no se incluyen módulos ficticios |
| **Legacy Fabric / Ornithe / Babric / LiteLoader / Rift** | Evaluados | — | — | Versiones antiguas/descontinuadas; soportadas vía cliente standalone / selección manual de instancia |

## Launchers Soportados (`client/launcher`)
- Minecraft Launcher Oficial (`launcher_profiles.json`)
- Prism Launcher (`instance.cfg` + `mmc-pack.json`)
- MultiMC (`instance.cfg` + `mmc-pack.json`)
- Modrinth App (`profiles/*/profile.json`)
- CurseForge App (`Instances/*/minecraftinstance.json`)
- ATLauncher (`instances/*/instance.json`)
- GDLauncher (`instances/*/config.json`)
- FLauncher (`instances/*`)
- Directorio personalizado manual (`CustomDirectory`)

## Servidores e Híbridos (`server:server-common`, `server:server-bukkit`)
- **Paper / Spigot**: Compilado y verificado (`paper-api:1.20.4-R0.1-SNAPSHOT`)
- **Mohist / Magma / Arclight / Banner**: Detección de plataforma híbrida y loader integrado verificada en pruebas unitarias (`ServerPlatformDetector` + `ServerHandshakeService`).
