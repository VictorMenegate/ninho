"""O ninho: peças da noite."""
import numpy as np

from datas import _anel
from ninho_praca import PARA_CA, _aceso, _bandeirola, _em_volta, _flor, _gomos, _lume, _quadrado, _vaso
from pecas import *
from pecas import _objeto, _pronto


# ---------- luz

def _halo(em, raio, cor, forca=.5):
    """Clarão redondo que some na beira, na altura de quem olha. A peça ainda vai girar para cá."""
    volta = redondo(1, n=40)
    ob = _objeto([(x, 0, z) for x, z in volta], [tuple(range(40))])
    ob.data.uv_layers.new().data.foreach_set("uv", volta.ravel())
    nome = f"{cor}-halo-{forca}"
    if nome not in bpy.data.materials:
        m = bpy.data.materials.new(nome)
        m.use_nodes, m.surface_render_method = True, "BLENDED"
        nos, liga = m.node_tree.nodes, m.node_tree.links
        lugar, longe, cai, eleva = (nos.new(f"ShaderNode{n}") for n in ("TexCoord", "VectorMath", "MapRange", "Math"))
        nada, luz, mistura = (nos.new(f"ShaderNode{n}") for n in ("BsdfTransparent", "Emission", "MixShader"))
        longe.operation, eleva.operation, eleva.inputs[1].default_value = "LENGTH", "POWER", 2.2
        cai.inputs["To Min"].default_value, cai.inputs["To Max"].default_value = forca ** (1 / 2.2), 0
        luz.inputs[0].default_value = material(cor).node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value
        for de, para in ((lugar.outputs["UV"], longe.inputs[0]), (longe.outputs["Value"], cai.inputs["Value"]), (cai.outputs[0], eleva.inputs[0]),
                         (eleva.outputs[0], mistura.inputs[0]), (nada.outputs[0], mistura.inputs[1]), (luz.outputs[0], mistura.inputs[2]),
                         (mistura.outputs[0], nos["Material Output"].inputs[0])):
            liga.new(de, para)
    p = mover(_pronto(ob, bpy.data.materials[nome]), em, (-17, 0, 0), raio)
    p[0].visible_shadow = False
    return p


def _lampada(em, raio, cor, longe, forca=.6):
    """Bola acesa, com o clarão atrás."""
    return esfera(em, raio, _lume(cor)) + _halo((em[0], em[1] + raio, em[2]), longe, cor, forca)


def _iluminar(pecas, focos, cor="FFA03C"):
    """O clarão morno que a luz de cada foco (lugar, alcance, força) deixa em quem está perto."""
    morno = material(cor).node_tree.nodes["Principled BSDF"].inputs["Base Color"].default_value
    for p in pecas:
        malha = p.data
        v = np.empty(len(malha.vertices) * 3)
        malha.vertices.foreach_get("co", v)
        luz = sum(forca * np.clip(1 - np.linalg.norm(v.reshape(-1, 3) - lugar, axis=1) / longe, 0, 1) ** 1.5
                  for lugar, longe, forca in focos)
        if luz.max() < .01 or "aceso" in malha.materials[0].name:
            continue
        malha.attributes.new("luz", "FLOAT", "POINT").data.foreach_set("value", luz)
        nome = f"{malha.materials[0].name}-iluminado-{cor}"
        if nome not in bpy.data.materials:
            m = malha.materials[0].copy()
            m.name = nome
            quanto, campos = m.node_tree.nodes.new("ShaderNodeAttribute"), m.node_tree.nodes["Principled BSDF"].inputs
            quanto.attribute_name = "luz"
            # Metade da luz, metade da cor de quem a recebe: o azul acende azul.
            campos["Emission Color"].default_value = [(a + b) / 2 for a, b in zip(morno, campos["Base Color"].default_value)]
            m.node_tree.links.new(quanto.outputs["Fac"], campos["Emission Strength"])
        malha.materials[0] = bpy.data.materials[nome]
    return pecas


# ---------- acampamento

def _almofada(cor, vivo):
    c = curva([(-1, -1), (-.5, -.88), (0, -.84), (.5, -.88), (1, -1), (.88, -.5), (.84, 0), (.88, .5),
               (1, 1), (.5, .88), (0, .84), (-.5, .88), (-1, 1), (-.88, .5), (-.84, 0), (-.88, -.5)], fechado=True)
    return inflar(c, .5, cor, borda=.15, fofo=140) + tubo([(x, 0, z) for x, z in c * .985], .07, vivo, fechado=True)


def acampamento():
    fora = [(-1.42, 0), (-1.14, .72), (-.2, 1.72), (.2, 1.72), (1.14, .72), (1.42, 0)]
    dentro = [(1.0, 0), (.84, .62), (.1, 1.34), (-.1, 1.34), (-.84, .62), (-1.0, 0)]
    p = []
    for i in range(5):
        p += mover(placa(arredondar(fora + dentro, .42, 12), .4, .13, (CORAL, MEL)[i % 2]), (0, (i - 2) * .345, 0))
    # A lona de dentro, o fundo e o tapete, que a lâmpada acende.
    teto = arredondar(dentro, .42, 12, fechado=False) * (.975, .985)
    n = len(teto)
    miolo = _objeto([(x, y, z) for y in (-.74, .8) for x, z in teto], [(i, i + 1, n + i + 1, n + i) for i in range(n - 1)])
    miolo = _pronto(miolo, "F59A3E")
    miolo += mover(placa(teto, .06, .02, "FFB65C"), (0, .76, 0)) + caixa((0, -.2, .05), (1.9, 2.0, .1), .045, "FFD79A")
    p += _iluminar(miolo, [((-.1, -.1, .9), 2.4, 1.25)], "FFD680")
    p += tubo([(-.13, -.3, 1.4), (-.13, -.3, 1.1)], .022, CREME) + _lampada((-.13, -.3, 1.0), .13, "FFDC7A", .6, .8)
    for lado in (-1, 1):
        aba = arredondar([(lado * x, z) for x, z in ((.03, 1.46), (.32, 1.28), (.96, .66), (1.2, .05), (.76, .05), (.74, .5))], .1)
        p += mover(inflar(aba, .08, "FFE3B0", borda=.6), (0, -.92, 0)) + tubo([(lado * .76, -1.0, .5), (lado * 1.0, -.98, .58)], .055, CORAL)
    p += tubo([(0, -.7, 1.6), (0, -.7, 2.26)], .045, MADEIRA) + esfera((0, -.7, 2.28), .075, MEL)
    p += mover(_bandeirola(CEU, 1.05), (0, -.7, 1.88))
    p += mover(_almofada(AZUL, "8FB2FF"), (-1.02, -1.3, .34), (-28, 0, -12), .35)
    p += mover(_almofada(ROXO, "C9A8FF"), (.98, -1.4, .34), (-28, 0, 14), .35)
    return mover(p, giro=(0, 0, 6))


# ---------- varal de luzes

def varal_luzes():
    cores, preso, cai, p = ("FFAE1F", "FFD27F", "FF6FA8"), 1.66, .26, []
    for lado, cor, claro in ((-1, AZUL, "5C8DFF"), (1, ROXO, "A06BFA")):
        poste = tubo([(0, 0, .1), (0, 0, 1.68)], (.09, .078), MADEIRA) + esfera((0, 0, 1.74), .1, MEL)
        poste += mover(_vaso(cor, claro), escala=.78)
        # Um tufo de folhas no vaso, com três flores.
        mato = sum((esfera(q, .075, "2DA592") for q, _ in _em_volta(7, .11, .27)), [])
        poste += fundir(mato, "2DA592", grao=.02, suave=3)
        for x, z, tom in ((-.12, .33, ROSA), (.02, .36, BRANCO), (.14, .32, MEL)):
            poste += mover(_flor(tom, MEL if tom != MEL else LARANJA), (x, -.18, z), (-20, 0, 0), .058)
        # A sobra do fio desce enrolada.
        sobra = [(.105 - .01 * k, k * 6 * pi, .56 + (preso - .56) * k) for k in np.linspace(0, 1, 90)]
        poste += tubo([(r * math.sin(a), -r * math.cos(a), z) for r, a, z in sobra], .014, CREME)
        for i, tom in enumerate(cores):
            poste += _lampada((0, -.115, .56 + (preso - .56) * i / 3), .045, tom, .16)
        p += mover(poste, (lado * 1.02, 0, 0))
    fio = lambda k: (2.04 * k - 1.02, -.1, preso - cai * 4 * k * (1 - k))
    p += tubo([fio(k) for k in np.linspace(0, 1, 90)], .015, CREME)
    for i in range(11):
        x, y, z = fio((i + 1) / 12)
        p += tubo([(x, y, z), (x, y, z - .05)], .032, OURO) + _lampada((x, y, z - .125), .08, cores[i % 3], .3, .65)
    return mover(p, giro=(0, 0, PARA_CA))


# ---------- telescópio

def telescopio():
    p = girar(arredondar([(0, -.85), (.24, -.85), (.24, .2), (.3, .3), (.3, 1.0), (0, 1.0)], .05, fechado=False), "9455FF")
    p += _anel(.25, -.82, .06, OURO) + _anel(.28, .24, .065, OURO) + _anel(.31, .98, .08, OURO)
    p += esfera((0, 0, .99), (.29, .29, .1), _aceso("9ADCFF", .35, .15))
    p += esfera((-.1, -.06, 1.08), (.075, .05, .02), BRANCO) + esfera((-.02, -.14, 1.07), (.03, .025, .015), BRANCO)
    p += girar(arredondar([(0, -1.22), (.14, -1.22), (.14, -.85), (0, -.85)], .04, fechado=False), PRATA) + _anel(.13, -1.19, .06, NOITE)
    for a, z, r in ((2, .63, .16), (-42, .42, .07), (40, .84, .075), (12, -.3, .12), (-34, -.02, .065),
                    (-28, -.58, .075), (46, -.62, .06), (52, .04, .055)):
        estrela = mover(inflar(contorno_estrela(5, r, r * .52, r * .28), .04, MEL, borda=.6), (0, -.3 if z > .3 else -.24, z))
        p += mover(estrela, giro=(0, 0, a))
    p = mover(mover(p, (0, 0, 1.78), (0, -46, 0)), giro=(0, 0, 38))
    p += esfera((0, 0, 1.46), .16, OURO) + tubo([(0, 0, 1.4), (0, 0, 1.66)], .11, OURO)
    for q, _ in _em_volta(3, .64, .1, math.radians(-46)):
        p += tubo([(q[0] * .12, q[1] * .12, 1.42), q], .085, MADEIRA) + esfera(q, .105, OURO)
    return p


# ---------- casa na árvore

def _janela(larg, alto):
    p = placa(retangulo(larg, alto, .08), .07, .025, BRANCO) + placa(retangulo(larg - .08, alto - .08, .05), .1, .02, _aceso("FFCF63", .85))
    x, z = larg / 2 - .05, alto / 2 - .05
    return p + tubo([(0, -.055, -z), (0, -.055, z)], .016, BRANCO) + tubo([(-x, -.055, 0), (x, -.055, 0)], .016, BRANCO)


def _lanterna():
    """Pendurada pelo zero."""
    p = tubo([(0, 0, 0), (0, 0, -.24)], .02, CREME)
    for perfil, canto, cor in (([(0, -.2), (.06, -.2), (.17, -.32), (0, -.32)], .03, OURO),
                               ([(0, -.58), (.12, -.58), (.14, -.31), (0, -.31)], .04, _lume("FFC94F")),
                               ([(0, -.66), (.16, -.66), (.15, -.56), (0, -.56)], .03, OURO)):
        p += girar(arredondar(perfil, canto, fechado=False), cor)
    return p


def casa_arvore():
    tabua, clara, folhas = "C27C42", "F0B566", "2DA592"
    tronco = curva([(0, .15, -.05), (.03, .15, .6), (-.03, .15, 1.3), (0, .2, 2.2)])
    madeira = tubo(tronco, np.linspace(.52, .36, len(tronco)), TERRA, pontas=False)
    for a, longe in ((-2.75, .92), (-1.95, .82), (-1.15, .8), (-.4, .9)):
        raiz = [(r * math.cos(a), .15 + r * math.sin(a), z) for r, z in ((.2, .4), (longe * .66, .13), (longe, .05))]
        madeira += tubo(curva(raiz), np.linspace(.25, .1, 25), TERRA)
    p = fundir(madeira, TERRA, grao=.045)
    copa = []
    for x, y, z, r in ((0, .8, 3.02, .86), (-.78, .75, 2.78, .7), (.8, .75, 2.8, .72), (-1.24, .6, 2.2, .56), (1.26, .6, 2.22, .58),
                       (-.44, .75, 3.36, .52), (.48, .75, 3.38, .54), (0, 1.0, 2.3, 1.0)):
        copa += esfera((x, y, z), r, folhas)
    p += fundir(copa, folhas, grao=.04, suave=45)

    piso = 1.2
    for i in range(8):
        p += caixa(((i - 3.5) * .29, -.34, piso), (.285, 1.42, .13), .045, (tabua, "AE6833")[i % 2])
    for x in (-.85, .85):
        p += tubo([(x * .35, -.05, .68), (x, -.8, piso - .06)], .075, TERRA)
    casa = placa(arredondar([(-.6, 0), (.6, 0), (.6, .74), (0, 1.22), (-.6, .74)], .06), .84, .05, clara)
    for lado in (-1, 1):
        for i in range(3):
            telha = caixa((0, 0, 0), (.36, 1.12, .13), .055, "3F7BFF")
            casa += mover(telha, (lado * (.14 + i * .27), 0, 1.22 - i * .215 + (i == 0) * .01), (0, lado * 38.5, 0))
    casa += caixa((0, 0, 1.35), (.21, 1.16, .14), .06, "2B5FE0")
    porta = arredondar([(-.14, 0), (.14, 0), (.14, .5), (-.14, .5)], .14)
    casa += mover(placa(porta * (1.28, 1.08), .06, .02, "8A5230"), (0, -.42, 0)) + mover(placa(porta, .1, .03, TERRA), (0, -.42, .01))
    casa += esfera((.075, -.49, .24), .028, MEL)
    for x in (-.4, .4):
        casa += mover(_janela(.29, .34), (x, -.42, .44))
    casa += mover(_janela(.4, .36), (.6, 0, .46), (0, 0, 90)) + coracao((0, -.43, .86), .14, CORAL)
    p += mover(casa, (0, -.18, piso + .06), escala=1.12)
    # O corrimão, com a passagem da escada à esquerda.
    beira, alto = -.98, piso + .36
    for x in (-1.1, -.44, -.06, .32, .7, 1.1):
        p += tubo([(x, beira, piso), (x, beira, alto)], .048, clara)
    for x in (-1.1, 1.1):
        for y in (-.56, -.14):
            p += tubo([(x, y, piso), (x, y, alto)], .048, clara)
    p += tubo([(-.44, beira, alto), (1.1, beira, alto), (1.1, .2, alto)], .06, "FFD08A")
    p += tubo([(-1.1, beira, alto), (-1.1, .2, alto)], .06, "FFD08A")
    for x in (-.97, -.57):
        p += tubo([(x, -1.42, .06), (x, -1.03, piso + .12)], .055, clara)
    for i in range(5):
        k = (i + .7) / 5.4
        p += tubo([(-.97, -1.42 + .39 * k, .06 + (piso + .06) * k), (-.57, -1.42 + .39 * k, .06 + (piso + .06) * k)], .046, "FFD08A")
    x, y = .9, -.98
    p += mover(_lanterna(), (x, y, piso - .06))
    _iluminar(p, [((x, y, .68), 1.0, .6), ((-.45, -.8, 1.75), .5, .5), ((.45, -.8, 1.75), .5, .5), ((.85, -.2, 1.8), .5, .5)])
    p += _halo((x, y - .2, .7), .46, "FFD873", .6)
    # Vaga-lumes.
    for x, z in ((-1.02, 2.82), (-.32, 3.4), (.78, 3.42), (1.3, 2.86), (1.6, 2.3), (-1.24, 2.4)):
        p += _lampada((x, -.5, z), .04, "FFDC6E", .22)
    return p


# ---------- balão de ar quente

def _vestir(pecas, perfil):
    """Deita sobre o que foi torneado com `perfil` o enfeite feito plano, olhando para -y."""
    r, z = np.array(perfil)[::-1].T
    for p in pecas:
        for v in p.data.vertices:
            v.co.y -= math.sqrt(max(0., np.interp(v.co.z, z, r) ** 2 - v.co.x ** 2))
    return pecas


def _quina(a, raio):
    """Um ponto da volta quadrada de canto redondo."""
    r = _quadrado(a, raio, 0)
    return r * math.sin(a), -r * math.cos(a)


def balao_ar():
    perfil = curva([(.02, 1.14), (.46, 1.06), (.92, .72), (1.12, .22), (1.03, -.26), (.74, -.66), (.46, -.9), (.36, -1.02)], 40)
    # A costura do meio fica de frente: o azul e o roxo se encontram no coração.
    p = mover(_gomos(perfil, 12, (ROXO, MEL, CREME, AZUL, MEL, CREME, MEL, CREME, ROXO, CREME, MEL, AZUL), .05), giro=(0, 0, 15))
    p += esfera((0, 0, 1.14), (.25, .25, .08), OURO) + esfera((0, 0, 1.23), .08, CORAL) + _anel(.37, -1.02, .065, CORAL)
    for y, z, tam, cor, gordo in ((-.02, .1, .57, CREME, .14), (-.07, .11, .47, CORAL, .22)):
        p += _vestir(coracao((0, y, z), tam, cor, gordo), perfil * (1.03, 1))
    # Um cordão de luzes em festões, preso nas costuras dos gomos.
    raio = lambda z, a: np.interp(z, perfil[::-1, 1], perfil[::-1, 0]) * (1 + .05 * abs(math.sin(a * 6))) + .015
    fio = []
    for a in np.linspace(0, 2 * pi, 12 * 14 + 1)[:-1]:
        z = -.5 - .1 * abs(math.sin(a * 6))
        fio.append((raio(z, a) * math.sin(a), -raio(z, a) * math.cos(a), z))
    p += tubo(fio, .02, OURO, fechado=True)
    for q, _ in _em_volta(12, raio(-.5, 0) + .03, -.5):
        p += esfera(q, .055, _lume("FFC94F"))
    _iluminar(p, [((0, 0, -1.25), 1.6, 1.1)])
    # O cesto, com a trama desencontrada de uma volta para a outra.
    fundo, vime = -1.96, ("E2A35A", "CB8A46")
    for i in range(6):
        volta = [_quina(a, .37 + .014 * i + .016 * math.cos(16 * a + i * pi)) for a in np.linspace(0, 2 * pi, 161)[:-1]]
        p += tubo([(x, y, fundo + i * .075) for x, y in volta], .05, vime[i % 2], fechado=True)
    p += tubo([(*_quina(a, .455), fundo + .46) for a in np.linspace(0, 2 * pi, 80)[:-1]], .075, "A8652F", fechado=True)
    p += girar([(0, fundo - .02), (.36, fundo - .02), (.42, fundo + .44)], "8F5628", _quadrado)
    for i in range(4):
        a = (i + .5) / 2 * pi
        x, y = _quina(a, .44)
        p += tubo([(.36 * math.sin(a), -.36 * math.cos(a), -1.02), (x, y, fundo + .46)], .034, CREME)
    p += girar(arredondar([(0, -1.62), (.15, -1.62), (.12, -1.48), (0, -1.48)], .03, fechado=False), OURO)
    p += mover(gota((0, 0, 0), .5, _aceso("FF9238", .85)), (0, 0, -1.2)) + mover(gota((0, 0, 0), .32, _lume("FFD25E")), (0, -.13, -1.27))
    return mover(p + _halo((0, .2, -1.22), .6, "FFB23E", .6), giro=(0, 0, PARA_CA))


OBJETOS = dict(acampamento=acampamento, varal_luzes=varal_luzes, telescopio=telescopio, casa_arvore=casa_arvore, balao_ar=balao_ar)
