"""O filhote sentado, de frente. Quadro de 800 x 800, com x de -70 a 730 e y de -68 a 732; as patas pisam em 668."""
from cabeca import BORDA, CABECA, CLARO, CORPO, PATA, Desenho, cabeca, linha, pelagem, roda
from tracado import elipse, fios, fita, forma, franja

d = Desenho()
osso, f = d.osso, d.f
PELO = pelagem(350, 500, 320)
osso("tudo", (330, 668), base=[0, 0, 0, 340, 668, CORPO])
osso("rabo", (150, 612), "tudo")
osso("tronco", (330, 640), "tudo")
osso("coxa", (190, 610), "tudo")
osso("braco_d", (465, 450), "tronco")
osso("braco_e", (255, 450), "tronco")
osso("patinha", (250, 470), "tronco")
osso("sombra_da_pata", (262, 536), "patinha")

# A luz vem de trás: os dois lados do corpo clareiam por igual, e a perna continua a luz do tronco.
LADOS = linha(178, 0, 508, 0, (0, CLARO), (.22, CLARO + "00"), (.78, CLARO + "00"), (1, CLARO))

# ---- rabo: uma pluma erguida ----
rabo = [(180, 584), (136, 574), (100, 548), (72, 510), (44, 474), (16, 470), (0, 500), (0, 544), (20, 588), (58, 622), (108, 640), (170, 642)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 5.2), (10.6, 5.2)], guias=[(150, 612, 205), (80, 590, 218), (30, 530, 250)], semente=4, alta=1.3,
       veus=[(roda(170, 622, 170, (0, "#D08944"), (.4, "#DA9850AA"), (1, "#E8AC6600")), .8)])

# ---- coxa de trás ----
coxa = [(212, 474), (172, 482), (138, 498), (120, 536), (115, 574), (126, 610), (170, 640), (230, 634), (232, 556)]
d.peca("coxa", "coxa", coxa, PELO, [(.2, 5)], guias=[(180, 490, 160), (126, 560, 118), (200, 580, 105)], semente=3,
       veus=[(roda(236, 590, 120, (0, "#BE7236"), (.5, "#C67C3C77"), (1, "#D1833E00")), .7), (roda(236, 586, 130, (0, CLARO + "00"), (.55, CLARO + "00"), (1, CLARO)), .8)])

# ---- tronco: nasce largo, por trás das bochechas, e desce quase reto ----
tronco = [(232, 226), (206, 268), (188, 312), (179, 358), (178, 406), (184, 452), (194, 500), (212, 560), (250, 622), (334, 640), (430, 622), (486, 566),
          (506, 510), (506, 462), (499, 416), (488, 370), (473, 326), (454, 280), (430, 234), (330, 206)]
d.peca("tronco", "tronco", tronco, PELO, [(1, 6.6), (17.8, 11.4)], guias=[(200, 320, 118), (190, 440, 106), (480, 320, 62), (496, 440, 74), (340, 400, 90)], semente=6,
       # Barriga: some na sombra entre as pernas.
       veus=[(LADOS, .85), (roda(364, 612, 160, (0, "#A9632F"), (.4, "#B46C34DD"), (.7, "#C67C3C77"), (1, "#E2A15900")), .9)])


def braco(lado, perna, borda, pata, dedos, claro, escuro):
    """A pata por baixo e a perna por cima: nasce do tronco sem emenda, clara do lado de fora e na sombra do lado de dentro."""
    b = f"braco_{lado}"
    f(b, forma(pata), linha(claro, 600, escuro, 664, *PATA), id=f"pata_{lado}")
    for x, y, c in dedos:
        f(b, fios([((x - c, y), (x - c * 2, y + 13), (x, y + 30), 6)]), "#9A5426", dentro=f"pata_{lado}", alfa=.75)
    meio, para = (claro + escuro) / 2, 1 if escuro > claro else -1
    d.peca(b, b, perna, PELO, [borda], guias=[(claro, 500, 90 + 14 * para), (meio, 560, 90)], semente=5 if lado == "e" else 8, veus=[
        (LADOS, .85),
        (linha(claro - 8 * para, 596, claro + 56 * para, 548, (0, CLARO), (1, CLARO + "00")), .9),
        (roda(escuro, 548, 104, (0, "#BE7236"), (.5, "#C67C3C88"), (1, "#D1833E00")), .6),
        (linha(0, 540, 0, 640, (0, CLARO + "00"), (1, CLARO)), .8)])
    # Embaixo o pelo cai em pontas sobre a pata.
    e, dd = min(p[0] for p in pata), max(p[0] for p in pata)
    f(b, franja([(e + 8, 600), (e + 14, 578), (meio, 570), (dd - 14, 578), (dd - 8, 600)],
                [((dd - 22, 636), (dd - 36, 616)), ((dd - 54, 642), (dd - 68, 620)), ((e + 50, 644), (e + 36, 616)), ((e + 14, 634), (e + 8, 600))]),
      linha(0, 584, 0, 640, (0, "#FAD59E00"), (.5, "#FAD59E"), (1, CLARO)))


# ---- pernas da frente ----
braco("d", [(470, 424), (436, 440), (412, 470), (402, 512), (406, 548), (418, 584), (424, 614), (470, 628), (520, 624), (541, 606), (530, 580), (521, 540), (513, 498), (500, 454)], (12.6, 9),
      [(422, 604), (426, 634), (440, 653), (460, 661), (482, 659), (502, 662), (522, 660), (540, 651), (551, 632), (547, 608), (530, 588), (468, 584)],
      [(460, 632, 3), (489, 634, 0), (518, 631, -3)], 546, 404)
braco("e", [(236, 420), (212, 456), (203, 500), (206, 544), (214, 584), (220, 612), (256, 626), (300, 626), (336, 610), (332, 566), (323, 524), (306, 482), (286, 446), (262, 424)], (1.4, 4.7),
      [(219, 610), (214, 636), (223, 657), (241, 667), (261, 664), (280, 669), (300, 669), (317, 664), (333, 658), (343, 638), (340, 612), (320, 596), (284, 590), (242, 594)],
      [(252, 638, 3), (281, 641, 0), (309, 638, -3)], 204, 336)

# ---- a pata oferecida, no lugar do braço esquerdo ----
f("sombra_da_pata", elipse(262, 536, 92, 92), roda(262, 536, 92, (0, "#A5602CCC"), (.5, "#BE723677"), (1, "#C9864500")))
erguido = [(300, 414), (252, 410), (204, 422), (166, 436), (140, 462), (146, 500), (178, 516), (212, 534), (250, 548), (290, 540), (312, 508), (320, 456)]
d.peca("patinha", "patinha", erguido, linha(140, 440, 330, 470, (0, CLARO), (.34, "#F8CF95"), (.66, "#EDB46F"), (1, "#E2A15900")),
       junto=[(9.6, 5.4)], guias=[(280, 440, 170), (200, 480, 160)], semente=2)
f("patinha", forma([(186, 420), (158, 402), (122, 404), (98, 430), (96, 466), (114, 498), (148, 510), (184, 500), (204, 464)]),
  linha(98, 400, 194, 510, (0, BORDA), (.5, "#FFE6BC"), (1, "#F6C684")))
f("patinha", elipse(156, 468, 22, 18, -10), "#C98672")
for x, y in ((118, 462), (125, 437), (148, 425), (173, 431)):
    f("patinha", elipse(x, y, 9.5, 8.6), "#C98672")

# ---- pé de trás, na frente da coxa ----
pe = [(108, 636), (118, 612), (148, 600), (182, 603), (206, 622), (212, 648), (196, 667), (158, 673), (122, 666)]
f("coxa", forma(pe), linha(112, 605, 208, 672, (0, BORDA), (.45, "#FFE6BC"), (1, "#EDB772")), id="pe")
f("coxa", elipse(160, 655, 23, 11.5, 3), "#C98672", dentro="pe")
for x, y in ((131, 637), (150, 627), (174, 628), (193, 641)):
    f("coxa", elipse(x, y, 7.6, 7), "#C98672", dentro="pe")

# ---- peito: o pelo desce dos ombros para o meio e acaba em pontas mais claras ----
peito = franja([(262, 434), (244, 392), (246, 346), (268, 306), (340, 284), (420, 304), (440, 348), (440, 394), (426, 438)],
               [((406, 486), (396, 462)), ((376, 520), (366, 488)), ((344, 546), (326, 490)), ((306, 518), (294, 466)), ((272, 482), (262, 434))])
f("tronco", peito, PELO, id="peito")
f("tronco", peito, linha(0, 400, 0, 550, (0, CLARO + "00"), (1, CLARO)), alfa=.75)
MECHAS = (  # (por onde passa, largura, cor, força)
    ([(302, 316), (290, 370), (312, 420), (330, 480)], 30, "#CC8445", .3), ([(394, 314), (400, 366), (382, 416), (362, 474)], 28, "#CC8445", .3),
    ([(266, 336), (260, 384), (282, 428), (306, 480)], 28, CLARO, .5), ([(426, 330), (432, 380), (416, 426), (390, 474)], 26, CLARO, .5),
    ([(346, 300), (330, 352), (354, 406), (342, 464), (347, 524)], 36, CLARO, .6),
)
for pontos, largura, cor, alfa in MECHAS:
    y1, y2 = pontos[0][1], pontos[-1][1]
    f("tronco", fita(pontos, largura), linha(0, y1, 0, y2, (0, cor + "00"), (.4, cor), (1, cor)), dentro="peito", alfa=alfa)
# Sombra da cabeça no pescoço: escura debaixo do queixo, sem apagar o pelo claro dos lados.
f("tronco", elipse(344, 236, 170, 170), roda(344, 236, 170, (0, "#A05A27"), (.45, "#AD6730EE"), (.68, "#C0773A99"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.85)

# A cabeça foi desenhada em pé; a inclinação de fábrica fica na base do osso.
cabeca(d, "tronco", [0, -40, -14, 330, 290, CABECA / CORPO])
desenho = d.pronto()
