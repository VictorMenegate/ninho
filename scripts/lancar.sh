#!/usr/bin/env bash
# Publica a versão de agora num release do GitHub. Quem já tem o app a recebe sozinho; quem não tem baixa o APK por lá.
#   scripts/lancar.sh [notas.md]
# Precisa do `gh` com acesso ao repositório e, em keystore.properties, de
# `versoes=https://github.com/<dono>/<repositorio>/releases/latest/download`.
# O servidor e as regras vão antes: a versão nova do app pode depender deles.
set -euo pipefail
cd "$(dirname "$0")/.."
grep -q '^versoes=https' keystore.properties && [ -e app/google-services.json ] || { echo "Falta versoes= no keystore.properties ou o google-services.json" >&2; exit 1; }
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Há mudança sem commit: o número da versão sai dos commits" >&2; exit 1; }
[ "$(git rev-parse HEAD)" = "$(git rev-parse '@{upstream}')" ] || { echo "Mande os commits primeiro: o release marca o que está no GitHub" >&2; exit 1; }

./gradlew :app:assembleRelease
codigo=$(git rev-list --count HEAD)
pasta=$(mktemp -d)
trap 'rm -r "$pasta"' EXIT
cp app/build/outputs/apk/release/app-release.apk "$pasta/ninho-$codigo.apk"
printf '{"codigo": %d, "nome": "1.%d", "arquivo": "ninho-%d.apk"}\n' "$codigo" "$codigo" "$codigo" > "$pasta/versao.json"
notas=(--generate-notes)
[ $# -eq 0 ] || notas=(--notes-file "$1")
gh release create "v1.$codigo" "$pasta/ninho-$codigo.apk" "$pasta/versao.json" --target "$(git rev-parse HEAD)" --title "Ninho 1.$codigo" "${notas[@]}"
