"""O filhote de perfil, virado para a direita, com pernas de duas partes para galopar."""
from cabeca import CABECA, CLARO, Desenho, cabeca, linha, roda
from de_lado import ANCA, DORSO, PEITO, PELO, SOLAS, frente, rabo, tras
from tracado import elipse, fita

# De lado o corpo aparece inteiro: encolhido como o de frente, ele ficava pequeno para a cabeça.
CORPO = 1

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (340, 668), base=[-36, 0, 0, 340, 668, CORPO])
osso("tronco", (340, 460), "tudo")
osso("pescoco", (490, 310), "tronco")
osso("rabo", (178, 420), "tronco")

frente(d, "frente_longe", 34, False)
tras(d, "tras_longe", 56, False)
rabo(d)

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

tras(d, "tras", 0, True)
frente(d, "frente", 0, True)
cabeca(d, "tronco", [190, 54, -6, 480, 390, CABECA / CORPO])
desenho = d.pronto()
desenho["solas"] = SOLAS
