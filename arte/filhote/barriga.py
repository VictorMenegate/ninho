"""
O filhote de costas no chão, visto de lado: as patas de trás abertas para o alto, as da frente dobradas no peito, a cabeça à
direita, tombada para nós, com a língua caindo.
"""
import math

from cabeca import ALMOFADA, BORDA, CABECA, CLARO, MEIO, PATA, Desenho, cabeca, linha, pelagem, roda
from tracado import caminho, elipse, fios, forma, suave

d = Desenho()
osso, f = d.osso, d.f
EIXO = 330
osso("tudo", (EIXO, 668), base=[-24, 0, 0, EIXO, 668, 1])
osso("tronco", (EIXO, 668), "tudo")
osso("rabo", (150, 636), "tronco")

PELO = pelagem(EIXO, 640, 330)
SOME = CLARO + "00"
LONGE = linha(0, 330, 0, 600, (0, "#E9B26C"), (.5, "#D39350"), (1, "#BC7337"))
CHAO = linha(0, 600, 0, 676, (0, "#C67C3C00"), (1, "#C67C3C"))


def poe(pontos, x, y, graus):
    """Leva ao lugar os pontos desenhados em volta de (0, 0), com a pata para cima."""
    r = math.radians(graus)
    return [(round(x + a * math.cos(r) - b * math.sin(r), 1), round(y + a * math.sin(r) + b * math.cos(r), 1)) for a, b in pontos]


def ao_longo(p, de, ate, *cores):
    (x1, y1), (x2, y2) = p([de, ate])
    return linha(x1, y1, x2, y2, *cores)


def tras(nome, x, y, graus, alto, largo, perto):
    """Uma perna de trás aberta: a coxa peluda e, na ponta, a sola virada para nós."""
    osso(nome, (x, y), "tronco")
    osso(f"{nome}_pe", poe([(0, 30 - alto)], x, y, graus)[0], nome)
    l, h, pe = largo / 2, -alto, f"{nome}_pe"
    p = lambda pontos: poe(pontos, x, y, graus)
    f(pe, forma(p([(-36, h + 34), (-45, h + 4), (-43, h - 26), (-26, h - 47), (0, h - 53), (26, h - 47), (43, h - 26), (45, h + 4), (36, h + 34), (0, h + 44)])),
      ao_longo(p, (0, h + 40), (0, h - 52), (0, "#E5A860" if perto else "#CF8E4B"), (.45, "#FFE3B8" if perto else "#EDBE82"), (1, BORDA if perto else "#F6CE98")), id=pe)
    f(pe, elipse(*p([(0, h - 2)])[0], 21, 17, graus), ALMOFADA, dentro=pe)
    for dx, dy in ((-29, -18), (-11, -34), (11, -34), (29, -18)):
        f(pe, elipse(*p([(dx, h + dy)])[0], 7.6, 8.6, graus + dx * .7), ALMOFADA, dentro=pe)
    coxa = p([(-l, 10), (-l - 6, -44), (-l * .82, h + 74), (-40, h + 34), (-20, h + 22), (0, h + 26), (20, h + 22), (40, h + 34), (l * .82, h + 74), (l + 6, -44), (l, 10), (0, 46)])
    d.peca(nome, nome, coxa, PELO if perto else LONGE, [(.6, 3), (9.4, 7)], [(3.2, 5), (6.8, 5)], [(x, y - 40, graus + 90)] if perto else (), 3 if perto else 4, alta=1.2,
           veus=[(ao_longo(p, (-l - 8, 0), (l + 8, 0), (0, CLARO), (.3, SOME), (.7, SOME), (1, CLARO)), .7), (ao_longo(p, (0, -20), (0, h + 20), (0, SOME), (1, CLARO)), .7)] if perto else ())


def frente(nome, x, y, graus, alto, cai, perto):
    """Uma perna da frente dobrada: o antebraço sobe e a pata, mole, [cai] do punho."""
    osso(nome, (x, y), "tronco")
    punho, mao = poe([(0, -alto)], x, y, graus)[0], f"{nome}_mao"
    osso(mao, punho, nome)
    p = lambda pontos: poe(pontos, *punho, cai)
    f(mao, forma(p([(-26, 14), (-32, -14), (-35, -40), (-27, -60), (-10, -68), (12, -68), (29, -59), (36, -40), (32, -14), (26, 14)])),
      ao_longo(p, (0, -68), (0, 14), *(PATA if perto else ((0, "#F0C084"), (1, "#C67C3C")))), id=mao)
    f(mao, fios([(*p([(c, -40), (c * 1.25, -54), (c * 1.1, -70)]), 6) for c in (-13, 2, 16)]), "#9A5426", dentro=mao, alfa=.75)
    p = lambda pontos: poe(pontos, x, y, graus)
    braco = p([(-40, 24), (-46, -20), (-38, -alto * .55), (-31, -alto + 4), (-18, -alto - 16), (4, -alto - 21), (24, -alto - 12), (33, -alto + 8), (40, -alto * .5), (46, -16), (38, 26), (0, 44)])
    d.peca(nome, nome, braco, PELO if perto else LONGE, [(.6, 3), (9.4, 7.4)], [(3.4, 4.4)], [(x, y - 40, graus + 90)] if perto else (), 3 if perto else 4, alta=1.1,
           veus=[(ao_longo(p, (-44, 0), (44, 0), (0, CLARO), (.34, SOME), (.7, SOME), (1, CLARO)), .7), (ao_longo(p, (0, -10), (0, -alto), (0, SOME), (1, CLARO)), .6)] if perto else ())


# ---- rabo largado no chão ----
rabo = [(190, 640), (140, 622), (92, 594), (46, 574), (4, 572), (-22, 592), (-14, 624), (24, 648), (80, 664), (140, 670), (190, 668)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 4.8), (9.4, 6.2)], guias=[(150, 640, 200), (60, 610, 200), (0, 596, 196)], semente=4, alta=1.3,
       veus=[(roda(180, 650, 180, (0, "#D08944"), (.4, "#DA9850AA"), (1, "#E8AC6600")), .8), (CHAO, .3)])

tras("tras_longe", 266, 506, 20, 128, 104, False)
frente("frente_longe", 452, 500, 4, 108, -84, False)

# ---- tronco: as costas no chão, o peito cheio para o alto e a barriga mais baixa ----
tronco = [(500, 440), (452, 412), (398, 412), (342, 436), (286, 456), (228, 466), (170, 496), (134, 552), (134, 616), (172, 656), (250, 670), (350, 672), (450, 670), (520, 654), (548, 600), (540, 512)]
d.peca("tronco", "tronco", tronco, PELO, [(0, 5.8)], [(6, 8)], [(200, 560, 200), (330, 600, 176), (440, 560, 160)], 7,
       [(linha(0, 420, 0, 540, (0, CLARO), (1, SOME)), .8), (linha(130, 0, 210, 0, (0, CLARO), (1, SOME)), .8), (CHAO, .6)])
f("tronco", elipse(320, 512, 150, 62, -4), roda(320, 512, 150, (0, "#FFEBCB"), (.45, "#FDDFB4CC"), (1, "#F8CF9500")), dentro="tronco", alfa=.95)
f("tronco", elipse(540, 540, 170, 170), roda(540, 540, 170, (0, "#A05A27"), (.5, "#AD6730EE"), (.7, "#C0773A88"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.6)

tras("tras", 206, 570, -14, 152, 124, True)
# A sombra da pata dobrada na barriga, para ela não sumir creme no creme.
f("tronco", elipse(330, 452, 66, 46, -14), roda(330, 452, 66, (0, "#B8703ACC"), (.5, "#C67C3C77"), (1, "#E2A15900")), dentro="tronco", alfa=.6)
frente("frente", 392, 540, 2, 128, -122, True)

# ---- a cabeça tombada, com a bochecha no chão ----
osso("apoio", (560, 540), "tudo", base=[570 - MEIO, 512 - 200, 0, 0, 0, 1])
cabeca(d, "apoio", [0, 0, 102, MEIO, 200, CABECA], de_frente=True)
d.tom = (1, 1, 1)
osso("lingua_fora", (374, 296), "queixo")
fora = [(366, 278), (392, 272), (420, 276), (446, 288), (462, 304), (460, 322), (442, 330), (416, 326), (390, 318), (366, 312)]
f("lingua_fora", forma(fora), linha(366, 290, 462, 312, (0, "#C4545B"), (.3, "#E1767A"), (.7, "#F28F8C"), (1, "#F9ABA5")), id="lingua_fora")
f("lingua_fora", fios([((378, 295), (408, 298), (440, 309), 4)]), "#C4545B", dentro="lingua_fora", alfa=.7)
f("lingua_fora", elipse(432, 296, 11, 4.4, 24), "#FFFFFF", dentro="lingua_fora", alfa=.35)
f("lingua_fora", caminho(suave(fora[1:], False), False), "#8E3B41", traco=2.6, alfa=.7)

desenho = d.pronto(orelha_e={"x": 34, "y": 26, "graus": -126, "sy": .95}, orelha_d={"graus": -4, "sx": .5}, queixo={"sy": .9}, lingua={"alfa": 0})
desenho["solas"] = [["tronco", 330, 674, 470], ["apoio", 375, 360, 240]]
