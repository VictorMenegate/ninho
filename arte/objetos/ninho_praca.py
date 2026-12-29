"""O ninho: peças da pracinha."""
import random

import numpy as np
from mathutils.bvhtree import BVHTree

from datas import _anel
from pecas import *
from pecas import _objeto, _pronto

# Quanto se gira em torno de z o que deve olhar direto para a câmera.
PARA_CA = 22


def _aceso(cor, brilho=.7, rugoso=.42):
    """A cor com luz própria: lâmpada, janela, água, e o que ficaria apagado na sombra de um teto."""
    nome = f"{cor}-{rugoso}-aceso-{brilho}"
    if nome not in bpy.data.materials:
        m = material(cor, rugoso).copy()
        m.name = nome
        p = m.node_tree.nodes["Principled BSDF"].inputs
        linear = p["Base Color"].default_value[:]
        p["Emission Color"].default_value, p["Emission Strength"].default_value = linear, brilho
        # O que ela brilha deixa de receber: somadas, as duas luzes estouram e o mel vira limão.
        p["Base Color"].default_value = [c * (1 - brilho) for c in linear[:3]] + [1]
    return bpy.data.materials[nome]


def _lume(cor):
    """Lâmpada acesa: quase branca no meio, com a cor só na beirada. De cor por igual ela parece uma bola pintada."""
    nome = f"{cor}-aceso-lume"
    if nome not in bpy.data.materials:
        m = _aceso(cor, 1).copy()
        m.name = nome
        nos, liga = m.node_tree.nodes, m.node_tree.links
        p = nos["Principled BSDF"].inputs["Emission Color"]
        olhar, rampa = nos.new("ShaderNodeLayerWeight"), nos.new("ShaderNodeValToRGB")
        meio, beira = rampa.color_ramp.elements
        meio.position, meio.color, beira.position, beira.color = 0, (1, .95, .82, 1), .6, p.default_value
        liga.new(olhar.outputs["Facing"], rampa.inputs[0])
        liga.new(rampa.outputs[0], p)
    return bpy.data.materials[nome]


def _lugar(em, para, gira=0, escala=1):
    """A matriz que encosta em `em` o que foi feito olhando para -y, agora olhando para `para`."""
    rumo = Vector(para).to_track_quat("-Y", "Z") @ Euler((0, math.radians(gira), 0)).to_quaternion()
    return Matrix.LocRotScale(Vector(em), rumo, Vector((escala,) * 3))


def _pousar(pecas, onde):
    for p in pecas:
        p.data.transform(onde)
    return pecas


def _gomos(perfil, n, cores, bojo=0., passos=12):
    """Torneia o perfil [(raio, z)] em `n` gomos de lona, com as cores em rodízio. `bojo` estufa o meio de cada um."""
    p, k = [], len(perfil)
    for c, cor in enumerate(cores):
        verts, faces = [], []
        for g in range(c, n, len(cores)):
            base = len(verts)
            for i in range(passos + 1):
                a, f = (g - .5 + i / passos) / n * 2 * pi, 1 + bojo * math.sin(i / passos * pi)
                verts += [(r * f * math.sin(a), -r * f * math.cos(a), z) for r, z in perfil]
            faces += [(base + i * k + j, base + (i + 1) * k + j, base + (i + 1) * k + j + 1, base + i * k + j + 1)
                      for i in range(passos) for j in range(k - 1)]
        p += _pronto(_objeto(verts, faces), cor)
    return p


def _em_volta(n, raio, z, comeco=0.):
    """`n` lugares numa volta, cada um com o ângulo dele em graus."""
    return [((raio * math.sin(a), -raio * math.cos(a), z), math.degrees(a)) for a in (comeco + i / n * 2 * pi for i in range(n))]


def _babado(larg, alto, cor):
    """Meia-lua de lona, pendurada pela borda de cima."""
    return placa(np.array([(larg / 2 * math.cos(t), alto * math.sin(t)) for t in np.linspace(pi, 2 * pi, 20)]), .09, .04, cor)


def _tira(linha, grossura):
    """O contorno de uma tira que acompanha a linha, de pontas redondas."""
    linha = np.asarray(linha, float)
    d = np.gradient(linha, axis=0)
    n = np.stack([-d[:, 1], d[:, 0]], 1) / np.linalg.norm(d, axis=1)[:, None] * grossura / 2
    ponta = lambda q, a: [q + grossura / 2 * np.array((math.cos(t), math.sin(t))) for t in np.linspace(a + pi / 2, a - pi / 2, 9)[1:-1]]
    return np.vstack([linha + n, ponta(linha[-1], math.atan2(d[-1][1], d[-1][0])),
                      (linha - n)[::-1], ponta(linha[0], math.atan2(-d[0][1], -d[0][0]))])


def _roda(raio, cor, miolo, raios=6):
    """De pé, com o eixo em y."""
    p = tubo([(raio * .84 * math.cos(t), 0, raio * .84 * math.sin(t)) for t in np.linspace(0, 2 * pi, 60)[:-1]], raio * .16, cor, fechado=True)
    for i in range(raios):
        a = i / raios * 2 * pi
        p += tubo([(0, 0, 0), (raio * .8 * math.cos(a), 0, raio * .8 * math.sin(a))], raio * .085, CREME, pontas=False)
    return p + esfera((0, 0, 0), (raio * .26, raio * .24, raio * .26), miolo)


# ---------- escorregador

def _quadrado(a, r, z):
    """Para `girar`: a volta sai quadrada, de canto redondo."""
    return r / (abs(math.cos(a)) ** 5 + abs(math.sin(a)) ** 5) ** .2


def escorregador():
    p = []
    for x in (-.5, .5):
        for y in (-.46, .46):
            p += tubo([(x, y, .1), (x, y, 1.8)], .105, AZUL)
    p += caixa((0, 0, .86), (1.3, 1.2, .18), .08, CREME)
    p += mover(girar(arredondar([(0, .62), (.1, .6), (.8, .08), (.84, -.08), (0, -.06)], .1, fechado=False), CORAL, _quadrado), (0, 0, 1.86))
    p += mover(coracao((0, 0, .2), .24, MEL, .42), (0, 0, 2.42), (0, 0, PARA_CA - 55))
    for x, y, g in ((0, .46, 0), (.5, 0, 90)):
        p += mover(placa(retangulo(.84, .42, .16), .14, .06, CORAL), (x, y, 1.2), (0, 0, g))

    linha = curva([(-.42, .95), (-.74, .92), (-1.16, .58), (-1.48, .5), (-1.78, .41), (-2.18, .16), (-2.48, .12), (-2.72, .15)])
    p += placa(_tira(linha, .13), .86, .045, MEL)
    for y in (-.43, .43):
        p += tubo([(x, y, z + .08) for x, z in linha], .1, "FFD776")
    p += tubo([(-1.48, 0, .1), (-1.48, 0, .46)], .1, AZUL)

    for x in (-.28, .28):
        p += tubo([(x, -1.16, .08), (x, -.62, 1.06)], .075, AZUL)
    for k in (.16, .43, .7):
        p += tubo([(-.28, -1.16 + .54 * k, .08 + .98 * k), (.28, -1.16 + .54 * k, .08 + .98 * k)], .068, MEL)
    return mover(p, giro=(0, 0, 55))


# ---------- arco de flores

def _flor(cor, miolo=MEL, petalas=5):
    """Olha para -y e tem raio 1."""
    p, larga = [], .4 if petalas < 7 else .27
    for i in range(petalas):
        p += mover(esfera((0, 0, .56), (larga, .17, .45), cor), giro=(14, i / petalas * 360, 0))
    return p + esfera((0, -.12, 0), (.3, .2, .3), miolo)


def _folha(cor):
    return inflar(curva([(0, 0), (.3, .42), (.24, .78), (0, 1.15), (-.24, .78), (-.3, .42)], fechado=True), .12, cor, borda=.5)


def _vaso(cor, claro):
    return girar(arredondar([(0, 0), (.22, 0), (.29, .3), (0, .3)], .06, fechado=False), cor) + _anel(.28, .3, .06, claro)


def arco_flores():
    s, raio, pe, alto = random.Random(7), .9, .3, 1.2
    reto, curvo = alto - pe, pi * raio
    todo = 2 * reto + curvo

    def em(k):
        """O ponto a `k` de caminho do pé esquerdo e o rumo de quem sai do arco."""
        if k < reto or k > reto + curvo:
            lado = -1 if k < reto else 1
            return np.array((lado * raio, 0, pe + min(k, todo - k))), np.array((lado, 0, 0.))
        a = pi - (k - reto) / raio
        fora = np.array((math.cos(a), 0, math.sin(a)))
        return raio * fora + (0, 0, alto), fora

    ramos = []
    for k in np.arange(0, todo, .07):
        meio, fora = em(k)
        ramos += esfera(meio + fora * s.uniform(-.06, .06) + (0, s.uniform(-.05, .05), 0), s.uniform(.14, .2), "2FA35C")
    p = fundir(ramos, "2FA35C", grao=.03, suave=3)
    pele = BVHTree.FromPolygons([v.co for v in p[0].data.vertices], [f.vertices for f in p[0].data.polygons])

    def na_pele(k, volta):
        """Onde a folhagem acaba, a `volta` radianos da frente do ramo, o rumo de quem sai dele ali e o da própria folhagem."""
        meio, fora = em(k)
        rumo = Vector(math.cos(volta) * np.array((0, -1, 0)) + math.sin(volta) * fora)
        onde, normal, *_ = pele.ray_cast(Vector(meio) + rumo, -rumo)
        return onde, rumo, normal

    flores, postas = (_flor(ROSA), _flor(BRANCO, petalas=8), _flor(MEL, LARANJA), _flor("9B63FF")), []
    for tam, vezes in ((.165, 250), (.115, 520), (.075, 960)):
        for _ in range(vezes):
            k = s.uniform(.08, todo - .08)
            onde, rumo, _ = na_pele(k, s.uniform(-1.3, 1.3))
            if abs(k - todo / 2) < .24 + tam or any((onde - q).length < (tam + t) * .92 for q, t, _ in postas):
                continue
            # A cor que está mais longe dali, para nenhuma se juntar num canto.
            cor = max(range(4), key=lambda c: min([(onde - q).length for q, _, d in postas if d == c], default=9))
            postas.append((onde, tam, cor))
            p += _pousar(copiar(flores[cor]), _lugar(onde + rumo * tam * .12, rumo, s.uniform(0, 360), tam))

    def solta(q):
        perto, fora, *_ = pele.find_nearest(q)
        return (q - perto).dot(fora) > 0

    folhas, meios = [mover(_folha(cor), giro=(g, 0, 0)) for cor, g in (("4CC36B", 22), ("3AB05C", 32), ("23894B", 42))], []
    for _ in range(5000):
        folha = folhas[len(meios) % 3]
        onde, _, normal = na_pele(s.uniform(.05, todo - .05), s.uniform(-1.9, 1.9))
        # Nenhuma aponta para cima: de onde se olha, ela ficaria de ponta.
        lugar = _lugar(onde - normal * .02, normal, s.uniform(60, 300), s.uniform(.15, .2))
        # Nem junto de outra, nem em cima de uma flor, nem furando o vaso, nem com um pedaço afundado no ramo: só o pé entra nele.
        nervura = [lugar @ Vector((0, -.6 * k, k)) for k in (0, .5, 1)]
        if min(q.z for q in nervura) > .42 and all((nervura[1] - q).length > .1 for q in meios) \
                and all((q - r).length > t + .025 for q in nervura for r, t, _ in postas) \
                and all(solta(lugar @ v.co) for v in folha[0].data.vertices if v.co.z > .42):
            p += _pousar(copiar(folha), lugar)
            meios.append(nervura[1])
    for q in sum([*folhas, *flores], []):
        bpy.data.objects.remove(q)

    p += coracao((0, -.29, alto + raio + .07), .28, CREME, .3) + coracao((0, -.36, alto + raio + .07), .225, CORAL, .38)
    p += mover(_vaso(AZUL, "5C8DFF"), (-raio, 0, 0)) + mover(_vaso(ROXO, "A06BFA"), (raio, 0, 0))
    return mover(p, giro=(0, 0, PARA_CA))


# ---------- carrinho de sorvete

def _casquinha():
    """De pé no zero, com 1 de altura."""
    p = girar(arredondar([(0, 0), (.04, 0), (.23, .52), (.2, .56), (0, .56)], .03, fechado=False), "E9A94F")
    for lado in (-1, 1):
        for i in range(5):
            risco = [(.04 + .195 * k, i / 5 * 2 * pi + lado * k * 1.6, .52 * k) for k in np.linspace(.12, .98, 20)]
            p += tubo([(r * math.sin(a), -r * math.cos(a), z) for r, a, z in risco], .012, "C98335")
    p += _anel(.225, .53, .045, "F3BE6B")
    return p


def sorveteria():
    claro = "FFF6E6"
    p = caixa((0, 0, .62), (1.66, 1.0, .62), .14, CEU) + caixa((0, 0, .95), (1.86, 1.18, .14), .06, claro)
    p += mover(placa(retangulo(.64, .38, .16), .1, .04, claro), (0, -.5, .72)) + coracao((0, -.57, .74), .135, CORAL)
    for x in (-.52, .52):
        p += mover(_roda(.37, MEL, CORAL), (x, -.6, .37)) + mover(_roda(.37, MEL, CORAL), (x, .6, .37))
    for y in (-.36, .36):
        p += tubo(curva([(.8, y, .72), (1.1, y, .8), (1.16, y, .98)]), .05, MEL)
    p += tubo([(1.16, -.42, .98), (1.16, .42, .98)], .062, CORAL)
    for x, y, cor in ((-.6, -.28, ROSA), (-.2, -.28, "FFE08F"), (.2, -.28, "7FE0BA"), (.6, -.28, "B08BFF"),
                      (-.4, .2, "9A5B3C"), (0, .2, ROSA), (.4, .2, "FFE08F")):
        pote = girar(arredondar([(0, 0), (.17, 0), (.195, .13), (0, .13)], .03, fechado=False), PRATA)
        p += mover(pote, (x, y, .99)) + esfera((x, y, 1.18), .172, cor)
    for x in (-.82, .82):
        for y in (-.48, .48):
            p += tubo([(x, y, 1.0), (x, y, 1.8)], .055, claro)
    t = np.linspace(0, pi, 30)
    arco = arredondar(np.vstack([np.stack([.68 * np.cos(t), .34 * np.sin(t)], 1), [(-.68, -.06), (.68, -.06)]]), .04, 4)
    for i in range(9):
        x, cor = (i - 4) * .228, (CORAL, CREME)[i % 2]
        p += mover(placa(arco, .226, .04, cor), (x, 0, 1.8), (0, 0, 90)) + mover(_babado(.226, .19, cor), (x, -.66, 1.77))
    p += tubo([(-1.0, -.69, 1.78), (1.0, -.69, 1.78)], .045, MEL)
    bolas = esfera((0, 0, .7), .26, ROSA) + esfera((0, 0, .98), .21, "FFF1D0") + esfera((0, 0, 1.2), .085, CORAL)
    return p + mover(_casquinha() + bolas, (0, 0, 1.96), (0, 9, 0), .92)


# ---------- trenzinho

def _roda_de_trem(raio, cor):
    perfil = [(0, .07), (raio * .55, .07), (raio * .6, .03), (raio * .8, .03), (raio * .82, .08), (raio, .06), (raio, -.06), (0, -.06)]
    prato = girar(arredondar(perfil, .02, fechado=False), cor)
    return mover(prato + esfera((0, 0, .07), (raio * .24, raio * .24, .05), MEL), giro=(90, 0, 0))


def trenzinho():
    p = []
    for y in (-.38, .38):
        p += tubo([(-2.0, y, .15), (2.1, y, .15)], .055, PRATA)
    for i in range(8):
        p += caixa(((i - 3.4) * .52, 0, .06), (.22, 1.12, .12), .05, MADEIRA)
    # A locomotiva.
    p += caixa((.9, 0, .53), (1.76, .78, .18), .07, CORAL)
    caldeira = girar(arredondar([(0, 0), (.44, 0), (.44, 1.06), (.36, 1.16), (0, 1.16)], .08, fechado=False), AZUL)
    p += mover(caldeira + _anel(.44, .36, .042, MEL) + _anel(.44, .78, .042, MEL) + _anel(.36, 1.14, .055, MEL), (.58, 0, 1.0), (0, 90, 0))
    farol = girar(arredondar([(0, 0), (.16, 0), (.18, .12), (0, .12)], .04, fechado=False), MEL) + esfera((0, 0, .12), (.14, .14, .06), "FFF6D8")
    p += mover(farol, (1.72, 0, 1.04), (0, 90, 0))
    p += caixa((.24, 0, 1.04), (.8, 1.0, .98), .14, AZUL) + caixa((.24, 0, 1.58), (1.04, 1.22, .19), .09, CORAL)
    janela = placa(retangulo(.46, .44, .13), .06, .025, CREME) + placa(retangulo(.32, .3, .08), .08, .025, "9FDBFF")
    chamine = girar(arredondar([(0, 0), (.13, 0), (.13, .16), (.22, .3), (.22, .4), (0, .4)], .04, fechado=False), CORAL)
    p += mover(janela, (.24, -.5, 1.18)) + mover(chamine + _anel(.21, .38, .055, MEL), (1.36, 0, 1.36))
    p += esfera((.94, 0, 1.42), (.16, .16, .17), MEL)
    for x, z, r in ((1.3, 1.92, .13), (1.08, 2.05, .18), (.76, 2.13, .24)):
        p += esfera((x, 0, z), r, "F3F1FC")
    for x in (.36, .92, 1.48):
        p += mover(_roda_de_trem(.27, CORAL), (x, -.44, .44)) + mover(_roda_de_trem(.27, CORAL), (x, .44, .44), (0, 0, 180))
    p += tubo([(.36, -.57, .44), (1.48, -.57, .44)], .045, CREME)
    p += mover(placa(arredondar([(-.46, 0), (.46, 0), (.2, .42), (-.2, .42)], .14), .24, .1, MEL), (1.7, 0, .36), (90, 0, -90))
    # O vagão, com a carga de ossinhos.
    p += caixa((-1.12, 0, .53), (1.34, .78, .16), .06, CORAL) + tubo([(-.5, 0, .53), (.1, 0, .53)], .07, NOITE)
    p += caixa((-1.12, 0, .86), (1.26, .98, .58), .14, ROXO)
    p += mover(placa([retangulo(1.38, 1.1, .18), retangulo(1.06, .78, .1)], .14, .06, "A06BFA"), (-1.12, 0, 1.14), (90, 0, 0))
    p += coracao((-1.12, -.52, .83), .22, "FFC9DE")
    for x, y, z, g, r in ((-1.42, -.12, 1.26, 28, 14), (-1.0, -.2, 1.3, -30, -8), (-.8, .1, 1.24, 20, 40), (-1.2, .2, 1.36, -10, 10)):
        p += mover(osso(OURO, .46, .095, .135), (x, y, z), (0, g, r))
    for x in (-1.46, -.78):
        p += mover(_roda_de_trem(.21, MEL), (x, -.44, .38)) + mover(_roda_de_trem(.21, MEL), (x, .44, .38), (0, 0, 180))
    return mover(p, giro=(0, 0, -8))


# ---------- chafariz

def _agua(cor, alfa=1.):
    nome = f"{cor}-agua-{alfa}"
    if nome not in bpy.data.materials:
        m = _aceso(cor, .2, .12).copy()
        m.name, m.surface_render_method, m.use_backface_culling = nome, "DITHERED", alfa < 1
        m.node_tree.nodes["Principled BSDF"].inputs["Alpha"].default_value = alfa
    return bpy.data.materials[nome]


def _espuma(raio, z, n, tam, cor):
    s, p = random.Random(n), []
    for q, _ in _em_volta(n, raio, z):
        r = tam * s.uniform(.75, 1.25)
        p += esfera((q[0] * s.uniform(.97, 1.04), q[1] * s.uniform(.97, 1.04), z), (r, r, r * .75), cor)
    return p


def _veu(caminho, larg, grosso, cor):
    """Uma língua de água que segue o caminho [(raio, z)] e se abre ao cair."""
    fios, linha = [], curva(caminho, 8)
    abre = np.linspace(.8, 1.15, len(linha)) * larg
    for k in np.linspace(-1, 1, 7):
        fios += tubo([(r * math.sin(k * a), -r * math.cos(k * a), z - .05 * k * k) for (r, z), a in zip(linha, abre)], grosso, cor)
    p, n = fundir(fios, cor, grao=.025, suave=10), len(linha)
    for k, de, ate in ((-.5, .3, .62), (.1, .5, .85), (.58, .34, .56)):
        risco = [((r + grosso * .72) * math.sin(k * a), -(r + grosso * .72) * math.cos(k * a), z - .05 * k * k + grosso * .3)
                 for (r, z), a in list(zip(linha, abre))[int(de * n):int(ate * n)]]
        p += tubo(risco, grosso * .3, _agua("C4EAFF"))
    return p


def fonte():
    pedra, clara, agua, veu, espuma = "CFC7E6", "E9E3F6", _agua("4FB4FF"), _agua("5AB9FF", .82), _agua("F2FAFF")
    p = girar(arredondar([(0, 0), (1.4, 0), (1.3, .2), (1.36, .5), (1.24, .5), (1.2, .36), (0, .36)], .06, fechado=False), pedra)
    p += _anel(1.38, .09, .11, clara) + _anel(1.34, .53, .12, clara) + girar([(0, .47), (1.26, .47)], agua)
    p += girar(arredondar([(0, .4), (.42, .4), (.38, .56), (.2, .72), (.18, .95), (.28, 1.12), (0, 1.12)], .08, fechado=False), pedra)
    p += girar(arredondar([(0, 1.06), (.28, 1.08), (.7, 1.24), (.78, 1.38), (.66, 1.38), (.6, 1.32), (0, 1.3)], .06, fechado=False), pedra)
    p += _anel(.74, 1.38, .09, clara) + girar([(0, 1.38), (.68, 1.38)], agua)
    p += girar(arredondar([(0, 1.3), (.2, 1.3), (.12, 1.5), (.12, 1.74), (.24, 1.88), (0, 1.92)], .05, fechado=False), pedra)
    p += _anel(.21, 1.88, .065, clara)
    p += mover(osso(OURO, .56, .14, .195), (0, 0, 2.38), (0, -80, PARA_CA))
    grande = _veu([(.62, 1.4), (.76, 1.5), (.92, 1.42), (1.03, 1.1), (1.08, .8), (1.1, .48)], .2, .075, veu)
    for i in range(8):
        p += mover(copiar(grande), giro=(0, 0, (i + .5) / 8 * 360 + PARA_CA))
    pequeno = _veu([(.1, 1.77), (.2, 1.85), (.34, 1.78), (.42, 1.6), (.44, 1.38)], .32, .045, veu)
    for i in range(6):
        p += mover(copiar(pequeno), giro=(0, 0, i / 6 * 360 + PARA_CA))
    for q in grande + pequeno:
        bpy.data.objects.remove(q)
    return p + _espuma(1.13, .5, 26, .1, espuma) + _espuma(.47, 1.4, 14, .06, espuma)


# ---------- carrossel

def _dos_dois_lados(pecas):
    """As mesmas peças e as delas do outro lado de y = 0."""
    return pecas + mover(copiar(pecas), escala=(1, -1, 1))


def _cavalinho(cor, crina, sela):
    """Trota para +x, com a haste passando pelo zero. Uns 1,5 de comprimento."""
    corpo = esfera((0, 0, 0), (.38, .26, .26), cor) + esfera((.22, 0, .05), (.24, .25, .27), cor) + esfera((-.24, 0, .04), (.27, .265, .28), cor)
    corpo += tubo(curva([(.24, 0, .12), (.36, 0, .36), (.42, 0, .54)]), np.linspace(.21, .17, 25), cor)
    corpo += mover(esfera((0, 0, 0), (.24, .19, .2), cor), (.5, 0, .64), (0, 20, 0)) + esfera((.72, 0, .55), (.145, .14, .13), cor)
    cascos = []
    for y, frente, tras in ((-.14, [(.3, -.08), (.47, -.24), (.45, -.42)], [(-.3, -.08), (-.44, -.26), (-.58, -.38)]),
                            (.14, [(.28, -.08), (.37, -.28), (.25, -.42)], [(-.28, -.08), (-.32, -.28), (-.44, -.44)])):
        for perna, largo in ((frente, .13), (tras, .145)):
            linha = curva([(x, y, z) for x, z in perna])
            corpo += tubo(linha, np.linspace(largo, .1, len(linha)), cor)
            cascos += esfera(linha[-1] + (linha[-1] - linha[-4]) * .5, .098, crina)
    p = fundir(corpo, cor, grao=.028, suave=6) + cascos
    p += _dos_dois_lados(mover(girar(arredondar([(0, .22), (.085, 0), (0, -.03)], .04, fechado=False), cor), (.4, -.1, .8), (12, -8, 0)))
    tufos = []
    for x, z, r in ((.58, .84, .09), (.45, .88, .1), (.31, .82, .12), (.2, .69, .13), (.12, .53, .13), (.05, .37, .11)):
        tufos += _dos_dois_lados(esfera((x, -.05, z), r, crina))
    p += fundir(tufos, crina, grao=.025, suave=3)
    rabo = curva([(-.46, 0, .12), (-.64, 0, .26), (-.82, 0, .16), (-.88, 0, -.08), (-.84, 0, -.28)])
    p += tubo(rabo, np.interp(np.linspace(0, 1, len(rabo)), (0, .5, 1), (.07, .13, .05)), crina)
    p += esfera((0, 0, 0), (.21, .3, .31), sela) + esfera((0, 0, .31), (.19, .17, .08), MEL)
    p += mover(_anel(.15, 0, .03, MEL), (.64, 0, .58), (0, 100, 0))
    olho = esfera((.57, -.172, .69), (.045, .028, .065), NOITE) + esfera((.58, -.196, .715), .018, BRANCO)
    return p + _dos_dois_lados(olho + esfera((.6, -.165, .57), (.05, .03, .035), "FF7F7F"))


def _bandeirola(cor, tam=1.):
    """Presa pelo lado esquerdo, no zero."""
    return mover(placa(arredondar([(0, 0), (.5, .17), (0, .34)], .13), .08, .025, cor), escala=tam)


def carrossel():
    luz, espelho, piso = _lume("FFD25E"), material("D5ECFF", .2, .3), _aceso("FFE3C4", .15)
    lona = material(CORAL, .65), material(CREME, .65)
    p = girar(arredondar([(0, 0), (1.7, 0), (1.7, .22), (0, .22)], .08, fechado=False), ROXO)
    p += girar(arredondar([(0, .18), (1.52, .18), (1.52, .38), (0, .38)], .06, fechado=False), piso)
    p += _anel(1.52, .37, .06, OURO) + _anel(1.7, .04, .055, OURO)
    for q, _ in _em_volta(24, 1.7, .13):
        p += esfera(q, .075, luz)
    # O eixo.
    p += girar(arredondar([(0, .36), (.5, .36), (.5, .5), (.34, .56), (0, .56)], .05, fechado=False), OURO)
    p += girar([(.3, .5), (.3, 2.2)], espelho, voltas=10)
    for q, _ in _em_volta(10, .3, 0):
        p += tubo([(q[0], q[1], .5), (q[0], q[1], 2.2)], .032, OURO)
    # O teto, em dois andares.
    p += _gomos(curva([(1.72, 2.22), (1.4, 2.36), (.95, 2.53), (.5, 2.7), (.3, 2.79)], 8), 16, lona, .03)
    p += girar([(0, 2.2), (1.7, 2.2)], "FFD9B8")
    for i, (q, a) in enumerate(_em_volta(16, 1.72, 2.21)):
        p += mover(_babado(.68, .21, (CORAL, CREME)[i % 2]), q, (0, 0, a))
    p += _anel(1.74, 2.23, .075, OURO)
    for q, _ in _em_volta(16, 1.8, 2.23, pi / 16):
        p += esfera(q, .09, OURO)
    p += girar(arredondar([(0, 2.74), (.36, 2.74), (.36, 2.9), (0, 2.9)], .03, fechado=False), CREME) + _anel(.38, 2.76, .05, OURO)
    p += _gomos(curva([(.52, 2.89), (.48, 3.0), (.3, 3.13), (.08, 3.23)], 8), 8, lona, .05) + _anel(.52, 2.9, .05, OURO)
    p += esfera((0, 0, 3.28), .11, OURO) + tubo([(0, 0, 3.28), (0, 0, 3.66)], .035, OURO) + esfera((0, 0, 3.67), .055, OURO)
    p += mover(_bandeirola(AZUL, .84), (.03, 0, 3.36))
    medalhao = girar(arredondar([(0, 0), (.25, 0), (.25, .07), (0, .07)], .03, fechado=False), OURO)
    p += mover(medalhao, (0, -1.76, 2.19), (90, 0, 0)) + coracao((0, -1.85, 2.21), .15, CORAL, .4)
    # Dois cavalinhos na frente, com as cores do casal, e dois atrás. À sombra do teto, cada um brilha um pouco.
    for a, sobe, vira, cores in ((-44, .94, 8, ("5B96FF", CREME, CORAL)), (43, .86, -20, ("A673FF", CREME, CORAL)),
                                 (133, 1.0, 0, (ROSA, BRANCO, AZUL)), (-133, .9, 0, (BRANCO, ROSA, ROXO))):
        x, y = 1.06 * math.sin(math.radians(a)), -1.06 * math.cos(math.radians(a))
        p += mover(_cavalinho(*(_aceso(cor, .2) for cor in cores)), (x, y, sobe), (0, 0, a + vira), .84)
        p += tubo([(x, y, .36), (x, y, 2.2)], .045, OURO, pontas=False)
    return mover(p, giro=(0, 0, PARA_CA))


OBJETOS = dict(escorregador=escorregador, arco_flores=arco_flores, sorveteria=sorveteria, trenzinho=trenzinho, fonte=fonte,
               carrossel=carrossel)
