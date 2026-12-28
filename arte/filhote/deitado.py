"""O filhote deitado de barriga, com o queixo perto do chão."""
from cabeca import BORDA, CABECA, CLARO, CORPO, PATA, Desenho, cabeca, linha, pelagem, roda
from tracado import elipse, fios, fita, forma

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (350, 668), base=[0, 0, 0, 350, 668, CORPO])
osso("tronco", (350, 668), "tudo")
osso("rabo", (150, 640), "tudo")
osso("pe", (206, 656), "tronco")
osso("barriga", (350, 640), "tudo")
osso("sola_e", (238, 700), "tudo")
osso("sola_d", (482, 700), "tudo")
osso("braco_e", (330, 640), "tudo")
osso("braco_d", (470, 640), "tudo")

PELO = pelagem(360, 640, 320)
SOME = CLARO + "00"
# A luz vem de trás: os dois lados do corpo clareiam por igual, e a coxa continua a luz do tronco.
LADOS = linha(96, 0, 606, 0, (0, CLARO), (.2, SOME), (.8, SOME), (1, CLARO))
CHAO = linha(0, 606, 0, 672, (0, "#C67C3C00"), (1, "#C67C3C"))

# ---- rabo estendido no chão, saindo de trás da coxa ----
rabo = [(176, 640), (124, 626), (72, 602), (26, 598), (-14, 614), (-34, 642), (-6, 662), (52, 671), (116, 672), (176, 668)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 4.8)], guias=[(160, 650, 188), (60, 636, 184), (-10, 640, 176)], semente=4, alta=1.3,
       veus=[(roda(170, 660, 180, (0, "#D08944"), (.4, "#DA9850AA"), (1, "#E8AC6600")), .8), (CHAO, .35)])

# ---- as patas de trás para o alto e a barriga: o chão esconde, e só aparecem quando ele rola ----
for lado, s, x in (("e", -1, 238), ("d", 1, 482)):
    sola, p = f"sola_{lado}", lambda dx, y: (x + s * dx, y)
    f(sola, forma([p(-46, 700), p(-54, 760), p(-50, 812), p(-22, 846), p(18, 850), p(48, 826), p(56, 776), p(48, 704)]),
      linha(0, 740, 0, 850, (0, "#E5A860"), (.45, "#FFE3B8"), (1, BORDA)), id=sola)
    f(sola, elipse(*p(2, 794), 24, 19, 6 * s), "#C98672", dentro=sola)
    for dx, y in ((-31, 812), (-13, 829), (12, 831), (33, 816)):
        f(sola, elipse(*p(dx, y), 9, 8), "#C98672", dentro=sola)

# ---- tronco ----
tronco = [(116, 634), (96, 584), (106, 522), (146, 470), (214, 438), (310, 426), (410, 432), (500, 458), (566, 506), (602, 566), (606, 626), (560, 664), (350, 672), (160, 666)]
d.peca("tronco", "tronco", tronco, PELO, [(5, .3), (5.1, 10.2)], guias=[(220, 460, 156), (120, 560, 118), (500, 470, 28), (580, 560, 60), (350, 600, 90)], semente=6,
       veus=[(LADOS, .85), (CHAO, .5)])

# ---- coxa dobrada e pé ----
coxa = [(130, 660), (112, 606), (126, 548), (174, 510), (236, 512), (282, 556), (294, 612), (272, 662), (200, 670)]
d.peca("tronco", "coxa", coxa, PELO, junto=[(3.6, .7), (3.7, 6)], guias=[(180, 530, 150), (130, 600, 120), (260, 590, 100)], semente=3,
       veus=[(LADOS, .85), (roda(210, 640, 140, (0, SOME), (.6, SOME), (1, CLARO)), .5), (CHAO, .5)])
barriga = [(122, 616), (130, 684), (184, 746), (266, 784), (360, 794), (452, 782), (532, 742), (584, 682), (598, 612), (500, 580), (360, 572), (220, 580)]
d.peca("barriga", "barriga", barriga, linha(0, 578, 0, 780, (0, "#E8AC6600"), (.2, "#EDB470"), (.55, "#F9D6A2"), (1, "#FFEBCB")), [(1, 4), (7, 4)],
       guias=[(200, 700, 60), (360, 740, 90), (520, 700, 120)], semente=9, veus=[(linha(110, 0, 606, 0, (0, CLARO), (.2, SOME), (.8, SOME), (1, CLARO)), .7)])

pe = [(146, 662), (150, 642), (182, 630), (226, 630), (262, 640), (276, 654), (268, 668), (246, 667), (230, 671), (206, 671), (186, 669), (160, 670)]
f("pe", forma(pe), linha(0, 630, 0, 672, *PATA), id="pe")
f("pe", fios([((236, 646), (242, 657), (234, 671), 6), ((256, 648), (261, 657), (254, 669), 6)]), "#8E4C22", dentro="pe", alfa=.7)

# ---- peito, sob o queixo ----
for pontos, largura, cor, alfa in (([(330, 520), (320, 560), (338, 604), (350, 650)], 28, "#CC8445", .28), ([(446, 520), (454, 560), (438, 604), (428, 650)], 28, "#CC8445", .28),
                                   ([(300, 516), (296, 558), (316, 604), (330, 654)], 28, CLARO, .45), ([(478, 516), (484, 558), (466, 604), (454, 654)], 28, CLARO, .45),
                                   ([(388, 520), (374, 566), (396, 612), (390, 664)], 34, CLARO, .5)):
    f("tronco", fita(pontos, largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.4, cor), (1, cor)), dentro="tronco", alfa=alfa)
f("tronco", elipse(384, 474, 190, 190), roda(384, 474, 190, (0, "#A05A27"), (.5, "#AD6730EE"), (.7, "#C0773A88"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.8)

# ---- patas da frente ----
for lado, x in (("e", 312), ("d", 474)):
    b = f"braco_{lado}"
    pata = [(x - 66, 646), (x - 56, 616), (x - 10, 602), (x + 40, 608), (x + 66, 634), (x + 64, 656), (x + 46, 668), (x + 26, 666), (x + 8, 671), (x - 14, 671), (x - 32, 667), (x - 52, 666)]
    f(b, forma(pata), linha(0, 602, 0, 672, *PATA), id=b)
    f(b, fios([((x - 26, 638), (x - 31, 652), (x - 22, 671), 6), ((x + 4, 640), (x + 3, 654), (x + 5, 672), 6), ((x + 34, 638), (x + 39, 652), (x + 30, 669), 6)]), "#9A5426", dentro=b, alfa=.75)

cabeca(d, "tudo", [30, 222, 0, 355, 330, CABECA / CORPO])
desenho = d.pronto(barriga={"alfa": 0}, sola_e={"alfa": 0}, sola_d={"alfa": 0})
