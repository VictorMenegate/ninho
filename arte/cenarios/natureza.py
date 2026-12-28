"""O que se repete do lado de fora: céu, chão, nuvem, árvore, flor, cerca, casinha."""
import random

import bpy

from pecas import *


def ceu(*paradas):
    """Pano de fundo aceso. Não faz sombra: o brilho de trás passa por ele."""
    ob = objeto([(-90, 150, -90), (90, 150, -90), (90, 150, 120), (-90, 150, 120)], [(0, 1, 2, 3)])
    return sem_sombra(pronto(ob, degrade(*paradas)))


def sem_sombra(pecas):
    for p in pecas:
        p.visible_shadow = False
    return pecas


def clarao(em, raio, cor, forca=.6):
    ob = objeto([(-1, 0, -1), (1, 0, -1), (1, 0, 1), (-1, 0, 1)], [(0, 1, 2, 3)])
    ob = pronto(ob, halo(cor, forca))[0]
    ob.location, ob.scale = em, (raio, 1, raio)
    return sem_sombra([ob])


def dourado():
    """Mel que segue amarelo na luz roxa da noite, em vez de virar mostarda."""
    return material("FFC94F", .4, brilho=.32)


def terreno(altura, x, y, cor, passos=(140, 140)):
    """Chão feito de `altura(x, y)`, que recebe e devolve matrizes."""
    gx, gy = np.meshgrid(np.linspace(*x, passos[0]), np.linspace(*y, passos[1]))
    v = np.stack([gx, gy, altura(gx, gy)], 2).reshape(-1, 3)
    n = passos[0]
    faces = [(j * n + i, j * n + i + 1, (j + 1) * n + i + 1, (j + 1) * n + i) for j in range(passos[1] - 1) for i in range(n - 1)]
    return pronto(objeto(v, faces), cor)


def morro(olho, u, v, y, raio, cor):
    """Colina com o alto em (u, v). Devolve o que `plantar` precisa saber dela."""
    x, _, z = olho.em(u, v, y)
    centro = (x, y, z - raio[2])
    sem_sombra(esfera(centro, raio, material(cor, .85), 128))
    return centro, raio


def plantar(olho, morros, u, v, tam, pecas):
    """Planta no morro, com o pé enterrado. `tam` é o tamanho na tela, não na cena: quem está longe cresce para isso."""
    x, y, z = olho.no_morro(u, v, morros)
    return sem_sombra(mover(pecas, (x, y, z), escala=tam * (1 + y / 12)))


def nuvem(em, tam, cor="FFFFFF", semente=0):
    cor = material(cor, .8, brilho=.22)
    s = random.Random(semente)
    bolas = esfera((0, 0, .1), (.62, .4, .55), cor) + esfera((-.62, 0, -.08), (.45, .34, .38), cor) + esfera((.6, 0, -.05), (.5, .34, .42), cor)
    bolas += esfera((-1.05, 0, -.2), (.3, .26, .24), cor) + esfera((1.08, 0, -.2), (.32, .26, .25), cor)
    bolas += esfera((s.uniform(-.3, .3), 0, .34), (.42, .34, .4), cor)
    return mover(fundir(bolas, cor, grao=.06), em, escala=tam)


def copa(bolas, cor):
    p = []
    for x, y, z, r in bolas:
        p += esfera((x, y, z), r, cor)
    return fundir(p, cor, grao=.07, suave=5)


def pousar(em, para=(0, 0, 1), gira=0., escala=1.):
    """Matriz de quem encosta em `em` com as costas para `para`, girado `gira` graus em volta de si."""
    return Matrix.LocRotScale(Vector(em), Vector(para).to_track_quat("Z", "Y") @ Euler((0, 0, math.radians(gira))).to_quaternion(), Vector((escala,) * 3))


def semear(modelo, matrizes):
    """Uma cópia do modelo por matriz, soldadas numa malha só por peça: centenas de pétalas pesam pouco."""
    p, giros, lugares = [], np.array([np.array(m.to_3x3()).T for m in matrizes]), np.array([m.translation for m in matrizes])
    for q in modelo:
        v = np.empty(len(q.data.vertices) * 3)
        q.data.vertices.foreach_get("co", v)
        v = (v.reshape(-1, 3) @ giros + lugares[:, None]).reshape(-1, 3)
        n, faces = len(q.data.vertices), [f.vertices[:] for f in q.data.polygons]
        p += pronto(objeto(v, [[i + k * n for i in f] for k in range(len(matrizes)) for f in faces]), q.data.materials[0])
        bpy.data.objects.remove(q)
    return p


def na_casca(bolas, n, s, longe=.3):
    """Até `n` pontos à vista na casca de uma copa, um longe do outro, cada um com a direção para fora dela."""
    saida = []
    for _ in range(n * 40):
        x, y, z, r = s.choices(bolas, [b[3] ** 2 for b in bolas])[0]
        fora = Vector((s.gauss(0, 1), -abs(s.gauss(0, 1)) - .1, s.gauss(.15, 1))).normalized()
        ponto = Vector((x, y, z)) + fora * r
        solto = all((ponto - Vector(b[:3])).length > b[3] * .97 for b in bolas if b != (x, y, z, r))
        if solto and all((ponto - q).length > longe for q, _ in saida):
            saida.append((ponto, fora))
        if len(saida) == n:
            break
    return saida


def arvore(cor=FOLHA, tronco=TERRA, macas=None):
    """Tronco no zero, uns 3 de altura."""
    p = tubo(curva([(0, 0, -.1), (.03, 0, .6), (-.02, 0, 1.4)]), np.linspace(.25, .16, 25), tronco, pontas=False)
    p += tubo(curva([(0, 0, .8), (.25, 0, 1.1), (.5, 0, 1.4)]), .08, tronco)
    p += copa([(0, 0, 2.2, .85), (-.68, .05, 1.85, .56), (.7, .05, 1.9, .6), (-.35, 0, 2.75, .55), (.42, 0, 2.7, .58), (0, -.35, 1.75, .5)], cor)
    for x, y, z in macas or []:
        p += esfera((x, y, z), .11, CORAL)
    return p


def pinheiro(cor="2F9E7A", neve=None, andares=4):
    """Saias empilhadas, 3 de altura; `neve` cobre a ponta de cada uma."""
    p = tubo([(0, 0, -.1), (0, 0, .5)], .17, TERRA, pontas=False)
    for i in range(andares):
        r, z = .98 - i * .22, .42 + i * .56
        alto = 1.08 - i * .06
        saia = lambda a, raio, h: raio * (1 + .05 * math.cos(9 * a))
        p += girar(arredondar([(0, z + .1), (r, z), (.05, z + alto), (0, z + alto + .02)], .2, fechado=False), cor, saia, 72)
        if neve:
            p += girar(arredondar([(0, z + alto * .4), (r * .66, z + alto * .33), (.06, z + alto + .05), (0, z + alto + .07)], .16, fechado=False), neve,
                       lambda a, raio, h: raio * (1 + .1 * math.cos(7 * a + i)), 72)
    return p


def moita(cor, tam=1., semente=0):
    s = random.Random(semente)
    return mover(copa([(-.55, 0, .22, .42), (0, 0, .38, .56), (.55, 0, .24, .45), (s.uniform(-.3, .3), -.2, .3, .42)], cor), escala=tam)


def tufo(cor, tam=1., semente=0):
    """Folhinhas gordas de grama."""
    s, p = random.Random(semente), []
    for i in range(5):
        a = (i - 2) * .3 + s.uniform(-.06, .06)
        h = (.3 - abs(i - 2) * .05) * tam
        pontos = curva([(0, 0, 0), (math.sin(a) * h * .5, 0, h * .55), (math.sin(a) * h * 1.2, 0, h)], 5)
        p += tubo([(x + (i - 2) * .06 * tam, y, z) for x, y, z in pontos], np.linspace(.06, .036, len(pontos)) * tam, cor)
    return p


def flor(cor, miolo=MEL, tam=1., talo="2F9E55"):
    p = tubo(curva([(0, 0, 0), (.03, 0, .2), (0, 0, .42)], 6), .028, talo)
    for i in range(5):
        a = i * 2 * pi / 5 + .3
        p += esfera((.12 * math.sin(a), -.02, .44 + .12 * math.cos(a)), (.092, .055, .092), cor)
    return mover(p + esfera((0, -.06, .44), (.075, .05, .075), miolo), escala=tam)


def cerca(x0, x1, y, cor=BRANCO, passo=.46, alto=1.):
    p = []
    for z in (.3, .68):
        p += caixa(((x0 + x1) / 2, y + .08, z * alto), (x1 - x0, .08, .13 * alto), .035, cor)
    for i in range(round((x1 - x0) / passo)):
        x = x0 + (i + .5) * passo
        ripa = arredondar([(-.13, 0), (.13, 0), (.13, .82 * alto), (0, alto), (-.13, .82 * alto)], .07)
        p += mover(placa(ripa, .1, .035, cor), (x, y, 0))
    return p


def casinha(parede, telhado, porta, tam=1., acesa=False):
    """Casa de cidadezinha: 1,1 de largura, porta e duas janelas."""
    vidro = aceso("FFE08A", 1.1) if acesa else CEU
    p = placa(arredondar([(-.5, 0), (.5, 0), (.5, .72), (0, 1.16), (-.5, .72)], .06), .8, .05, parede)
    for lado in (-1, 1):
        p += mover(caixa((0, 0, 0), (.86, 1., .12), .055, telhado), (lado * .31, 0, .98), (0, lado * 41, 0))
    p += caixa((.3, .1, 1.2), (.15, .15, .42), .04, telhado)
    p += mover(placa(arredondar([(-.13, 0), (.13, 0), (.13, .32), (0, .46), (-.13, .32)], .07), .1, .03, porta), (0, -.4, 0))
    for x in (-.31, .31):
        p += mover(placa(retangulo(.2, .22, .05), .08, .03, BRANCO), (x, -.4, .44))
        p += mover(placa(retangulo(.13, .15, .03), .1, .02, vidro), (x, -.41, .44))
    return mover(p, escala=tam)
