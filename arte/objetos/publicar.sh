#!/usr/bin/env bash
# PNG de 640 vira o webp de 320 que o app usa.   publicar.sh <pasta dos png>
set -euo pipefail
destino=$(git rev-parse --show-toplevel)/app/src/main/res/drawable-nodpi
for png in "$1"/*.png; do
  magick "$png" -filter Lanczos -resize 320x320 -strip -quality 86 -define webp:alpha-quality=100 -define webp:method=6 \
    "$destino/obj_$(basename "$png" .png).webp"
done
