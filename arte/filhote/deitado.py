"""O filhote deitado de barriga, com o queixo perto do chão."""
from cabeca import CONTRALUZ, CREME, Desenho, cabeca, linha, roda
from tracado import caminho, elipse, forma, mecha, peluda, suave

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (350, 668))
osso("tronco", (350, 668), "tudo")
osso("rabo", (150, 640), "tudo")
osso("braco_e", (330, 640), "tudo")
osso("braco_d", (470, 640), "tudo")

tronco = [(120, 630), (100, 580), (108, 520), (146, 468), (214, 436), (310, 424), (410, 430), (500, 458), (566, 506), (600, 566), (604, 624), (560, 662), (350, 672), (160, 664)]
f("tronco", peluda(tronco, [(0.4, 4, 16, 38, -1), (7, 10.6, 16, 38, 1)], 11),
  linha(100, 0, 606, 0, (0, CONTRALUZ), (.05, CREME), (.2, "#FACE88"), (.55, "#F0AE5A"), (.85, "#FBD794"), (1, CONTRALUZ)), id="tronco")
f("tronco", forma([(100, 600), (350, 610), (610, 600), (610, 690), (90, 690)]), linha(0, 600, 0, 672, (0, "#D98A3F00"), (1, "#CF8240")), dentro="tronco")
coxa = [(128, 660), (112, 606), (128, 546), (176, 510), (236, 512), (280, 556), (290, 612), (270, 662), (200, 670)]
f("tronco", peluda(coxa, [(3.6, 6.6, 10, 34, 1)], 5), linha(112, 520, 285, 650, (0, CREME), (.35, "#FBD794"), (1, "#E9A24F")), id="coxa")
f("tronco", forma([(150, 664), (156, 642), (190, 632), (232, 634), (262, 646), (266, 664), (210, 671)]), linha(0, 632, 0, 672, (0, CONTRALUZ), (1, "#F8CA80")))

rabo = [(168, 646), (120, 634), (70, 612), (26, 612), (-8, 630), (-26, 652), (10, 664), (60, 670), (120, 672), (170, 668)]
f("rabo", peluda(rabo, [(0, 5, 11, 36, 1.3), (5, 9, 5, 36, -1.2)], 3), linha(0, 606, 30, 672, (0, CONTRALUZ), (.5, "#FBD794"), (1, "#E2974A")), id="rabo")
f("rabo", mecha(150, 654, 120, 11, 184, .05), "#E2974A", dentro="rabo", alfa=.5)

f("tronco", elipse(380, 470, 170, 170), roda(380, 470, 170, (0, "#B8652C"), (.6, "#C97A38CC"), (1, "#E9A25200")), dentro="tronco")
for lado, x in (("e", 316), ("d", 470)):
    b = f"braco_{lado}"
    f(b, forma([(x - 62, 648), (x - 50, 618), (x - 6, 606), (x + 40, 612), (x + 64, 640), (x + 54, 664), (x, 671), (x - 48, 667)]), linha(0, 606, 0, 672, (0, CONTRALUZ), (.55, "#FFE9BC"), (1, "#F8CA80")), id=b)
    for dx in (-18, 22):
        f(b, caminho(suave([(x + dx, 632), (x + dx - 4, 648), (x + dx - 1, 662)], False), False), "#B06A34", traco=4.5, alfa=.8)

cabeca(d, "tudo", [30, 222, 0, 355, 330])
desenho = d.pronto()
