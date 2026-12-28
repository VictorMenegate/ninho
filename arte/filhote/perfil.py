"""O filhote de perfil, virado para a direita, com pernas de duas partes para galopar."""
from cabeca import CABECA, CLARO, PATA, Desenho, cabeca, linha, pelagem, roda
from tracado import elipse, fios, fita, forma, franja

# De lado o corpo aparece inteiro: encolhido como o de frente, ele ficava pequeno para a cabeça.
CORPO = 1

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (340, 668), base=[-36, 0, 0, 340, 668, CORPO])
osso("tronco", (340, 460), "tudo")
osso("pescoco", (490, 310), "tronco")
osso("rabo", (178, 420), "tronco")

PELO = pelagem(390, 570, 320)
SOME = CLARO + "00"
# A luz vem de trás: dorso, anca e peito clareiam por igual, e a perna continua a luz do tronco.
DORSO, ANCA, PEITO = linha(0, 340, 0, 420, (0, CLARO), (1, SOME)), linha(146, 0, 226, 0, (0, CLARO), (1, SOME)), linha(606, 0, 530, 0, (0, CLARO), (1, SOME))
MEIA = linha(0, 560, 0, 640, (0, SOME), (1, CLARO))
# O alto da perna some no tronco: no galope ela gira, e a luz que ele tem ali não gira junto.
OMBRO = linha(0, 424, 0, 640, (0, "#E8AC6600"), (.16, "#E8AC6633"), (.45, "#E8AC66"), (1, "#F0BB78"))
COXA = linha(0, 420, 0, 640, (0, "#EAB06B00"), (.14, "#EAB06B22"), (.5, "#EAB06B"), (1, "#F0BB78"))
# As pernas de longe ficam na sombra do corpo.
LONGE = linha(0, 440, 0, 640, (0, "#BC7337"), (.6, "#C98343"), (1, "#D99A56"))
PATA_LONGE = ((0, "#E0A462"), (1, "#C67C3C"))


def perna(nome, pivo, joelho, coxa, tinta, tras_da_coxa, na_frente, canela, pata, perto, veus):
    """[tras_da_coxa] é o trecho do contorno contra o fundo; [na_frente], o que cai sobre o tronco."""
    osso(nome, pivo, "tronco")
    osso(f"{nome}_canela", joelho, nome)
    b = f"{nome}_canela"
    x, y = pata[0]
    f(b, forma(pata), linha(0, y - 26, 0, 668, *(PATA if perto else PATA_LONGE)), id=f"{nome}_pata")
    for dx in (62, 80):
        f(b, fios([((x + dx, 640), (x + dx + 5, 652), (x + dx - 3, 668), 6)]), "#8E4C22", dentro=f"{nome}_pata", alfa=.7)
    d.peca(b, b, canela, PELO if perto else LONGE, junto=[(6.7, 5.3)], semente=3, veus=[(MEIA, .85)] if perto else ())
    if perto:
        f(b, franja([(x + 4, 622), (x + 8, 604), (x + 38, 598), (x + 72, 604), (x + 78, 622)],
                    [((x + 72, 650), (x + 58, 634)), ((x + 46, 656), (x + 34, 636)), ((x + 14, 650), (x + 4, 622))]), linha(0, 604, 0, 654, (0, "#FAD59E00"), (.5, "#FAD59E"), (1, CLARO)))
    d.peca(nome, nome, coxa, tinta if perto else LONGE, tras_da_coxa, na_frente,
           [(pivo[0] - 30, pivo[1], 112), (pivo[0] + 20, pivo[1] + 60, 98)] if perto else (), 2, [*veus, (MEIA, .85)] if perto else ())


def frente(nome, dx, perto):
    p = lambda *pts: [(x + dx, y) for x, y in pts]
    perna(nome, (486 + dx, 490), (486 + dx, 578),
          p((440, 456), (486, 424), (534, 452), (538, 512), (528, 566), (518, 602), (488, 612), (458, 604), (446, 556), (436, 506)), OMBRO, (), [(8.6, 7.2), (2.6, 4.4)],
          p((456, 562), (516, 562), (520, 606), (526, 638), (490, 648), (454, 642), (448, 604)),
          p((446, 642), (454, 620), (490, 610), (530, 616), (552, 634), (556, 652), (542, 667), (524, 665), (506, 669), (486, 668), (468, 665), (450, 660)), perto,
          [(roda(446, 566, 90, (0, "#C67C3C"), (.5, "#C67C3C77"), (1, "#D1833E00")), .45)])


def tras(nome, dx, perto):
    p = lambda *pts: [(x + dx, y) for x, y in pts]
    perna(nome, (232 + dx, 476), (226 + dx, 578),
          p((156, 452), (204, 410), (264, 420), (302, 474), (296, 534), (268, 582), (240, 610), (204, 606), (182, 568), (158, 530), (146, 490)), COXA, [(9.4, 7.4)] if perto else (), [(2.4, 4.6)],
          p((190, 562), (254, 562), (254, 606), (258, 638), (224, 648), (188, 642), (182, 604)),
          p((180, 642), (188, 620), (224, 610), (264, 616), (286, 634), (290, 652), (276, 667), (258, 665), (240, 669), (220, 668), (202, 665), (184, 660)), perto,
          [(linha(158 + dx, 590, 236 + dx, 540, (0, CLARO), (.35, CLARO), (1, SOME)), .9), (roda(312, 540, 90, (0, "#C67C3C"), (.5, "#C67C3C88"), (1, "#D1833E00")), .55)])


frente("frente_longe", 34, False)
tras("tras_longe", 56, False)

# ---- rabo: pluma erguida ----
rabo = [(212, 384), (170, 360), (138, 322), (114, 276), (90, 240), (62, 228), (40, 250), (34, 298), (48, 350), (82, 398), (130, 432), (190, 452)]
d.peca("rabo", "rabo", rabo, PELO, [(.6, 5.2), (10.6, 5.2)], guias=[(190, 410, 214), (110, 340, 230), (60, 260, 258)], semente=4, alta=1.3,
       veus=[(roda(196, 424, 180, (0, "#D9954D"), (.4, "#E2A159AA"), (1, "#E8AC6600")), .8)])

# ---- tronco: dorso reto e peito cheio, que sobe até a bochecha ----
tronco = [(470, 316), (530, 286), (578, 300), (598, 350), (594, 410), (578, 468), (540, 530), (470, 564), (400, 562), (330, 552), (262, 558), (196, 548), (156, 506), (148, 442), (172, 388), (230, 358), (310, 350), (394, 342)]
d.peca("tronco", "tronco", tronco, PELO, [(18, 11.6), (1.2, 5.6)], [(6.8, 10.8)], [(420, 390, 164), (300, 400, 170), (360, 500, 152), (250, 400, 160)], 6,
       [(DORSO, .85), (ANCA, .85), (PEITO, .85), (roda(376, 566, 150, (0, "#B8703A"), (.5, "#C67C3C88"), (1, "#E2A15900")), .8)])
# Peito: ondas que descem para a frente.
for pontos, largura, cor, alfa in (([(546, 360), (532, 404), (548, 446), (536, 500)], 24, "#CC8445", .28), ([(520, 360), (508, 408), (524, 452), (512, 506)], 26, CLARO, .45),
                                   ([(574, 356), (562, 398), (574, 436), (556, 484)], 24, CLARO, .6)):
    f("tronco", fita(pontos, largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.4, cor), (1, cor)), dentro="tronco", alfa=alfa)
# A sombra da cabeça tem osso próprio: com o focinho no chão ela some, para não ficar uma mancha na nuca.
f("pescoco", elipse(490, 310, 160, 160), roda(490, 310, 160, (0, "#A05A27"), (.5, "#AD6730EE"), (.7, "#C0773A88"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.65)

tras("tras", 0, True)
frente("frente", 0, True)
cabeca(d, "tronco", [190, 54, -6, 480, 390, CABECA / CORPO])
desenho = d.pronto()
# Onde ele encosta no chão: osso, meio e largura de cada sola. É daí que sai a sombra.
desenho["solas"] = [[f"{p}_canela", x, 668, 116] for p, x in (("frente_longe", 535), ("tras_longe", 291), ("tras", 235), ("frente", 501))]
