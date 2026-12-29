"""O ninho: peças do jardim."""
import random

import numpy as np

from datas import _anel
from jardim import _terra
from pecas import *

CLARA, CORDA, HUMO, CAL = "EDB673", "F3CF92", "85492A", "FFF6EC"
CAULE, RAMO, FRONDE = "2F9E55", "3DAE67", "35B064"


# ---------- o que se repete no ninho

def _assentar(pecas):
    """Corta o que passa do chão: abaixo do pé da peça não pode sobrar nada. Só achatar deixava um fio de brilho na beira."""
    for p in pecas:
        bm = bmesh.new()
        bm.from_mesh(p.data)
        bmesh.ops.bisect_plane(bm, geom=[*bm.verts, *bm.edges, *bm.faces], plane_co=(0, 0, 0), plane_no=(0, 0, 1), clear_inner=True)
        bm.to_mesh(p.data)
        bm.free()
    return pecas


def _folha(pontos, largo, cor, chata=(1, .4, 1)):
    """Folha gorda que segue `pontos`: larga no meio, fina na ponta. `chata` diz em que eixo ela é fina."""
    linha = curva(pontos)
    return mover(tubo(linha, largo * np.sin(np.linspace(.13, .965, len(linha)) * pi), cor), escala=chata)


def _calice(perfil, cor, pontas, bico, vira=0., vinco=.12):
    """Torneado em pétalas: a beira sobe em `pontas` bicos e o lado se vinca entre eles. `vira`, em graus, é para onde olha um deles."""
    p = girar(curva(perfil), cor)
    alto = max(z for _, z in perfil)
    for v in p[0].data.vertices:
        a = math.atan2(v.co.x, -v.co.y) - math.radians(vira)
        k = max(0., min(1., v.co.z / alto))
        aperta = 1 - vinco * (.3 + .7 * k) * (1 - abs(math.cos(pontas * a / 2)) ** .7)
        v.co.x, v.co.y = v.co.x * aperta, v.co.y * aperta
        v.co.z += bico * k * k * math.cos(pontas * a)
    return p


def _florzinha(cor, miolo=MEL):
    """A mesma das moitas e do correio: cinco pétalas redondas. Olha para a frente, no centro."""
    p = []
    for i in range(5):
        a = i * 2 * pi / 5
        p += esfera((.13 * math.sin(a), 0, .13 * math.cos(a)), (.1, .06, .1), cor)
    return p + esfera((0, -.05, 0), (.08, .06, .08), miolo)


def _capim(tam, semente=0):
    """Leque de cinco folhas gordas, com o pé em zero, como os tufos dos cenários."""
    s, p = random.Random(semente), []
    for i in range(-2, 3):
        abre, alto = i * .3 + s.uniform(-.06, .06), .6 - abs(i) * .09
        p += tubo(curva([(i * .05, 0, -.09), (i * .07 + abre * alto * .4, 0, alto * .5), (i * .07 + abre * alto * 1.15, 0, alto)], 8), np.linspace(.09, .045, 17), RAMO)
    return mover(_assentar(p), escala=tam)


def _poste(em, alto, r, cor, giro=(0, 0, 0)):
    """Estaca de cabeça redonda e pé reto, numa malha só: de tubo com bola na ponta, a emenda aparece."""
    t = np.linspace(0, pi / 2, 12)
    perfil = [(0, 0), (r * .8, 0), (r * .94, r * .06), (r, r * .2)] + [(r * math.cos(a), alto - r + r * math.sin(a)) for a in t]
    return mover(girar(perfil, cor, voltas=64), em, giro)


def _almofada(lado, cor, vivo):
    """De pé, fofa, com as quatro pontas puxadas e o vivo mais claro na costura."""
    m = lado / 2
    c = curva([(-m, -m), (0, -.84 * m), (m, -m), (.84 * m, 0), (m, m), (0, .84 * m), (-m, m), (-.84 * m, 0)], fechado=True)
    return inflar(c, lado * .27, cor, borda=.2, fofo=140) + tubo([(x, 0, z) for x, z in c * .985], lado * .045, vivo, fechado=True)


# ---------- canteiro

def _tulipa(cor, sombra, alto, tam=1.):
    """Nasce em zero. Três pétalas por fora e, no meio delas, a ponta de mais três."""
    copo = _calice([(0, -.3), (.16, -.27), (.29, -.08), (.3, .1), (.23, .27), (.18, .26), (.2, .08), (0, -.05)], cor, 3, .08, 22)
    copo += _calice([(0, -.2), (.18, -.12), (.23, .08), (.16, .3), (.11, .28), (.13, .08), (0, 0)], sombra, 3, .08, 82)
    p = tubo(curva([(0, 0, 0), (.03, 0, alto * .5), (0, 0, alto)]), .052, CAULE)
    for lado, y, ate in ((-1, .03, .74), (1, -.03, .6)):
        p += mover(_folha([(0, 0, 0), (lado * .15, 0, alto * ate * .5), (lado * .34, 0, alto * ate)], .145, RAMO), (0, y, 0))
    return p + mover(copo, (0, 0, alto + .22 * tam), escala=tam)


def _margarida(cor, alto, tam=1., petalas=8):
    """Nasce em zero e vira o rosto para a câmera."""
    rosto = []
    for i in range(petalas):
        rosto += mover(esfera((0, 0, .22), (.092, .055, .13), cor), giro=(0, i * 360 / petalas, 0))
    rosto += esfera((0, -.03, 0), (.13, .09, .13), MEL)
    p = tubo(curva([(0, .06, 0), (.02, .06, alto * .5), (0, .04, alto)]), .046, CAULE)
    return p + mover(rosto, (0, -.05, alto), (-24, 0, 22), tam)


def canteiro():
    p = []
    for z in (.17, .46):
        for y in (-.6, .6):
            p += caixa((0, y, z), (2.9, .15, .27), .065, CLARA)
        for x in (-1.45, 1.45):
            p += caixa((x, 0, z), (.15, 1.2, .27), .065, CLARA)
    for x in (-1.45, 1.45):
        for y in (-.6, .6):
            p += caixa((x, y, .35), (.27, .27, .74), .12, MADEIRA)
    s, terra = random.Random(6), caixa((0, 0, .3), (2.84, 1.14, .5), .05, HUMO)
    for i in range(28):
        terra += esfera((-1.25 + 2.5 * i / 27, s.uniform(-.42, .42), .53), (.2, .2, s.uniform(.12, .2)), HUMO)
    p += fundir(terra, _terra(HUMO), grao=.04, suave=3)
    for x, y, alto, g, cor, sombra in ((-1.1, .2, .56, -8, CORAL, "CC3B35"), (-.37, .28, .78, -2, MEL, "EE9A1E"), (.4, .24, .66, 3, "9A62FA", "6F35D8"),
                                       (1.1, .18, .54, 9, ROSA, "EE6296")):
        p += mover(_tulipa(cor, sombra, alto, 1.12), (x, y, .56), (0, g, 0))
    for x, y, alto, cor in ((-.76, -.24, .38, BRANCO), (.03, -.28, .33, ROSA), (.8, -.26, .38, BRANCO)):
        p += mover(_margarida(cor, alto, 1.08), (x, y, .56))
    for x, g in ((-.4, 12), (1.16, -14)):
        p += mover(_folha([(0, 0, 0), (0, -.2, .22), (0, -.44, .2), (0, -.62, -.08)], .065, FOLHA, (2.5, 1, 1)), (x, -.24, .56), (0, 0, g))
    return mover(p + patinha((.12, -.69, .31), .3, CREME, .12), giro=(0, 0, 5))


# ---------- correios

def _caixinha(cor, porta, lado):
    """Parente do correio de `jardim.py`, mais rasa. `lado` é onde fica a bandeirinha: a de fora do par."""
    def arco(r, alto):
        return np.array([(-r, 0), (r, 0), (r, alto)] + [(r * math.cos(t), alto + r * math.sin(t)) for t in np.linspace(.08, pi - .08, 28)] + [(-r, alto)])

    p = mover(placa(arredondar(arco(.86, .62), .1, 4), 1.4, .09, cor), (0, .1, 0))
    p += mover(placa(arredondar(arco(.74, .56), .08, 4), .12, .05, porta), (0, -.68, .06))
    p += mover(tubo([(x, 0, z) for x, z in arredondar(arco(.8, .58), .08, 4)], .08, cor, fechado=True), (0, -.7, .03))
    p += mover(placa(retangulo(.98, .17, .08), .05, .015, NOITE), (0, -.76, 1.02)) + esfera((0, -.82, .2), (.12, .09, .12), MEL)
    p += esfera((lado * .93, .05, .6), (.08, .12, .12), MEL) + caixa((lado * 1.0, .05, 1.14), (.1, .15, 1.16), .045, CAL)
    return p + caixa((lado * 1.02, -.26, 1.56), (.12, .66, .42), .05, CORAL)


def correios():
    p = caixa((0, .1, -1.24), (.38, .38, 2.5), .11, CAL) + caixa((0, .1, -.1), (2.6, .86, .2), .09, CAL)
    for lado in (-1, 1):
        p += tubo([(0, .1, -.95), (lado * .8, .1, -.2)], .1, CAL)
    p += mover(_caixinha(AZUL, "5C8DFF", -1), (-1.02, .05, 0), (0, 0, -11)) + mover(_caixinha(ROXO, "A06BFA", 1), (1.02, .05, 0), (0, 0, 11))
    p += tubo([(0, .3, 0), (0, .3, 1.75)], .1, CAL) + coracao((0, .28, 2.06), .5, CORAL)
    for x, y, tam in ((-.42, -.2, 1.35), (.4, -.26, 1.2), (0, .4, 1.3)):
        p += mover(_capim(tam, int(tam * 20)), (x, y, -2.49), (0, 0, 20))
    for pe, x, y, z, tom in ((-.62, -.78, -.3, -1.75, ROSA), (.6, .74, -.42, -1.86, MEL), (-.3, -.04, -.56, -2.02, BRANCO)):
        p += tubo([(pe, -.22, -2.44), (x, y, z)], .05, CAULE) + mover(_florzinha(tom, CORAL if tom == MEL else MEL), (x, y - .03, z), (-10, 0, 22), 1.45)
    return mover(p, giro=(0, 0, -2))


# ---------- horta

def _cenoura():
    """Só o ombro dela está para fora da terra, que é o zero."""
    p = girar(curva([(0, -.24), (.14, -.22), (.22, -.06), (.25, .1), (.2, .22), (.08, .27), (0, .27)]), "FF8126")
    for z, a in ((.12, -.35), (.02, 1.05)):
        p += tubo([(.243 * math.sin(a + t), -.243 * math.cos(a + t), z) for t in np.linspace(-.34, .34, 8)], .024, "DB6418")
    folha = curva([(0, 0), (.13, .2), (.15, .42), (0, .64), (-.15, .42), (-.13, .2)], fechado=True)
    for g, y, e in ((-38, .04, .86), (38, .04, .86), (0, -.04, 1.05)):
        p += mover(inflar(folha, .1, FOLHA, borda=.5), (0, y, .2), (0, g, 0), e)
    return p


def _repolho():
    p = esfera((0, 0, .34), (.36, .36, .34), "D3F29B")
    p += _calice([(0, 0), (.3, .04), (.43, .24), (.42, .48), (.37, .49), (.36, .28), (0, .1)], "A2DE70", 5, .05, 22, .2)
    return p + _calice([(0, -.04), (.38, -.02), (.6, .14), (.7, .36), (.64, .38), (.52, .18), (0, .02)], "62C66C", 7, .05, 40, .16)


def _tomateiro():
    p = _poste((.06, .1, -.1), 2.14, .08, MADEIRA) + mover(_anel(.1, 0, .035, CORDA), (.05, .06, 1.02), (12, 0, 0))
    p += tubo(curva([(.1, 0, 0), (-.09, -.03, .4), (.09, -.03, .8), (-.07, -.03, 1.15), (.04, -.02, 1.4)]), np.linspace(.08, .055, 49), CAULE)
    folha = curva([(0, 0), (.19, .16), (.22, .42), (0, .66), (-.22, .42), (-.19, .16)], fechado=True)
    for z, g, y in ((.32, -76, .02), (.36, 76, .04), (.78, -64, .02), (.86, 64, .02), (1.18, -46, 0), (1.24, 46, 0), (1.32, -2, -.04)):
        p += mover(inflar(folha, .09, RAMO, borda=.5), (.05 * math.copysign(1, g), y, z), (0, g, 0), 1 - .14 * (z > 1))
    for x, z, r in ((-.3, .5, .2), (.3, .6, .215), (-.24, 1.0, .19), (.25, 1.1, .175)):
        p += esfera((x, -.2, z), (r, r, r * .92), CORAL) + tubo([(x, -.2, z + r * .8), (x + .02, -.18, z + r * 1.35)], .032, CAULE)
        for i in range(5):
            a = i * 2 * pi / 5
            p += esfera((x + r * .4 * math.sin(a), -.2 - r * .4 * math.cos(a), z + r * .85), (r * .36, r * .36, r * .16), CAULE)
    return p


def _regador():
    claro = "5C8DFF"
    p = girar(arredondar([(0, 0), (.45, 0), (.38, .64), (.3, .64), (.3, .52), (0, .52)], .06, fechado=False), AZUL)
    p += _anel(.36, .64, .06, claro) + _anel(.43, .065, .065, claro)
    p += tubo(curva([(.3, 0, .18), (.62, 0, .34), (.84, 0, .74)]), np.linspace(.125, .085, 25), AZUL, pontas=False)
    p += mover(girar(arredondar([(0, 0), (.09, 0), (.24, .17), (.24, .26), (0, .26)], .04, fechado=False), claro), (.81, 0, .68), (0, 32, 0))
    return p + tubo(curva([(-.34, 0, .6), (-.62, 0, .72), (-.8, 0, .46), (-.66, 0, .2), (-.42, 0, .15)]), .07, claro)


def _leira(comprido, semente):
    """Terra amontoada em fileira."""
    s, bolas = random.Random(semente), []
    for x in np.arange(-comprido / 2, comprido / 2 + .01, .25):
        bolas += esfera((x + s.uniform(-.05, .05), s.uniform(-.06, .06), s.uniform(-.03, .05)), (.3, s.uniform(.4, .48), s.uniform(.27, .36)), HUMO)
    return _assentar(fundir(bolas, _terra(HUMO), grao=.045, suave=4))


def horta():
    p = mover(_leira(2.4, 3), (.18, .62, 0)) + mover(_leira(2.1, 8), (-.45, -.42, 0))
    p += mover(_tomateiro(), (-.62, .62, .26), escala=1.12) + mover(_repolho(), (.7, .62, .27), escala=1.12)
    for x in (-1.24, -.55, .14):
        p += mover(_cenoura(), (x, -.46, .33), (0, 4 * math.copysign(1, x + .5), 0), 1.1)
    return mover(p + mover(_regador(), (1.3, -.58, 0), (0, 0, 8)), giro=(0, 0, 4))


# ---------- banco e balanço

def banco():
    p = []
    for y in (-.27, .17):
        p += caixa((0, y, .72), (2.62, .41, .18), .08, CLARA)
    for x in (-1.34, 1.34):
        p += _poste((x, -.4, 0), 1.2, .13, MADEIRA) + _poste((x, .4, 0), 1.78, .13, MADEIRA, (-5, 0, 0))
        p += caixa((x, -.02, 1.15), (.32, 1.08, .2), .095, MADEIRA)
    alto = [(x, .46 + .3 * math.cos(x * pi / 2.6) + .14 * math.exp(-(x / .4) ** 2)) for x in np.linspace(1.3, -1.3, 14)]
    p += mover(placa(arredondar([(-1.3, 0), (1.3, 0)] + alto, .1, 5), .19, .08, CLARA), (0, .52, 1.02), (-8, 0, 0))
    p += coracao((0, .32, 1.62), .29, CORAL)
    for x, g, cor, vivo in ((-.76, -7, AZUL, "7BA3FF"), (.72, 9, ROXO, "B28BFF")):
        p += mover(_almofada(.84, cor, vivo), (x, .13, 1.27), (-14, g, 0))
    return mover(p, giro=(0, 0, 9))


def _corda(em, alto, grosso=.056):
    """De pé, de dois fios torcidos."""
    p, z = [], np.linspace(0, alto, 60)
    for lado in (-1, 1):
        p += tubo(np.stack([lado * grosso * .6 * np.cos(z * 13), lado * grosso * .6 * np.sin(z * 13), z], 1), grosso, CORDA)
    return mover(p, em)


def balanco():
    tronco = curva([(-1.2, 0, -.1), (-1.16, 0, .7), (-1.22, 0, 1.6), (-1.05, 0, 2.6)])
    p = tubo(tronco, np.linspace(.54, .38, len(tronco)), TERRA, pontas=False)
    for a, longe in ((-2.7, .86), (-1.75, .8), (-.75, .84), (.1, .78)):
        p += tubo(curva([(-1.18 + .2 * math.cos(a), .2 * math.sin(a), .44), (-1.18 + .54 * math.cos(a), .54 * math.sin(a), .14),
                         (-1.18 + longe * math.cos(a), longe * math.sin(a), .06)]), np.linspace(.27, .14, 25), TERRA)
    galho = curva([(-1.1, 0, 1.55), (-.45, -.06, 2.06), (.45, -.1, 2.28), (2.1, -.1, 2.36)])
    p = _assentar(fundir(p + tubo(galho, np.linspace(.31, .19, len(galho)), TERRA), TERRA, grao=.045, suave=10))
    copa = esfera((0, .2, 3.55), (1.6, .9, 1.15), FRONDE)
    for x, y, z, r in ((-.05, .1, 4.56, .78), (.95, .1, 4.24, .78), (1.55, .1, 3.54, .78), (1.3, .1, 2.94, .52), (-1.02, .1, 4.22, .78), (-1.56, .1, 3.54, .78), (-1.38, 0, 2.95, .6),
                       (-.74, -.5, 3.06, .64), (.42, -.5, 3.24, .68), (-.42, -.54, 3.94, .68), (.72, -.44, 3.92, .62), (.2, -.3, 4.2, .5)):
        copa += esfera((x, y, z), (r * 1.06, r, r), FRONDE)
    copa = fundir(copa, FRONDE, grao=.06, suave=40)
    for x, z in ((-1.62, 3.44), (-.76, 2.96), (.46, 3.2), (1.6, 3.42), (-.48, 3.98), (.92, 4.12)):
        # A copa muda de forma ao fundir: a maçã encosta onde ela ficou.
        y = min(v.co.y for v in copa[0].data.vertices if math.hypot(v.co.x - x, v.co.z - z) < .1) - .06
        p += esfera((x, y, z), .17, CORAL) + tubo([(x, y, z + .12), (x + .03, y, z + .26)], .034, TERRA)
    p += copa
    for x, z in ((.4, 2.26), (1.74, 2.35)):
        p += _corda((x, -.1, .6), z - .6)
        for dx in (-.075, .075):
            p += tubo([(x + dx, -.1 + .26 * math.cos(t), z + .26 * math.sin(t)) for t in np.linspace(0, 2 * pi, 30)[:-1]], .075, CORDA, fechado=True)
        p += esfera((x, -.1, .48), .13, CORDA)
    p += caixa((1.07, -.1, .64), (1.8, .64, .18), .08, CLARA)
    return p + mover(inflar(contorno_coracao(.46), .19, CORAL, borda=.35), (1.03, -.08, 1.14), (-10, -9, 14))


OBJETOS = dict(canteiro=canteiro, correios=correios, horta=horta, banco=banco, balanco=balanco)
