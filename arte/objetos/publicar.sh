#!/usr/bin/env bash
# PNG de 640 vira o webp de 320 que o app usa.   publicar.sh <pasta dos png> [lado]
# Os do jardim aparecem grandes e saem com lado 480.
set -euo pipefail
destino=$(git rev-parse --show-toplevel)/app/src/main/res/drawable-nodpi
lado=${2:-320}
for png in "$1"/*.png; do
  magick "$png" -filter Lanczos -resize ${lado}x$lado -strip -quality 86 -define webp:alpha-quality=100 -define webp:method=6 \
    "$destino/obj_$(basename "$png" .png).webp"
done
# O cartão do esconde-esconde: a cara dele saindo de trás da moita.
if [ -e "$1/moita.png" ]; then
  magick -size 640x640 xc:none \( "$destino/humor_feliz.webp" -resize 520x520 \) -geometry +60-6 -composite \
    \( "$1/moita.png" -resize 660x660 \) -geometry -10+122 -composite -trim +repage -resize 282x282 -background none -gravity center -extent 320x320 \
    -strip -quality 88 -define webp:alpha-quality=100 -define webp:method=6 "$destino/obj_esconde.webp"
fi
