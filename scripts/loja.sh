#!/usr/bin/env bash
# Gera o pacote da Play Store (.aab), com a mesma chave e a mesma numeração dos releases do GitHub.
#   scripts/loja.sh
# Precisa do keystore.properties e do google-services.json. O envio é à mão, pelo Play Console.
set -euo pipefail
cd "$(dirname "$0")/.."
[ -e keystore.properties ] && [ -e app/google-services.json ] || { echo "Falta o keystore.properties ou o google-services.json" >&2; exit 1; }
[ -z "$(git status --porcelain --untracked-files=no)" ] || { echo "Há mudança sem commit: o número da versão sai dos commits" >&2; exit 1; }

./gradlew :app:bundlePlay
# O que a loja recusa não pode voltar por engano, nem dentro de uma biblioteca.
manifesto=app/build/intermediates/merged_manifest/play/processPlayMainManifest/AndroidManifest.xml
[ -e "$manifesto" ] || { echo "Não achei o manifesto da versão da loja em $manifesto" >&2; exit 1; }
if grep -E 'REQUEST_IGNORE_BATTERY_OPTIMIZATIONS|REQUEST_INSTALL_PACKAGES|UPDATE_PACKAGES_WITHOUT_USER_ACTION' "$manifesto" >&2; then
  echo "A loja não aceita estas permissões" >&2
  exit 1
fi
echo "Pronto: app/build/outputs/bundle/play/app-play.aab (1.$(git rev-list --count HEAD))"
