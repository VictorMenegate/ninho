#!/usr/bin/env bash
# PNG do render.py vira o webp que o app usa.   publicar.sh <pasta dos png>
set -euo pipefail
shopt -s nullglob
destino=$(git rev-parse --show-toplevel)/app/src/main/res/drawable-nodpi
for png in "$1"/{cenario,passeio}_*.png; do
  nome=$(basename "$png" .png)
  case $nome in
    cenario_* | passeio_ceu) corte=1080x2160 ;;
    passeio_longe | passeio_perto) corte=2160x700 ;;
    passeio_chao) corte=2160x640 ;;
  esac
  # A grama de baixo some aos poucos, para se misturar com a do chão.
  if [ $nome = passeio_perto ]; then
    magick "$png" -gravity center -crop $corte+0+0 +repage \( +clone -alpha extract \( -size 2160x660 xc:white -size 2160x40 gradient:white-black -append \) \
      -compose Multiply -composite \) -compose CopyAlpha -composite "$1/_$nome.png"
  else
    magick "$png" -gravity center -crop $corte+0+0 +repage "$1/_$nome.png"
  fi
  magick "$1/_$nome.png" -strip -quality 84 -define webp:alpha-quality=95 -define webp:method=6 "$destino/$nome.webp"
  rm "$1/_$nome.png"
done
