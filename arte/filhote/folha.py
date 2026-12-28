"""Folha de contato de poses, para conferir as articulações: python3 folha.py saida.png."""
import subprocess
import sys
import tempfile

import costas
import deitado
import frente
import perfil
import vindo
from cabeca import OLHARES
from ver import png


def olhos(qual):
    return {f"{n}_{l}": {"alfa": 1 if n == qual else 0} for n in OLHARES for l in "ed"}


FECHADA = {"queixo": {"y": -34, "sy": .55}, "lingua": {"alfa": 0}}
poses = [
    (frente, {}),
    (frente, {"cabeca": {"graus": 12, "y": 24}, "queixo": {"alfa": 0}, "palpebra_e": {"sy": .5, "graus": -16}, "palpebra_d": {"sy": .5, "graus": 16}, "testa_e": {"graus": -18, "y": -4}, "testa_d": {"graus": 18, "y": -4}, "orelha_e": {"graus": -10}, "orelha_d": {"graus": 12}}),
    (frente, {"braco_e": {"alfa": 0}, "patinha_e": {"alfa": 1}, "cabeca": {"graus": 5}}),
    (perfil, {}),
    (perfil, {"frente": {"graus": -58}, "frente_canela": {"graus": 20}, "frente_longe": {"graus": -40}, "tras": {"graus": 48}, "tras_canela": {"graus": 26}, "tras_longe": {"graus": 34}, "tronco": {"y": -34, "graus": -4}, "rabo": {"graus": -14}, "orelha_e": {"graus": 26}, "orelha_d": {"graus": 20}}),
    (deitado, {}),
    (deitado, {**olhos("fechado"), **FECHADA, "cabeca": {"y": 30, "graus": -4}}),
    (costas, {}),
    (costas, {"tudo": {"y": -30}, "sola_e": {"alfa": 1, "y": -70}, "perna_e": {"alfa": 0}, "orelha_e": {"graus": 34}, "orelha_d": {"graus": -30}, "rabo": {"graus": -88}}),
    (vindo, {}),
    (vindo, {"tudo": {"y": -30}, "braco_e": {"sy": .62, "graus": 8}, "tras_e": {"y": -50}, "orelha_e": {"graus": 34}, "orelha_d": {"graus": -30}, "rabo": {"graus": 50}}),
]
if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as pasta:
        quadros = [f"{pasta}/{i}.png" for i in range(len(poses))]
        for quadro, (m, p) in zip(quadros, poses):
            png(m.desenho, p, quadro, 520)
        subprocess.run(["magick", "montage", *quadros, "-tile", "4x", "-geometry", "+4+4", sys.argv[1]], check=True)
