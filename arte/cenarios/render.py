"""blender -b -P render.py -- <pasta> [--parte 1.0] [--amostras 48] [nome ...]   (sem nome: todos)"""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dentro  # noqa: E402
import espaco  # noqa: E402
import estacoes  # noqa: E402
import festa  # noqa: E402
import fora  # noqa: E402
import ninho  # noqa: E402
import palco  # noqa: E402
import passeio  # noqa: E402

CENAS = {f.__name__: f for f in (dentro.sala, fora.quintal, fora.jardim, fora.praia, fora.neve, fora.estrelas,
                                estacoes.cerejeiras, estacoes.outono, festa.parque, espaco.lua, festa.arraial, dentro.quarto,
                                ninho.ninho_lago, ninho.ninho_praca, ninho.ninho_noite)}
# nome: (função, largura, altura, tem fundo transparente)
CAMADAS = {"ceu": (passeio.ceu_do_passeio, 1080, 2160, False), "longe": (passeio.longe, 2160, 700, True),
           "perto": (passeio.perto, 2160, 700, True), "chao": (passeio.chao, 2160, 640, False)}
# O brilho que o motor calcula na tela muda perto da beira, então cada camada sai com esta sobra para cortar.
SOBRA = 1.08

a = argparse.ArgumentParser()
a.add_argument("pasta")
a.add_argument("nomes", nargs="*")
a.add_argument("--parte", type=float, default=1)
a.add_argument("--amostras", type=int, default=48)
a = a.parse_args(sys.argv[sys.argv.index("--") + 1:])

for nome in a.nomes or [*CENAS, *CAMADAS]:
    inicio = time.time()
    palco.limpar()
    if nome in CENAS:
        CENAS[nome]()
        arquivo, largura, altura, transparente = f"cenario_{nome}", 1080, 2160, False
    else:
        monta, largura, altura, transparente = CAMADAS[nome]
        monta(SOBRA)
        arquivo, largura = f"passeio_{nome}", largura * SOBRA
    montou = time.time() - inicio
    palco.fotografar(os.path.join(a.pasta, arquivo + ".png"), round(largura * a.parte), round(altura * a.parte), a.amostras, transparente)
    print(f"{nome} {montou:.1f}s + {time.time() - inicio - montou:.1f}s")
