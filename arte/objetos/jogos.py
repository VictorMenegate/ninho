"""O que só aparece nas brincadeiras."""
import bpy
import numpy as np

from pecas import *


def limao():
    """O azedo que ele não quer: faz careta."""
    casca = "8CCB3C"
    contorno = [(1.0 * math.sin(t) * (1 - .06 * math.cos(2 * t)), .94 * math.cos(t)) for t in np.linspace(0, pi, 40)]
    p = girar(np.array(contorno), casca)
    p += mover(esfera((0, 0, 0), (.2, .2, .2), casca), (0, 0, -.93))
    p += tubo(curva([(0, 0, .86), (.02, 0, 1.06), (.1, 0, 1.2)]), .075, TERRA)
    folha = curva([(0, 0), (.32, .26), (.78, .2), (.98, -.06), (.6, -.16), (.24, -.12)], fechado=True)
    p += mover(inflar(folha, .1, "3FA64A"), (.06, -.02, 1.08), (0, -12, 0))
    # Olhos apertados e a boca torta de quem mordeu, colados na casca.
    def na_casca(x, z):
        return x, -math.sqrt(max(0, 1 - x * x - (z / .94) ** 2)) - .01, z

    for lado in (-1, 1):
        ponta = [(.6, .3), (.44, .2), (.26, .1), (.44, -.02), (.6, -.14)]
        p += tubo([na_casca(lado * x, z) for x, z in arredondar(ponta, .06, fechado=False)], .06, NOITE)
    return p + tubo([na_casca(x, -.4 + .075 * math.sin(x * 14)) for x in np.linspace(-.34, .34, 30)], .055, NOITE)


def copo():
    """De boca para baixo, com uma faixa: é ele que esconde o biscoito."""
    cor = "4C7DFF"
    perfil = [(0, .98), (.66, .98), (.74, .9), (.92, -.84), (1.0, -.88), (1.0, -1.02), (.8, -1.02), (.78, -.9), (0, -.9)]
    p = girar(arredondar(perfil, .1, fechado=False), cor)

    def raio(z):
        return .74 + (.9 - z) / 1.74 * .18

    faixa = [(raio(z) + d, z) for z, d in ((.3, -.02), (.28, .035), (-.42, .035), (-.44, -.02))]
    p += girar(arredondar(faixa, .03, fechado=False), MEL)
    return p + patinha((0, -.88, -.06), .4, cor, .12)


def nota():
    """Duas notas presas pela mesma trave."""
    p = []
    for x, z in ((-.62, -.72), (.62, -.5)):
        p += mover(esfera((0, 0, 0), (.42, .26, .31), ROXO), (x, 0, z), (0, -20, 0))
        p += tubo([(x + .32, 0, z + .08), (x + .32, 0, z + 1.6)], .1, ROXO)
    trave = arredondar([(-.4, .62), (1.04, .86), (1.04, 1.28), (-.4, 1.04)], .1)
    return p + placa(trave, .34, .1, ROXO)


def _sabao(cor):
    """Película: some no meio e pega cor na beirada, como bolha de verdade."""
    m = bpy.data.materials.new("sabao")
    m.use_nodes = True
    m.surface_render_method = "BLENDED"
    m.use_backface_culling = True
    nos, liga = m.node_tree.nodes, m.node_tree.links
    p = nos["Principled BSDF"]
    s = [(int(cor[i:i + 2], 16) / 255) ** 2.2 for i in (0, 2, 4)]
    p.inputs["Base Color"].default_value = s + [1]
    p.inputs["Roughness"].default_value = .1
    p.inputs["Coat Weight"].default_value = 1
    olhar = nos.new("ShaderNodeLayerWeight")
    olhar.inputs["Blend"].default_value = .5
    rampa = nos.new("ShaderNodeValToRGB")
    rampa.color_ramp.elements[0].position, rampa.color_ramp.elements[0].color = .1, (.16, .16, .16, 1)
    rampa.color_ramp.elements[1].position, rampa.color_ramp.elements[1].color = .8, (.92, .92, .92, 1)
    liga.new(olhar.outputs["Facing"], rampa.inputs["Fac"])
    liga.new(rampa.outputs["Color"], p.inputs["Alpha"])
    return m


def bolha():
    p = esfera((0, 0, 0), 1, _sabao(CEU))
    # O brilho da janela, no alto à esquerda, e o reflexo dele embaixo.
    brilho = [(.98 * math.sin(a) * math.cos(b), -.98 * math.cos(a) * math.cos(b), .98 * math.sin(b))
              for a, b in ((-.62, .3), (-.6, .5), (-.5, .68), (-.34, .8))]
    p += tubo(curva(brilho), .075, BRANCO)
    return p + esfera((.52, -.72, -.44), (.09, .07, .07), BRANCO)


OBJETOS = dict(limao=limao, copo=copo, nota=nota, bolha=bolha)
