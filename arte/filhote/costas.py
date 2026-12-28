"""O filhote de costas, correndo para longe: a garupa na frente, a cabeça por cima dela e as solas que aparecem no galope."""
from cabeca import ALMOFADA, BORDA, CABECA, CLARO, PATA, SOMBRA, Desenho, linha, pelagem, roda
from tracado import elipse, fios, fita, forma, franja, pelo

d = Desenho()
osso, f = d.osso, d.f
MEIO = 335
LADOS_DELE = (("e", -1), ("d", 1))


def m(s, *pts):
    """Pontos contados do meio dele, para o lado [s]."""
    return [(MEIO + s * x, y) for x, y in pts]


osso("tudo", (MEIO, 668))
osso("tronco", (MEIO, 540), "tudo")
osso("nuca", (MEIO, 350), "tronco")
osso("cabeca", (361, 318), "nuca", [-26, 40, 0, 361, 318, CABECA * .91])
for lado, s in LADOS_DELE:
    osso(f"orelha_{lado}", (361 + s * 88, 138), "cabeca")
    osso(f"mao_{lado}", (MEIO + s * 46, 520), "tronco")
    osso(f"perna_{lado}", (MEIO + s * 84, 668), "tudo")
osso("garupa", (MEIO, 580), "tudo")
for lado, s in LADOS_DELE:
    osso(f"coxa_{lado}", (MEIO + s * 70, 430), "garupa")
    osso(f"sola_{lado}", (MEIO + s * 84, 668), "tudo")
osso("rabo", (MEIO, 424), "garupa")

PELO = pelagem(MEIO, 490, 300)
SOME = CLARO + "00"


def lados(meia):
    """A luz contorna: os dois lados clareiam por igual."""
    return linha(MEIO - meia, 0, MEIO + meia, 0, (0, CLARO), (.2, SOME), (.8, SOME), (1, CLARO))


# ---- patas da frente, na sombra do corpo ----
for lado, s in LADOS_DELE:
    f(f"mao_{lado}", forma(m(s, (18, 500), (22, 580), (15, 622), (20, 644), (45, 650), (70, 644), (77, 622), (70, 580), (74, 500))), linha(0, 520, 0, 650, (0, "#A9632F"), (.55, "#C98343"), (1, "#EDB772")))

# ---- costas: dos ombros até sumir atrás da garupa ----
ombro = [(0, 300), (62, 306), (104, 336), (124, 384), (128, 440), (112, 496), (60, 526)]
tronco = m(1, *ombro) + m(-1, *ombro[:0:-1])
d.peca("tronco", "tronco", tronco, PELO, [(1.8, 4.8)], semente=6, meio=MEIO, veus=[(lados(124), .85)])
f("tronco", elipse(MEIO, 350, 150, 150), roda(MEIO, 350, 150, (0, "#B8703A"), (.45, "#C67C3CBB"), (1, "#E2A15900")), dentro="tronco", alfa=.7)

# ---- cabeça por trás: nuca redonda, e as orelhas saindo do lado dela ----
d.tom = (1, 1, 1)
CX = 361
orelha = [(-62, 104), (-96, 104), (-132, 116), (-168, 140), (-196, 172), (-212, 210), (-212, 250), (-196, 282), (-168, 298), (-138, 290), (-112, 266), (-92, 232), (-78, 190), (-66, 150)]
for lado, s in LADOS_DELE:
    o, x = f"orelha_{lado}", lambda dx: CX - s * dx
    p = lambda *pts: [(x(a), b) for a, b in pts]
    f(o, pelo(p(*orelha), (1, 6.4, 6, 54, 10, 3), (9.6, 7.2, 3, 44, 9, 5)), linha(x(-190), 140, x(-120), 280, (0, "#FCDCA4"), (.25, "#F2BC70"), (.6, "#DF9649"), (1, "#CC7A39")), id=o)
    f(o, elipse(x(-138), 246, 84, 84), roda(x(-138), 246, 84, (0, "#C46E30"), (.35, "#C77333BB"), (.7, "#CE7E3D44"), (1, "#D68C4A00")), dentro=o, alfa=.55)
    f(o, fios([(*p((-92, 118), (-150, 136), (-192, 196)), 12), (*p((-92, 134), (-138, 154), (-172, 208)), 9), (*p((-88, 156), (-116, 178), (-140, 226)), 8)]), "#FFE6B8", dentro=o, alfa=.7)

d.tom = SOMBRA
meia = [(0, 66), (48, 75), (87, 100), (111, 138), (119, 184), (115, 230), (97, 274), (58, 306)]
nuca = [(CX + x, y) for x, y in meia] + [(CX, 316)] + [(CX - x, y) for x, y in meia[:0:-1]]
f("cabeca", pelo(nuca, (1.7, 3.5, 3, 50, 9, 2), (4.6, 7.8, 5, 50, 12, 7), meio=CX), roda(CX, 214, 178, (0, "#E2A159"), (.3, "#E8AC66"), (.58, "#F0BB78"), (.82, "#F8CF95"), (1, CLARO)), id="nuca")
f("cabeca", elipse(CX, 352, 130, 130), roda(CX, 352, 130, (0, "#C67C3C"), (.45, "#CF8842CC"), (1, "#E2A15900")), dentro="nuca", alfa=.6)
# Do alto da cabeça o pelo desce para a nuca.
for pontos, largura, cor, alfa in (([(CX + 20, 94), (CX + 45, 142), (CX + 49, 208)], 18, "#FFE9C2", .32),
                                   ([(CX + 70, 122), (CX + 83, 174), (CX + 75, 232)], 15, "#CC8445", .16)):
    d.par(CX, "cabeca", fita(pontos, largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.35, cor), (1, cor)), dentro="nuca", alfa=alfa)
f("cabeca", fita([(CX, 144), (CX, 206), (CX, 272)], 18), linha(0, 144, 0, 272, (0, "#FFE9C200"), (.35, "#FFE9C2"), (1, "#FFE9C2")), dentro="nuca", alfa=.3)

# ---- pernas de trás ----
for lado, s in LADOS_DELE:
    f(f"perna_{lado}", forma(m(s, (52, 530), (56, 588), (56, 618), (46, 642), (50, 660), (68, 669), (98, 669), (119, 661), (124, 642), (114, 618), (112, 588), (122, 530))),
      linha(0, 560, 0, 668, (0, "#C67C3C"), (.4, "#E8AC66"), (.75, "#FAD59E"), (1, "#EDB46F")))

# ---- garupa e coxas: uma peça só para os olhos ----
meia = [(0, 384), (54, 388), (100, 406), (134, 440), (148, 484), (144, 530), (120, 562), (76, 574)]
garupa = m(1, *meia) + [(MEIO, 566)] + m(-1, *meia[:0:-1])
ENTRE = roda(MEIO, 604, 118, (0, "#A05A27"), (.45, "#B06830DD"), (.75, "#C67C3C55"), (1, "#E2A15900"))
d.peca("garupa", "garupa", garupa, PELO, [(1, 6)], semente=6, meio=MEIO, veus=[(lados(150), .85), (ENTRE, .95)])
for lado, s in LADOS_DELE:
    b = f"coxa_{lado}"
    coxa = m(s, (52, 414), (96, 416), (132, 442), (149, 486), (147, 532), (132, 570), (104, 592), (68, 594), (38, 576), (20, 540), (18, 490), (28, 444))
    d.peca(b, b, coxa, PELO, [(2, 5.6)], semente=3, veus=[(lados(150), .85), (ENTRE, .8)])
    # As calças do golden: o pelo comprido e claro que cai da coxa sobre a perna.
    alto = [(30, 540), (42, 500), (80, 480), (118, 498), (134, 540)]
    pontas = [((124, 598), (110, 566)), ((100, 616), (86, 578)), ((72, 622), (60, 576)), ((46, 604), (30, 540))]
    if s < 0:
        alto, pontas = alto[::-1], [((46, 604), (60, 576)), ((72, 622), (86, 578)), ((100, 616), (110, 566)), ((124, 598), (134, 540))]
    f(b, franja(m(s, *alto), [(m(s, p)[0], m(s, v)[0]) for p, v in pontas]), roda(MEIO + s * 84, 626, 138, (0, BORDA), (.42, "#FFE3B8"), (.7, "#F8CF9599"), (1, "#F0BB7800")))

# ---- rabo: curto e em foice, nasce da garupa sem emenda e passa do ombro quando abana ----
f("garupa", elipse(MEIO, 430, 64, 64), roda(MEIO, 430, 64, (0, "#B8703A"), (.4, "#C67C3C99"), (1, "#E2A15900")), dentro="garupa", alfa=.6)
rabo = [(310, 450), (298, 402), (306, 346), (338, 296), (390, 266), (448, 260), (490, 282), (494, 314), (462, 336), (424, 358), (394, 392), (372, 434), (350, 460)]
d.peca("rabo", "rabo", rabo, linha(324, 454, 484, 282, (0, "#E2A15900"), (.12, "#E2A159"), (.4, "#EDB46F"), (.72, "#FAD59E"), (1, BORDA)), [(1.4, 5.6), (8.4, 11.4)], semente=4, alta=1.6)
f("rabo", fios([((328, 426), (330, 350), (408, 288), 12), ((352, 424), (364, 360), (440, 302), 10)]), "#FFF1D6", dentro="rabo", alfa=.5)

# ---- solas: aparecem quando a perna sai para trás ----
for lado, s in LADOS_DELE:
    b = f"sola_{lado}"
    f(b, forma(m(s, (58, 540), (46, 584), (38, 620), (44, 650), (64, 664), (88, 667), (112, 663), (129, 646), (131, 618), (122, 582), (110, 540))),
      linha(0, 540, 0, 666, (0, "#EDB46F00"), (.22, "#F0BB78"), (.5, "#FFE3B8"), (1, BORDA)), id=b)
    f(b, elipse(MEIO + s * 84, 608, 25, 19), ALMOFADA, dentro=b)
    for dx, y in ((54, 631), (72, 646), (97, 646), (115, 630)):
        f(b, elipse(MEIO + s * dx, y, 9, 10), ALMOFADA, dentro=b)

desenho = d.pronto()
desenho["repouso"] = {f"sola_{l}": {"alfa": 0} for l in "ed"}
# Onde ele encosta no chão: osso, meio e largura de cada sola. É daí que sai a sombra.
desenho["solas"] = [["mao_e", 289, 646, 66], ["mao_d", 381, 646, 66], ["perna_e", 250, 668, 90], ["perna_d", 420, 668, 90]]
