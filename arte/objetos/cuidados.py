"""O que se usa para cuidar do filhote e brincar com ele."""
import numpy as np

from pecas import *


def pote(cor, fundo):
    """Potinho de base larga, com um osso na frente."""
    fora = arredondar([(0, -.42), (1.08, -.42), (.86, .36), (.72, .36), (.62, -.08), (0, -.1)], .12, fechado=False)
    enfeite = mover(osso(BRANCO, .42, .085, .12), (0, -1.0, -.05), (-15, 0, 0))
    dentro = girar([(0, -.02), (.6, -.02), (.66, .0)], fundo)
    beirada = tubo([(.79 * math.cos(t), .79 * math.sin(t), .33) for t in np.linspace(0, 2 * pi, 80)[:-1]], .1, BRANCO, fechado=True)
    return girar(fora, cor) + dentro + beirada + enfeite


def tigela():
    return pote(MEL, "E8A02C")


def almofada():
    c = [(-1, -1), (-.5, -.86), (0, -.82), (.5, -.86), (1, -1), (.86, -.5), (.82, 0), (.86, .5), (1, 1), (.5, .86), (0, .82), (-.5, .86),
         (-1, 1), (-.86, .5), (-.82, 0), (-.86, -.5)]
    fofo = inflar(curva(c, fechado=True), .56, ROXO, borda=.12, fofo=160)
    vivo = tubo([(x, 0, z) for x, z in curva(c, fechado=True) * .985], .06, "C9A8FF", fechado=True)
    t = np.linspace(-2.2, 2.2, 16)
    u = np.linspace(1.75, -1.75, 14)
    lua = np.vstack([np.stack([-np.cos(t), np.sin(t)], 1), np.stack([.42 - .72 * np.cos(u), .8 * np.sin(u)], 1)]) * .4
    return mover(fofo + vivo + mover(inflar(arredondar(lua, .06, 4), .1, MEL), (.03, -.55, 0)), giro=(-24, -8, 0))


def esponja():
    macia = caixa((0, 0, .12), (1.9, 1.1, .74), .24, "FFD23F")
    aspera = caixa((0, 0, -.36), (1.94, 1.14, .34), .14, VERDE)
    poros = []
    for x, z, r in ((-.72, .2, .05), (-.55, -.02, .07), (-.3, .16, .045), (-.12, -.04, .06), (.1, .12, .05), (.32, -.05, .07),
                    (.52, .15, .05), (.72, .0, .055)):
        poros += esfera((x, -.545, z), (r * 1.3, .025, r), "E9AE22")
    espuma = []
    for x, y, z, r in ((-.62, -.2, .52, .3), (-.2, -.1, .68, .42), (.3, -.15, .54, .32), (-.85, -.2, .42, .2), (.02, -.45, .42, .26),
                       (-.38, -.5, .4, .2), (.55, .1, .5, .24)):
        espuma += esfera((x, y, z), r, BRANCO)
    bolhas = esfera((.72, -.2, .98), .2, "AEE0FF") + esfera((1.0, -.1, .68), .12, "AEE0FF") + esfera((.38, -.1, 1.22), .1, "AEE0FF")
    return macia + aspera + poros + fundir(espuma, BRANCO, suave=3) + bolhas


def chuveiro():
    sino = girar(arredondar([(0, .62), (.2, .62), (.26, .34), (.92, .02), (.92, -.14), (0, -.14)], .13, fechado=False), PRATA)
    aro = girar(arredondar([(0, -.1), (.98, -.1), (.98, -.3), (0, -.3)], .08, fechado=False), ROXO)
    cano = tubo(arredondar([(0, 0, .55), (0, 0, 1.12), (.95, 0, 1.12)], .32, fechado=False), .13, PRATA)
    base = mover(girar(arredondar([(0, 0), (.3, 0), (.3, .16), (0, .16)], .07, fechado=False), ROXO), (.95, 0, 1.12), (0, 90, 0))
    pingos = []
    for x, y, z, r in ((-.6, 0, -.66, .28), (0, -.1, -.7, .3), (.6, 0, -.64, .28), (-.3, 0, -1.14, .3), (.32, 0, -1.16, .3)):
        pingos += gota((x, y, z), r * 1.45, "8CDCFF")
    return sino + aro + cano + base + pingos


def bolinha():
    t = np.linspace(0, 2 * pi, 161)[:-1]
    costura = np.stack([.72 * np.cos(t) + .28 * np.cos(3 * t), .72 * np.sin(t) - .28 * np.sin(3 * t), 2 * math.sqrt(.72 * .28) * np.sin(2 * t)], 1)
    return mover(esfera((0, 0, 0), 1, "C9EB2E") + tubo(costura * .985, .075, BRANCO, fechado=True), giro=(62, 20, 25))


def corda():
    # Comprida, de três fios e com o mesmo fio nos nós: curta e de pontas abertas ela vira uma bala.
    cores = (CEU, CREME, CORAL)
    t = np.linspace(-1.12, 1.12, 200)
    fios = []
    for i, cor in enumerate(cores):
        a = t * 4.8 + i * 2 * pi / 3
        fios += tubo(np.stack([t, .18 * np.sin(a), .18 * np.cos(a)], 1), .2, cor)
    for lado in (-1, 1):
        # Nó: duas voltas gordas, a de fora tombada para o outro lado.
        for x, tomba in ((.98, 18), (1.24, -18)):
            volta = tubo([(0, .29 * math.cos(u), .29 * math.sin(u)) for u in np.linspace(0, 2 * pi, 40)[:-1]], .24, CEU, fechado=True)
            fios += mover(volta, (lado * x, 0, 0), (0, lado * tomba, 0))
        for k in range(7):
            u = k * 2 * pi / 6
            y, z = (.21 * math.cos(u), .21 * math.sin(u)) if k < 6 else (0, 0)
            fios += tubo(curva([(lado * 1.3, y * .6, z * .6), (lado * 1.6, y, z), (lado * 1.86, y * 1.35, z * 1.35)]), .12, cores[1 + k % 2])
    return fios


def coleira():
    tira = girar(arredondar([(.86, -.24), (1.08, -.24), (1.08, .24), (.86, .24), (.86, -.24)], .08, fechado=False), CORAL)
    pinos = []
    for i in range(10):
        a = i * pi / 5 + pi / 10
        pinos += esfera((1.09 * math.sin(a), -1.09 * math.cos(a), 0), .11, MEL)
    argola = tubo([(.15 * math.cos(t), -1.16, -.28 + .15 * math.sin(t)) for t in np.linspace(0, 2 * pi, 24)[:-1]], .055, PRATA, fechado=True)
    medalha = mover(inflar(redondo(.58), .15, OURO, borda=.6), (0, -1.2, -.92)) + patinha((0, -1.35, -.9), .56, BRANCO, .07)
    return tira + pinos + argola + medalha


OBJETOS = dict(tigela=tigela, almofada=almofada, esponja=esponja, chuveiro=chuveiro, bolinha=bolinha, corda=corda, coleira=coleira)
