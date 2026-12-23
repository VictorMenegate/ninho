"""A sala: o quarto do filhote."""
from natureza import *
from palco import Olho, ambiente, lampada, olhar, sol


def _janela(em):
    larg, alto = 1.3, 1.75

    def arco(borda):
        a, t = larg / 2 - borda, np.linspace(0, pi, 24)
        base = [(-a, borda), (a, borda)]
        return np.array(base + [(a * math.cos(q), alto - larg / 2 + a * math.sin(q)) for q in t])

    p = placa([arco(0), arco(.15)], .24, .06, BRANCO)
    p += mover(placa(arco(.1), .04, .01, degrade((.2, "8FD6FF"), (.36, "FFF3C4"))), (0, .06, 0))
    p += caixa((0, -.02, alto / 2), (.07, .1, alto - .2), .03, BRANCO) + caixa((0, -.02, .86), (larg - .2, .1, .07), .03, BRANCO)
    p += caixa((0, -.12, -.03), (larg + .3, .42, .13), .05, BRANCO)
    vaso = girar(arredondar([(0, 0), (.13, 0), (.17, .24), (.1, .24), (0, .2)], .03, fechado=False), CORAL)
    vaso += copa([(0, 0, .36, .16), (-.12, 0, .3, .11), (.12, 0, .3, .12)], FOLHA)
    for x, z in ((-.12, .42), (.04, .52), (.15, .4)):
        vaso += esfera((x, -.12, z), .045, ROSA)
    return mover(p + mover(vaso, (.36, -.16, .03)), em)


def _planta():
    p = girar(arredondar([(0, 0), (.36, 0), (.48, .72), (.38, .72), (.36, .6), (0, .6)], .07, fechado=False), ROXO)
    p += girar(arredondar([(.4, .6), (.53, .6), (.55, .78), (.42, .78)], .05), ROXO)
    p += esfera((0, 0, .62), (.38, .38, .06), TERRA)
    for i, (graus, comprida, gira) in enumerate(((-48, 1.05, 10), (46, 1.1, -12), (-22, 1.5, 0), (20, 1.42, 6), (0, 1.75, 0), (-70, .7, 0), (68, .75, 0))):
        folha = arredondar([(0, 0), (.27, .4), (.2, .85), (0, 1.1), (-.2, .85), (-.27, .4)], .3)
        f = mover(inflar(folha, .045, "3DAE67" if i % 2 else "2F9A5C", borda=.6), escala=comprida * .92)
        f += mover(tubo([(0, 0, -.35), (0, -.03, .9)], np.linspace(.03, .016, 2), "57C47E"), escala=comprida * .92)
        p += mover(f, (0, -.12 * (i % 3), .82), (-8 + 6 * (i % 3), graus, gira))
    return p


def _caminha():
    p = tubo([(1.05 * math.cos(t), .72 * math.sin(t), .3) for t in np.linspace(0, 2 * pi, 60)[:-1]], .3, "5B6FE8", fechado=True)
    p += esfera((0, 0, .2), (.95, .64, .2), CREME)
    p += mover(osso(BRANCO, .34, .07, .1), (.25, -1.0, .32), (10, 0, 0))
    almofada = inflar(retangulo(.8, .55, .2), .17, CORAL)
    return p + mover(almofada, (-.1, .25, .62), (-24, 8, 0))


def _tapete(em, raio):
    p, z = [], 0
    for r, cor in ((1, CREME), (.86, "F2766B"), (.66, CREME), (.54, "F2766B")):
        z += .02
        p += girar(arredondar([(0, z), (raio * r, z), (raio * r, z + .06), (0, z + .06)], .03, fechado=False), cor)
    for i in range(44):
        a = i / 44 * 2 * pi
        p += esfera((raio * 1.02 * math.cos(a), raio * 1.02 * math.sin(a), .05), .075, CREME)
    return mover(p, em)


def sala():
    olho = Olho(3.6)
    olhar(olho)
    parede = placa(np.array([(-6, -.5), (6, -.5), (6, 12), (-6, 12)]), .1, .01, material("8FA6F2", .7))
    p = mover(parede, (0, .12, 0))
    for i in range(-6, 7):
        p += caixa((i * .56, .02, .85), (.53, .12, 1.7), .045, "C9D5FF")
    p += caixa((0, -.05, 1.78), (12, .26, .16), .06, BRANCO) + caixa((0, -.05, .14), (12, .22, .3), .06, BRANCO)
    tons = ["C27B48", "CC8650", "B97243", "C67F4B"]
    for i in range(-9, 10):
        p += caixa((i * .62, -4, -.1), (.6, 9, .2), .035, material(tons[i * 7 % 4], .5))

    # O vão das tábuas vê isto, e não a luz do ambiente.
    p += caixa((0, -4, -.3), (14, 10, .1), .01, "6E4026")
    janela = olho.em(.5, .32)
    clarao((janela[0], .04, janela[2]), 2.1, "FFEFC2", .5)
    p += _janela(olho.em(.5, .395))
    x, y, _ = olho.chao(.5, .748)
    p += _tapete((x, y, 0), 1.72)
    p += mover(_caminha(), olho.chao(.13, .668), (0, 0, 8))
    p += mover(_planta(), olho.chao(.9, .662), escala=1.02)

    bola = esfera((0, 0, 0), .24, MEL) + tubo([(.243 * math.cos(t), .243 * math.sin(t), 0) for t in np.linspace(0, 2 * pi, 40)[:-1]], .03, CORAL, fechado=True)
    x, y, _ = olho.chao(.915, .745)
    p += mover(bola, (x, y, .24), (25, 35, 0))

    sol((-.75, -1.0, 1.1), 2.25, (1, .94, .84), 22)
    sol((1.2, -.9, .3), .35, (.9, .92, 1), 60)
    ambiente("FFF0EA", .62)
    lampada(olho.em(.5, .3, -1.2), 14, "FFE2A0", .6)
