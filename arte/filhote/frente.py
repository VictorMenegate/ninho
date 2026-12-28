"""
O filhote sentado, de frente. Quadro de 800 x 800, com x de -70 a 730 e y de -68 a 732; as patas pisam em 668. Os dois
lados são o mesmo desenho, espelhado no EIXO: só o rabo sai de um lado só.
"""
from cabeca import ALMOFADA, BORDA, CABECA, CLARO, CORPO, MEIO, PATA, Desenho, cabeca, inteiro, linha, roda
from corpo import EIXO, LADOS, PELO, dedos, peito, pernas
from tracado import elipse, forma

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (EIXO, 668), base=[0, 0, 0, 340, 668, CORPO])
osso("rabo", (150, 612), "tudo")
osso("tronco", (EIXO, 640), "tudo")
osso("coxa_e", (192, 610), "tudo")
osso("coxa_d", (2 * EIXO - 192, 610), "tudo")
osso("braco_e", (278, 450), "tronco")
osso("braco_d", (2 * EIXO - 278, 450), "tronco")
osso("patinha_e", (250, 470), "tronco")
osso("sombra_da_pata_e", (262, 536), "patinha_e")
osso("patinha_d", (2 * EIXO - 250, 470), "tronco")
osso("sombra_da_pata_d", (2 * EIXO - 262, 536), "patinha_d")

# ---- rabo: uma pluma erguida ----
rabo = [(180, 584), (136, 574), (100, 548), (72, 510), (44, 474), (16, 470), (0, 500), (0, 544), (20, 588), (58, 622), (108, 640), (170, 642)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 5.2), (10.6, 5.2)], guias=[(150, 612, 205), (80, 590, 218), (30, 530, 250)], semente=4, alta=1.3,
       veus=[(roda(170, 622, 170, (0, "#D08944"), (.4, "#DA9850AA"), (1, "#E8AC6600")), .8)])


# ---- pernas de trás: a coxa arredondada e o pé apoiado, saindo de trás da pata da frente ----
d.peca("coxa_e", "coxa_e", [(228, 470), (188, 478), (155, 496), (137, 534), (131, 574), (138, 612), (182, 640), (242, 634), (244, 552)], PELO, [(.2, 5)], semente=3,
       veus=[(roda(248, 590, 120, (0, "#BE7236"), (.5, "#C67C3C77"), (1, "#D1833E00")), .7), (roda(248, 586, 130, (0, CLARO + "00"), (.55, CLARO + "00"), (1, CLARO)), .8)])
f("coxa_e", forma([(116, 638), (121, 618), (139, 606), (165, 602), (192, 606), (214, 620), (222, 644), (212, 662), (194, 667), (175, 664), (156, 668), (136, 663), (120, 653)]),
  linha(116, 606, 204, 664, *PATA), id="pe_e")
dedos(d, "coxa_e", "pe_e", [(148, 640, 3), (175, 642, 0)])
d.espelhar("coxa_e", "coxa_d", EIXO)

# ---- tronco: nasce largo, por trás das bochechas, e desce quase reto ----
tronco = inteiro([(EIXO, 206), (266, 234), (242, 280), (223, 326), (208, 370), (197, 416), (190, 462), (190, 510), (210, 566), (266, 622), (EIXO, 640)], EIXO)
d.peca("tronco", "tronco", tronco, PELO, [(1.2, 7.6)], guias=[(216, 320, 118), (200, 440, 106), (340, 400, 90)], semente=7, meio=EIXO,
       # Barriga: some na sombra entre as pernas.
       veus=[(LADOS, .85), (roda(EIXO, 612, 160, (0, "#A9632F"), (.4, "#B46C34DD"), (.7, "#C67C3C77"), (1, "#E2A15900")), .9)])


pernas(d, [(271, 424), (305, 440), (329, 470), (339, 512), (335, 548), (323, 584), (317, 614), (271, 628), (221, 624), (200, 606), (211, 580), (220, 540), (228, 498), (241, 454)], "braco_e")

# ---- a pata oferecida, no lugar do braço ----
f("sombra_da_pata_e", elipse(262, 536, 92, 92), roda(262, 536, 92, (0, "#A5602CCC"), (.5, "#BE723677"), (1, "#C9864500")))
erguido = [(300, 414), (252, 410), (204, 422), (166, 436), (140, 462), (146, 500), (178, 516), (212, 534), (250, 548), (290, 540), (312, 508), (320, 456)]
d.peca("patinha_e", "patinha_e", erguido, linha(140, 440, 330, 470, (0, CLARO), (.34, "#F8CF95"), (.66, "#EDB46F"), (1, "#E2A15900")),
       junto=[(9.6, 5.4)], guias=[(280, 440, 170), (200, 480, 160)], semente=2)
f("patinha_e", forma([(186, 420), (158, 402), (122, 404), (98, 430), (96, 466), (114, 498), (148, 510), (184, 500), (204, 464)]),
  linha(98, 400, 194, 510, (0, BORDA), (.5, "#FFE6BC"), (1, "#F6C684")))
f("patinha_e", elipse(156, 468, 22, 18, -10), ALMOFADA)
for x, y in ((118, 462), (125, 437), (148, 425), (173, 431)):
    f("patinha_e", elipse(x, y, 9.5, 8.6), ALMOFADA)
for parte in ("sombra_da_pata", "patinha"):
    d.espelhar(f"{parte}_e", f"{parte}_d", EIXO)

peito(d)
cabeca(d, "tronco", [EIXO - MEIO, 12, 0, MEIO, 290, CABECA / CORPO], de_frente=True)
desenho = d.pronto()
# Onde ele encosta no chão: osso, meio e largura de cada sola. É daí que sai a sombra.
desenho["solas"] = [[f"{o}_{q}", x if q == "e" else 2 * EIXO - x, 664, largura] for o, x, largura in (("coxa", 169, 112), ("braco", 254, 134)) for q in "ed"]
