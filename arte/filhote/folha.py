"""Folha de contato de poses, para conferir as articulações: python3 folha.py saida.png."""
import subprocess
import sys
import tempfile

import deitado
import frente
import perfil
from cabeca import OLHARES
from ver import png


def olhos(qual):
    return {f"{n}_{l}": {"alfa": 1 if n == qual else 0} for n in OLHARES for l in "ed"}


FECHADA = {"queixo": {"y": -34, "sy": .55}, "lingua": {"alfa": 0}}
TRISTE = {"queixo": {"y": -40, "sy": .5, "alfa": 0}}
poses = [
    (frente, {}),
    (frente, {"cabeca": {"graus": 12, "y": 24}, "queixo": {"alfa": 0}, "palpebra_e": {"sy": .5, "graus": -16}, "palpebra_d": {"sy": .5, "graus": 16}, "testa_e": {"graus": -18, "y": -4}, "testa_d": {"graus": 18, "y": -4}, "orelha_e": {"graus": -10}, "orelha_d": {"graus": 12}}),
    (frente, {"braco_e": {"alfa": 0}, "patinha": {"alfa": 1}, "cabeca": {"graus": 5}}),
    (perfil, {}),
    (perfil, {"frente": {"graus": -58}, "frente_canela": {"graus": 20}, "frente_longe": {"graus": -40}, "tras": {"graus": 48}, "tras_canela": {"graus": 26}, "tras_longe": {"graus": 34}, "tronco": {"y": -34, "graus": -4}, "rabo": {"graus": -14}, "orelha_e": {"graus": 26}, "orelha_d": {"graus": 20}}),
    (deitado, {}),
    (deitado, {**olhos("fechado"), **FECHADA, "cabeca": {"y": 30, "graus": -4}}),
]
if __name__ == "__main__":
    with tempfile.TemporaryDirectory() as pasta:
        fotos = [f"{pasta}/p{i}.png" for i in range(len(poses))]
        for (m, p), foto in zip(poses, fotos):
            png(m.desenho, p, foto, 520)
        subprocess.run(["magick", "montage", *fotos, "-tile", "4x", "-geometry", "+4+4", sys.argv[1]], check=True)
