"""O que enfeita a casa nas semanas de festa: o que pende do varal e o que fica no chão, ao lado dele."""
import random

import numpy as np

from icones import fogo, presente
from pecas import *

ABOBORA, BRASA, PINHO, PALHA = "FF8A34", "FFE27A", "2FA35C", "E3A65B"


def _enrolar(pecas, raio):
    """Cola numa bola ou num tambor de [raio] o que foi feito plano: a largura vira volta em torno de z."""
    for p in pecas:
        for v in p.data.vertices:
            a, longe = v.co.x / raio, raio - v.co.y
            v.co.x, v.co.y = longe * math.sin(a), -longe * math.cos(a)
    return pecas


def _anel(raio, z, grosso, cor, onda=0., voltas=0):
    """Uma linha em volta de z, reta ou em ondas."""
    t = np.linspace(0, 2 * pi, 120)[:-1]
    return tubo([(raio * math.sin(a), -raio * math.cos(a), z + onda * math.sin(a * voltas)) for a in t], grosso, cor, fechado=True)


def _tampinha(z):
    """O bico dourado e a argola de pendurar."""
    bico = girar(arredondar([(0, z - .1), (.24, z - .1), (.24, z + .12), (0, z + .12)], .05, fechado=False), OURO)
    return bico + tubo([(.13 * math.cos(t), 0, z + .22 + .13 * math.sin(t)) for t in np.linspace(0, 2 * pi, 24)[:-1]], .04, OURO, fechado=True)


# ---------- Halloween

def abobora():
    t = np.linspace(0, pi, 60)
    perfil = np.stack([1.08 * np.sin(t) ** .85, .82 * np.cos(t) - .2 * np.exp(-(t / .4) ** 2) + .12 * np.exp(-((pi - t) / .5) ** 2)], 1)
    perfil[0, 0] = perfil[-1, 0] = 0
    corpo = girar(perfil, ABOBORA, lambda a, r, z: r * (.88 + .12 * abs(math.cos(a * 4 + pi / 2)) ** .7))
    cabo = tubo(curva([(0, 0, .5), (.03, 0, .82), (.2, 0, 1.06)]), np.linspace(.17, .12, 25), "5E8C3A")
    olho = arredondar([(-.2, -.15), (.2, -.15), (.02, .22)], .08)
    cara = mover(inflar(olho, .1, BRASA, borda=.6), (-.4, 0, .2)) + mover(inflar(olho * (-1, 1), .1, BRASA, borda=.6), (.4, 0, .2))
    boca = [(-.62, -.02), (-.34, -.14), (-.26, -.02), (-.1, -.19), (.1, -.19), (.26, -.02), (.34, -.14), (.62, -.02), (.4, -.36), (0, -.48), (-.4, -.36)]
    cara += mover(inflar(arredondar(boca, .07), .1, BRASA, borda=.6), (0, 0, -.12))
    return corpo + cabo + mover(_enrolar(cara, 1.0), (0, 0, -.02), (0, 0, 16))


def fantasma():
    perfil = [(.7 * math.sin(t), .45 + .7 * math.cos(t)) for t in np.linspace(0, pi / 2, 24)]
    perfil += [(.7 + .16 * k ** 1.6, .45 - 1.35 * k) for k in np.linspace(.05, 1, 20)] + [(.7, -.86), (0, -.7)]
    corpo = girar(perfil, BRANCO, lambda a, r, z: r * (1 + .11 * math.sin(a * 6) * max(0., min(1., (.1 - z) / .9))))
    maos = esfera((-.8, -.12, .1), (.27, .2, .19), BRANCO) + esfera((.8, -.12, .1), (.27, .2, .19), BRANCO)
    return fundir(corpo + maos, BRANCO, grao=.04) + carinha((0, -.71, .42), .86)


def morcego():
    asa = [(.18, .24), (.62, .62), (1.32, .66), (1.62, .12), (1.24, -.02), (1.12, -.4), (.78, -.18), (.56, -.5), (.18, -.3)]
    asas = espelhar(mover(inflar(arredondar(asa, .14), .12, "8D6BEA", borda=.5), giro=(0, 0, -14)))
    orelha = girar(arredondar([(0, .42), (.2, 0), (0, -.05)], .07, fechado=False), "5B3FA8")
    orelhas = espelhar(mover(orelha, (.27, 0, .42), (0, 22, 0)))
    return asas + orelhas + esfera((0, 0, 0), (.58, .48, .56), "5B3FA8") + carinha((0, -.46, .04), .84)


# ---------- Natal

def bola_natal():
    faixa = _anel(1.0, 0, .075, BRANCO, .13, 7) + _anel(.9, .46, .045, OURO) + _anel(.9, -.46, .045, OURO)
    return esfera((0, 0, 0), 1, CORAL) + faixa + _tampinha(1.02)


def bengala():
    alto = [(-.42, 0, z) for z in np.linspace(-1.25, .5, 40)]
    volta = [(.42 * -math.cos(t), 0, .5 + .42 * math.sin(t)) for t in np.linspace(0, pi * 1.06, 26)][1:]
    linha, p = alto + volta, []
    for i in range(0, len(linha) - 1, 5):
        p += tubo(linha[i:i + 6], .21, CORAL if i // 5 % 2 else BRANCO, pontas=i == 0 or i + 6 >= len(linha))
    laco = espelhar(mover(tubo(curva([(0, 0, 0), (.3, 0, .26), (.5, 0, .1), (.34, 0, -.08), (0, 0, 0)]), .085, PINHO), escala=(1, 1.6, 1)))
    return p + mover(laco + esfera((0, 0, 0), .14, PINHO), (-.42, -.22, -.15))


def pinheiro():
    p = girar(arredondar([(0, -1.5), (.24, -1.5), (.2, -.9), (0, -.9)], .04, fechado=False), TERRA)
    andares = ((1.2, -1.05, .35), (.95, -.35, .95), (.68, .3, 1.5))
    for r, base, alto in andares:
        p += girar(arredondar([(0, alto), (.1, alto), (r, base), (r * .72, base - .06), (0, base + .16)], .14, fechado=False), PINHO,
                   lambda a, x, z, r=r: x * (1 + .055 * math.cos(a * 11) * (x / r) ** 2))
    enfeites = ((-.78, -.78, CORAL), (-.18, -.62, MEL), (.5, -.8, CEU), (.86, -.92, CORAL), (-.42, -.12, CEU), (.22, -.02, CORAL), (.62, -.22, MEL),
                (-.2, .56, MEL), (.24, .62, CEU))
    for x, z, cor in enfeites:
        r, base, alto = next(q for q in andares[::-1] if z > q[1] - .02)
        raio = .1 + (r - .1) * (alto - z) / (alto - base)
        p += esfera((x, -math.sqrt(max(.01, raio ** 2 - x ** 2)) - .03, z), .13, cor)
    p += mover(inflar(contorno_estrela(5, .36, .19, .1), .14, MEL, borda=.4), (0, 0, 1.68))
    return p + mover(presente(), (-.86, -.75, -1.22), (0, 0, 14), .3) + mover(presente(), (.8, -.9, -1.28), (0, 0, -20), .24)


# ---------- Ano Novo

def globo():
    """A bola de espelhos."""
    s = random.Random(5)
    p = girar([(math.sin(t), math.cos(t)) for t in np.linspace(0, pi, 13)], material("D9E2F7", .22, .35), voltas=22)
    malha = p[0].data
    for cor in ("FFE3A0", "BFD6FF", "FFC9DE", "F6F4FB"):
        malha.materials.append(material(cor, .22, .35))
    for f in malha.polygons:
        f.use_smooth, f.material_index = False, s.choice((0, 0, 1, 2, 3, 4, 4))
    return p + _tampinha(1.02)


def _foguete(cor, faixa):
    corpo = girar(arredondar([(0, -.55), (.24, -.55), (.24, .45), (0, .45)], .05, fechado=False), cor)
    corpo += girar(arredondar([(0, 1.0), (.33, .42), (0, .4)], .05, fechado=False), MEL)
    return corpo + _anel(.245, -.3, .05, faixa) + _anel(.245, 0, .05, faixa) + _anel(.245, .3, .05, faixa) + tubo([(0, .16, -1.7), (0, .16, 0)], .05, MADEIRA)


def foguetes():
    vaso = girar(arredondar([(0, -1.62), (.62, -1.62), (.78, -.72), (.66, -.72), (.6, -.95), (0, -.95)], .07, fechado=False), ROXO)
    p = vaso + _anel(.78, -.74, .08, MEL) + mover(_enrolar(mover(inflar(contorno_estrela(5, .3, .16, .08), .08, MEL), (0, 0, 0)), .7), (0, 0, -1.2))
    p += mover(_foguete(CORAL, BRANCO), (-.36, 0, .22), (0, -20, 0)) + mover(_foguete(AZUL, BRANCO), (0, .1, .55))
    return p + mover(_foguete(ROSA, BRANCO), (.36, -.06, .16), (0, 20, 0))


# ---------- Carnaval

def mascara():
    lado = [(0, .18), (.3, .4), (.8, .56), (1.3, .62), (1.18, .1), (.92, -.36), (.5, -.46), (.18, -.24), (0, -.12)]
    fora = curva(lado + [(-x, z) for x, z in lado[-2:0:-1]], fechado=True)
    olhos = [redondo(.27, .15, x, .06) for x in (-.55, .55)]
    p = placa([fora, *olhos], .24, .1, ROXO)
    for x in (-.55, .55):
        p += tubo([(x + .3 * math.cos(t), -.13, .06 + .18 * math.sin(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]], .045, MEL, fechado=True)
    for i, cor in enumerate((CORAL, MEL, VERDE, MEL, CEU)):
        g = (i - 2) * 20
        pena = inflar(curva([(0, 0), (.2, .5), (.15, 1.0), (0, 1.22), (-.15, 1.0), (-.2, .5)], fechado=True), .1, cor, borda=.5)
        p += mover(pena, (math.sin(math.radians(g)) * .3, .1 + abs(i - 2) * .03, .22), (0, g, 0))
    return p + mover(inflar(redondo(.17, .2), .12, CORAL), (0, -.18, .3))


def tambor():
    corpo = girar(arredondar([(0, -.72), (1.0, -.72), (1.0, .55), (0, .55)], .04, fechado=False), AZUL) + _anel(1.0, -.68, .12, MEL) + _anel(1.0, .52, .12, MEL)
    corpo += girar(arredondar([(0, .64), (.94, .62), (.94, .5), (0, .5)], .05, fechado=False), CREME)
    zigue = []
    for i in range(10):
        for k, z in ((0, -.58), (.5, .42)):
            a = (i + k) / 10 * 2 * pi
            zigue.append((1.03 * math.sin(a), -1.03 * math.cos(a), z))
    corpo += tubo(zigue, .05, BRANCO, fechado=True)
    for x, g in ((-.25, -62), (.25, 62)):
        baqueta = tubo([(0, 0, -.9), (0, 0, .7)], .075, MADEIRA) + esfera((0, 0, .78), .17, CORAL)
        corpo += mover(baqueta, (x, -.1 - .16 * (x > 0), .86), (0, g, 12))
    return corpo


# ---------- Páscoa

def _ovo(cor, faixa, pinta):
    t = np.linspace(0, pi, 50)
    r = lambda z: .78 * math.sqrt(max(0., 1 - (z / 1.02) ** 2)) * (1 - .17 * z)
    casca = girar([(r(1.02 * math.cos(a)), 1.02 * math.cos(a)) for a in t], cor)
    p = casca + _anel(r(.05) + .0, .05, .07, faixa, .11, 8) + _anel(r(.42), .42, .04, faixa) + _anel(r(-.36), -.36, .04, faixa)
    for z, n in ((.68, 7), (-.64, 9)):
        for i in range(n):
            a = i / n * 2 * pi + .2
            p += esfera((r(z) * math.sin(a), -r(z) * math.cos(a), z), .075, pinta)
    return p


def ovo():
    return mover(_ovo(ROSA, BRANCO, MEL), giro=(0, 10, 0))


def cesta():
    trama = girar(arredondar([(0, -.8), (.85, -.8), (1.12, .1), (.98, .1), (.8, -.5), (0, -.5)], .07, fechado=False), PALHA,
                  lambda a, r, z: r * (1 + (.018 * math.sin(a * 26) if r > .8 else 0)))
    p = trama + _anel(1.1, .1, .11, MADEIRA) + _anel(1.0, -.32, .05, MADEIRA)
    p += tubo([(1.06 * math.cos(t), 0, .1 + 1.35 * math.sin(t)) for t in np.linspace(0, pi, 40)], .09, MADEIRA)
    s = random.Random(2)
    for i in range(26):
        a, longe = i / 26 * 2 * pi, s.uniform(.72, .98)
        p += tubo([(longe * .9 * math.sin(a), -longe * .9 * math.cos(a), -.1), (longe * math.sin(a), -longe * math.cos(a), s.uniform(.22, .42))], .05, FOLHA)
    for x, y, z, g, cores in ((-.5, -.3, .3, -16, (ROSA, BRANCO, MEL)), (.08, -.46, .26, 6, (CEU, BRANCO, CORAL)), (.58, -.18, .32, 20, (MEL, CORAL, BRANCO)),
                              (.02, .3, .48, 0, ("B79BFF", BRANCO, MEL))):
        p += mover(_ovo(*cores), (x, y, z), (0, g, 0), .5)
    return p


# ---------- Dia dos Namorados

def _rosa(cor, dentro):
    p = esfera((0, 0, 0), (.36, .36, .33), cor)
    for r, z, g in ((.3, .12, .085), (.2, .22, .075), (.1, .29, .06)):
        p += tubo([(r * math.sin(t), -r * math.cos(t), z + .03 * math.sin(t * 2)) for t in np.linspace(0, 2 * pi, 30)[:-1]], g, dentro, fechado=True)
    return p


def rosas():
    vaso = girar(arredondar([(0, -1.4), (.46, -1.4), (.8, -.75), (.62, -.2), (.7, -.06), (.58, -.06), (.5, -.3), (0, -.3)], .1, fechado=False), "FFC9DE")
    p = vaso + _anel(.655, -.1, .07, BRANCO) + mover(_enrolar(coracao((0, 0, 0), .3, CORAL), .74), (0, 0, -.76))
    for x, y, z, cor, dentro in ((0, -.6, .1, CORAL, "C93A33"), (-.56, -.28, .18, ROSA, "F0679A"), (.56, -.28, .18, ROSA, "F0679A"), (-.3, .12, .58, CORAL, "C93A33"),
                                 (.34, .12, .6, CORAL, "C93A33"), (.02, -.2, .54, ROSA, "F0679A")):
        p += mover(_rosa(cor, dentro), (x, y, z), (38 - 20 * (z > .4), 0, -x * 20), 1.02)
    for x, z, g in ((-.9, .0, -66), (.9, .0, 66), (-.66, .62, -36), (.68, .64, 36)):
        p += mover(inflar(curva([(0, 0), (.17, .28), (0, .66), (-.17, .28)], fechado=True), .07, FOLHA, borda=.5), (x * .7, 0, z - .1), (0, g, 0))
    return p


# ---------- São João

def _bandeirinha(cor):
    return placa(arredondar([(-.72, .85), (.72, .85), (.72, -.95), (0, -.38), (-.72, -.95)], .09), .16, .06, cor)


def fogueira():
    p = []
    for x, y, g, r in ((-.1, -.3, 24, 14), (.1, -.42, -24, -12), (0, .25, 20, 40), (0, .1, -20, -36)):
        lenha = tubo([(-1.05, 0, 0), (1.05, 0, 0)], .2, TERRA, pontas=False) + esfera((-1.05, 0, 0), (.05, .19, .19), PALHA) + esfera((1.05, 0, 0), (.05, .19, .19), PALHA)
        p += mover(lenha, (x, y, -1.05), (0, g * .6, r))
    return p + mover(fogo(), (0, 0, .05), escala=1.05)


# ---------- Dia das Crianças

def pipa():
    p = []
    for dx, dz, cor in ((-1, 1, CORAL), (1, 1, MEL), (-1, -1, CEU), (1, -1, VERDE)):
        p += placa(arredondar([(.02 * dx, .28), (.86 * dx, .28), (.02 * dx, 1.15 if dz > 0 else -.95)], .05), .14, .05, cor)
    p += mover(tubo([(-.86, 0, .28), (.86, 0, .28)], .045, BRANCO) + tubo([(0, 0, -.95), (0, 0, 1.15)], .045, BRANCO), (0, -.1, 0))
    p += tubo(curva([(0, 0, -.95), (.18, 0, -1.15), (-.12, 0, -1.4), (.1, 0, -1.6)]), .04, BRANCO)
    for x, z, cor in ((.13, -1.17, MEL), (-.08, -1.4, CORAL)):
        p += espelhar(mover(inflar(arredondar([(0, 0), (.26, .14), (.26, -.14)], .05), .07, cor), (0, 0, 0)))
        for q in p[-2:]:
            q.data.transform(Matrix.Translation((x, -.03, z)))
    return mover(p, giro=(0, 24, 0))


def urso():
    pelo, claro = "C98548", "F3CE9C"
    corpo = esfera((0, 0, -.62), (.68, .55, .68), pelo) + esfera((0, 0, .38), (.64, .56, .58), pelo)
    corpo += espelhar(esfera((.5, 0, .86), (.24, .16, .24), pelo) + esfera((.68, -.2, -.42), (.22, .24, .4), pelo) + esfera((.42, -.42, -1.16), (.28, .36, .28), pelo))
    p = fundir(corpo, pelo, grao=.045)
    p += espelhar(esfera((.5, -.13, .86), (.13, .06, .13), claro) + esfera((.42, -.76, -1.14), (.17, .06, .17), claro))
    p += esfera((0, -.45, .22), (.27, .2, .2), claro) + esfera((0, -.64, .3), (.1, .07, .075), NOITE)
    p += espelhar(esfera((.24, -.52, .5), (.075, .05, .09), NOITE) + esfera((.4, -.46, .24), (.1, .04, .07), "FF7F7F"))
    p += tubo([(.1 * math.cos(t), -.66, .17 - .07 * math.sin(t)) for t in np.linspace(.1, pi - .1, 12)], .028, NOITE)
    gravata = espelhar(mover(inflar(arredondar([(0, 0), (.36, .22), (.36, -.22)], .08), .1, AZUL), (0, 0, 0)))
    return p + mover(gravata + esfera((0, -.03, 0), .11, AZUL), (0, -.55, -.16)) + coracao((0, -.57, -.68), .26, CORAL)


OBJETOS = dict(
    abobora=abobora, fantasma=fantasma, morcego=morcego, bola_natal=bola_natal, bengala=bengala, pinheiro=pinheiro, globo=globo, foguetes=foguetes,
    mascara=mascara, tambor=tambor, ovo=ovo, cesta=cesta, rosas=rosas, fogueira=fogueira, pipa=pipa, urso=urso,
    bandeirinha_azul=lambda: _bandeirinha(AZUL), bandeirinha_mel=lambda: _bandeirinha(MEL), bandeirinha_coral=lambda: _bandeirinha(CORAL),
)
