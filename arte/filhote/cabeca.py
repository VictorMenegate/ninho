"""Tintas e a peça que desenha a cabeça, a mesma nos três corpos."""
from tracado import Fio, caminho, elipse, fios, forma, pelo, riscos, suave

# Filhote é cabeçudo: o corpo encolhe em volta das patas, e a cabeça desfaz essa conta e cresce um pouco.
CORPO, CABECA = .86, 1.07
# A luz vem de trás: na borda o pelo clareia, e atrás dela ainda aparece uma ou outra mecha quase branca.
BORDA, CLARO = "#FFF1D6", "#FFE6BC"
PATA = ((0, "#FFF0D4"), (.35, "#FFE3B8"), (.75, "#F6C684"), (1, "#E5A860"))
# A mecha tem o mesmo tamanho na tela em qualquer parte dele: comprimento, altura e distância entre elas.
MECHA, ALTA, CADA = 58, 12, 27
OLHARES = ("aberto", "contente", "fechado", "coracao")


def linha(x1, y1, x2, y2, *cores):
    return {"tipo": "linha", "em": [x1, y1, x2, y2], "cores": [[c[0], c[1]] for c in cores]}


def roda(cx, cy, r, *cores):
    return {"tipo": "roda", "em": [cx, cy, r], "cores": [[c[0], c[1]] for c in cores]}


def pelagem(cx, cy, r):
    """O degradê do pelo: caramelo claro no meio do corpo, creme nas pontas. É um só para o corpo inteiro, então nenhuma parte emenda na outra."""
    return roda(cx, cy, r, (0, "#E2A159"), (.28, "#E8AC66"), (.52, "#F0BB78"), (.76, "#F8CF95"), (1, CLARO))


class Desenho:
    """
    Ossos em árvore e formas em ordem de pintura. A `base` de um osso é um deslocamento, um giro e uma escala
    fixos, aplicados antes da pose: [dx, dy, graus, cx, cy, escala].
    """

    def __init__(self):
        self.ossos, self.formas = [], []

    def osso(self, nome, pivo, pai=None, base=None):
        self.ossos.append({"id": nome, "pivo": list(pivo), **({"pai": pai} if pai else {}), **({"base": base} if base else {})})

    def f(self, osso, d, tinta, **extra):
        self.formas.append({"osso": osso, "d": d, "tinta": tinta, **extra})

    def porte(self, osso):
        """Quanto este osso cresce na tela: o corpo encolhe e a cabeça não, mas a mecha é a mesma."""
        k, pais = 1, {o["id"]: o for o in self.ossos}
        while osso:
            o = pais[osso]
            k, osso = k * (o["base"][5] if "base" in o else 1), o.get("pai")
        return k

    def mechas(self, osso, contorno, trechos, semente, alta=1.0, **mais):
        """O contorno com mechas deitadas em cada trecho (do ponto, ao ponto), penteadas nesse sentido."""
        k, fio = self.porte(osso), Fio(contorno)
        return pelo(contorno, *[(a, b, max(2, round(abs(fio.ate(b) - fio.ate(a)) * k / CADA)), MECHA / k, ALTA * alta / k, semente + i) for i, (a, b) in enumerate(trechos)], **mais)

    def peca(self, osso, nome, contorno, tinta, fora=(), junto=(), guias=(), semente=1, veus=(), alta=1.6):
        """
        Uma parte dele: lisa por dentro, com o pelo no contorno. [fora] são os trechos contra o fundo, com mechas quase
        brancas atrás; [junto], os que caem sobre outra parte. [veus] são luzes e sombras (degradê, força) por cima da
        tinta. Com [guias] (x, y, graus) vão também uns riscos no rumo do pelo.
        """
        k = self.porte(osso)
        if fora:
            self.f(osso, self.mechas(osso, contorno, fora, semente + 20, alta * 1.1, so_mechas=True), BORDA)
        self.f(osso, self.mechas(osso, contorno, [*fora, *junto], semente, alta), tinta, id=nome)
        xs, ys = zip(*contorno)
        caixa = f"M{min(xs) - 40},{min(ys) - 40}H{max(xs) + 40}V{max(ys) + 40}H{min(xs) - 40}Z"
        for veu, alfa in veus:
            self.f(osso, caixa, veu, dentro=nome, alfa=alfa)
        if guias:
            self.f(osso, riscos(contorno, guias, 82 / k, 84 / k, 8 / k, semente + 5), "#B96F32", dentro=nome, alfa=.2)
            self.f(osso, riscos(contorno, guias, 72 / k, 84 / k, 9 / k, semente), "#FFE8C0", dentro=nome, alfa=.42)

    def pronto(self, **repouso):
        nomes = [o["id"] for o in self.ossos]
        escondidos = {f"{n}_{l}": {"alfa": 0} for n in OLHARES[1:] for l in "ed"}
        escondidos |= {n: {"alfa": 0} for n in ("boca_triste", "patinha", "lambida") if n in nomes}
        escondidos |= {f"palpebra_{l}": {"sy": 0} for l in "ed"}
        return {"quadro": [-70, -68, 800], "ossos": self.ossos, "formas": self.formas, "repouso": {**escondidos, **repouso}}


# O rosto e o focinho usam a mesma tinta: a borda entre eles some e o volume vem só da luz.
ROSTO = roda(322, 222, 190, (0, "#FFE6BE"), (.28, "#FBD59C"), (.55, "#F4BE7A"), (.8, "#EAA85E"), (1, "#DE954A"))
LABIO = [(296, 250.5), (303, 253.5), (312, 256), (325, 257.3), (339, 257.3), (351, 255.5), (364, 252), (376, 246.5), (387, 240.5),
         (392.5, 244.5), (398, 249), (404, 253), (411, 256.5), (417, 257.5), (423, 255.5), (429.5, 252.5)]


def cabeca(d, pai, base):
    osso, f = d.osso, d.f

    def luz(onde, peca):
        """A luz do rosto, repetida em cada peça que o cobre: bochecha clara à esquerda, um tom abaixo à direita."""
        f(onde, elipse(500, 236, 130, 130), roda(500, 236, 130, (0, "#BE7238"), (.3, "#C67A3DDD"), (.55, "#D08A4A66"), (.75, "#D08A4A00")), dentro=peca, alfa=.8)
        f(onde, elipse(316, 224, 58, 58), roda(316, 224, 58, (0, "#FFF3D9"), (.45, "#FFEAC6BB"), (1, "#FFE6BE00")), dentro=peca, alfa=.9)

    osso("cabeca", (355, 330), pai, base)
    osso("orelha_e", (262, 112), "cabeca")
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
    osso("palpebra_e", (304, 148), "olho_e")
    osso("palpebra_d", (421, 148), "olho_d")
    osso("sorriso", (386, 250), "rosto")
    osso("boca_triste", (386, 250), "rosto")
    osso("lambida", (386, 249), "rosto")

    # ---- orelha esquerda: um triângulo comprido que desce reto do alto da cabeça, abre para fora e acaba abaixo da boca ----
    orelha_e = [(292, 88), (262, 97), (236, 107), (211, 121), (187, 142), (160, 160), (135, 178), (112, 203), (134, 216), (150, 231), (161, 247),
                (170, 268), (180, 290), (191, 305), (205, 311), (220, 302), (232, 284), (243, 260), (262, 236), (276, 190), (284, 140)]
    f("orelha_e", pelo(orelha_e, (1.2, 6.9, 7, 56, 9, 3), (8, 14, 6, 44, 9, 5)),
      linha(168, 138, 226, 262, (0, "#FCDCA4"), (.2, "#F2BC70"), (.5, "#DF9649"), (1, "#CC7A39")), id="orelha_e")
    f("orelha_e", elipse(214, 250, 92, 92), roda(214, 250, 92, (0, "#C46E30"), (.35, "#C77333CC"), (.7, "#CE7E3D55"), (1, "#D68C4A00")), dentro="orelha_e", alfa=.7)
    f("orelha_e", fios([((258, 104), (200, 134), (130, 188), 11), ((250, 116), (206, 142), (158, 180), 8), ((248, 128), (222, 140), (198, 164), 7), ((248, 140), (228, 150), (210, 172), 6)]),
      "#FFE6B8", dentro="orelha_e", alfa=.75)
    f("orelha_e", fios([((234, 196), (228, 240), (214, 292), 9), ((236, 172), (222, 214), (208, 250), 7)]), "#E9AC63", dentro="orelha_e", alfa=.6)
    f("orelha_e", forma([(256, 120), (247, 160), (243, 200), (242, 236), (236, 270), (258, 262), (270, 200), (268, 130)]), linha(238, 0, 256, 0, (0, "#8E4A2300"), (.7, "#8E4A23CC"), (1, "#7A3C1C")), dentro="orelha_e", alfa=.85)

    # ---- orelha direita: a mesma, encurtada pela virada do rosto, com a dobra à mostra ----
    orelha_d = [(424, 88), (452, 94), (474, 107), (490, 126), (506, 149), (521, 171), (534, 197), (534, 217), (525, 237), (514, 254), (506, 270), (506, 285), (506, 297),
                (495, 299), (484, 290), (477, 272), (466, 250), (456, 210), (448, 160), (436, 120)]
    f("orelha_d", pelo(orelha_d, (1.2, 5.9, 6, 48, 9, 4), (7, 9.8, 3, 34, 8, 6)),
      linha(510, 142, 470, 250, (0, "#FBD79C"), (.28, "#F2BA72"), (.65, "#E09A52"), (1, "#CE7E40")), id="orelha_d")
    f("orelha_d", elipse(494, 246, 62, 62), roda(494, 246, 62, (0, "#BE6A34"), (.35, "#C37137CC"), (.7, "#CB7C4055"), (1, "#D68C4A00")), dentro="orelha_d", alfa=.7)
    f("orelha_d", fios([((452, 98), (496, 132), (530, 192), 10), ((458, 112), (492, 146), (520, 198), 7), ((462, 132), (482, 160), (502, 200), 6)]), "#FFE6B8", dentro="orelha_d", alfa=.7)
    f("orelha_d", forma([(450, 130), (460, 162), (468, 196), (474, 228), (475, 262), (462, 262), (452, 200), (444, 140)]), linha(478, 0, 460, 0, (0, "#8E4A2300"), (.7, "#8E4A23BB"), (1, "#7A3C1C")), dentro="orelha_d", alfa=.8)

    # ---- cabeça: testa redonda e larga, bochecha fofa ----
    cranio = [(258, 132), (272, 110), (296, 92), (326, 80), (362, 74), (400, 75), (430, 83), (449, 100), (458, 126), (463, 158), (469, 190), (474, 220), (474, 246),
              (466, 270), (451, 291), (430, 308), (396, 318), (350, 318), (306, 312), (276, 295), (257, 270), (248, 244), (249, 214), (252, 186), (253, 158)]
    f("cabeca", pelo(cranio, (4, 1.4, 5, 48, 11, 2), (4.3, 6.8, 4, 44, 11, 7), (21, 18.6, 4, 40, 9, 4), (12, 14.6, 4, 40, 9, 5), (18.9, 17.1, 4, 44, 9, 3), (14.4, 16.9, 4, 44, 9, 6)), ROSTO, id="cranio")
    f("cabeca", fios([((312, 86), (276, 98), (252, 128), 17), ((330, 81), (290, 100), (262, 138), 14), ((292, 98), (268, 114), (254, 148), 10)]), "#F6C27C", alfa=.95)
    f("cabeca", fios([((420, 82), (450, 94), (463, 128), 15), ((408, 80), (440, 98), (458, 142), 12)]), "#F0B56C", alfa=.95)
    # A luz vem da esquerda: o lado direito do rosto fica um tom abaixo.
    luz("cabeca", "cranio")
    f("cabeca", forma([(262, 250), (268, 276), (290, 296), (330, 310), (330, 330), (250, 330), (236, 250)]), linha(300, 280, 262, 316, (0, "#D0884800"), (1, "#C67A3D")), dentro="cranio", alfa=.55)
    # Sulco e riscos claros da testa.
    f("cabeca", fios([((372, 150), (366, 128), (372, 104), 12), ((352, 138), (342, 120), (344, 100), 8), ((396, 140), (404, 122), (402, 104), 7)]), "#C67C40", dentro="cranio", alfa=.42)
    f("cabeca", fios([((360, 158), (350, 134), (354, 106), 13), ((384, 154), (380, 132), (388, 108), 11), ((344, 158), (328, 140), (328, 118), 9)]), "#FFE9C2", dentro="cranio", alfa=.6)
    # A dobra que sai do canto do olho até a orelha.
    f("rosto", fios([((282, 179), (268, 182), (250, 191), 4.4)]), "#B9763E", dentro="cranio", alfa=.6)
    f("rosto", fios([((437, 181), (446, 187), (460, 192), 4.4)]), "#A5622F", dentro="cranio", alfa=.5)

    # ---- queixo e boca aberta ----
    queixo = [(290, 256), (285, 270), (289, 288), (303, 307), (323, 324), (343, 337), (363, 345), (383, 347.5), (401, 343), (416, 330), (428, 311), (435, 290), (437, 268), (433, 254), (380, 240), (320, 244)]
    f("queixo", pelo(queixo, (2.4, 5.6, 4, 34, 7, 2), (10.6, 7.4, 3, 34, 7, 4)), ROSTO, id="queixo")
    luz("queixo", "queixo")
    f("queixo", elipse(356, 338, 62, 62), roda(356, 338, 62, (0, "#FFEFD2"), (.5, "#FEE3B8BB"), (1, "#F8CF9500")), dentro="queixo", alfa=.9)
    boca = [(296, 250), (300, 259), (308, 269), (318.5, 279.5), (328, 287), (335, 293.5), (338.5, 301), (343, 311), (353, 320.5), (367, 326.5), (383, 328), (397, 324), (407, 314), (411.5, 299), (415, 285),
            (421, 272), (427, 261), (430, 252), (411, 246), (387, 230), (350, 246), (320, 248)]
    f("queixo", forma(boca), linha(0, 245, 0, 328, (0, "#1C0D13"), (1, "#431820")), id="boca")
    f("queixo", forma([(324.5, 254), (334, 254), (336.5, 265), (342.5, 275.5), (350, 286), (342, 284.5), (333, 276.5), (327, 266)]), "#D8776C", dentro="boca")
    lingua = [(337, 264), (340, 271), (346, 279), (351, 288), (352, 299), (356, 310), (366, 319), (381, 323.5), (397, 320), (406.5, 309), (409, 297), (407, 287), (403, 279), (405, 270), (400, 264), (380, 261), (355, 261)]
    f("lingua", forma(lingua), linha(0, 260, 0, 324, (0, "#8E3B41"), (.24, "#D7666A"), (.55, "#F08A86"), (1, "#F6A099")), dentro="boca")
    f("lingua", fios([((379, 268), (380.5, 288), (379.5, 308), 4)]), "#C4545B", dentro="boca", alfa=.8)
    f("lingua", elipse(364, 300, 5.5, 11, 14), "#FFFFFF", dentro="boca", alfa=.24)
    f("queixo", forma([(347, 287.5), (351.5, 289.5), (353.3, 298), (353.5, 306), (349.5, 304), (346.3, 296.5)]), "#FFFBF2", dentro="boca")
    f("queixo", caminho(suave([(297, 252), (300, 259), (308, 269), (318.5, 279.5), (328, 287), (335, 293.5), (338.5, 301), (343, 311), (353, 320.5), (367, 326.5), (383, 328), (397, 324), (407, 314), (411.5, 299), (415, 285), (421, 272), (427, 261), (430, 253)], False), False),
      "#6A301D", traco=3.4, alfa=.85)

    # ---- focinho: largo, da cor do rosto; a ponta avança e a sombra debaixo do nariz é que o levanta ----
    focinho = LABIO + [(441, 238), (441, 214), (428, 194), (404, 180), (376, 172), (346, 178), (316, 190), (290, 206), (278, 226), (284, 244)]
    f("rosto", forma(focinho), ROSTO, id="focinho")
    luz("rosto", "focinho")
    f("rosto", elipse(412, 224, 34, 34), roda(412, 224, 34, (0, "#FFE9C6"), (.5, "#FDDFB2AA"), (1, "#F8CF9500")), dentro="focinho", alfa=.8)
    f("rosto", elipse(348, 168, 50, 50), roda(348, 168, 50, (0, "#FFF6E2"), (.5, "#FFEDCCBB"), (1, "#FFE6BE00")), dentro="cranio", alfa=.95)
    f("rosto", forma([(355, 200), (364, 206), (373, 212), (381, 220), (388, 229), (388, 241), (380, 245), (370, 249), (360, 252), (353, 244), (350, 228), (351, 212)]),
      linha(350, 0, 390, 0, (0, "#C98E5200"), (.5, "#BE7F45BB"), (1, "#8F5230")), dentro="focinho", alfa=.8)
    f("rosto", forma([(389, 228), (398, 222), (400, 236), (406, 254), (397, 248), (387, 241)]), linha(386, 0, 408, 0, (0, "#9C5A33"), (1, "#C98E5200")), dentro="focinho", alfa=.7)
    f("rosto", forma([(408, 226), (420, 236), (432, 240), (440, 236), (440, 262), (404, 262)]), linha(0, 234, 0, 258, (0, "#D08A4A00"), (1, "#C67A3D")), dentro="focinho", alfa=.5)
    f("rosto", fios([((389, 226), (387.6, 234), (387.4, 243), 4.6)]), "#331612")
    # O riso: a linha do lábio e a covinha que sobe no canto.
    f("sorriso", forma([(299, 253), (292, 245.5), (284, 241.5), (274, 245), (263, 254), (256, 266), (272, 268), (290, 262)]), linha(284, 241, 274, 268, (0, "#A65D2B"), (.35, "#BC7539AA"), (1, "#D08A4A00")), alfa=.8)
    f("sorriso", forma([(427, 255), (432, 248), (439, 245), (447, 250), (450, 260), (438, 264)]), linha(438, 245, 442, 264, (0, "#8F4C25"), (.4, "#A9622FAA"), (1, "#C67A3D00")), alfa=.7)
    f("sorriso", caminho(suave(LABIO, False), False), "#3A1812", traco=4)
    f("boca_triste", caminho(suave([(318, 270), (332, 259), (356, 251), (387, 241)], False), False), "#3A1812", traco=4.6)
    f("boca_triste", caminho(suave([(387, 241), (404, 248), (416, 256), (425, 268)], False), False), "#3A1812", traco=4.6)

    # ---- olhos: escuros e amendoados, com o aro de pele em volta ----
    ARO = {"e": [(275, 181), (284, 167), (292, 155), (304, 148), (318, 151), (327, 161), (327, 174), (319, 186), (305, 191.5), (291, 188)],
           "d": [(403, 164), (405, 154), (413, 149), (423, 148), (432, 153), (439, 163), (445, 176), (441, 185), (430, 187), (418, 184), (408, 176)]}
    OLHO = {"e": [(283.5, 178), (287, 170), (292, 161), (298, 155), (305, 152.5), (312.5, 154.5), (319, 160), (321.5, 168), (320, 175.5), (315, 181), (308, 184.5), (300, 185), (291.5, 182.5)],
            "d": [(407.5, 163.5), (409.5, 157.5), (415, 153.5), (421, 152.7), (427.5, 155.5), (432.5, 162.5), (435.5, 171.5), (434.5, 179), (429.5, 182), (423, 181.3), (416, 177), (410, 170.5)]}
    for lado, x, rx, luz in (("e", 303.5, 18.5, (308.5, 164)), ("d", 421.5, 14.5, (425, 163.5))):
        o = f"aberto_{lado}"
        f(o, forma(ARO[lado]), roda(x, 170, 30, (.45, "#9A5427"), (.75, "#B66E37CC"), (1, "#C98A4E22")), alfa=.85)
        f(o, forma(OLHO[lado]), linha(0, 152, 0, 185, (0, "#12090B"), (.6, "#23110D"), (1, "#5E331B")), id=f"olho_{lado}")
        p = f"pupila_{lado}"
        f(p, elipse(x, 168, rx * .72, 12.5), "#0B0406", dentro=f"olho_{lado}")
        f(p, elipse(*luz, rx * .25, 4.7), "#FFFFFF")
        f(p, elipse(x - rx * .55, 176, rx * .11, 2), "#FFFFFF", alfa=.85)
        c = f"contente_{lado}"
        f(c, caminho(suave([(x - rx - 1, 177), (x - rx * .55, 164), (x, 159), (x + rx * .55, 164), (x + rx + 1, 177)], False), False), "#33170F", traco=6.6)
        s = f"fechado_{lado}"
        f(s, caminho(suave([(x - rx - 1, 168), (x - rx * .5, 177.5), (x, 180), (x + rx * .5, 177.5), (x + rx + 1, 168)], False), False), "#33170F", traco=6)
        h = f"coracao_{lado}"
        k = (rx + 4) / 21
        f(h, f"M{x},{170 + 22 * k}C{x - 40 * k},{170 - 4 * k} {x - 22 * k},{170 - 32 * k} {x},{170 - 10 * k}C{x + 22 * k},{170 - 32 * k} {x + 40 * k},{170 - 4 * k} {x},{170 + 22 * k}Z", "#F0574A")
        f(h, elipse(x - 9 * k, 161, 4.5 * k, 3.4 * k, -30), "#FFFFFF", alfa=.8)
    f("testa_e", fios([((284, 145), (300, 135), (320, 142), 9)]), "#FFEBC6", alfa=.5)
    f("testa_d", fios([((438, 147), (426, 136), (409, 142), 8)]), "#FFE0AE", alfa=.45)

    # ---- pálpebras: descem de cima, da cor do pelo, com a dobra escura embaixo ----
    for lado, x, rx, cores in (("e", 303.5, 19.5, ((0, "#F8CB8D"), (1, "#E5A963"))), ("d", 421.5, 15.5, ((0, "#EBB16D"), (1, "#D4924F")))):
        p = f"palpebra_{lado}"
        f(p, forma([(x - rx - 5, 150), (x - rx - 4, 170), (x - rx * .5, 176), (x, 178), (x + rx * .5, 176), (x + rx + 4, 170), (x + rx + 5, 150), (x, 143)]), linha(0, 146, 0, 178, *cores))
        f(p, caminho(suave([(x - rx - 3, 171), (x - rx * .5, 176), (x, 178), (x + rx * .5, 176), (x + rx + 3, 171)], False), False), "#4A2214", traco=4.6)

    # ---- nariz: em três quartos, largo em cima e afinando para o lábio ----
    nariz = [(356, 194), (358.5, 188.5), (364, 183.5), (372, 180), (382, 178.5), (392.5, 179), (401.5, 182), (408.5, 187), (411.5, 193.5), (411, 202), (408, 210.5), (402, 219), (395, 225.5), (389.5, 228.5), (383.5, 223.5),
             (378, 217.5), (372.5, 211.5), (366, 207), (359.5, 202.5)]
    f("rosto", forma(nariz), linha(372, 178, 392, 228, (0, "#5A4850"), (.3, "#33262D"), (.6, "#1D141A"), (1, "#120A0E")), id="nariz")
    f("rosto", forma([(363, 199.5), (370, 197.5), (378, 201), (380, 206.5), (374, 208), (367, 204.5)]), "#080406", dentro="nariz")
    f("rosto", forma([(397, 208), (403, 203.5), (407, 205), (404, 212), (398, 215)]), "#080406", dentro="nariz")
    f("rosto", fios([((370, 210.5), (377, 210.5), (384, 206), 3.4)]), "#C9B4AC", dentro="nariz", alfa=.75)
    f("rosto", forma([(367, 190), (373, 186), (383, 184), (391, 185), (386, 189), (376, 191.5)]), "#FFFFFF", alfa=.42)
    f("rosto", elipse(373, 188, 4.4, 2, -16), "#FFFFFF", alfa=.8)

    # ---- a língua para fora, com a boca fechada: em pé ela lambe o nariz, de cabeça para baixo fica pendurada ----
    lambida = [(364, 251), (362, 236), (364, 218), (370, 203), (380, 194), (392, 192), (403, 198), (410, 211), (412, 228), (409, 248), (386, 243)]
    f("lambida", forma(lambida), linha(0, 252, 0, 192, (0, "#B94E54"), (.3, "#E1767A"), (.7, "#F28F8C"), (1, "#F9ABA5")), id="lambida")
    f("lambida", fios([((387, 246), (388.5, 226), (389, 206), 4)]), "#C4545B", dentro="lambida", alfa=.75)
    f("lambida", elipse(376, 212, 5, 10, 14), "#FFFFFF", dentro="lambida", alfa=.28)
    f("lambida", caminho(suave(lambida[:-1], False), False), "#8E3B41", traco=2.6, alfa=.7)
