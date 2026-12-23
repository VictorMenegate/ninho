#!/usr/bin/env bash
# Folha de contato: cada objeto sobre claro, azul e roxo.   folha.sh <pasta das imagens> <saida.png> [lado] [colunas] [nome ...]
set -euo pipefail
pasta=$1 saida=$2 lado=${3:-160} colunas=${4:-8}
shift $(($# < 4 ? $# : 4))
arquivos=()
if [ $# -gt 0 ]; then for n in "$@"; do arquivos+=("$pasta"/*"$n".*); done; else arquivos=("$pasta"/*.*); fi
partes=()
for cor in '#FFF8EC' '#2F6BFF' '#8748F5'; do
  parte=$(mktemp --suffix=.png)
  magick montage -background "$cor" -geometry "${lado}x${lado}+4+4" -tile "${colunas}x" "${arquivos[@]}" "$parte"
  partes+=("$parte")
done
magick "${partes[@]}" -append "$saida"
rm -f "${partes[@]}"
