"""blender -b -P render.py -- <pasta> [--lado 640] [--amostras 48] [nome ...]   (sem nome: todos)"""
import argparse
import os
import sys
import time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import palco  # noqa: E402
import comidas  # noqa: E402
import cuidados  # noqa: E402
import datas  # noqa: E402
import guarda_roupa  # noqa: E402
import icones  # noqa: E402
import jardim  # noqa: E402
import jogos  # noqa: E402
import ninho_jardim  # noqa: E402
import ninho_lago  # noqa: E402
import ninho_noite  # noqa: E402
import ninho_praca  # noqa: E402
import planos  # noqa: E402
import roupas  # noqa: E402

TODOS = icones.OBJETOS | cuidados.OBJETOS | comidas.OBJETOS | roupas.OBJETOS | jardim.OBJETOS | jogos.OBJETOS | datas.OBJETOS | planos.OBJETOS
TODOS |= guarda_roupa.OBJETOS | ninho_jardim.OBJETOS | ninho_lago.OBJETOS | ninho_praca.OBJETOS | ninho_noite.OBJETOS
DE_FRENTE = set(roupas.OBJETOS) | set(guarda_roupa.OBJETOS) | {"moldura", "copo", "bolha", "mascara", "pipa", "pao", "pizza"} | {f"bandeirinha_{cor}" for cor in ("azul", "mel", "coral")}
NO_CHAO = {"buraco", "xis", "livro"}

a = argparse.ArgumentParser()
a.add_argument("pasta")
a.add_argument("nomes", nargs="*")
a.add_argument("--lado", type=int, default=640)
a.add_argument("--amostras", type=int, default=48)
a = a.parse_args(sys.argv[sys.argv.index("--") + 1:])

for nome in a.nomes or TODOS:
    inicio = time.time()
    palco.limpar()
    palco.fotografar(TODOS[nome](), palco.FRENTE if nome in DE_FRENTE else palco.DO_ALTO if nome in NO_CHAO else palco.TRES_QUARTOS,
                     os.path.join(a.pasta, f"{nome}.png"), a.lado, a.amostras)
    print(f"{nome} {time.time() - inicio:.1f}s")
