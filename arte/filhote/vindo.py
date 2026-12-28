"""O filhote de frente, correndo para cá: o peito na frente, as patas de trás e o rabo lá atrás."""
from cabeca import BORDA, CABECA, CLARO, CORPO, PATA, Desenho, cabeca, linha, pelagem, roda
from tracado import elipse, fios, fita, forma, franja

d = Desenho()
osso, f = d.osso, d.f
MEIO = 335
LADOS_DELE = (("e", -1), ("d", 1))


def m(s, *pts):
    """Pontos contados do meio dele, para o lado [s]."""
    return [(MEIO + s * x, y) for x, y in pts]


osso("tudo", (MEIO, 668), base=[0, 0, 0, 340, 668, CORPO])
osso("rabo", (MEIO, 460), "tudo")
osso("tronco", (MEIO, 560), "tudo")
for lado, s in LADOS_DELE:
    osso(f"tras_{lado}", (MEIO + s * 60, 520), "tudo")
    osso(f"braco_{lado}", (MEIO + s * 66, 450), "tronco")
    osso(f"pata_{lado}", (MEIO + s * 70, 612), f"braco_{lado}")

PELO = pelagem(MEIO, 480, 270)
SOME = CLARO + "00"
LADOS = linha(MEIO - 128, 0, MEIO + 128, 0, (0, CLARO), (.22, SOME), (.78, SOME), (1, CLARO))

# ---- lá atrás: o rabo e as patas de trás, na sombra do corpo ----
rabo = [(312, 470), (300, 408), (300, 344), (312, 280), (334, 224), (362, 190), (386, 206), (392, 252), (386, 312), (374, 372), (362, 428), (352, 474)]
d.peca("rabo", "rabo", rabo, linha(332, 470, 366, 196, (0, "#CF8842"), (.4, "#EDB46F"), (.75, "#FAD59E"), (1, BORDA)), [(.4, 5), (10.6, 5.6)], semente=4, alta=1.4)
for lado, s in LADOS_DELE:
    f(f"tras_{lado}", forma(m(s, (30, 500), (34, 586), (26, 622), (32, 645), (56, 651), (82, 645), (88, 622), (80, 586), (92, 500))), linha(0, 520, 0, 650, (0, "#A9632F"), (.55, "#C98343"), (1, "#EDB772")))

# ---- tronco ----
meia = [(0, 300), (66, 308), (108, 340), (127, 392), (126, 450), (112, 506), (78, 546), (30, 562)]
tronco = m(1, *meia) + [(MEIO, 566)] + m(-1, *meia[:0:-1])
d.peca("tronco", "tronco", tronco, PELO, [(1.6, 5.4), (14.4, 10.6)], semente=6, veus=[(LADOS, .85), (roda(MEIO, 590, 130, (0, "#A05A27"), (.45, "#B06830DD"), (.75, "#C67C3C55"), (1, "#E2A15900")), .9)])

# ---- pernas da frente: o ombro nasce do peito e a pata dobra no punho ----
for lado, s in LADOS_DELE:
    b, p = f"braco_{lado}", f"pata_{lado}"
    f(p, forma(m(s, (34, 612), (28, 636), (35, 657), (53, 667), (72, 664), (91, 668), (108, 661), (116, 640), (112, 614), (94, 596), (52, 596))), linha(MEIO + s * 116, 600, MEIO + s * 30, 664, *PATA), id=p)
    for x, y, c in ((52, 636, 3 * s), (73, 640, 0), (94, 637, -3 * s)):
        x = MEIO + s * x
        f(p, fios([((x + c, y), (x + c * 2, y + 13), (x, y + 29), 6)]), "#9A5426", dentro=p, alfa=.75)
    perna = m(s, (24, 452), (34, 506), (40, 560), (38, 604), (56, 622), (78, 626), (100, 618), (110, 600), (106, 556), (112, 506), (112, 452), (92, 418), (52, 420))
    d.peca(b, b, perna, PELO, [(7, 10)], semente=5, veus=[(LADOS, .85), (roda(MEIO + s * 14, 548, 92, (0, "#BE7236"), (.5, "#C67C3C88"), (1, "#D1833E00")), .7), (linha(0, 530, 0, 624, (0, SOME), (1, CLARO)), .8)])
    alto = [(38, 598), (44, 578), (72, 570), (100, 578), (108, 598)]
    pontas = [((100, 634), (88, 612)), ((78, 640), (64, 616)), ((52, 636), (38, 598))]
    if s < 0:
        alto, pontas = alto[::-1], [((52, 636), (64, 616)), ((78, 640), (88, 612)), ((100, 634), (108, 598))]
    f(b, franja(m(s, *alto), [(m(s, a)[0], m(s, v)[0]) for a, v in pontas]), linha(0, 580, 0, 640, (0, "#FAD59E00"), (.5, "#FAD59E"), (1, CLARO)))

# ---- peito: o pelo desce dos ombros e acaba em pontas mais claras ----
peito = franja(m(1, (-84, 440), (-92, 396), (-78, 344), (0, 318), (78, 344), (92, 396), (84, 440)),
               [(m(1, a)[0], m(1, v)[0]) for a, v in (((62, 498), (50, 470)), ((30, 530), (20, 494)), ((-4, 552), (-16, 496)), ((-38, 526), (-48, 472)), ((-66, 494), (-84, 440)))])
f("tronco", peito, PELO, id="peito")
f("tronco", peito, linha(0, 400, 0, 548, (0, SOME), (1, CLARO)), alfa=.8)
for pontos, largura, cor, alfa in ((m(1, (-34, 350), (-46, 400), (-26, 446), (-14, 500)), 28, "#CC8445", .28), (m(1, (44, 350), (50, 398), (32, 444), (20, 496)), 26, "#CC8445", .28),
                                   (m(1, (-66, 372), (-72, 416), (-50, 456), (-38, 500)), 24, CLARO, .5), (m(1, (74, 370), (78, 414), (58, 454), (42, 498)), 24, CLARO, .5),
                                   (m(1, (4, 340), (-10, 396), (10, 448), (0, 520)), 34, CLARO, .6)):
    f("tronco", fita(pontos, largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.4, cor), (1, cor)), dentro="peito", alfa=alfa)
f("tronco", elipse(MEIO, 320, 160, 160), roda(MEIO, 320, 160, (0, "#A05A27"), (.45, "#AD6730EE"), (.68, "#C0773A99"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.85)

cabeca(d, "tronco", [-28, 40, -6, 355, 330, CABECA / CORPO])
desenho = d.pronto()
