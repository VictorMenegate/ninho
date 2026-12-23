"""Tintas e a peça que desenha a cabeça, a mesma nos três corpos."""
from tracado import caminho, elipse, forma, mecha, peluda, suave

OURO, LUZ, CREME, CONTRALUZ = "#F3B561", "#FBD48C", "#FFEBC2", "#FFF7E0"
PRETO, BOCA, LINGUA, LINGUA_ESCURA, RISCO = "#2A1A20", "#4A1822", "#F08A86", "#D9646A", "#7A3A22"
OLHARES = ("aberto", "contente", "fechado", "coracao")


def linha(x1, y1, x2, y2, *cores):
    return {"tipo": "linha", "em": [x1, y1, x2, y2], "cores": [[c[0], c[1]] for c in cores]}


def roda(cx, cy, r, *cores):
    return {"tipo": "roda", "em": [cx, cy, r], "cores": [[c[0], c[1]] for c in cores]}


class Desenho:
    """
    Ossos em árvore e formas em ordem de pintura. A `base` de um osso é um deslocamento e um giro fixos,
    aplicados antes da pose: [dx, dy, graus, cx, cy].
    """

    def __init__(self):
        self.ossos, self.formas = [], []

    def osso(self, nome, pivo, pai=None, base=None):
        self.ossos.append({"id": nome, "pivo": list(pivo), **({"pai": pai} if pai else {}), **({"base": base} if base else {})})

    def f(self, osso, d, tinta, **extra):
        self.formas.append({"osso": osso, "d": d, "tinta": tinta, **extra})

    def pronto(self, **repouso):
        nomes = [o["id"] for o in self.ossos]
        escondidos = {f"{n}_{l}": {"alfa": 0} for n in OLHARES[1:] for l in "ed"}
        escondidos |= {n: {"alfa": 0} for n in ("boca_triste", "patinha") if n in nomes}
        escondidos |= {f"palpebra_{l}": {"sy": 0} for l in "ed"}
        return {"quadro": [-70, -68, 800], "ossos": self.ossos, "formas": self.formas, "repouso": {**escondidos, **repouso}}


def cabeca(d, pai, base):
    osso, f = d.osso, d.f
    osso("cabeca", (355, 330), pai, base)
    osso("orelha_e", (255, 118), "cabeca")
    osso("orelha_d", (452, 105), "cabeca")
    osso("queixo", (375, 262), "cabeca")
    osso("lingua", (380, 268), "queixo")
    osso("rosto", (365, 200), "cabeca")
    osso("olho_e", (304, 170), "rosto")
    osso("olho_d", (421, 169), "rosto")
    for nome in OLHARES:
        osso(f"{nome}_e", (304, 170), "olho_e")
        osso(f"{nome}_d", (421, 169), "olho_d")
    osso("pupila_e", (304, 170), "aberto_e")
    osso("pupila_d", (421, 169), "aberto_d")
    osso("testa_e", (304, 140), "rosto")
    osso("testa_d", (421, 140), "rosto")

    osso("palpebra_e", (304, 140), "olho_e")
    osso("palpebra_d", (422, 140), "olho_d")
    osso("sorriso", (386, 250), "rosto")
    osso("boca_triste", (386, 250), "rosto")

    # ---- orelhas ----
    orelha_e = [(276, 88), (240, 96), (206, 120), (176, 148), (146, 174), (118, 204), (132, 232), (150, 258), (164, 286), (184, 310), (208, 318),
                (230, 304), (246, 274), (256, 236), (264, 190), (278, 140)]
    f("orelha_e", peluda(orelha_e, [(1.5, 5, 13, 40, 1.2), (5.2, 11, 13, 34, .9)], 21),
      linha(140, 165, 250, 250, (0, CONTRALUZ), (.2, "#FBD794"), (.5, "#ECA552"), (1, "#D9853C")), id="orelha_e")
    f("orelha_e", peluda([(230, 158), (202, 176), (176, 204), (174, 240), (190, 278), (208, 300), (230, 286), (246, 240), (256, 180), (252, 152)], [(3, 6, 8, 30, .9)], 22),
      linha(200, 150, 215, 305, (0, "#E1924500"), (.5, "#DB8238"), (1, "#CB6F2E")), dentro="orelha_e", alfa=.85)
    for x, y, c, l, g, k in ((244, 112, 110, 13, 132, .1), (256, 126, 118, 12, 120, .06), (206, 240, 60, 9, 92, .1), (188, 226, 54, 8, 96, .1)):
        f("orelha_e", mecha(x, y, c, l, g, k), "#F6C173", dentro="orelha_e", alfa=.75)

    orelha_d = [(428, 84), (464, 86), (494, 110), (520, 146), (538, 182), (543, 218), (534, 244), (520, 270), (514, 296), (504, 314), (488, 306),
                (476, 280), (468, 240), (460, 196), (448, 150)]
    f("orelha_d", peluda(orelha_d, [(1.4, 8.6, 12, 36, 1.1)], 23), linha(545, 160, 455, 220, (0, CONTRALUZ), (.2, "#FBD794"), (.52, "#ECA552"), (1, "#D9853C")), id="orelha_d")
    f("orelha_d", peluda([(468, 150), (500, 178), (516, 212), (508, 252), (500, 290), (488, 294), (474, 244), (462, 190)], [(2, 5, 7, 28, .9)], 24),
      linha(490, 150, 495, 300, (0, "#E1924500"), (.5, "#DB8238"), (1, "#CB6F2E")), dentro="orelha_d", alfa=.85)
    f("orelha_d", mecha(462, 108, 96, 12, 62, -.1), "#F6C173", dentro="orelha_d", alfa=.75)
    f("orelha_d", mecha(500, 210, 60, 8, 92, -.05), "#F6C173", dentro="orelha_d", alfa=.6)

    # ---- cabeça ----
    cranio = [(262, 108), (288, 90), (324, 80), (364, 76), (404, 80), (440, 94), (460, 122), (472, 162), (478, 204), (476, 244), (462, 278),
              (436, 300), (396, 310), (350, 308), (302, 300), (266, 282), (247, 250), (241, 212), (241, 172), (248, 134)]
    f("cabeca", peluda(cranio, [(1, 7.4, 22, 40, .9), (9, 11.5, 7, 30, .8), (13.5, 16.5, 9, 32, .8)], 33),
      roda(362, 190, 175, (0, "#FCD794"), (.45, "#F9C678"), (1, "#EDA750")), id="cranio")
    f("cabeca", forma([(230, 40), (500, 40), (500, 112), (366, 100), (230, 122)]), linha(0, 54, 0, 112, (0, CONTRALUZ), (.45, "#FFE9BC"), (1, "#FFE9BC00")), dentro="cranio")
    # Sombra onde a orelha encontra o rosto: separa as peças sem usar contorno.
    f("cabeca", forma([(256, 116), (240, 150), (232, 200), (236, 250), (262, 292), (256, 240), (254, 200), (256, 156)]), linha(236, 0, 262, 0, (0, "#C1702F"), (1, "#D9853C00")), dentro="cranio", alfa=.85)
    f("cabeca", forma([(450, 104), (464, 150), (468, 200), (464, 246), (456, 290), (484, 260), (486, 200), (476, 140)]), linha(484, 0, 458, 0, (0, "#C1702F"), (1, "#D9853C00")), dentro="cranio", alfa=.85)
    # Luz do rosto: testa entre os olhos, bochechas.
    f("rosto", elipse(368, 150, 46, 70), {"tipo": "roda", "em": [368, 158, 62], "cores": [[0, "#FFF0CC"], [.5, "#FFF0CC99"], [1, "#FFF0CC00"]]}, dentro="cranio")
    f("rosto", elipse(290, 244, 60, 46), roda(290, 244, 58, (0, "#FFE9BC"), (.5, "#FFE9BC88"), (1, "#FFE9BC00")), dentro="cranio")
    f("rosto", elipse(446, 240, 50, 46), roda(446, 240, 46, (0, "#FFE9BC"), (.5, "#FFE9BC77"), (1, "#FFE9BC00")), dentro="cranio")
    f("rosto", elipse(272, 224, 22, 14), roda(272, 224, 22, (0, "#F58E7ACC"), (1, "#F58E7A00")), dentro="cranio", alfa=.75)
    f("rosto", elipse(458, 220, 15, 14), roda(458, 220, 17, (0, "#F58E7ACC"), (1, "#F58E7A00")), dentro="cranio", alfa=.75)
    for x, y, c, l, g, k in ((350, 126, 40, 8, -100, -.08), (368, 122, 46, 9, -90, .04), (387, 126, 40, 8, -78, .08)):
        f("rosto", mecha(x, y, c, l, g, k), "#E9A04E", dentro="cranio", alfa=.6)

    # ---- boca ----
    queixo = [(286, 268), (298, 296), (320, 324), (350, 342), (382, 347), (412, 339), (436, 316), (450, 286), (452, 262), (370, 246)]
    f("queixo", peluda(queixo, [(1.6, 6.4, 8, 26, .7)], 41), linha(0, 268, 0, 348, (0, "#F7C27300"), (.3, "#F9CC82"), (.65, "#FFE3AD"), (1, "#FFF3D8")), id="queixo")
    boca = [(300, 253), (318, 274), (336, 294), (344, 312), (362, 327), (386, 331), (406, 320), (414, 298), (422, 274), (432, 253), (366, 236)]
    f("queixo", forma(boca), linha(0, 245, 0, 332, (0, "#2B0F18"), (1, BOCA)), id="boca")
    lingua = [(338, 270), (342, 296), (354, 316), (374, 326), (394, 321), (406, 302), (408, 278), (392, 262), (360, 258)]
    f("lingua", forma(lingua), linha(0, 262, 0, 328, (0, LINGUA_ESCURA), (.45, LINGUA), (1, "#F9A7A0")), dentro="boca")
    f("lingua", caminho(suave([(376, 270), (375, 290), (373, 306)], False), False), LINGUA_ESCURA, traco=4, dentro="boca", alfa=.8)
    f("queixo", forma([(337, 290), (346, 292), (350, 306), (346, 316), (339, 306)]), "#FFFDF6", dentro="boca")

    # ---- focinho ----
    focinho = [(296, 236), (300, 212), (322, 196), (352, 190), (384, 186), (412, 192), (430, 212), (436, 238), (430, 254), (414, 259), (398, 254),
               (386, 243), (372, 253), (346, 261), (316, 260), (299, 251)]
    f("rosto", forma(focinho), linha(0, 186, 0, 262, (0, "#FFEBC200"), (.45, "#FFEFCF"), (1, "#FFF4DC")), id="focinho")
    f("sorriso", caminho(suave([(299, 251), (316, 260), (346, 261), (372, 253), (386, 243)], False), False), RISCO, traco=4.5)
    f("sorriso", caminho(suave([(386, 243), (398, 254), (414, 259), (431, 253)], False), False), RISCO, traco=4.5)
    f("boca_triste", caminho(suave([(318, 272), (332, 260), (356, 252), (386, 243)], False), False), RISCO, traco=4.5)
    f("boca_triste", caminho(suave([(386, 243), (404, 250), (417, 258), (426, 270)], False), False), RISCO, traco=4.5)
    f("rosto", caminho(suave([(386, 222), (387, 243)], False), False), RISCO, traco=4.5)
    for x, y in ((326, 232), (340, 242), (322, 246), (418, 232), (408, 242)):
        f("rosto", elipse(x, y, 2.4, 2.4), "#C98A4E", alfa=.8)
    # ---- olhos ----
    for lado, x, rx, vira in (("e", 304, 24, 1), ("d", 422, 20, -1)):
        o = f"aberto_{lado}"
        f(o, elipse(x, 171, rx + 7, 32), roda(x, 171, 33, (0, "#A8581F"), (.7, "#C1702FAA"), (1, "#C1702F00")))
        f(o, elipse(x, 170, rx, 26), linha(0, 144, 0, 196, (0, "#1A0D10"), (.6, "#2E1712"), (1, "#6B3417")), id=f"olho_{lado}")
        p = f"pupila_{lado}"
        f(p, elipse(x, 168, rx * .66, 17), "#120709", dentro=f"olho_{lado}")
        f(p, elipse(x + 6, 159, rx * .36, 8.6), "#FFFFFF")
        f(p, elipse(x - 8, 182, rx * .19, 4.4), "#FFFFFF", alfa=.85)
        c = f"contente_{lado}"
        f(c, caminho(suave([(x - rx, 178), (x - rx * .55, 163), (x, 158), (x + rx * .55, 163), (x + rx, 178)], False), False), "#3A1C16", traco=7.5)
        s = f"fechado_{lado}"
        f(s, caminho(suave([(x - rx, 168), (x - rx * .5, 179), (x, 182), (x + rx * .5, 179), (x + rx, 168)], False), False), "#3A1C16", traco=7)
        h = f"coracao_{lado}"
        k = rx / 21
        f(h, f"M{x},{170 + 22 * k}C{x - 40 * k},{170 - 4 * k} {x - 22 * k},{170 - 32 * k} {x},{170 - 10 * k}C{x + 22 * k},{170 - 32 * k} {x + 40 * k},{170 - 4 * k} {x},{170 + 22 * k}Z", "#F0574A")
        f(h, elipse(x - 9 * k, 161, 4.5 * k, 3.4 * k, -30), "#FFFFFF", alfa=.8)
        f(f"testa_{lado}", elipse(x + 3 * vira, 128, 12, 6, -12 * vira), "#FFF0CC", alfa=.95)

    # ---- pálpebras: descem de cima, da cor do pelo, com a dobra escura embaixo ----
    for lado, x, rx in (("e", 304, 24), ("d", 422, 20)):
        p = f"palpebra_{lado}"
        f(p, forma([(x - rx - 6, 142), (x - rx - 5, 166), (x - rx * .5, 172), (x, 174), (x + rx * .5, 172), (x + rx + 5, 166), (x + rx + 6, 142), (x, 134)]), "#F9C97F")
        f(p, caminho(suave([(x - rx - 4, 167), (x - rx * .5, 172), (x, 174), (x + rx * .5, 172), (x + rx + 4, 167)], False), False), "#5A2C1A", traco=5)

    # ---- nariz ----
    nariz = [(354, 196), (360, 184), (382, 178), (404, 183), (412, 196), (408, 210), (398, 222), (386, 228), (374, 220), (360, 209)]
    f("rosto", forma(nariz), linha(0, 178, 0, 228, (0, "#4A3640"), (.45, PRETO), (1, "#170C10")), id="nariz")
    f("rosto", elipse(376, 188, 13, 5, -10), "#FFFFFF", alfa=.55)
    f("rosto", elipse(394, 207, 5, 3.4, 20), "#0E0709")
    f("rosto", elipse(371, 207, 5, 3.4, -20), "#0E0709")
