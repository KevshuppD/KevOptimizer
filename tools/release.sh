#!/usr/bin/env bash
# Crea y sube el tag de la versión actual; GitHub Actions compila, firma y publica la release.
# Uso: tools/release.sh   (antes: subir versionName/versionCode, escribir las notas, hacer commit y push)
set -euo pipefail
cd "$(dirname "$0")/.."

version=$(sed -n 's/.*versionName = "\(.*\)".*/\1/p' app/build.gradle.kts)
tag="v$version"
[ -f "changelog/$tag.md" ] || { echo "Faltan las notas: changelog/$tag.md"; exit 1; }
[ -z "$(git status --porcelain)" ] || { echo "Hay cambios sin commit"; exit 1; }
git fetch -q --tags origin main
[ "$(git rev-parse HEAD)" = "$(git rev-parse origin/main)" ] || { echo "Falta hacer push a main"; exit 1; }
! git rev-parse -q --verify "refs/tags/$tag" >/dev/null || { echo "El tag $tag ya existe: sube la versión"; exit 1; }

git tag "$tag"
git push origin "$tag"
echo "Publicando $tag: sigue el progreso con 'gh run watch'"
