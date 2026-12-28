"""Grava os sete desenhos no app: python3 publicar.py [pasta]."""
import json
import pathlib
import sys

import barriga
import costas
import deitado
import frente
import perfil
import rastro
import vindo

pasta = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).parents[2] / "app/src/main/assets/filhote"
pasta.mkdir(parents=True, exist_ok=True)
for modulo in (frente, perfil, deitado, costas, vindo, rastro, barriga):
    nome = modulo.__name__
    texto = json.dumps(modulo.desenho, separators=(",", ":"), ensure_ascii=False)
    (pasta / f"{nome}.json").write_text(texto)
    print(nome, len(modulo.desenho["formas"]), "formas", len(texto) // 1024, "KB")
