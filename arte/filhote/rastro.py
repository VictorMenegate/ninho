"""O filhote de perfil com o focinho no chão, seguindo um cheiro: o pescoço estica para a frente e a cara é a do perfil, abaixada."""
import re

from cabeca import CABECA, Desenho, cabeca, roda
from de_lado import ANCA, DORSO, PELO, SOLAS, frente, rabo, tras
from tracado import elipse

# Quanto a cabeça pende para a frente. As orelhas descontam e caem para o chão.
GIRO = 21

d = Desenho()
osso, f = d.osso, d.f
osso("tudo", (340, 668), base=[-78, 0, 0, 340, 668, 1])
osso("tronco", (340, 460), "tudo")
osso("rabo", (178, 420), "tronco")

frente(d, "frente_longe", 34, False)
tras(d, "tras_longe", 56, False)
rabo(d)

# ---- tronco: a anca é o ponto mais alto, e dali as costas descem até a nuca ----
tronco = [(470, 366), (520, 372), (566, 396), (588, 444), (574, 500), (536, 546), (470, 566), (400, 562), (330, 552), (262, 558), (196, 548), (156, 506), (148, 442), (172, 388), (230, 356), (310, 348), (394, 354)]
d.peca("tronco", "tronco", tronco, PELO, [(18, 11.6), (1.2, 2.4)], [(6.8, 10.8)], [(420, 400, 168), (300, 400, 170), (360, 500, 152), (250, 400, 160)], 6,
       [(DORSO, .85), (ANCA, .85), (roda(376, 566, 150, (0, "#B8703A"), (.5, "#C67C3C88"), (1, "#E2A15900")), .8)])
f("tronco", elipse(590, 470, 170, 170), roda(590, 470, 170, (0, "#A05A27"), (.5, "#AD6730EE"), (.7, "#C0773A88"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.5)

tras(d, "tras", 0, True)
frente(d, "frente", 0, True)


# ---- a cabeça de sempre, olhando para o chão: a testa cresce, a cara desce e o queixo some atrás do focinho ----
osso("apoio", (612, 452), "tronco", base=[596 - 361, 510 - 200, 0, 0, 0, 1])
cabeca(d, "apoio", [0, 0, GIRO, 361, 200, CABECA])
for forma in d.formas:
    if forma["osso"] == "cabeca":
        forma["d"] = re.sub(r"(-?[\d.]+),(-?[\d.]+)", lambda m: f"{m[1]},{min(float(m[2]), 190 + (float(m[2]) - 190) * .68):.1f}", forma["d"])
# De cabeça baixa as covinhas do riso cairiam fora da bochecha.
covinhas = [forma for forma in d.formas if forma["osso"] == "sorriso" and "traco" not in forma]
d.formas = [forma for forma in d.formas if forma not in covinhas]

desenho = d.pronto(
    rosto={"x": 6, "y": 44}, nariz={"x": 4, "y": 17}, queixo={"alfa": 0},
    orelha_e={"graus": -GIRO - 8}, orelha_d={"graus": -GIRO + 16, "sy": .92},
)
desenho["solas"] = SOLAS
