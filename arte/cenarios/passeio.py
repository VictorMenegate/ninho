"""O passeio: quatro camadas que rolam cada uma no seu passo e emendam nas laterais.

Tudo é montado uma vez e repetido dos dois lados, então a sombra e o objeto cortados numa beira continuam na outra.
"""
from natureza import *
from palco import luz_do_dia, olhar_reto

VOLTA = 10.8
CASAS = (("FF9E8F", "D9483C", "FFF3DC"), ("9CC2FF", "3F6BFF", "FFF3DC"), ("FFD98A", "E8843C", "8A5430"), ("CDB4FF", "7A48E8", "FFF3DC"), ("FFF1DC", "E8604F", "3F6BFF"))
GRAMA = "63CB70", "57C06B"


def _repetir(volta):
    for ob in [o for o in bpy.data.objects if o.type == "MESH"]:
        for lado in (-1, 1):
            n = ob.copy()
            n.location.x += lado * volta
            bpy.context.collection.objects.link(n)


def ceu_do_passeio(sobra):
    luz_do_dia()
    ceu((.04, "4FB2F7"), (.45, "A5DEFF"), (.72, "E9F8FF"))
    for x, z, tam, s in ((-1.6, 3.35, .62, 1), (1.5, 2.5, .8, 2), (-.55, 1.35, .5, 3), (2.2, .55, .46, 6), (-2.0, .1, .7, 8)):
        nuvem((x, 40, z), tam, semente=s)
    _repetir(VOLTA / 2)
    olhar_reto(max(VOLTA, VOLTA / 2 * sobra), 0, 0)


def longe(sobra):
    luz_do_dia(.98)
    olhar_reto(VOLTA * sobra, 1.72, 4)
    for x, y, r, alto, cor in ((-3.6, 14, 3.4, 1.7, "96D1CF"), (.6, 15, 3.3, 1.95, "A2D9D6"), (4.2, 14, 2.9, 1.5, "96D1CF"),
                               (-5.2, 8, 2.9, 1.5, "8FD9AE"), (-1.4, 8, 3.2, 1.75, "9BE0B5"), (2.7, 8, 3.0, 1.45, "8FD9AE")):
        esfera((x, y, -.6), (r, 2.2, alto + .6), material(cor, .8))
    for i, (x, z, tam) in enumerate(((-4.6, .82, .98), (-3.25, .78, .82), (-.75, .95, 1.02), (.62, .82, .86), (3.35, .74, 1.0))):
        mover(casinha(*CASAS[i], tam), (x, 5.4, z), (0, 0, (-14, 10, -8, 14, 10)[i]))
    for i, (x, z, tam) in enumerate(((-5.35, .6, .5), (-2.35, .8, .5), (-1.75, .9, .4), (1.6, .7, .55), (2.3, .72, .42), (4.5, .62, .52))):
        cor = ("6CC993", "5FBF8C")[i % 2]
        mover(pinheiro(cor) if i % 3 == 1 else arvore(cor, "A97650"), (x, 5.2, z), escala=tam)
    beira = lambda x, y: .95 + .13 * np.sin(x * 2 * pi / VOLTA * 2 + 1) + .07 * np.sin(x * 2 * pi / VOLTA * 5) - .14 * np.clip(3.4 - y, 0, 9) ** 1.5 - .3 * np.clip(y - 4.4, 0, 9)
    terreno(beira, (-VOLTA / 2, VOLTA / 2), (-1.5, 6), manchado("84D79C", "79CF94", 1.6, brilho=.05, volta=VOLTA), (161, 60))
    _repetir(VOLTA)


def _poste():
    p = girar(arredondar([(0, 0), (.17, 0), (.15, .16), (.055, .26), (.05, 2.1), (0, 2.1)], .04, fechado=False), "3A3F8F")
    p += girar(arredondar([(0, 2.08), (.15, 2.1), (.12, 2.2), (0, 2.2)], .03, fechado=False), "3A3F8F")
    p += esfera((0, 0, 2.38), (.2, .2, .22), material("FFE9A8", .3, brilho=.5))
    return p + girar(arredondar([(0, 2.7), (.05, 2.68), (.24, 2.53), (.22, 2.49), (0, 2.49)], .04, fechado=False), "3A3F8F")


def _hidrante():
    p = girar(arredondar([(0, 0), (.24, 0), (.24, .09), (.17, .1), (.17, .5), (.22, .51), (.22, .59), (.17, .6), (.12, .76), (0, .8)], .035, fechado=False), CORAL)
    p += esfera((0, 0, .8), .06, MEL)
    for x in (-1, 1):
        p += mover(girar(arredondar([(0, 0), (.09, 0), (.09, .1), (0, .1)], .02, fechado=False), MEL, voltas=32), (x * .15, 0, .36), (0, x * 90, 0))
    return p + mover(girar(arredondar([(0, 0), (.11, 0), (.11, .1), (0, .1)], .03, fechado=False), MEL, voltas=32), (0, -.14, .34), (90, 0, 0))


def _correio():
    p = caixa((0, 0, .4), (.1, .1, .8), .03, "FFF6EC")
    caixinha = placa(np.array([(-.2, 0), (.2, 0), (.2, .2)] + [(.2 * math.cos(t), .2 + .2 * math.sin(t)) for t in np.linspace(.1, pi - .1, 14)] + [(-.2, .2)]), .62, .04, "4C7DFF")
    p += mover(caixinha, (0, 0, .76), (0, 0, 68))
    p += caixa((.05, -.24, 1.12), (.05, .05, .3), .02, CORAL) + caixa((.13, -.24, 1.22), (.16, .05, .12), .02, CORAL)
    return p


def perto(sobra):
    luz_do_dia()
    olhar_reto(VOLTA * sobra, 1.62, 8)
    mover(arvore("43B96C", TERRA, [(-.5, -.5, 2.0), (.15, -.75, 2.45), (.55, -.5, 2.6)]), (-3.9, .4, .1), escala=.98)
    mover(arvore("37AE6B"), (1.55, .5, .1), (0, 0, 180), .9)
    mover(pinheiro("2F9E7A"), (4.55, .5, .1), escala=.93)
    mover(pinheiro("3BAE84"), (3.75, .7, .1), escala=.66)
    cerca(-2.7, .4, 0, "FFF6EC", .443, 1.0)
    cerca(2.45, 3.33, .1, "FFF6EC", .44, 1.0)
    mover(_poste(), (-5.0, -.2, .1))
    mover(_poste(), (.85, -.2, .1))
    mover(_hidrante(), (-3.0, -.4, .2), (0, 0, 14))
    mover(_correio(), (2.35, -.35, .08), escala=1.02)
    for x, tam, cor, s in ((-4.55, .72, "4CC36B", 1), (-2.1, .6, "3DB368", 2), (.0, .66, "4CC36B", 3), (3.1, .62, "3DB368", 4), (4.8, .52, "4CC36B", 5)):
        mover(moita(cor, tam, s), (x, -.25, .06))
    for i, x in enumerate((-4.2, -3.45, -2.55, -1.55, -.85, -.55, .5, 1.25, 1.95, 2.8, 3.6, 4.15, 4.75)):
        mover(flor((ROSA, BRANCO, MEL, "B79BFF", CORAL)[i % 5], CORAL if i % 5 == 2 else MEL, .82 + .1 * (i % 3)), (x, -.55 - .1 * (i % 2), .05))
        mover(tufo("4DBB69", .8, i), (x + .32, -.6, .06))
    relva = lambda x, y: .16 + .05 * np.sin(x * 2 * pi / VOLTA * 4) + .03 * np.sin(x * 2 * pi / VOLTA * 9 + 1) - .12 * np.clip(y - 1, 0, 9) ** 2
    terreno(relva, (-VOLTA / 2, VOLTA / 2), (-4, 3), manchado(*GRAMA, 1.6, volta=VOLTA), (161, 40))
    _repetir(VOLTA)


def chao(sobra):
    """De cima para baixo: grama, guia, calçada, guia, grama."""
    luz_do_dia()
    olhar_reto(VOLTA * sobra, 0, 32)
    sobe = lambda v: (1.6 - v * 3.2) / math.sin(math.radians(32))
    terreno(lambda x, y: x * 0 + .02 * np.sin(x * 2 * pi / VOLTA * 3) * np.sin(y), (-VOLTA / 2, VOLTA / 2), (-6, 6), manchado(*GRAMA, 1.6, volta=VOLTA), (161, 100))
    de, ate = sobe(.62), sobe(.17)
    meio, fundo = (de + ate) / 2, ate - de
    caixa((0, meio, -.02), (VOLTA, fundo, .1), .001, "8F82BF")
    n = 9
    for i in range(n):
        x = (i + .5 - n / 2) * VOLTA / n
        for j in range(2):
            caixa((x, meio + (j - .5) * fundo / 2, .02), (VOLTA / n - .05, fundo / 2 - .05, .14), .05, ("C3B6EA", "B7A9E3")[(i * 2 + i // 3 + j) % 2])
        for y in (de - .1, ate + .1):
            caixa((x, y, .03), (VOLTA / n - .03, .2, .24), .07, "E9E1FF")
    s = random.Random(3)
    for i in range(11):
        x, y = s.uniform(-5.3, 5.3), sobe(s.choice((.72, .78, .84, .92)))
        mover(tufo("4DBB69", .8, i), (x, y, 0))
        if i % 2:
            mover(flor((ROSA, BRANCO, MEL)[i % 3], CORAL if i % 3 == 2 else MEL, .7), (x + .4, y - .1, 0))
    _repetir(VOLTA)
