"""O filhote de perfil, virado para a direita, com pernas de duas partes para galopar."""
from cabeca import CONTRALUZ, CREME, LUZ, Desenho, cabeca, linha, roda
from tracado import caminho, elipse, forma, mecha, peluda, suave

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (340, 668))
osso("tronco", (340, 460), "tudo")
osso("rabo", (178, 420), "tronco")


def perna(nome, pivo, joelho, coxa, canela, pata, tufo, longe):
    """Coxa e canela. As de longe são as mesmas, mais escuras."""
    osso(nome, pivo, "tronco")
    osso(f"{nome}_canela", joelho, nome)
    x = pivo[0]
    cores = ((0, "#DD9146"), (1, "#C97A38")) if longe else ((0, "#FACE88"), (.55, "#F6BF6E"), (1, "#E9A24F"))
    f(f"{nome}_canela", peluda(canela, [(4, 6, 6, 26, .8)], 7), linha(x - 40, 0, x + 40, 0, *cores))
    f(f"{nome}_canela", forma(pata), "#E9B26A" if longe else linha(0, pata[0][1] - 20, 0, 668, (0, CONTRALUZ), (1, "#F8CA80")), id=f"{nome}_pata")
    # O alto da coxa some no tronco: sem isso a perna parece colada por cima.
    topo = pivo[1] - 72
    f(nome, peluda(coxa, tufo, 5), linha(0, topo, 0, pivo[1] + 100, *(cores if longe else ((0, "#F3B66300"), (.42, "#F3B663"), (.6, "#F6BF6E"), (1, "#EBA551")))), id=nome)


def frente(nome, dx, longe):
    p = lambda *pts: [(x + dx, y) for x, y in pts]
    perna(nome, (486 + dx, 490), (486 + dx, 578),
          p((446, 470), (486, 446), (526, 466), (522, 530), (512, 588), (486, 598), (462, 588), (452, 530)),
          p((464, 566), (510, 566), (512, 620), (514, 646), (462, 648), (458, 610)),
          p((456, 646), (462, 628), (496, 622), (528, 630), (542, 648), (536, 666), (500, 669), (464, 668)), [(5, 7, 6, 28, .8)], longe)


def tras(nome, dx, longe):
    p = lambda *pts: [(x + dx, y) for x, y in pts]
    perna(nome, (232 + dx, 476), (226 + dx, 578),
          p((168, 452), (222, 418), (276, 446), (290, 504), (266, 560), (232, 596), (200, 588), (172, 540), (160, 494)),
          p((200, 562), (252, 560), (250, 620), (254, 646), (202, 648), (196, 610)),
          p((196, 646), (202, 628), (236, 622), (268, 630), (282, 648), (276, 666), (240, 669), (204, 668)), [(6, 8.6, 9, 32, .9)], longe)


frente("frente_longe", 30, True)
tras("tras_longe", 52, True)

rabo = [(196, 446), (150, 432), (106, 396), (72, 344), (56, 290), (62, 256), (92, 268), (122, 304), (158, 344), (206, 380)]
f("rabo", peluda(rabo, [(0, 5, 18, 40, .9)], 3), linha(60, 270, 190, 420, (0, CONTRALUZ), (.35, "#FBD794"), (1, "#F0AE5A")), id="rabo")
f("rabo", mecha(180, 404, 128, 13, 226, -.1), "#E9A24F", dentro="rabo", alfa=.55)

tronco = [(470, 350), (530, 384), (560, 436), (552, 496), (506, 540), (430, 556), (340, 552), (256, 560), (188, 548), (154, 500), (152, 438), (178, 390), (234, 364), (320, 354), (400, 348)]
f("tronco", peluda(tronco, [(1, 4, 16, 36, 1), (4, 8, 13, 36, 1), (11.5, 14.5, 6, 40, -.9)], 11),
  linha(0, 350, 0, 562, (0, "#FBD794"), (.35, "#F6BF6E"), (.75, "#E9A24F"), (1, "#D98A3F")), id="tronco")
f("tronco", peluda([(500, 380), (548, 420), (556, 480), (520, 530), (470, 548), (452, 500), (462, 430)], [(1, 4.5, 14, 34, 1)], 13),
  linha(450, 420, 560, 480, (0, "#FFE3AD00"), (.6, "#FFE9BC"), (1, CONTRALUZ)))
f("tronco", elipse(480, 300, 130, 130), roda(480, 300, 130, (0, "#B8652C"), (.6, "#C97A38CC"), (1, "#E9A25200")), dentro="tronco")
for x, y, c, g in ((300, 420, 70, 170), (350, 450, 80, 172), (320, 484, 64, 170)):
    f("tronco", mecha(x, y, c, 11, g, .08), "#E9A24F", dentro="tronco", alfa=.6)

tras("tras", 0, False)
frente("frente", 0, False)
cabeca(d, "tronco", [122, 62, -6, 480, 390])
desenho = d.pronto()
