"""O filhote sentado, de frente. Quadro de 800 x 800, com x de -70 a 730 e y de -68 a 732; as patas pisam em 668."""
from cabeca import CONTRALUZ, CREME, LUZ, OURO, Desenho, cabeca, linha, roda
from tracado import caminho, elipse, forma, mecha, peluda, suave

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (330, 668))
osso("rabo", (150, 612), "tudo")
osso("tronco", (330, 640), "tudo")
osso("coxa", (190, 610), "tudo")
osso("braco_d", (465, 450), "tronco")
osso("braco_e", (255, 450), "tronco")
osso("patinha", (250, 470), "tronco")

# ---- rabo ----
rabo = [(152, 594), (120, 576), (84, 566), (48, 570), (18, 584), (-8, 604), (20, 620), (56, 626), (100, 626), (150, 628)]
f("rabo", peluda(rabo, [(0, 5, 11, 34, 1.5), (5, 9, 9, 34, -1.6)], 3), linha(0, 562, 40, 632, (0, CONTRALUZ), (.45, "#FBD794"), (1, "#E2974A")), id="rabo")
f("rabo", mecha(146, 604, 110, 12, 186, .05), "#E2974A", dentro="rabo", alfa=.55)
f("rabo", mecha(140, 616, 84, 9, 183, .02), "#E2974A", dentro="rabo", alfa=.45)

# ---- coxa e pé de trás ----
coxa = [(214, 470), (176, 478), (142, 504), (122, 542), (116, 585), (128, 622), (175, 638), (225, 630), (240, 560)]
f("coxa", peluda(coxa, [(1, 5, 12, 30, -1.1)], 5), linha(112, 520, 232, 590, (0, CONTRALUZ), (.2, CREME), (.5, LUZ), (1, "#E09847")), id="coxa")
f("coxa", forma([(158, 530), (186, 508), (214, 550), (216, 626), (156, 630), (146, 580)]), linha(0, 505, 0, 625, (0, "#E9A25200"), (1, "#D98A3F")), dentro="coxa", alfa=.8)

# ---- tronco ----
tronco = [(240, 262), (208, 300), (184, 342), (172, 390), (166, 440), (168, 492), (184, 548), (222, 612), (330, 636), (446, 614),
          (502, 562), (518, 500), (514, 440), (500, 388), (478, 336), (446, 280), (340, 240)]
f("tronco", peluda(tronco, [(0, 6, 17, 36, 1.15), (10, 15.4, 17, 36, -1.15)], 11),
  linha(168, 0, 516, 0, (0, CONTRALUZ), (.045, CREME), (.14, "#FBD794"), (.32, "#F6BF6E"), (.5, "#F0AE5A"), (.68, "#F6BF6E"), (.86, "#FBD794"), (.955, CREME), (1, CONTRALUZ)), id="tronco")
# Barriga: some na sombra entre as pernas.
f("tronco", elipse(350, 610, 128, 170), roda(350, 640, 172, (0, "#8E4A28"), (.45, "#A65F31EE"), (1, "#D98A3F00")), dentro="tronco")


def braco(lado, perna, pata, dedos, claro):
    b = f"braco_{lado}"
    f(b, peluda(perna[0], perna[1], perna[2]), perna[3], id=b)
    for d, t, a in perna[4]:
        f(b, d, t, dentro=b, alfa=a)
    f(b, forma(pata), claro, id=f"pata_{lado}")
    f(b, forma([(p[0], p[1] + 34) if p[1] < 625 else (p[0], p[1] + 8) for p in pata]), linha(0, 640, 0, 674, (0, "#E2984700"), (1, "#DE9A50")), dentro=f"pata_{lado}")
    for x, y, c in dedos:
        f(b, caminho(suave([(x, y), (x - c, y + 14), (x - c * .4, y + 29)], False), False), "#B06A34", traco=4.5, alfa=.8)


# ---- pernas da frente ----
braco("d", ([(478, 402), (506, 440), (520, 490), (528, 540), (538, 585), (546, 616), (426, 622), (414, 585), (402, 540), (398, 495), (408, 450), (436, 412)],
            [(0.4, 4.6, 12, 34, 1.1)], 8,
            linha(398, 0, 540, 0, (0, "#DD9146"), (.3, "#F0AE5A"), (.66, "#FACB82"), (.9, CREME), (1, CONTRALUZ)),
            [(forma([(380, 380), (560, 380), (560, 500), (380, 500)]), linha(0, 425, 0, 510, (0, "#F6BF6E"), (1, "#F6BF6E00")), 1),
             (mecha(452, 500, 88, 15, 80, .06), "#E2974A", .4), (mecha(480, 492, 96, 13, 78, .05), "#FFF1D0", .6)]),
      [(420, 612), (422, 640), (440, 658), (478, 665), (520, 663), (550, 648), (558, 622), (544, 598), (506, 588), (452, 590)],
      [(466, 630, 5), (508, 630, -5)],
      linha(420, 600, 545, 662, (0, "#F6C173"), (.5, "#FFE2AC"), (1, CONTRALUZ)))
braco("e", ([(230, 404), (204, 442), (192, 490), (196, 540), (206, 585), (212, 616), (338, 620), (334, 575), (326, 530), (310, 488), (290, 446), (264, 412)],
            [(0.4, 4.6, 12, 34, -1.1)], 9,
            linha(192, 0, 336, 0, (0, CONTRALUZ), (.1, CREME), (.34, "#FACB82"), (.72, "#F0AE5A"), (1, "#DD9146")),
            [(forma([(170, 380), (350, 380), (350, 500), (170, 500)]), linha(0, 425, 0, 510, (0, "#F6BF6E"), (1, "#F6BF6E00")), 1),
             (mecha(278, 498, 92, 15, 82, -.06), "#E2974A", .4), (mecha(248, 492, 96, 13, 88, .05), "#FFF1D0", .6)]),
      [(212, 612), (208, 638), (222, 659), (254, 669), (296, 669), (330, 659), (346, 638), (342, 612), (320, 594), (278, 586), (236, 592)],
      [(256, 633, 5), (300, 633, -5)],
      linha(214, 600, 335, 665, (0, CONTRALUZ), (.5, "#FFE9BC"), (1, "#F8CA80")))

# ---- pé de trás, na frente da coxa ----
pe = [(110, 636), (120, 612), (150, 600), (184, 604), (206, 624), (210, 650), (192, 668), (154, 674), (122, 666)]
f("coxa", forma(pe), linha(115, 605, 200, 672, (0, CONTRALUZ), (.55, "#FFE9BC"), (1, "#F0B768")), id="pe")
f("coxa", elipse(158, 656, 24, 12.5, 3), "#D98472", dentro="pe")
for x, y in ((130, 637), (150, 627), (174, 628), (193, 641)):
    f("coxa", elipse(x, y, 8, 7.5), "#D98472", dentro="pe")

# ---- peito ----
peito = [(226, 300), (214, 346), (222, 392), (246, 432), (290, 470), (342, 526), (388, 478), (430, 436), (454, 398), (462, 350), (452, 300), (340, 270)]
f("tronco", peluda(peito, [(1, 5, 20, 44, 1.0), (5, 9, 20, 44, -1.0)], 17),
  linha(0, 300, 0, 530, (0, "#F6BF6E00"), (.22, "#F6BF6E00"), (.46, "#FACE88"), (.7, "#FFE5B2"), (1, CONTRALUZ)), id="peito")
for x, y, c, l, g, k, a in ((282, 352, 80, 15, 70, -.12, .55), (318, 366, 104, 18, 84, -.05, .6), (366, 366, 104, 18, 98, .06, .55), (404, 352, 78, 15, 112, .12, .5)):
    f("tronco", mecha(x, y, c, l, g, k), "#F0AE5A", dentro="peito", alfa=a)
# Sombra macia que a cabeça faz no pescoço.
f("tronco", elipse(350, 214, 156, 156), roda(350, 214, 156, (0, "#B8652C"), (.55, "#BE6C31"), (.72, "#CF8240CC"), (1, "#E9A25200")), dentro="tronco")

# ---- a pata oferecida, no lugar do braço esquerdo ----
# A sombra embaixo e o ombro que some no peito é que soltam a pata do corpo.
f("patinha", elipse(236, 512, 78, 26, -4), roda(236, 512, 78, (0, "#C9803FAA"), (.6, "#C9803F55"), (1, "#C9803F00")))
f("patinha", peluda([(292, 420), (226, 416), (186, 432), (158, 440), (140, 470), (152, 506), (190, 512), (236, 508), (286, 500), (306, 460)], [(6, 8.6, 9, 32, -.9)], 12),
  linha(150, 440, 300, 480, (0, CREME), (.4, "#FACB82"), (.62, "#F6BF6E"), (1, "#F6BF6E00")), id="patinha")
f("patinha", forma([(186, 420), (158, 402), (122, 404), (98, 430), (96, 466), (114, 498), (148, 510), (184, 500), (204, 464)]),
  linha(98, 400, 190, 510, (0, CONTRALUZ), (.6, "#FFE9BC"), (1, "#F8CA80")))
f("patinha", elipse(156, 468, 23, 19, -10), "#D98472")
for x, y in ((117, 462), (124, 436), (148, 424), (174, 431)):
    f("patinha", elipse(x, y, 10, 9), "#D98472")

# A cabeça foi desenhada em pé; a inclinação de fábrica fica na base do osso.
cabeca(d, "tronco", [0, -40, -14, 330, 290])
desenho = d.pronto()
