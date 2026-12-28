"""As caras de humor e o ícone do app, tirados da mesma cabeça: python3 rostos.py [pasta de recursos]."""
import pathlib
import subprocess
import sys

from cabeca import MEIO, Desenho, cabeca
from folha import FECHADA, olhos
from tracado import caminho, elipse, suave
from ver import svg

SERIA = {"queixo": {"alfa": 0}, "sorriso": {"alfa": 0}, "boca_triste": {"alfa": 1}}
CARAS = {
    "apaixonado": {**olhos("coracao"), "queixo": {"sy": 1.05}},
    "feliz": {**olhos("contente")},
    "tranquilo": {**FECHADA, "pupila_e": {"y": 1}},
    "cansado": {"queixo": {"alfa": 0}, "palpebra_e": {"sy": .95, "graus": -7}, "palpebra_d": {"sy": .95, "graus": 7}, "testa_e": {"y": 3, "graus": -10}, "testa_d": {"y": 3, "graus": 10}, "cabeca": {"graus": 7}, "orelha_e": {"graus": -6}, "orelha_d": {"graus": 6}, "sono": {"alfa": 1}},
    "triste": {**SERIA, "palpebra_e": {"sy": .42, "graus": -20}, "palpebra_d": {"sy": .42, "graus": 20}, "testa_e": {"graus": -24, "y": -5}, "testa_d": {"graus": 24, "y": -5},
               "pupila_e": {"y": 4}, "pupila_d": {"y": 4}, "orelha_e": {"graus": -8}, "orelha_d": {"graus": 8}, "lagrima": {"alfa": 1}},
    "bravo": {**SERIA, "palpebra_e": {"sy": .5, "graus": 20, "y": 2}, "palpebra_d": {"sy": .5, "graus": -20, "y": 2}, "testa_e": {"graus": 30, "y": 8, "x": 5}, "testa_d": {"graus": -30, "y": 8, "x": -5},
              "orelha_e": {"graus": 12}, "orelha_d": {"graus": -12}},
}


def so_cabeca():
    d = Desenho()
    d.osso("tudo", (330, 200))
    cabeca(d, "tudo", [0, 0, -4, MEIO, 200, 1], de_frente=True)
    d.osso("lagrima", (300, 206), "rosto")
    d.f("lagrima", "M288,196C300,214 302,226 288,230C274,226 276,214 288,196Z", "#6FB6FF")
    d.f("lagrima", elipse(284, 218, 3, 5), "#FFFFFF", alfa=.8)
    d.osso("sono", (520, 60), "tudo")
    for x, y, k in ((484, 42, 1), (520, 2, .7)):
        d.f("sono", caminho(suave([(x, y), (x + 34 * k, y)], False), False) + f"L{x},{y + 38 * k}L{x + 36 * k},{y + 38 * k}", "#5B8CFF", traco=10 * k)
    pronto = d.pronto(lagrima={"alfa": 0}, sono={"alfa": 0})
    pronto["quadro"] = [MEIO - 248, -48, 496]
    return pronto


def gravar(desenho, pose, saida, lado):
    texto = svg(desenho, pose, lado * 2, "none")
    subprocess.run(["magick", "-background", "none", "svg:-", "-resize", f"{lado}x{lado}", "-quality", "90", str(saida)], input=texto.encode(), check=True)


if __name__ == "__main__":
    pasta = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).parents[2] / "app/src/main/res/drawable-nodpi"
    rosto = so_cabeca()
    for nome, pose in CARAS.items():
        gravar(rosto, pose, pasta / f"humor_{nome}.webp", 320)
    # A área segura do ícone adaptável é o círculo central de 66 dos 108 pontos.
    rosto["quadro"] = [MEIO - 350, 204 - 350, 700]
    gravar(rosto, {}, pasta / "icone_frente.webp", 432)
