#!/usr/bin/env bash
# Publica a versão de agora: quem já tem o app a recebe sozinho, e quem não tem instala pelo endereço que sai no fim.
#   scripts/lancar.sh <id-do-projeto>
# Precisa de google-services.json e de keystore.properties com `versoes=https://<id-do-projeto>.web.app/<pasta>`. A pasta é um nome
# difícil de adivinhar: quem tiver o endereço baixa o app.
set -euo pipefail
cd "$(dirname "$0")/.."
projeto=${1:?uso: scripts/lancar.sh <id-do-projeto>}
endereco=$(sed -n 's/^versoes=//p' keystore.properties)
[ -n "$endereco" ] && [ -e app/google-services.json ] || { echo "Falta versoes= no keystore.properties ou o google-services.json" >&2; exit 1; }
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Há mudança sem commit: o número da versão sai dos commits" >&2; exit 1; }

./gradlew :app:assembleRelease
codigo=$(git rev-list --count HEAD)
pasta=versoes/${endereco##*/}
rm -rf versoes && mkdir -p "$pasta"
cp app/build/outputs/apk/release/app-release.apk "$pasta/ninho-$codigo.apk"
printf '{"codigo": %d, "nome": "1.%d", "arquivo": "ninho-%d.apk"}\n' "$codigo" "$codigo" "$codigo" > "$pasta/versao.json"
functions/node_modules/.bin/firebase deploy --only hosting --project "$projeto"
echo "$endereco/ninho-$codigo.apk"
