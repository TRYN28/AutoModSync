# Guía de Administración — AutoModSync

## 1. Generar par de claves Ed25519
```bash
./gradlew :administration:run --args="keygen ./keys"
```

## 2. Generar y firmar `manifest.json`
```bash
./gradlew :administration:run --args="build-manifest ./pack-files my-pack 1.0.0 1.21.1 fabric https://github.com/TRYN28/automodsync-modpack/releases/download/v1.0.0 ./manifest.json ./keys/private.key"
```

## 3. Validar manifiesto antes de publicar
```bash
./gradlew :administration:run --args="validate ./manifest.json ./keys/public.key"
```
