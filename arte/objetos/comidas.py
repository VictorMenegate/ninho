"""Comidas do filhote."""
import numpy as np

from cuidados import pote
from pecas import *


def racao():
    graos, cores = [], ["B5683A", "C97E45", "9E5630"]
    for i in range(46):
        f = (i + .5) / 46
        r, a = .64 * math.sqrt(f), i * 2.39996
        z = .4 + .44 * (1 - f)
        grao = esfera((0, 0, 0), (.17, .17, .11), cores[i % 3])
        graos += mover(grao, (r * math.cos(a), r * math.sin(a), z), (40 * math.sin(i * 1.7), 40 * math.cos(i * 2.3), 0))
    return pote(CORAL, "9E5630") + esfera((0, 0, .22), (.68, .68, .42), "9E5630") + graos


def cenoura():
    perfil = [(0, -1.25), (.1, -1.2), (.24, -.8), (.38, -.3), (.48, .2), (.5, .5), (.38, .72), (0, .76)]
    raiz = girar(curva(perfil)[:, :], "FF8126")
    riscos = []
    for z, r, a in ((.35, .5, -.5), (.05, .455, .45), (-.3, .385, -.35), (-.62, .3, .5)):
        riscos += tubo([(r * math.sin(a + t), -r * math.cos(a + t), z) for t in np.linspace(-.42, .42, 10)], .03, "D95F14")
    folha = curva([(0, 0), (.17, .3), (.2, .62), (0, .92), (-.2, .62), (-.17, .3)], fechado=True)
    ramas = []
    for g, y, e in ((-38, .04, .85), (38, .04, .85), (0, -.05, 1.05)):
        ramas += mover(inflar(folha, .13, FOLHA, borda=.5), (0, y, .62), (0, g, 0), e)
    return mover(raiz + riscos + ramas, giro=(0, 36, 0))


def biscoito():
    t = np.arange(160) / 160 * 2 * pi
    borda = np.stack([(1 + .04 * np.cos(12 * t)) * np.cos(t), (1 + .04 * np.cos(12 * t)) * np.sin(t)], 1)
    massa = inflar(borda, .26, "E3A052", borda=.62, fundo=.22, fofo=20)
    return mover(massa + patinha((0, -.25, -.04), .86, TERRA, .08), giro=(0, 0, 0))


def melancia():
    def camada(de, ate, cor, grossura, quina):
        a = np.linspace(-.62, .62, 26)
        fora = np.stack([ate * np.sin(a), -ate * np.cos(a)], 1)
        dentro = np.stack([de * np.sin(a[::-1]), -de * np.cos(a[::-1])], 1) if de else np.array([(-.09, -.06), (0, 0), (.09, -.06)])[::-1]
        return placa(np.vstack([fora, dentro]), grossura, quina, cor)

    fatia = camada(0, 1.52, "FF4F5E", .5, .09) + camada(1.5, 1.68, "F4FFD9", .52, .05) + camada(1.66, 1.95, VERDE, .56, .1)
    caroco = [(0, -.62), (-.22, -.98), (.22, -.98), (-.48, -1.26), (.02, -1.3), (.5, -1.24)]
    sementes = []
    for x, z in caroco:
        sementes += mover(esfera((0, 0, 0), (.065, .05, .11), NOITE), (x, -.25, z), (0, x * 40, 0))
    return mover(fatia + sementes, giro=(0, -14, 0))


def osso_de_carne():
    palito = osso(CREME, 2.0, .19, .3)
    carne = esfera((0, 0, 0), (.78, .6, .6), "D2643F")
    corte = []
    for x in (-1, 1):
        corte += mover(esfera((0, 0, 0), (.1, .34, .34), "FFB08F"), (x * .7, 0, 0))
    return mover(palito + carne + corte, giro=(0, -34, 0))


def bolo():
    prato = girar(arredondar([(0, -.72), (1.22, -.72), (1.22, -.6), (0, -.6)], .05, fechado=False), CEU)
    massa = girar(arredondar([(0, -.62), (.95, -.62), (.95, .3), (0, .3)], .12, fechado=False), "F2BE77")
    recheio = girar(arredondar([(0, -.22), (.985, -.22), (.985, -.08), (0, -.08)], .06, fechado=False), BRANCO)
    calda = girar(arredondar([(0, .1), (1.0, .1), (1.0, .48), (0, .48)], .18, fechado=False), ROSA)
    for i in range(12):
        a = i * pi / 6 + .15
        desce = (.02, .2, .1, .28)[i % 4]
        calda += tubo([(.92 * math.sin(a), -.92 * math.cos(a), z) for z in np.linspace(.22, .14 - desce, 6)], .145, ROSA)
    calda = fundir(calda, ROSA, grao=.04, suave=4)
    vela = tubo([(0, 0, .4), (0, 0, .95)], .1, AZUL)
    chama = mover(gota((0, 0, 0), .34, "FFB02E"), (0, 0, 1.2))
    morangos = []
    for i in range(6):
        a = i * pi / 3 + .3
        morangos += esfera((.66 * math.sin(a), -.66 * math.cos(a), .54), (.16, .16, .15), CORAL)
    return prato + massa + recheio + calda + vela + chama + morangos


OBJETOS = dict(racao=racao, cenoura=cenoura, biscoito=biscoito, melancia=melancia, osso=osso_de_carne, bolo=bolo)
