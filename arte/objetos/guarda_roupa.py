"""Mais roupas, vistas bem de frente, como as de `roupas.py`."""
import numpy as np

from pecas import *
from pecas import _objeto, _pronto

PALHA, COURO, LUAR = ("FBDDA0", "F1C877"), "2B2752", "FFE9A8"


def _ouro():
    return material(OURO, .28, .15)


def _inclinar(pecas, graus):
    """Chapéu é visto um pouco de cima, para a volta dele aparecer."""
    return mover(pecas, giro=(graus, 0, 0))


def _aro(raio, z, grosso, cor):
    return tubo([(raio * math.sin(a), -raio * math.cos(a), z) for a in np.linspace(0, 2 * pi, 120)[:-1]], grosso, cor, fechado=True)


def _aba(dentro, fora, grosso, cor, dobrar):
    """Aba de beira redonda entre duas linhas de mesmo tamanho, em (x, quanto avança). `dobrar(x, avanco, altura)` a põe no lugar."""
    vao = np.linalg.norm(fora - dentro, axis=1)
    volta = [(1 - math.cos(a), math.sin(a)) for a in np.linspace(pi / 2, 0, 9)]
    corte = [(k, 1, 1) for k in np.linspace(1, .1, 9)] + [(0, e, h) for e, h in volta]
    corte += [(k, e, -h) for k, e, h in corte[-2::-1]]
    v = []
    for d, f, w in zip(dentro, fora, vao):
        for k, e, h in corte:
            x, z = f + (d - f) * min(1, k + (1 - k) * e * grosso / w)
            v.append(dobrar(x, z, h * min(grosso, w / 3)))
    n, m = len(corte), len(vao)
    faces = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(m - 1) for j in range(n)]
    return _pronto(_objeto(v, faces), cor)


def _florzinha(cor, miolo):
    p = []
    for i in range(5):
        p += mover(esfera((0, 0, .56), (.38, .16, .42), cor), giro=(10, i * 72, 0))
    return p + esfera((0, -.12, 0), (.3, .2, .3), miolo)


def _folhinha(cor):
    return inflar(curva([(0, 0), (.24, .34), (.15, .78), (0, .95), (-.15, .78), (-.24, .34)], fechado=True), .1, cor, borda=.5)


# ---------- na cabeça

def bone():
    alto = arredondar([(0, .9), (.55, .88), (.98, .42), (1.0, -.2)], .36, fechado=False)
    raio = lambda z: float(np.interp(-z, -alto[:, 1], alto[:, 0]))
    p = girar(np.vstack([alto, [(1.0, -.26), (.96, -.3), (0, -.3)]]), AZUL) + _aro(.965, -.26, .055, "173A9E")
    for graus in (-40, 40, 92, -92):
        a = math.radians(graus)
        p += tubo([((raio(z) + .004) * math.sin(a), -(raio(z) + .004) * math.cos(a), z) for z in np.linspace(.885, -.24, 40)], .024, "6E97FF")
    p += esfera((0, 0, .9), (.14, .14, .1), MEL)
    t = np.linspace(-pi / 2, pi / 2, 90)
    dentro = np.stack([.9 * np.sin(t * .63), .9 * np.cos(t * .63)], 1)
    fora = np.stack([.84 * np.sign(np.sin(t)) * abs(np.sin(t)) ** .85, .5 + 1.28 * abs(np.cos(t)) ** .85], 1)
    p += _aba(dentro, fora, .1, "173A9E", lambda x, f, h: (x, -f, -.22 + h - .2 * (f - .5) - .17 * x * x * min(f, 1.2)))
    p += mover(patinha((0, 0, 0), .44, BRANCO, .16), (0, -1.01, .32), (-14, 0, 0))
    return _inclinar(p, 12)


def palha():
    """Corda de palha enrolada: cada volta é um aro gordinho."""
    a = np.linspace(0, pi / 2, 300)
    copa = np.stack([.86 * np.cos(a) ** .5, -.26 + .94 * np.sin(a) ** .8], 1)
    passo = np.concatenate([[0], np.cumsum(np.hypot(*np.diff(copa, axis=0).T))])
    p = girar(np.vstack([copa[::-1], [(0, -.26)]]), PALHA[0])
    for i, s in enumerate(np.arange(0, passo[-1] - .06, .15)):
        p += _aro(np.interp(s, passo, copa[:, 0]), np.interp(s, passo, copa[:, 1]), .085, PALHA[i % 2])
    for i in range(6):
        p += _aro(.92 + i * .125, -.3 - .006 * i * i, .078, PALHA[(i + 1) % 2])
    p += girar(arredondar([(.86, -.28), (.98, -.26), (.95, .1), (.84, .12)], .05, fechado=False), CORAL)
    return _inclinar(p + mover(_florzinha(BRANCO, MEL), (-.56, -.86, -.05), (0, 0, -32), .25), 15)


def coroa_flores():
    arco = lambda t: (1.02 * math.sin(t), 0, .82 * math.cos(t))
    p = tubo([arco(t) for t in np.linspace(-1.42, 1.42, 50)], .06, "3AA85C")
    for i, (t, tam, cor, miolo) in enumerate(((0, .37, ROSA, MEL), (.46, .29, BRANCO, MEL), (.86, .27, MEL, CORAL), (1.2, .22, ROSA, BRANCO))):
        for lado in (-1, 1) if t else (1,):
            x, _, z = arco(t * lado)
            p += mover(_florzinha(cor, miolo), (x, -.8 + .2 * i, z), (0, math.degrees(t * lado) * .8, 0), tam)
    for t, fora, tam in ((.24, 20, .4), (.67, 30, .36), (1.04, 40, .32), (1.4, 60, .28)):
        for lado in (-1, 1):
            x, _, z = arco(t * lado)
            p += mover(_folhinha("3AA85C"), (x, .02, z), (0, lado * (math.degrees(t) - fora), 0), tam)
            p += mover(_folhinha("5FD07C"), (x, .02, z), (0, lado * (math.degrees(t) + 150), 0), tam * .8)
    return p


def orelhinhas():
    p = tubo([(math.sin(t), 0, .74 * math.cos(t)) for t in np.linspace(-1.4, 1.4, 50)], .085, ROSA)
    fora = curva([(-.17, 0), (-.34, .6), (-.33, 1.15), (0, 1.72), (.33, 1.15), (.34, .6), (.17, 0)], fechado=True)
    dentro = curva([(0, .2), (.19, .6), (.2, 1.1), (0, 1.5), (-.2, 1.1), (-.19, .6)], fechado=True)
    orelha = inflar(fora, .17, BRANCO, borda=.55) + tubo([(x, -.08, z) for x, z in fora], .05, "FFB9CF", fechado=True)
    orelha += mover(inflar(dentro, .1, ROSA, borda=.5), (0, -.14, 0))
    return p + espelhar(mover(orelha, (.42, -.02, .6), (0, 13, 0)))


def pirata():
    fora = curva([(0, 1.08), (.46, .92), (.86, .54), (1.32, .4), (1.56, .18), (1.36, -.06), (.8, -.3), (0, -.4),
                  (-.8, -.3), (-1.36, -.06), (-1.56, .18), (-1.32, .4), (-.86, .54), (-.46, .92)], fechado=True)
    p = mover(inflar(fora * (.95, 1), .2, "1F1B40", borda=.5), (0, .3, .13))
    p += inflar(fora, .24, COURO, borda=.5, fundo=.35) + tubo([(x, -.1, z) for x, z in fora], .075, CREME, fechado=True)
    ossos = []
    for g in (-1, 1):
        ossos += mover(fundir(osso(BRANCO, 3, .5, .62), BRANCO, .06, 24), (0, -.2 * (g > 0), 0), (0, g * 37, 0))
    return p + mover(ossos, (0, -.32, .27), escala=.285)


def cartola():
    p = girar(arredondar([(0, 1.25), (.8, 1.25), (.7, .1), (.7, -.1), (0, -.1)], .1, fechado=False), "5630A8")
    volta = np.stack([(math.sin(a), math.cos(a)) for a in np.linspace(-pi, pi, 121)])
    p += _aba(volta * .6, volta * 1.24, .065, "5630A8", lambda x, f, h: (x, -f, .035 + h + .11 * x * x * math.hypot(x, f)))
    p += girar(arredondar([(.66, .08), (.755, .1), (.775, .4), (.68, .42)], .03, fechado=False), AZUL)
    return _inclinar(p, 11) + coracao((0, -.94, .17), .19, CORAL)


def _brilho(pontos, raio, cor, forca):
    """Clarão em volta de uma linha fechada: cheio no meio e nada na beira."""
    m = bpy.data.materials.new("brilho")
    m.use_nodes = True
    m.surface_render_method, m.use_backface_culling = "BLENDED", True
    nos, liga = m.node_tree.nodes, m.node_tree.links
    olhar, eleva, vezes = nos.new("ShaderNodeLayerWeight"), nos.new("ShaderNodeMath"), nos.new("ShaderNodeMath")
    vira, luz, nada, mistura = nos.new("ShaderNodeMath"), nos.new("ShaderNodeEmission"), nos.new("ShaderNodeBsdfTransparent"), nos.new("ShaderNodeMixShader")
    vira.operation, vira.inputs[0].default_value = "SUBTRACT", 1
    eleva.operation, eleva.inputs[1].default_value = "POWER", 2.4
    vezes.operation, vezes.inputs[1].default_value = "MULTIPLY", forca
    luz.inputs[0].default_value = material(cor).node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value
    liga.new(olhar.outputs["Facing"], vira.inputs[1])
    liga.new(vira.outputs[0], eleva.inputs[0])
    liga.new(eleva.outputs[0], vezes.inputs[0])
    liga.new(vezes.outputs[0], mistura.inputs[0])
    liga.new(nada.outputs[0], mistura.inputs[1])
    liga.new(luz.outputs[0], mistura.inputs[2])
    liga.new(mistura.outputs[0], nos["Material Output"].inputs[0])
    p = tubo(pontos, raio, m, fechado=True)
    p[0].visible_shadow = False
    return p


def aureola():
    aro = [(math.cos(t), .92 * math.sin(t), .34 * math.sin(t)) for t in np.linspace(0, 2 * pi, 160)[:-1]]
    # A câmera não tem perspectiva: recuado, o clarão fica igual no quadro e não desbota o ouro.
    p = tubo(aro, .14, material("FFC23A", .3), fechado=True) + mover(_brilho(aro, .38, LUAR, .85), (0, .54, 0))
    asa = []
    for i, (g, comp, cor) in enumerate(((58, .86, "DCE4FF"), (86, .78, "ECF0FF"), (114, .6, BRANCO))):
        pena = curva([(0, 0), (.15, .3), (.12, .8), (0, 1), (-.12, .8), (-.15, .3)], fechado=True) * (comp * 1.25, comp)
        asa += mover(inflar(pena, .09, cor, borda=.6) + tubo([(x, 0, z) for x, z in pena], .026, "B4C1F2", fechado=True), (0, -.06 * i, 0), (0, g, 0))
    return p + espelhar(mover(asa, (1.0, -.2, .02)))


def _joia(a, raio, z, tam, cor):
    """Pedra oval no engaste, na volta de um aro de [raio]."""
    p = esfera((0, .02, 0), (tam * 1.28, .07, tam * 1.5), _ouro()) + esfera((0, -.05, 0), (tam, .09, tam * 1.22), material(cor, .16))
    return mover(p, (raio * math.sin(a), -raio * math.cos(a), z), (0, 0, math.degrees(a)))


def coroa_real():
    ouro = _ouro()
    gomo = lambda a, r, z: r * (1 + .05 * abs(math.sin(a * 3)) ** .8)
    p = girar(arredondar([(0, .74), (.34, .84), (.86, .62), (1.0, .2), (.88, -.3), (0, -.3)], .3, fechado=False), material("7A3BE6", .7), gomo, 180)
    p += girar(arredondar([(.9, -.62), (1.0, -.62), (1.0, -.16), (.9, -.16), (.9, -.62)], .04, fechado=False), ouro)
    p += _aro(1.0, -.18, .075, ouro) + _aro(1.0, -.6, .075, ouro)
    # O arminho: a volta de pelo branco que só coroa de rei tem.
    p += girar(arredondar([(.86, -.64), (1.12, -.66), (1.16, -.84), (1.08, -.98), (.86, -.98)], .12, fechado=False), CREME, lambda a, r, z: r * (1 + .02 * abs(math.sin(a * 13))), 240)
    for i in range(8):
        a = (i - 3.5) * .36
        p += mover(esfera((0, 0, 0), (.035, .04, .075), NOITE), (1.15 * math.sin(a), -1.15 * math.cos(a), -.8 - .05 * (i % 2)))
    for i in range(6):
        a = i * pi / 3
        linha = curva([(1.0, -.2), (1.16, .3), (1.0, .82), (.5, 1.12), (.06, 1.0)], 10)
        p += tubo([(r * math.sin(a), -r * math.cos(a), z) for r, z in linha], .078, ouro)
        for k in range(7, 34, 6) if math.cos(a) > 0 else ():
            dr, dz = linha[k + 1] - linha[k - 1]
            r, z = linha[k] + np.array((dz, -dr)) / math.hypot(dr, dz) * .07
            p += esfera((r * math.sin(a), -r * math.cos(a), z), .068, "FFF8EA")
        # Entre um arco e outro, um trevo.
        b = a + pi / 6
        trevo = esfera((-.1, 0, .06), .085, ouro) + esfera((.1, 0, .06), .085, ouro) + esfera((0, 0, .2), .1, ouro) + esfera((0, -.07, .08), .06, material(CORAL, .16))
        if abs(math.cos(b)) > .3:
            p += mover(trevo, (1.03 * math.sin(b), -1.03 * math.cos(b), -.04), (0, 0, math.degrees(b)))
        if math.cos(a) > 0:
            p += _joia(a, 1.0, -.39, .125, AZUL if i else CORAL)
        if math.cos(b) > .3:
            p += _joia(b, 1.0, -.39, .085, "6CC4FF")
    p += esfera((0, 0, 1.12), .17, ouro)
    return _inclinar(p, 8) + coracao((0, -.16, 1.42), .2, CORAL)


# ---------- no rosto

def _oculos(lente, armacao, vidro, luz, sobe):
    """Da largura dos óculos de `roupas.py` e com a ponte na mesma altura, porque o app põe todos no mesmo lugar."""
    lente = (lente - (lente.min(0) + lente.max(0)) / 2) * 1.02 / np.ptp(lente[:, 0]) + (.65, -.04)
    meio = np.array((.65, (lente[:, 1].min() + lente[:, 1].max()) / 2 + sobe))
    p = inflar(lente, .16, armacao, borda=.7, fundo=.12) + mover(inflar((lente - meio) * .74 + meio, .06, vidro, borda=.6), (0, -.14, 0))
    p += tubo([(.5, -.22, 0), (.62, -.22, .18)], .042, luz) + tubo([(.66, -.22, 0), (.73, -.22, .1)], .032, luz)
    return espelhar(p)


def oculos_coracao():
    ponte = tubo(curva([(-.24, -.04, .2), (0, -.06, .27), (.24, -.04, .2)]), .085, CORAL)
    return _oculos(contorno_coracao(), CORAL, "B0225C", "FFD3E2", .02) + ponte


def oculos_estrela():
    ponte = tubo(curva([(-.3, -.04, .06), (-.17, -.05, .2), (0, -.06, .25), (.17, -.05, .2), (.3, -.04, .06)]), .085, _ouro())
    return _oculos(contorno_estrela(5, 1, .58, .22), _ouro(), "6A2BD9", "E4D3FF", -.03) + ponte


# ---------- no pescoço

def _colar(larg, desce, topo):
    """A frente de uma volta no pescoço, em `t` de -1 a 1: um arco que cai no meio."""
    return lambda t: np.array((larg * math.sin(t * 1.45) / math.sin(1.45), -.5 * math.cos(t * 1.45), topo - desce * math.cos(t * 1.45)))


def havaiano():
    volta = _colar(1.0, 1.15, .62)
    p = tubo([volta(t) for t in np.linspace(-1, 1, 60)], .07, "3AA85C")
    for i, (t, tam, cor, miolo) in enumerate(((0, .43, ROSA, MEL), (.33, .37, BRANCO, MEL), (.63, .35, "A77BFF", "FFF3DC"), (.93, .3, CORAL, MEL))):
        for lado in (-1, 1) if t else (1,):
            x, y, z = volta(t * lado)
            p += mover(_florzinha(cor, miolo), (x, y - .9 + .14 * i, z), (0, -t * lado * 40, 20 * t * lado), tam)
    for t in (.16, .48, .78):
        for lado in (-1, 1):
            x, y, z = volta(t * lado)
            for g, cor in ((176, "3AA85C"), (8, "5FD07C")):
                p += mover(_folhinha(cor), (x, y, z), (0, lado * (g - t * 78), 0), .46)
    return p


def sininho():
    volta = _colar(1.02, .5, .45)
    p = tubo([volta(t) for t in np.linspace(-1, 1, 60)], .17, CORAL)
    for t in (.3, .52, .74):
        for lado in (-1, 1):
            x, y, z = volta(t * lado)
            p += esfera((x, y - .15, z), .075, MEL)
    ouro = _ouro()
    p += tubo([(.13 * math.cos(t), -.62, -.2 + .13 * math.sin(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]], .05, ouro, fechado=True)
    guizo = esfera((0, 0, 0), .5, ouro) + _aro(.475, -.03, .08, "FFD36B")
    fenda = tubo([(0, -.505 * math.cos(a), -.505 * math.sin(a)) for a in np.linspace(.42, 1.15, 14)], .045, "7A4410")
    fenda += esfera((0, -.505 * math.cos(.42), -.505 * math.sin(.42)), (.09, .075, .078), "7A4410")
    return p + mover(guizo + fenda, (0, -.62, -.74))


def medalha():
    p = []
    for lado, cor, claro in ((1, ROXO, "C9A8FF"), (-1, AZUL, "A9C4FF")):
        fita = arredondar([(.73, .94), (1.08, .72), (.25, -.59), (-.1, -.37)], .08)
        # Debrum claro: sem ele a fita some num fundo da cor dela.
        faixa = inflar(fita, .08, cor, borda=.7, fundo=.1) + tubo([(x, -.05, z) for x, z in fita], .045, claro, fechado=True)
        p += mover(faixa, (0, -.06 * (lado < 0), 0), escala=(lado, 1, 1))
    ouro = _ouro()
    p += mover(inflar(arredondar([(-.2, .14), (.2, .14), (.14, -.16), (-.14, -.16)], .06), .12, ouro, borda=.6), (0, -.12, -.44))
    disco = girar(arredondar([(0, .1), (.52, .1), (.56, 0), (.52, -.1), (0, -.1)], .06, fechado=False), ouro) + _aro(.5, .08, .06, "FFD36B")
    p += mover(disco, (0, -.16, -1.0), (90, 0, 0))
    return p + patinha((0, -.28, -1.0), .42, "FFF6E4", .12)


OBJETOS = dict(
    bone=bone, palha=palha, coroa_flores=coroa_flores, orelhinhas=orelhinhas, pirata=pirata, cartola=cartola, aureola=aureola, coroa_real=coroa_real,
    oculos_coracao=oculos_coracao, oculos_estrela=oculos_estrela, havaiano=havaiano, sininho=sininho, medalha=medalha,
)
