#!/usr/bin/env bash
# Compila la release, comprueba la firma y la publica en GitHub con las notas de changelog/vX.Y.Z.md.
# Uso: tools/release.sh   (antes: subir versionName/versionCode, escribir las notas, hacer commit y push)
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
tag="v$version"
notes="changelog/$tag.md"
[ -f "$notes" ] || { echo "Faltan las notas: $notes"; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "Hay cambios sin commit"; exit 1; }
git fetch -q origin main
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || { echo "Falta hacer push a main"; exit 1; }

./gradlew :app:assembleRelease
apk="app/build/outputs/apk/release/app-release.apk"
sdk=$(sed -n 's/^sdk.dir=//p' local.properties)
signer=$("$(ls -d "$sdk"/build-tools/* | sort -V | tail -1)/apksigner" verify --print-certs "$apk")
# Una release firmada con la clave debug no se podría actualizar desde otra compilada en otro equipo
if echo "$signer" | grep -q "CN=Android Debug"; then
    echo "La release quedó firmada con la clave debug: define RELEASE_KEYSTORE_PASSWORD en local.properties"
    exit 1
fi

out="app/build/outputs/apk/release/KevOptimizer-$tag.apk"
cp "$apk" "$out"
gh release create "$tag" "$out" --title "KevOptimizer $version" --notes-file "$notes" --target main
