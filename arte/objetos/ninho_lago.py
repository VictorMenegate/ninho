"""O ninho: peças do lago."""
import numpy as np

from comidas import melancia
from datas import _anel
from ninho_jardim import CAL, CAULE, CLARA, CORDA, _assentar, _capim, _florzinha, _poste
from pecas import *
from pecas import _modificar, _objeto, _pronto

PALHA, ESCURA, AZUL_CLARO, LILAS = "E3A65B", "B66A3A", "5C8DFF", "A06BFA"


def _agua(rx, ry, fase=0., z=0.):
    """O que se mexe na água em volta de quem boia: mancha clara e uma onda branca, de beira mole para não virar um prato."""
    mole = lambda a, r, _: r * (1 + .03 * math.sin(3 * a + fase) + .02 * math.sin(5 * a + 2 * fase))
    p = girar([(0, .02), (.98, .02), (1, .01), (1, 0), (0, 0)], "BDEBFF", mole)
    p += girar([(.8, .015), (.815, .035), (.9, .035), (.915, .015)], BRANCO, mole)
    return mover(p, (0, 0, z), escala=(rx, ry, 1))


# ---------- patinhos

def _pato(corpo, asa, tam, colar=None):
    """Nada para a direita, com a linha da água em zero, e olha para quem vê."""
    p = esfera((-.04, 0, .3), (.66, .48, .44), corpo) + esfera((.34, 0, .62), (.29, .28, .36), corpo) + esfera((.42, 0, 1.0), (.39, .37, .37), corpo)
    p += tubo(curva([(-.38, 0, .42), (-.64, 0, .58), (-.78, 0, .8)]), np.linspace(.27, .09, 25), corpo)
    p = _assentar(fundir(p, corpo, grao=.04, suave=6))
    # Só a asa de cá: a outra aparece por trás da cabeça como uma orelha.
    p += mover(inflar(curva([(.26, .04), (.12, .2), (-.14, .22), (-.46, .34), (-.4, .04), (-.1, -.16), (.16, -.12)], fechado=True), .1, asa, borda=.5),
               (-.06, -.42, .42), (-14, 0, -15))
    cara = []
    for lado in (-1, 1):
        cara += esfera((.27, lado * .2, .1), (.06, .06, .092), NOITE) + esfera((.31, lado * .2 - .03, .145), .03, BRANCO)
        cara += esfera((.27, lado * .27, -.05), (.05, .06, .045), "FF9CA6")
    cara += mover(esfera((0, 0, 0), (.2, .19, .065), LARANJA), (.42, 0, -.02), (0, -8, 0)) + mover(esfera((0, 0, 0), (.14, .14, .05), "F07A22"), (.39, 0, -.09), (0, 6, 0))
    if colar:
        p += mover(_anel(.3, 0, .07, colar), (.37, 0, .71), (0, 9, 0)) + esfera((.6, -.24, .64), .09, MEL)
    else:
        cara += tubo(curva([(-.02, 0, .33), (-.06, 0, .47), (-.18, 0, .53)]), np.linspace(.06, .035, 25), corpo)
    return mover(p + mover(cara, (.42, 0, 1.0), (0, 0, -34)), escala=tam)


def patinhos():
    p = []
    for i, (x, y, g, tam, cores) in enumerate(((-1.78, .46, -18, .72, ("FFD03A", "FFB41F")), (-.56, .1, -30, .72, ("FFD03A", "FFB41F")), (.92, -.36, -20, 1.0, (BRANCO, "FFE9CE", AZUL)))):
        p += mover(_pato(*cores[:2], tam, *cores[2:]), (x, y, 0), (0, 0, g)) + mover(_agua(.98 * tam, .8 * tam, i * 2, i * .012), (x, y, 0), (0, 0, g))
    return p


# ---------- piquenique

def _xadrez(lado, casas, cores, onde):
    """Pano xadrez de `casas` por `casas`, gordinho. `onde(x, y)` devolve onde cada ponto dele vai parar."""
    passos = 8
    n = casas * passos
    grade = np.linspace(-lado / 2, lado / 2, n + 1)
    ob = _objeto([onde(x, y) for y in grade for x in grade],
                 [(j * (n + 1) + i, j * (n + 1) + i + 1, (j + 1) * (n + 1) + i + 1, (j + 1) * (n + 1) + i) for j in range(n) for i in range(n)])
    _modificar(ob, "SOLIDIFY", thickness=.09, offset=1)
    _modificar(ob, "BEVEL", width=.035, segments=3, limit_method="ANGLE")
    for cor in cores:
        ob.data.materials.append(material(cor, .8))
    ob.data.polygons.foreach_set("material_index", [(i // passos + j // passos) % 2 for j in range(n) for i in range(n)])
    # `_pronto` deixa uma cor só; aqui cada casa fica com a dela.
    bpy.context.view_layer.update()
    malha = bpy.data.meshes.new_from_object(ob.evaluated_get(bpy.context.evaluated_depsgraph_get()))
    malha.polygons.foreach_set("use_smooth", [True] * len(malha.polygons))
    bpy.data.objects.remove(ob)
    novo = bpy.data.objects.new("peca", malha)
    bpy.context.collection.objects.link(novo)
    return [novo]


def _vime(r, alto, cor, fios=5, ondas=9):
    """Cesto trançado: cada fio passa por fora onde o vizinho passa por dentro, e no vão se vê o fundo escuro."""
    p = girar([(0, 0), (r * .8, 0), (r * .94, alto), (r * .8, alto), (r * .74, alto * .5), (0, alto * .5)], "C07C3C")
    grosso = alto / fios * .56
    for i in range(fios):
        z = alto * (i + .5) / fios
        volta = [(t, r * (.84 + .14 * z / alto) + .045 * math.cos(ondas * t + pi * i)) for t in np.linspace(0, 2 * pi, 181)[:-1]]
        p += tubo([(q * math.cos(t), q * math.sin(t), z) for t, q in volta], grosso, cor, fechado=True)
    return p


def _cesto():
    """Redondo, de duas tampas presas no meio: a da direita está aberta, com o pão para fora."""
    p = mover(_vime(.8, .72, PALHA) + _anel(.8, .74, .08, MADEIRA) + _anel(.72, .05, .06, MADEIRA), escala=(1, .74, 1))
    p += tubo([(0, .66 * math.cos(t), .72 + .74 * math.sin(t)) for t in np.linspace(0, pi, 40)], .08, MADEIRA)
    meia = arredondar([(.03, -.6)] + [(.85 * math.sin(t), -.63 * math.cos(t)) for t in np.linspace(.1, pi - .1, 24)] + [(.03, .6)], .06, 4)
    tampa = mover(placa(meia, .09, .04, CLARA) + tubo([(x, 0, z) for x, z in meia], .06, MADEIRA, fechado=True), giro=(-90, 0, 0))
    p += mover(copiar(tampa), (-.02, 0, .83), escala=(-1, 1, 1)) + mover(tampa, (.04, 0, .85), (0, -52, 0))
    pao = fundir(esfera((0, 0, 0), (.18, .18, .62), "E6A14B") + esfera((0, 0, .3), (.19, .19, .34), "E6A14B"), "E6A14B", grao=.03)
    for z in (-.1, .13, .36):
        pao += tubo([(-.1, -.165, z), (.1, -.165, z + .06)], .036, "FFE6B8")
    return p + mover(pao, (.42, -.1, .86), (0, 38, 0))


def _caneca(cor, claro):
    p = girar(arredondar([(0, 0), (.26, 0), (.3, .52), (.245, .52), (.23, .43), (0, .43)], .05, fechado=False), cor)
    p += girar([(0, .44), (.25, .44), (.25, .41)], "6B3B26") + _anel(.275, .52, .038, claro)
    return p + tubo(curva([(.26, 0, .42), (.45, 0, .42), (.48, 0, .25), (.4, 0, .12), (.25, 0, .12)]), .056, cor)


def _bolinho():
    p = girar(arredondar([(0, 0), (.24, 0), (.34, .34), (0, .34)], .04, fechado=False), CORAL, lambda a, r, z: r * (1 + .04 * math.cos(16 * a)))
    for r, z, g in ((.23, .4, .15), (.15, .54, .13), (.07, .66, .1)):
        p += tubo([(r * math.cos(t), r * math.sin(t), z) for t in np.linspace(0, 2 * pi, 30)[:-1]], g, "FFC2D8", fechado=True)
    return p + esfera((0, 0, .74), .1, "FFC2D8") + esfera((0, -.02, .87), .105, CORAL)


def piquenique():
    lado, dobra, raio = 3.3, 1.8, .14

    def pano(x, y):
        m = lado / 2
        x, y = x * (1 - .05 * abs(y / m) ** 5), y * (1 - .05 * abs(x / m) ** 5)
        beira = max(0., max(abs(x), abs(y)) / m - .72) / .28
        z = .04 * math.sin(1.9 * x + .6) * math.cos(1.6 * y) + .07 + .05 * beira ** 1.5 * math.sin(3.6 * (x - y) + .8)
        # A quina da frente vira por cima, como se enrolada num cano: é a dobra que faz o pano parecer pano.
        longe = (x - y) / math.sqrt(2) - dobra
        if longe > 0:
            recuo = longe - raio * math.sin(min(longe / raio, pi)) + max(0., longe - pi * raio)
            x, y, z = x - recuo / math.sqrt(2), y + recuo / math.sqrt(2), z + raio * (1 - math.cos(min(longe / raio, pi)))
        return x, y, max(z, 0)

    p = _xadrez(lado, 6, (CORAL, "FFF0DC"), pano)
    p += mover(_cesto(), (-.42, .62, .1), (0, 0, -40), 1.14)
    p += mover(_caneca(AZUL, AZUL_CLARO), (-.98, -.5, .1), (0, 0, 170)) + mover(_caneca(ROXO, LILAS), (-.24, -.58, .1), (0, 0, -20))
    p += mover(melancia(), (1.08, .22, 1.02), (0, 4, 10), .48)
    return mover(p + mover(_bolinho(), (.45, -.36, .1)), giro=(0, 0, 14))


# ---------- ponte

def ponte():
    vao, sobe = 2.35, 1.0
    arco = lambda x: .26 + sobe * (1 - (x / vao) ** 2)
    p = []
    for x in np.linspace(-vao + .2, vao - .2, 14):
        p += mover(caixa((0, 0, 0), (.31, 1.36, .13), .055, CLARA), (x, 0, arco(x)), (0, math.degrees(math.atan(2 * sobe * x / vao ** 2)), 0))
    cima = [(x, arco(x) - .06) for x in np.linspace(-vao, vao, 40)]
    baixo = [(x, (sobe - .24) * (1 - (x / (vao - .5)) ** 2)) for x in np.linspace(vao - .5, -vao + .5, 40)]
    pilares = np.linspace(-vao + .12, vao - .12, 5)
    for y in (-.66, .66):
        p += mover(placa(arredondar([(-vao, 0)] + cima + [(vao, 0)] + baixo, .06, 3), .2, .07, MADEIRA), (0, y, 0))
        for i, x in enumerate(pilares):
            ponta = i in (0, 4)
            r, pe = (.15, 0) if ponta else (.1, arco(x) - .1)
            p += _poste((x, y, pe), arco(x) + .94 - pe, r, MADEIRA) + esfera((x, y, arco(x) + .98), r * 1.5, MEL)
        p += tubo([(x, y, arco(x) + .66) for x in np.linspace(pilares[0], pilares[-1], 50)], .085, CLARA)
    p += tubo([(x, -.7, arco(x) - .04) for x in np.linspace(pilares[0], pilares[-1], 50)], .075, CLARA)
    for a, b in zip(pilares, pilares[1:]):
        fio = [(a + (b - a) * t, -.82, arco(a) * (1 - t) + arco(b) * t + .68 - 1.4 * t * (1 - t)) for t in np.linspace(0, 1, 25)]
        p += tubo(fio, .035, CAULE)
        for k, cor in ((6, ROSA), (12, BRANCO), (18, ROSA)):
            p += mover(_florzinha(cor), (fio[k][0], -.88, fio[k][2]), (0, 0, 16), .84)
    for x in pilares:
        p += mover(_florzinha(CORAL), (x, -.9, arco(x) + .66), (0, 0, 16), .9)
    return mover(p + coracao((0, -.79, arco(0) - .28), .19, CREME), giro=(0, 0, 11))


# ---------- pescaria

def _balde_com_peixe():
    p = girar(arredondar([(0, 0), (.32, 0), (.44, .6), (.38, .6), (.32, .3), (0, .3)], .05, fechado=False), AZUL)
    p += _anel(.43, .6, .055, AZUL_CLARO) + girar([(0, .5), (.38, .5), (.38, .45)], "8FD8FF")
    p += tubo([(.45 * math.cos(t), .1 + .12 * math.sin(t), .6 + .5 * math.sin(t)) for t in np.linspace(0, pi, 30)], .04, PRATA)
    escura = "F0692A"
    peixe = esfera((0, .02, .62), (.28, .24, .33), LARANJA)
    crista = inflar(curva([(-.2, -.06), (-.1, .16), (.1, .2), (.24, .1), (.18, -.08)], fechado=True), .06, escura, borda=.6)
    peixe += mover(crista, (0, .06, .93), (0, 0, 62))
    for lado in (-1, 1):
        peixe += mover(esfera((0, 0, 0), (.15, .05, .09), escura), (lado * .34, -.12, .69), (0, lado * 26, 0))
        peixe += esfera((lado * .13, -.19, .77), (.055, .05, .085), NOITE) + esfera((lado * .13 - .02, -.235, .805), .024, BRANCO)
        peixe += esfera((lado * .2, -.185, .665), (.045, .03, .032), "FF6F61")
    peixe += tubo([(.06 * math.cos(t), -.235, .69 - .05 * math.sin(t)) for t in np.linspace(.1, pi - .1, 10)], .022, NOITE)
    return p + mover(peixe, giro=(0, 0, -6))


def pescaria():
    p = []
    for x in np.linspace(-1.3, 1.3, 7):
        p += caixa((x, 0, .82), (.41, 1.4, .16), .07, CLARA)
    for y in (-.5, .5):
        p += caixa((0, y, .67), (2.8, .2, .2), .07, MADEIRA)
    for x, alto in ((-1.2, 1.36), (1.2, 1.6)):
        for y in (-.68, .68):
            p += _poste((x, y, 0), alto, .19, MADEIRA) + mover(_anel(.19, 0, .05, CORDA) + _anel(.19, .09, .05, CORDA), (x, y, alto - .38))
    # A vara descansa no alto da estaca da frente.
    vara = curva([(.12, -.36, .98), (1.2, -.68, 1.7), (1.95, -.9, 2.3), (2.4, -1.02, 2.5)])
    p += tubo(vara, np.linspace(.085, .04, len(vara)), CORAL) + tubo(vara[:9], .115, CAL)
    p += tubo([(2.4, -1.02, 2.5), (2.42, -1.02, .5)], .024, CAL)
    p += esfera((2.42, -1.02, .24), .21, BRANCO) + esfera((2.42, -1.02, .285), (.216, .216, .17), CORAL) + tubo([(2.42, -1.02, .4), (2.42, -1.02, .56)], .045, NOITE)
    return mover(p + mover(_balde_com_peixe(), (-.52, -.1, .9), (0, 0, 16), 1.2), giro=(0, 0, 4))


# ---------- barquinho

def barquinho():
    comprido = 1.5

    def beira(u):
        """Meia largura e altura da borda em u, da popa redonda (-1) à proa em bico (1)."""
        return .78 * (1 - abs(u) ** 2.4) ** (.55 if u < 0 else .82), .84 + .1 * u * u + .2 * max(0, u) ** 3

    def casco(de, ate, cor, folga=0.):
        """A faixa do casco que vai de `de` a `ate`, em fração da borda ao fundo."""
        p = []
        for lado in (-1, 1):
            verts, nu, nd = [], 61, max(4, round(30 * (ate - de)))
            for i in range(nu):
                u = -math.cos(i / (nu - 1) * pi)
                largo, alto = beira(u)
                fundo = -.2 + .36 * u ** 4 + folga
                for d in np.linspace(de, ate, nd):
                    verts.append((u * (comprido - folga) * (1 - .22 * d ** 1.6), lado * max(0, largo - folga) * (1 - d ** 2.4) ** .5, max(0, alto - (alto - fundo) * d)))
            p += _pronto(_objeto(verts, [(i * nd + j, i * nd + j + 1, (i + 1) * nd + j + 1, (i + 1) * nd + j) for i in range(nu - 1) for j in range(nd - 1)]), cor)
        return p

    p = casco(0, .14, MADEIRA) + casco(.14, .34, CORAL) + casco(.34, 1, MADEIRA) + casco(0, 1, ESCURA, .1)
    us = -np.cos(np.linspace(0, pi, 60))
    p += tubo([(u * comprido, -beira(u)[0], beira(u)[1]) for u in us] + [(u * comprido, beira(u)[0], beira(u)[1]) for u in us[-2:0:-1]], .095, CAL, fechado=True)
    p += tubo([(0, 0, .2), (0, 0, 3.7)], .08, MADEIRA)
    vela = arredondar([(0, 1.1), (1.34, 1.08), (1.14, 1.98), (.66, 2.76), (0, 3.42)], .42, 14)
    for lado, cor in ((1, ROXO), (-1, AZUL)):
        pano = vela * (lado, 1)
        p += mover(inflar(pano, .18, cor, borda=.4) + tubo([(x, 0, z) for x, z in pano], .05, CAL, fechado=True), (lado * .1, 0, 0))
    p += coracao((0, -.21, 1.86), .44, CAL)
    p += mover(placa(arredondar([(0, .27), (.72, .06), (.72, -.06), (0, -.27)], .09), .14, .06, CORAL), (.04, 0, 3.49))
    return mover(p, giro=(0, 0, 7)) + _agua(1.72, 1.04, 1.)


# ---------- moinho

def _aceso(cor, forca):
    """A janela com alguém em casa."""
    m = material(cor, .5)
    p = m.node_tree.nodes["Principled BSDF"].inputs
    p["Emission Color"].default_value, p["Emission Strength"].default_value = p["Base Color"].default_value, forca
    return m


def _pa():
    """Pá branca de beira e ripas coral, mais larga na ponta. O cubo da roda é o zero."""
    fora = arredondar([(-.21, .5), (.21, .5), (.37, 1.86), (-.37, 1.86)], .17)
    p = placa(fora, .13, .05, CAL) + tubo([(x, -.02, z) for x, z in fora], .065, CORAL, fechado=True)
    for z in (.86, 1.2, 1.54):
        meia = .21 + .16 * (z - .5) / 1.36
        p += tubo([(-meia, -.07, z), (meia, -.07, z)], .05, CORAL)
    return p + tubo([(0, -.07, 0), (0, -.07, 1.72)], .085, MADEIRA)


def moinho():
    parede = curva([(1.1, 0), (1.0, .5), (.88, 1.3), (.79, 2.1), (.76, 2.7)])
    raio = lambda z: float(np.interp(z, parede[:, 1], parede[:, 0]))
    p = girar(np.vstack([[(0, 0)], parede, [(0, 2.7)]]), CREME) + _assentar(_anel(1.1, .1, .12, "E9C08A"))
    for g, z in ((38, .62), (52, .8), (46, 2.08), (-34, 1.0), (-48, .82), (-24, 2.2), (30, 2.24)):
        a = math.radians(g)
        p += mover(caixa((0, 0, 0), (.32, .1, .16), .045, "F2D9AE"), (raio(z) * math.sin(a), -raio(z) * math.cos(a), z), (-8, 0, g))
    p += _anel(.82, 2.68, .1, CAL)
    p += girar(curva([(0, 2.66), (.94, 2.66), (1.02, 2.78), (.9, 3.16), (.56, 3.52), (0, 3.68)]), CORAL, lambda a, r, z: r * (.965 + .035 * abs(math.cos(a * 6)) ** .6))
    p += esfera((0, 0, 3.76), .15, MEL)
    porta = np.array([(.36, 0), (.36, .62)] + [(.36 * math.cos(t), .62 + .36 * math.sin(t)) for t in np.linspace(.1, pi - .1, 16)] + [(-.36, .62), (-.36, 0)])
    p += mover(placa(porta, .34, .05, ESCURA) + mover(tubo([(x, 0, z) for x, z in porta], .08, CLARA) + esfera((.2, -.08, .5), .065, MEL), (0, -.14, 0)), (0, -.92, .08), (-9, 0, 0))
    aro = [(.23 * math.cos(t), -.06, .23 * math.sin(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]]
    janela = esfera((0, 0, 0), (.22, .08, .22), _aceso("FFC23D", .45)) + tubo(aro, .065, CLARA, fechado=True)
    janela += tubo([(0, -.09, -.2), (0, -.09, .2)], .03, CLARA) + tubo([(-.2, -.09, 0), (.2, -.09, 0)], .03, CLARA)
    p += mover(janela, (0, -raio(1.7), 1.7), (-7, 0, 0))
    roda = esfera((0, -.1, 0), (.22, .18, .22), MEL)
    for g in range(45, 360, 90):
        roda += mover(_pa(), giro=(0, g, 0))
    p += tubo([(0, 0, 2.94), (0, -1.16, 2.94)], .13, MADEIRA) + mover(roda, (0, -1.24, 2.94))
    for x, y, tam in ((-.86, -.92, 1.05), (.98, -.86, .95)):
        p += mover(_capim(tam, 7), (x, y, -.02), (0, 0, 22))
    for x, y, z, tom in ((-1.08, -.98, .5, ROSA), (-.7, -1.12, .34, BRANCO), (.9, -1.02, .42, BRANCO)):
        p += tubo([(x * .96, -.88, .06), (x, y, z)], .04, CAULE) + mover(_florzinha(tom), (x, y - .03, z), (-10, 0, 22), 1.1)
    return p


OBJETOS = dict(patinhos=patinhos, piquenique=piquenique, ponte=ponte, pescaria=pescaria, barquinho=barquinho, moinho=moinho)
