"""O que há no quintal: esconderijos, o passarinho que sai deles e o tesouro enterrado."""
import random

import numpy as np

from pecas import *
from pecas import _modificar, _objeto, _pronto

TABUA, FENDA, PEDRA = "B66A3A", "7C4322", "8D90A8"


def _terra(cor=TERRA):
    """Sem verniz e invisível por trás: do buraco só se vê o que está virado para cima."""
    m = material(cor, .92)
    m.node_tree.nodes["Principled BSDF"].inputs["Coat Weight"].default_value = 0
    m.use_backface_culling = True
    return m


def moita():
    s = random.Random(3)
    folhas = []
    for x, y, z, r in ((-.95, 0, .3, .55), (-.4, .05, .62, .68), (.32, 0, .7, .7), (.95, 0, .34, .58), (0, -.42, .3, .56), (-.6, -.35, .16, .46),
                       (.6, -.38, .18, .48), (1.3, .05, .06, .34), (-1.32, .05, .04, .32)):
        folhas += esfera((x, y, z), r, "2FA35C")
    p = fundir(folhas, "2FA35C", grao=.055, suave=5)
    for x, z, cor in ((-.95, .42, ROSA), (-.3, .95, BRANCO), (.42, .5, ROSA), (.95, .5, BRANCO), (-.25, .1, BRANCO), (.5, 1.12, ROSA)):
        y = min((v.co.y for q in p[:1] for v in q.data.vertices if math.hypot(v.co.x - x, v.co.z - z) < .1), default=0)
        for i in range(5):
            a = i * 2 * pi / 5 + s.uniform(0, 1)
            p += esfera((x + .11 * math.sin(a), y, z + .11 * math.cos(a)), (.088, .05, .088), cor)
        p += esfera((x, y - .04, z), (.07, .05, .07), MEL)
    # De frente para a câmera: de lado, uma ponta da moita afundaria no chão.
    return mover(p, giro=(0, 0, 22))


def casinha():
    p = placa(arredondar([(-.85, 0), (.85, 0), (.85, 1.1), (0, 1.8), (-.85, 1.1)], .08), 1.3, .07, "4C7DFF")
    for lado in (-1, 1):
        for i in range(3):
            p += mover(caixa((0, 0, 0), (.46, 1.62, .15), .065, CORAL), (lado * (.2 + i * .36), 0, 1.72 - i * .31 + (i == 0) * .02), (0, lado * 40, 0))
    p += caixa((0, 0, 1.92), (.26, 1.66, .16), .07, "D9483C")
    porta = [(.42, 0), (.42, .5)] + [(.42 * math.cos(t), .55 + .42 * math.sin(t)) for t in np.linspace(.1, pi - .1, 16)] + [(-.42, .5), (-.42, 0)]
    p += mover(placa(np.array(porta), .06, .02, "2B3F9E"), (0, -.65, .02))
    p += mover(tubo([(x, 0, z) for x, z in porta], .055, BRANCO), (0, -.68, .02))
    return p + mover(osso(BRANCO, .3, .065, .095), (0, -.7, 1.22))


def arvore():
    """Tronco gordo: ele tem de caber atrás."""
    tronco = curva([(0, 0, -.1), (.02, 0, .5), (-.02, 0, 1.4)])
    p = tubo(tronco, np.linspace(.46, .3, len(tronco)), TERRA, pontas=False)
    for a, longe in ((-2.6, .62), (-1.5, .56), (-.5, .62)):
        p += tubo(curva([(.2 * math.cos(a), .2 * math.sin(a), .3), (.42 * math.cos(a), .42 * math.sin(a), .1),
                         (longe * math.cos(a), longe * math.sin(a), -.06)]), np.linspace(.2, .1, 25), TERRA)
    copa = []
    for x, y, z, r in ((0, 0, 2.15, .9), (-.78, .05, 1.85, .62), (.8, .05, 1.9, .65), (-.4, 0, 2.8, .58), (.45, 0, 2.75, .62), (0, -.38, 1.75, .55)):
        copa += esfera((x, y, z), r, "35B064")
    p += fundir(copa, "35B064", grao=.06, suave=5)
    for x, y, z in ((-.62, -.6, 1.95), (.12, -.86, 2.4), (.78, -.55, 2.1), (-.3, -.52, 2.95), (.05, -.9, 1.72)):
        p += esfera((x, y, z), .17, CORAL) + tubo([(x, y, z + .12), (x + .03, y, z + .24)], .028, TERRA)
    return p


def balde():
    corpo = girar(arredondar([(0, -.9), (.72, -.9), (1.0, .7), (.88, .7), (.66, -.6), (0, -.6)], .1, fechado=False), MEL)
    borda = tubo([(.98 * math.cos(t), .98 * math.sin(t), .7) for t in np.linspace(0, 2 * pi, 90)[:-1]], .11, "FFD776", fechado=True)
    dentro = girar([(0, .1), (.8, .1), (.86, .5)], "D8902A")
    alca = tubo(curva([(-1.02, 0, .66), (-.98, -.3, 1.2), (-.5, -.52, 1.66), (0, -.6, 1.8), (.5, -.52, 1.66), (.98, -.3, 1.2), (1.02, 0, .66)]), .075, CORAL)
    pinos = esfera((-1.05, 0, .62), .15, CORAL) + esfera((1.05, 0, .62), .15, CORAL)
    estrela = mover(inflar(contorno_estrela(5, .5, .27, .14), .13, CORAL), (0, -.9, -.12), (-10, 0, 0))
    return corpo + borda + dentro + alca + pinos + estrela


def passarinho():
    corpo = fundir(esfera((0, 0, 0), (.78, .68, .72), CEU) + esfera((-.12, -.04, .46), (.56, .54, .52), CEU), CEU, grao=.05, suave=6)
    barriga = esfera((-.04, -.2, -.1), (.56, .54, .5), CREME)
    bico = mover(girar(arredondar([(0, .34), (.02, .33), (.17, 0), (0, 0)], .05, fechado=False), LARANJA, voltas=40), (-.2, -.52, .42), (96, 0, 0))
    olhos = []
    for x in (-.46, .1):
        olhos += esfera((x, -.45, .6), (.09, .06, .115), NOITE) + esfera((x - .03, -.505, .64), .032, BRANCO)
        olhos += esfera((x * 1.3 - .02 * (x > 0) - .02, -.45, .4), (.1, .05, .065), "FF9CA6")
    asa = inflar(curva([(0, .16), (.5, .3), (.95, .62), (1.02, .3), (.72, -.1), (.2, -.2)], fechado=True), .12, "3E9DF0")
    asas = mover(copiar(asa), (.45, -.06, .1), (0, -14, 24)) + mover(asa, (-.6, .02, .1), (0, 14, -20), (-1, 1, 1))
    rabo = mover(inflar(curva([(-.12, 0), (.12, 0), (.24, .6), (0, .72), (-.24, .6)], fechado=True), .08, "3E9DF0"), (.42, .5, -.1), (-20, 74, 30))
    topete = tubo(curva([(-.1, 0, .92), (-.04, 0, 1.1), (.1, 0, 1.2)]), np.linspace(.07, .04, 25), "3E9DF0")
    topete += tubo(curva([(-.16, 0, .92), (-.18, 0, 1.1), (-.1, 0, 1.24)]), np.linspace(.07, .04, 25), "3E9DF0")
    return mover(corpo + barriga + bico + olhos + asas + rabo + topete, giro=(0, -6, 16))


def _correio(cor, porta):
    """Onde ele deixa o que leva. A letra de quem recebe é do app: a porta fica lisa."""
    def arco(r, alto):
        return np.array([(-r, 0), (r, 0), (r, alto)] + [(r * math.cos(t), alto + r * math.sin(t)) for t in np.linspace(.08, pi - .08, 28)] + [(-r, alto)])

    p = mover(placa(arredondar(arco(.86, .62), .1, 4), 1.7, .09, cor), (0, .25, 0))
    p += mover(placa(arredondar(arco(.76, .56), .08, 4), .12, .05, porta), (0, -.68, .05))
    p += mover(tubo([(x, 0, z) for x, z in arredondar(arco(.8, .58), .08, 4)], .07, cor, fechado=True), (0, -.7, .03))
    # A fresta por onde entra a carta, e o puxador embaixo.
    p += mover(placa(retangulo(.94, .13, .06), .05, .015, NOITE), (0, -.76, 1.08)) + esfera((0, -.82, .16), (.1, .08, .1), MEL)
    p += caixa((.99, -.05, .98), (.08, .12, .86), .035, BRANCO) + caixa((1.02, -.3, 1.26), (.08, .5, .32), .035, CORAL)
    p += caixa((0, .25, -.1), (1.2, 1.2, .16), .06, "FFF6EC") + caixa((0, .25, -.98), (.32, .32, 1.8), .07, "FFF6EC")
    for x, y, tam in ((-.42, -.1, 1.0), (.38, -.16, .82), (.05, -.3, .66), (-.1, .5, .9)):
        for i in range(5):
            a = i * 2 * pi / 5 + x
            ponta = (x + .3 * tam * math.cos(a), y + .2 * tam * math.sin(a), -1.86 + .62 * tam * (1 - .12 * (i % 2)))
            p += tubo(curva([(x, y, -1.9), (x + .1 * math.cos(a), y + .07 * math.sin(a), -1.86 + .34 * tam), ponta], 8), np.linspace(.085, .03, 17) * tam, "3DAE67")
    for x, y, z, tom in ((-.56, -.3, -1.42, ROSA), (.5, -.36, -1.56, BRANCO)):
        p += tubo([(x * .9, y, -1.9), (x, y, z)], .03, "2F9E55")
        for i in range(5):
            a = i * 2 * pi / 5
            p += esfera((x + .13 * math.sin(a), y - .02, z + .13 * math.cos(a)), (.1, .06, .1), tom)
        p += esfera((x, y - .07, z), (.08, .06, .08), MEL)
    return mover(p, giro=(0, 0, 9))


def correio_azul():
    return _correio("2F6BFF", "5C8DFF")


def correio_roxo():
    return _correio("8344EE", "A06BFA")


def _tampa():
    """Meio cano deitado em x, com a dobradiça em y = z = 0 e a frente em y = -1,4."""
    def meia_lua(r):
        t = np.linspace(0, pi, 40)
        return arredondar(np.vstack([np.stack([r * .7 * np.cos(t), r * .62 * np.sin(t)], 1), [(-r * .7, -.03), (r * .7, -.03)]]), .04, 4)

    p = mover(placa(meia_lua(1), 2.1, .06, TABUA), giro=(0, 0, 90))
    for x in (-.72, .72):
        p += mover(placa(meia_lua(1.08), .26, .05, OURO), (x, 0, 0), (0, 0, 90))
    p += caixa((0, 0, .0), (2.2, 1.5, .15), .06, OURO)
    p += caixa((0, 0, -.07), (1.86, 1.16, .06), .02, FENDA)
    return mover(p, (0, -.7, 0))


def _bau(tampa, dentro):
    p = caixa((0, 0, 0), (2.1, 1.4, .95), .08, TABUA)
    for z in (-.18, .12):
        p += tubo([(-1.0, -.7, z), (1.0, -.7, z)], .022, FENDA) + tubo([(1.05, -.66, z), (1.05, .66, z)], .022, FENDA)
    for x in (-.72, .72):
        p += caixa((x, 0, 0), (.26, 1.5, .98), .05, OURO)
    p += caixa((0, 0, -.44), (2.22, 1.52, .17), .07, OURO) + caixa((0, 0, .42), (2.2, 1.5, .15), .06, OURO)
    for x in (-.72, .72):
        for z in (-.2, .16):
            p += esfera((x, -.77, z), .05, "FFE08A")
    return p + mover(_tampa(), (0, .7, .52), (tampa, 0, 0)) + dentro


def _cadeado(em):
    return mover(placa(retangulo(.5, .56, .16), .14, .06, OURO), em) + coracao((em[0], em[1] - .1, em[2] - .02), .19, CORAL)


def bau():
    return _bau(0, _cadeado((0, -.8, .36)))


def bau_aberto():
    s = random.Random(4)
    p = caixa((0, 0, .47), (1.9, 1.2, .08), .02, "4A2814")
    for x, y, z, g in ((-.62, -.2, .62, 20), (.0, -.3, .68, -30), (.62, -.2, .62, 35), (-.35, .15, .86, -25), (.34, .1, .9, 18), (0, .2, 1.04, -50), (-.75, .3, .7, 60), (.78, .3, .7, -60)):
        p += mover(osso(OURO, .5, .12, .17), (x, y, z), (s.uniform(-20, 20), g, s.uniform(-30, 30)))
    p += coracao((-.18, -.42, .86), .2, CORAL) + mover(inflar(contorno_estrela(5, .26, .14, .08), .1, "7DD0FF"), (.52, -.36, .96), (0, 14, 0))
    return _bau(-104, p + _cadeado((0, -.8, .2)))


def _montinho(raio, alto, semente):
    s, bolas = random.Random(semente), []
    for i in range(11):
        a, r = i * 2.4, raio * (.25 + .62 * (i / 10))
        bolas += esfera((r * math.cos(a), r * math.sin(a) * .7, alto * (.42 - .5 * i / 10)), s.uniform(.24, .36) * raio, TERRA)
    bolas += esfera((0, 0, 0), (raio * .85, raio * .6, alto * .8), TERRA)
    p = fundir(bolas, _terra(), grao=raio * .045, suave=5)
    for a, r in ((-2.5, 1.14), (-.55, 1.12), (-1.3, 1.02)):
        p += esfera((raio * r * math.cos(a), raio * r * math.sin(a) * .8, -alto * .3), raio * .12, _terra("B46B3E"))
    return p


def pazinha():
    lamina = inflar(arredondar([(-.46, .42), (.46, .42), (.48, -.3), (0, -.9), (-.48, -.3)], .2), .13, CORAL)
    lamina += tubo([(0, -.05, .1), (0, -.02, .72)], .15, CORAL) + tubo([(0, -.12, -.35), (0, -.1, .3)], .06, "FF7E70")
    cabo = tubo([(0, 0, .66), (0, 0, 1.72)], .1, MADEIRA)
    punho = tubo(arredondar([(0, 0, 1.62), (-.36, 0, 1.98), (-.3, 0, 2.3), (.3, 0, 2.3), (.36, 0, 1.98)], .14), .1, MEL, fechado=True)
    return mover(lamina + cabo + punho, giro=(0, 13, 0))


def pa():
    return mover(pazinha(), (.06, -.1, .92), escala=1.12) + _montinho(.92, .34, 5)


def _cova(raio, de, ate, cor):
    """Anel de terra revirada em volta de um fundo de verdade."""
    s = random.Random(9)
    fases = [s.uniform(0, 6) for _ in range(4)]
    voltas, passos, verts = 180, 44, []
    for i in range(voltas):
        a = i / voltas * 2 * pi
        calombo = 1 + .2 * math.sin(5 * a + fases[0]) + .16 * math.sin(9 * a + fases[1]) + .1 * math.sin(14 * a + fases[2])
        beira = 1 + .03 * math.sin(4 * a + fases[3]) + .025 * math.sin(7 * a) + .012 * math.sin(13 * a)
        for r in np.linspace(de, ate, passos):
            z = .2 * calombo * math.exp(-((r - 1.12) / .24) ** 2) - .42 * (1 - 1 / (1 + math.exp(-(r - .84) / .04)))
            verts.append((raio * r * beira * math.cos(a), raio * r * beira * math.sin(a), raio * z))
    faces = [(i * passos + j, i * passos + j + 1, ((i + 1) % voltas) * passos + j + 1, ((i + 1) % voltas) * passos + j)
             for i in range(voltas) for j in range(passos - 1)]
    return _pronto(_objeto(verts, faces), cor)


def buraco():
    p = _cova(1, .84, 1.6, _terra()) + _cova(1, .001, .84, _terra("4A2512"))
    s = random.Random(2)
    for i in range(15):
        a = i / 15 * 2 * pi + s.uniform(-.15, .15)
        r = s.uniform(1.12, 1.5)
        p += esfera((r * math.cos(a), r * math.sin(a), .2 * math.exp(-((r - 1.12) / .24) ** 2) + .03), s.uniform(.07, .15), _terra(s.choice(("B46B3E", "8A4A28", TERRA))))
    return p


def pedra():
    """Lascada, de quina macia: precisa parecer dura e fácil de quebrar."""
    s, bm = random.Random(12), bmesh.new()
    for i in range(13):
        # Pontos espalhados por igual numa bola achatada: o casco deles dá as faces.
        z, a = 1 - 2 * (i + .5) / 13, i * 2.399
        r = math.sqrt(1 - z * z)
        t = s.uniform(.82, 1.12)
        bm.verts.new((1.02 * t * r * math.cos(a), .84 * t * r * math.sin(a), .8 * t * z))
    bmesh.ops.convex_hull(bm, input=bm.verts)
    ob = _objeto([], [])
    bm.to_mesh(ob.data)
    bm.free()
    _modificar(ob, "BEVEL", width=.07, segments=4, limit_method="NONE")
    # Sem isto a luz escorre de uma face para a outra e ela parece um ovo.
    _modificar(ob, "WEIGHTED_NORMAL", weight=100)
    return _pronto(ob, material(PEDRA, .55))


def montinho():
    return _montinho(.92, .5, 8)


def xis():
    p = []
    for g in (-1, 1):
        tabua = caixa((0, 0, .08 + .05 * (g > 0)), (2.3, .5, .2), .09, CORAL)
        for x in (-.95, .95):
            tabua += esfera((x, 0, .2 + .05 * (g > 0)), (.07, .07, .04), "FFE08A")
        p += mover(tabua, giro=(0, 0, 45 * g))
    return p


OBJETOS = dict(pedra=pedra, montinho=montinho, moita=moita, casinha=casinha, arvore=arvore, balde=balde, passarinho=passarinho, bau=bau, bau_aberto=bau_aberto, pa=pa, pazinha=pazinha,
               buraco=buraco, xis=xis,
               correio_azul=correio_azul, correio_roxo=correio_roxo)
