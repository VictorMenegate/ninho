"""O filhote de pé, de frente, que é como ele corre para cá: o peito e as pernas do sentado, a barriga no ar e as patas de trás lá atrás."""
from cabeca import BORDA, CABECA, CLARO, CORPO, MEIO, Desenho, cabeca, inteiro, linha, roda
from corpo import EIXO, LADOS, PELO, peito, pernas
from tracado import forma

d = Desenho()
osso, f = d.osso, d.f
# O meio dele fica no mesmo lugar que o de costas, para a volta girar em pé.
osso("tudo", (EIXO, 668), base=[335 - EIXO, 0, 0, EIXO, 668, CORPO])
osso("rabo", (EIXO, 426), "tudo")
osso("tronco", (EIXO, 542), "tudo")
for lado, s in (("e", -1), ("d", 1)):
    osso(f"tras_{lado}", (EIXO + s * 60, 496), "tudo")
    osso(f"braco_{lado}", (EIXO + s * 88, 414), "tronco")
    osso(f"pata_{lado}", (EIXO + s * 94, 603), f"braco_{lado}")

# ---- lá atrás: o rabo e as patas de trás, na sombra do corpo ----
rabo = [(321, 438), (307, 366), (307, 291), (321, 217), (347, 152), (379, 112), (407, 131), (414, 184), (407, 254), (393, 324), (379, 389), (368, 442)]
d.peca("rabo", "rabo", rabo, linha(345, 438, 384, 119, (0, "#CF8842"), (.4, "#EDB46F"), (.75, "#FAD59E"), (1, BORDA)), [(.4, 5), (10.6, 5.6)], semente=4, alta=1.4)
f("tras_e", forma([(334, 480), (338, 560), (340, 604), (344, 628), (330, 645), (304, 650), (276, 645), (264, 624), (272, 580), (268, 480)]), linha(0, 500, 0, 650, (0, "#A9632F"), (.55, "#C98343"), (1, "#EDB772")))
d.espelhar("tras_e", "tras_d", EIXO)

# ---- tronco: o do sentado, mais curto, que acaba na barriga ----
tronco = inteiro([(EIXO, 170), (266, 198), (238, 244), (216, 292), (201, 340), (193, 390), (190, 438), (194, 486), (214, 534), (262, 566), (EIXO, 576)], EIXO)
d.peca("tronco", "tronco", tronco, PELO, [(1.2, 7.2)], guias=[(216, 290, 118), (200, 410, 106), (340, 370, 90)], semente=7, meio=EIXO,
       veus=[(LADOS, .85), (roda(EIXO, 590, 170, (0, "#A05A27"), (.4, "#B06830DD"), (.7, "#C67C3C66"), (1, "#E2A15900")), .9)])

pernas(d, [(268, 384), (302, 400), (325, 436), (332, 484), (327, 536), (319, 580), (315, 614), (271, 628), (221, 624), (199, 606), (207, 576), (212, 530), (218, 478), (234, 418)], "pata_e")
peito(d, 36)

cabeca(d, "tronco", [EIXO - MEIO, -30, 0, MEIO, 290, CABECA / CORPO], de_frente=True)
desenho = d.pronto()
# Onde ele encosta no chão: osso, meio e largura de cada sola. É daí que sai a sombra.
desenho["solas"] = [[f"{o}_{q}", x if q == "e" else 2 * EIXO - x, y, largura] for o, x, y, largura in (("tras", 304, 647, 74), ("pata", 254, 664, 134)) for q in "ed"]
