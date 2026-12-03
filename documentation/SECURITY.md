# Seguridad e Integridad — AutoModSync

1. **HTTPS Obligatorio**: `SecurityPolicy` rechaza URLs HTTP planas y hosts no autorizados.
2. **Firmas Digitales Ed25519**: `ManifestSigner` firma el payload canónico del manifiesto (`ManifestParser.canonicalSigningPayload`) y verifica con la clave pública de confianza antes de descargar.
3. **SHA-256 + Zip-Slip**: `ConcurrentDownloader` verifica el hash SHA-256 de cada descarga y valida todas las entradas ZIP/JAR contra traversal (`..`).
4. **Path Traversal y Symlinks**: `SecurityPolicy.resolveSafeTarget` bloquea rutas relativas peligrosas y enlaces simbólicos.
5. **Protección de Mods Personales**: `OwnershipRegistry` registra únicamente los archivos instalados por AutoModSync; el modo `MIRROR` nunca elimina mods externos del jugador.
6. **Consentimiento y Transacciones**: Primera conexión requiere autorización explícita; `SyncEngine` realiza respaldos y rollback automático ante fallos.
