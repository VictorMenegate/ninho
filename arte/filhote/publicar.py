"""Grava os três desenhos no app: python3 publicar.py [pasta]."""
import json
import pathlib
import sys

import deitado
import frente
import perfil

pasta = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).parents[2] / "app/src/main/assets/filhote"
pasta.mkdir(parents=True, exist_ok=True)
for nome, modulo in (("frente", frente), ("perfil", perfil), ("deitado", deitado)):
    texto = json.dumps(modulo.desenho, separators=(",", ":"), ensure_ascii=False)
    (pasta / f"{nome}.json").write_text(texto)
    print(nome, len(modulo.desenho["formas"]), "formas", len(texto) // 1024, "KB")
