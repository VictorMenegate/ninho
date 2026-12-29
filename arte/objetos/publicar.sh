#!/usr/bin/env bash
# PNG do render.py vira o webp que o app usa.   publicar.sh <pasta dos png>
set -euo pipefail
destino=$(git rev-parse --show-toplevel)/app/src/main/res/drawable-nodpi
for png in "$1"/*.png; do
  nome=$(basename "$png" .png) pe=
  case $nome in
    arvore | balde | bau | bau_aberto | buraco | casinha | correio_azul | correio_roxo | moita | pedra) lado=480 ;; # Aparecem grandes no jogo.
    abobora | cesta | fogueira | foguetes | pinheiro | rosas | tambor | urso) lado=480 pe=1 ;; # E estas no chão da casa: o pé delas encosta embaixo.
    canteiro | correios | horta | banco | patinhos | piquenique | pescaria | barquinho | sorveteria | trenzinho | fonte | telescopio | balao_ar) lado=480 pe=1 ;; # As do ninho.
    balanco | ponte | moinho | escorregador | arco_flores | carrossel | acampamento | casa_arvore) lado=720 pe=1 ;; # E as grandes dele.
    varal_luzes) lado=960 pe=1 ;; # Este passa da largura da tela.
    *) lado=320 ;;
  esac
  quadro=$(magick identify -format %wx%h "$png")
  magick "$png" ${pe:+-trim +repage -background none -gravity south -extent $quadro} -filter Lanczos -resize ${lado}x$lado -strip -quality 86 -define webp:alpha-quality=100 -define webp:method=6 \
    "$destino/obj_$nome.webp"
done
# O cartão do esconde-esconde: a cara dele saindo de trás da moita.
if [ -e "$1/moita.png" ]; then
  magick -size 640x640 xc:none \( "$destino/humor_feliz.webp" -resize 520x520 \) -geometry +60-6 -composite \
    \( "$1/moita.png" -resize 660x660 \) -geometry -10+122 -composite -trim +repage -resize 282x282 -background none -gravity center -extent 320x320 \
    -strip -quality 88 -define webp:alpha-quality=100 -define webp:method=6 "$destino/obj_esconde.webp"
fi
