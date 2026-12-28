"""O filhote deitado de barriga, de frente, com o queixo perto do chão. Os dois lados são o mesmo desenho, espelhado no EIXO: só o rabo sai de um lado só."""
from cabeca import ALMOFADA, BORDA, CABECA, CLARO, CORPO, MEIO, PATA, Desenho, cabeca, espelho, inteiro, linha, pelagem, roda
from tracado import elipse, fios, fita, forma

d = Desenho()
osso, f = d.osso, d.f
EIXO = 350


def dois(nome, x, y, pai):
    """O osso da esquerda e o da direita."""
    osso(f"{nome}_e", (x, y), pai)
    osso(f"{nome}_d", (2 * EIXO - x, y), pai)


osso("tudo", (EIXO, 668), base=[0, 0, 0, EIXO, 668, CORPO])
osso("tronco", (EIXO, 668), "tudo")
osso("rabo", (150, 640), "tudo")
dois("coxa", 200, 660, "tronco")
dois("pe", 168, 660, "tronco")
osso("barriga", (EIXO, 640), "tudo")
dois("sola", 228, 700, "tudo")
dois("braco", 287, 640, "tudo")

PELO = pelagem(EIXO, 640, 320)
SOME = CLARO + "00"
# A luz vem de trás: os dois lados do corpo clareiam por igual, e a coxa continua a luz do tronco.
LADOS = linha(96, 0, 604, 0, (0, CLARO), (.2, SOME), (.8, SOME), (1, CLARO))
CHAO = linha(0, 606, 0, 672, (0, "#C67C3C00"), (1, "#C67C3C"))

# ---- rabo estendido no chão, saindo de trás da coxa ----
rabo = [(176, 640), (124, 626), (72, 602), (26, 598), (-14, 614), (-34, 642), (-6, 662), (52, 671), (116, 672), (176, 668)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 4.8)], guias=[(160, 650, 188), (60, 636, 184), (-10, 640, 176)], semente=4, alta=1.3,
       veus=[(roda(170, 660, 180, (0, "#D08944"), (.4, "#DA9850AA"), (1, "#E8AC6600")), .8), (CHAO, .35)])

# ---- as patas de trás para o alto e a barriga: o chão esconde, e só aparecem quando ele rola ----
f("sola_e", forma([(274, 700), (282, 760), (278, 812), (250, 846), (210, 850), (180, 826), (172, 776), (180, 704)]), linha(0, 740, 0, 850, (0, "#E5A860"), (.45, "#FFE3B8"), (1, BORDA)), id="sola_e")
f("sola_e", elipse(226, 794, 24, 19, -6), ALMOFADA, dentro="sola_e")
for x, y in ((259, 812), (241, 829), (216, 831), (195, 816)):
    f("sola_e", elipse(x, y, 9, 8), ALMOFADA, dentro="sola_e")
d.espelhar("sola_e", "sola_d", EIXO)

# ---- tronco ----
tronco = inteiro([(EIXO, 426), (270, 430), (204, 447), (150, 480), (112, 528), (96, 586), (108, 638), (164, 666), (EIXO, 672)], EIXO)
d.peca("tronco", "tronco", tronco, PELO, [(.4, 6.2)], guias=[(220, 460, 156), (120, 560, 118), (EIXO, 600, 90)], semente=7, meio=EIXO, veus=[(LADOS, .85), (CHAO, .5)])

# ---- coxas dobradas e pés, um de cada lado ----
coxa = [(130, 660), (112, 606), (126, 548), (174, 510), (236, 512), (282, 556), (294, 612), (272, 662), (200, 670)]
d.peca("coxa_e", "coxa_e", coxa, PELO, junto=[(3.6, .7), (3.7, 6)], guias=[(180, 530, 150), (130, 600, 120), (260, 590, 100)], semente=3,
       veus=[(LADOS, .85), (roda(210, 640, 140, (0, SOME), (.6, SOME), (1, CLARO)), .5), (CHAO, .5)])
d.espelhar("coxa_e", "coxa_d", EIXO)
barriga = inteiro([(EIXO, 572), (212, 580), (110, 612), (120, 684), (174, 744), (256, 783), (EIXO, 795)], EIXO)
d.peca("barriga", "barriga", barriga, linha(0, 578, 0, 780, (0, "#E8AC6600"), (.2, "#EDB470"), (.55, "#F9D6A2"), (1, "#FFEBCB")), [(2, 5)],
       guias=[(200, 700, 60), (EIXO, 740, 90)], semente=9, meio=EIXO, veus=[(LADOS, .7)])
f("pe_e", forma([(116, 642), (121, 622), (139, 610), (165, 606), (192, 610), (214, 624), (222, 648), (212, 666), (194, 671), (175, 668), (156, 672), (136, 667), (120, 657)]), linha(116, 610, 204, 668, *PATA), id="pe_e")
f("pe_e", fios([((x - c, y), (x - c * 2, y + 13), (x, y + 28), 6) for x, y, c in ((148, 644, 3), (175, 646, 0))]), "#9A5426", dentro="pe_e", alfa=.75)
d.espelhar("pe_e", "pe_d", EIXO)

# ---- peito, sob o queixo ----
for pontos, largura, cor, alfa in (((-58, 520), (-68, 560), (-50, 604), (-38, 650)), 28, "#CC8445", .28), (((-88, 516), (-92, 558), (-72, 604), (-58, 654)), 28, CLARO, .45), (((-9, 520), (-24, 566), (-8, 612), (-2, 664)), 24, CLARO, .5):
    d.par(EIXO, "tronco", fita([(EIXO + x, y) for x, y in pontos], largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.4, cor), (1, cor)), dentro="tronco", alfa=alfa)
f("tronco", elipse(EIXO, 474, 190, 190), roda(EIXO, 474, 190, (0, "#A05A27"), (.5, "#AD6730EE"), (.7, "#C0773A88"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.8)

# ---- patas da frente ----
f("braco_e", forma([(203, 646), (213, 616), (259, 602), (309, 608), (335, 634), (333, 656), (315, 668), (295, 666), (277, 671), (255, 671), (237, 667), (217, 666)]), linha(0, 602, 0, 672, *PATA), id="braco_e")
f("braco_e", fios([((243, 638), (238, 652), (247, 671), 6), ((273, 640), (272, 654), (274, 672), 6), ((303, 638), (308, 652), (299, 669), 6)]), "#9A5426", dentro="braco_e", alfa=.75)
d.espelhar("braco_e", "braco_d", EIXO)

cabeca(d, "tudo", [EIXO - MEIO, 222, 0, MEIO, 330, CABECA / CORPO], de_frente=True)
desenho = d.pronto(barriga={"alfa": 0}, sola_e={"alfa": 0}, sola_d={"alfa": 0})
# Onde ele encosta no chão: osso, meio e largura de cada sola. É daí que sai a sombra.
desenho["solas"] = [["tudo", EIXO, 676, 500], *([f"{o}_{q}", x if q == "e" else 2 * EIXO - x, 670, largura] for o, x, largura in (("pe", 169, 112), ("braco", 270, 138)) for q in "ed")]
