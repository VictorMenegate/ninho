"""Roupas, vistas bem de frente: o app põe a imagem por cima do filhote, com o meio dela na âncora do corpo."""
import numpy as np

from pecas import *
from pecas import _modificar, _objeto, _pronto


def flor():
    petalas = []
    for i in range(6):
        petalas += mover(esfera((0, 0, .58), (.36, .17, .42), "FF7DB0"), giro=(8, i * 60, 0))
    miolo = esfera((0, -.12, 0), (.34, .22, .34), MEL)
    folha = curva([(0, 0), (.22, .32), (.14, .72), (0, .86), (-.14, .72), (-.22, .32)], fechado=True)
    folhas = []
    for g in (112, 248):
        folhas += mover(mover(inflar(folha, .09, FOLHA, borda=.5), (0, .2, .5)), giro=(0, g, 0))
    return petalas + miolo + folhas


def _laco(cor, no, pontas=None, vivo=None):
    asa = curva([(.06, 0), (.3, .34), (.85, .6), (1.1, .42), (1.14, 0), (1.1, -.42), (.85, -.6), (.3, -.34)], fechado=True)
    p = inflar(asa, .3, cor, borda=.35)
    if vivo:
        p += tubo([(x, -.02, z) for x, z in asa], .05, vivo, fechado=True)
    if pontas:
        cauda = arredondar([(.02, -.05), (.3, -.1), (.74, -.88), (.46, -.82), (.3, -1.02)], .1)
        p += mover(inflar(cauda, .12, pontas, borda=.5), (0, .12, 0))
    return espelhar(p) + mover(inflar(retangulo(.46, .56, .18), .26, no, borda=.6), (0, -.2, 0))


def laco():
    return _laco(CORAL, "FF7A6B", "D8443A")


def gravata():
    p = _laco(AZUL, MEL, vivo="BFD4FF")
    for x, z in ((.62, -.24), (.9, .1), (.72, .36)):
        for lado in (-1, 1):
            p += esfera((lado * x, -.27, z), (.085, .05, .085), MEL)
    return p


def festa():
    cone = girar(arredondar([(0, 1.05), (.06, 1.05), (.86, -.82), (0, -.82)], .06, fechado=False), ROXO)
    bolas = []
    for z, xs in ((-.5, (-.5, 0, .5)), (-.08, (-.27, .25)), (.33, (0,)),):
        for x in xs:
            r = .86 * (1.05 - z) / 1.87
            a = math.asin(x / r)
            bolas += mover(esfera((0, 0, 0), (.16, .05, .16), (MEL, CEU, ROSA)[int(abs(x * 7 + z * 9)) % 3]),
                           (r * math.sin(a), -r * math.cos(a), z), (-23, 0, math.degrees(a)))
    barra = []
    for i in range(18):
        a = i * pi / 9
        barra += esfera((.84 * math.sin(a), -.84 * math.cos(a), -.8), .16, MEL)
    pompom = []
    for i in range(16):
        f = math.acos(1 - 2 * (i + .5) / 16)
        a = i * 2.39996
        pompom += esfera((.16 * math.sin(f) * math.cos(a), .16 * math.sin(f) * math.sin(a), 1.12 + .16 * math.cos(f)), .13, CORAL)
    return mover(cone + bolas + barra + pompom, giro=(10, 0, 0))


def gorro():
    perfil = arredondar([(0, .82), (.55, .8), (.92, .35), (.98, -.3), (0, -.3)], .3, fechado=False)
    touca = girar(perfil, CORAL, lambda a, r, z: r * (1 + .035 * abs(math.sin(a * 11)) ** .7), voltas=360)
    dobra = arredondar([(0, -.28), (1.0, -.22), (1.1, -.3), (1.13, -.52), (1.08, -.78), (.95, -.82), (0, -.8)], .14, fechado=False)
    barra = girar(dobra, CREME, lambda a, r, z: r * (1 + .05 * abs(math.sin(a * 14)) ** .7), voltas=360)
    pompom = []
    for i in range(34):
        f = math.acos(1 - 2 * (i + .5) / 34)
        a = i * 2.39996
        pompom += esfera((.25 * math.sin(f) * math.cos(a), .25 * math.sin(f) * math.sin(a), 1.0 + .25 * math.cos(f)), .125, CREME)
    return mover(touca + barra + pompom, giro=(9, 0, 0))


def coroa():
    ouro = material(OURO, .28, .15)
    n, passos, topo = 5, 240, []
    for i in range(passos):
        # Pontas em volta do aro: a altura sobe e desce com o ângulo; a primeira ponta olha para a frente.
        f = abs((i / passos * n) % 1 - .5) * 2
        topo.append(.0 + .82 * f ** 1.25)
    verts, faces, aro = [], [], [(1.0, -.5), (1.0, 0), (.9, 0), (.9, -.5)]
    for i in range(passos):
        a = i / passos * 2 * pi
        for r, z in aro:
            z = topo[i] if z == 0 else z
            r += .1 * max(z, 0)
            verts.append((r * math.sin(a), -r * math.cos(a), z))
        k = (i + 1) % passos
        faces += [(i * 4 + j, k * 4 + j, k * 4 + (j + 1) % 4, i * 4 + (j + 1) % 4) for j in range(4)]

    ob = _objeto(verts, faces)
    _modificar(ob, "REMESH", mode="VOXEL", voxel_size=.028)
    _modificar(ob, "SMOOTH", iterations=5, factor=.5)
    corpo = _pronto(ob, ouro)
    barra = girar(arredondar([(.88, -.56), (1.07, -.56), (1.07, -.3), (.88, -.3), (.88, -.56)], .07, fechado=False), ouro)
    # Um cordão por cima do recorte: a malha de voxels deixa a borda inclinada em degraus.
    voltas = np.arange(passos) / passos * 2 * pi
    raio = .95 + .1 * np.array(topo)
    cordao = tubo(np.stack([raio * np.sin(voltas), -raio * np.cos(voltas), topo], 1), .065, ouro, fechado=True)
    joias = []
    for i in range(n):
        a = i / n * 2 * pi
        joias += esfera((1.03 * math.sin(a), -1.03 * math.cos(a), .86), .16, ouro)
        # As de trás apareceriam pelo lado de dentro.
        if math.cos(a) > 0:
            joias += mover(esfera((0, 0, 0), (.16, .08, .19), AZUL if i else CORAL), (1.01 * math.sin(a), -1.01 * math.cos(a), .08),
                           (0, 0, math.degrees(a)))
    return mover(corpo + barra + cordao + joias, giro=(9, 0, 0))


def oculos():
    lente = arredondar([(.14, .36), (1.16, .42), (1.08, -.3), (.72, -.5), (.34, -.42), (.16, -.12)], .3)
    par = inflar(lente, .16, NOITE, borda=.7, fundo=.12)
    dentro = (lente - lente.mean(0)) * (.82, .78) + lente.mean(0)
    par += mover(inflar(dentro, .06, "3A3A8C", borda=.6), (0, -.14, 0))
    par += tubo([(.42, -.21, -.08), (.62, -.21, .22)], .045, "CFE0FF") + tubo([(.62, -.21, -.08), (.73, -.21, .08)], .035, "CFE0FF")
    ponte = tubo(curva([(-.24, -.04, .2), (0, -.06, .27), (.24, -.04, .2)]), .085, NOITE)
    return espelhar(par) + ponte


def _volta(cor, raio, larg, desce, z=0.):
    """A frente de uma faixa em volta do pescoço: um arco que desce no meio e afina nas pontas."""
    t = np.linspace(-1, 1, 60)
    caminho = np.stack([larg * np.sin(t * 1.45) / math.sin(1.45), -.5 * np.cos(t * 1.45), z - desce * np.cos(t * 1.45)], 1)
    return tubo(caminho, raio * (1 - .45 * np.abs(t) ** 4), cor)


def _bandana(cor, claro):
    pano = arredondar([(-.92, .32), (0, .1), (.92, .32), (.56, -.42), (0, -1.25), (-.56, -.42)], .18)
    p = mover(inflar(pano, .16, cor, borda=.45), (0, -.5, 0))
    p += _volta(cor, .15, 1.02, .34, .52)
    p += esfera((0, -.68, -.72), (.1, .05, .1), BRANCO)
    # A barra clara segura o desenho quando o fundo é da mesma cor.
    p += tubo([(x, -.5, z) for x, z in pano], .045, claro, fechado=True)
    for x, z in ((0, -.14), (-.28, -.4), (.28, -.4), (-.56, -.06), (.56, -.06)):
        p += esfera((x, -.66 + abs(x) * .06, z), (.1, .05, .1), BRANCO)
    return p


def cachecol():
    p = []
    t = np.linspace(-1, 1, 92)
    for z, desce, raio in ((.42, .28, .27), (.06, .36, .28)):
        arco = np.stack([np.sin(t * 1.4) / math.sin(1.4), -.5 * np.cos(t * 1.4) - (.42 - z) * .3, z - desce * np.cos(t * 1.4)], 1)
        for i in range(7):
            # Cada listra é um gominho, como na ponta que cai.
            gomo = raio * (.8 + .2 * np.sin(np.linspace(0, pi, 14)) ** .5)
            p += tubo(arco[i * 13:i * 13 + 14], gomo, (CORAL, CREME)[i % 2], pontas=i in (0, 6))
    for i in range(5):
        p += caixa((.42 + i * .025, -.92, -.42 - i * .2), (.5 + i * .02, .24, .24), .09, (CORAL, CREME)[i % 2])
    for k in range(5):
        x = .52 + (k - 2) * .115
        p += tubo([(x, -.92, -1.34), (x + (k - 2) * .02, -.92, -1.56)], .055, CORAL)
    return p


OBJETOS = dict(flor=flor, laco=laco, festa=festa, gorro=gorro, coroa=coroa, oculos=oculos,
               bandana_azul=lambda: _bandana(AZUL, "BFD4FF"), bandana_roxa=lambda: _bandana(ROXO, "DCC6FF"),
               gravata=gravata, cachecol=cachecol)
