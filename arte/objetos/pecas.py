"""Peças de brinquedo: formas de cantos redondos e materiais, iguais para todos os objetos.

x é a direita, z é para cima e a frente olha para -y. Toda função devolve uma lista de objetos já com a
malha final, para poder somar listas e mover tudo junto.
"""
import math

import bpy
import bmesh
import numpy as np
from mathutils import Euler, Matrix, Vector

AZUL, ROXO, MEL, CORAL, VERDE = "2F6BFF", "8748F5", "FFC145", "F0574A", "1F9D61"
CREME, BRANCO, ROSA, CEU = "FFEFD6", "F6F4FB", "FF8DB4", "6CC4FF"
MADEIRA, TERRA, NOITE, PRATA = "D88A45", "9A5630", "2A2347", "C3CBE2"
OURO, LARANJA, FOLHA = "FFB92E", "FF8A34", "4CC36B"

pi = math.pi


# ---------- materiais

def material(cor, rugoso=.42, metal=0.):
    nome = f"{cor}-{rugoso}-{metal}"
    if nome in bpy.data.materials:
        return bpy.data.materials[nome]
    m = bpy.data.materials.new(nome)
    m.use_nodes = True
    p = m.node_tree.nodes["Principled BSDF"].inputs
    s = [int(cor[i:i + 2], 16) / 255 for i in (0, 2, 4)]
    p["Base Color"].default_value = [c / 12.92 if c <= .04045 else ((c + .055) / 1.055) ** 2.4 for c in s] + [1]
    p["Roughness"].default_value = rugoso
    p["Metallic"].default_value = metal
    p["Coat Weight"].default_value = .25
    p["Coat Roughness"].default_value = .28
    return m


# ---------- malha

def _pronto(ob, cor):
    """Aplica os modificadores e devolve só a malha, com o material."""
    bpy.context.view_layer.update()
    malha = bpy.data.meshes.new_from_object(ob.evaluated_get(bpy.context.evaluated_depsgraph_get()))
    novo = bpy.data.objects.new("peca", malha)
    malha.transform(ob.matrix_basis)
    malha.materials.clear()
    malha.materials.append(material(cor) if isinstance(cor, str) else cor)
    malha.polygons.foreach_set("use_smooth", [True] * len(malha.polygons))
    bpy.data.objects.remove(ob)
    bpy.context.collection.objects.link(novo)
    return [novo]


def _objeto(verts, faces):
    malha = bpy.data.meshes.new("m")
    malha.from_pydata([tuple(v) for v in verts], [], faces)
    ob = bpy.data.objects.new("o", malha)
    bpy.context.collection.objects.link(ob)
    return ob


def _modificar(ob, tipo, **campos):
    m = ob.modifiers.new(tipo, tipo)
    for k, v in campos.items():
        setattr(m, k, v)


def mover(pecas, para=(0, 0, 0), giro=(0, 0, 0), escala=1):
    """Giro em graus. Mexe na malha, então pode ser chamada várias vezes sem acumular erro de eixo."""
    e = (escala,) * 3 if isinstance(escala, (int, float)) else escala
    m = Matrix.LocRotScale(Vector(para), Euler([math.radians(g) for g in giro]), Vector(e))
    for p in pecas:
        p.data.transform(m)
        if e[0] * e[1] * e[2] < 0:
            p.data.flip_normals()
    return pecas


def copiar(pecas):
    novas = []
    for p in pecas:
        n = p.copy()
        n.data = p.data.copy()
        bpy.context.collection.objects.link(n)
        novas.append(n)
    return novas


def espelhar(pecas):
    """As mesmas peças e as delas do outro lado de x = 0."""
    return pecas + mover(copiar(pecas), escala=(-1, 1, 1))


def fundir(pecas, cor, grao=.035, suave=6):
    """Solda as peças numa massinha só, com a emenda arredondada."""
    bm = bmesh.new()
    for p in pecas:
        bm.from_mesh(p.data)
        bpy.data.objects.remove(p)
    ob = _objeto([], [])
    bm.to_mesh(ob.data)
    bm.free()
    _modificar(ob, "REMESH", mode="VOXEL", voxel_size=grao)
    _modificar(ob, "SMOOTH", iterations=suave, factor=.5)
    _modificar(ob, "SUBSURF", levels=1)
    return _pronto(ob, cor)


# ---------- contornos em 2D

def arredondar(pontos, raio, passos=8, fechado=True):
    """Troca cada quina por um arco que começa a no máximo `raio` dela."""
    p = [np.array(q, float) for q in pontos]
    n, saida = len(p), []
    for i in range(n):
        if not fechado and i in (0, n - 1):
            saida.append(p[i])
            continue
        a, b, c = p[i - 1], p[i], p[(i + 1) % n]
        la, lc = np.linalg.norm(a - b), np.linalg.norm(c - b)
        e = b + (a - b) / la * min(raio, la * .48)
        s = b + (c - b) / lc * min(raio, lc * .48)
        for t in np.linspace(0, 1, passos):
            saida.append((1 - t) ** 2 * e + 2 * t * (1 - t) * b + t * t * s)
    return np.array(saida)


def curva(pontos, passos=12, fechado=False):
    """Linha macia que passa por todos os pontos (Catmull-Rom)."""
    p = np.array(pontos, float)
    p = np.vstack([p[-1], p, p[0], p[1]]) if fechado else np.vstack([2 * p[0] - p[1], p, 2 * p[-1] - p[-2]])
    saida = []
    for a, b, c, d in zip(p, p[1:], p[2:], p[3:]):
        for t in np.arange(passos) / passos:
            saida.append(.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t ** 3))
    if not fechado:
        saida.append(p[-2])
    return np.array(saida)


def retangulo(larg, alt, raio, x=0, y=0):
    a, b = larg / 2, alt / 2
    return arredondar([(x - a, y - b), (x + a, y - b), (x + a, y + b), (x - a, y + b)], raio)


def redondo(rx, ry=None, x=0, y=0, n=64):
    t = np.arange(n) / n * 2 * pi
    return np.stack([x + rx * np.cos(t), y + (ry or rx) * np.sin(t)], 1)


def contorno_estrela(pontas, fora, dentro, raio):
    n = pontas * 2
    return arredondar([((fora, dentro)[i % 2] * math.sin(i * 2 * pi / n), (fora, dentro)[i % 2] * math.cos(i * 2 * pi / n))
                       for i in range(n)], raio)


def contorno_coracao(r=1.):
    """Dois círculos e as tangentes deles até a ponta: lados retos, bem rechonchudo."""
    cx, cz, raio, ponta = .47, .3, .53, -.98
    dx, dz = -cx, ponta - cz
    fim = math.atan2(dz, dx) + math.acos(raio / math.hypot(dx, dz))
    t = np.linspace(pi - math.acos(cx / raio), fim, 40)
    lado = np.stack([cx + raio * np.cos(t), cz + raio * np.sin(t)], 1)
    descida = np.linspace(lado[-1], (0, ponta), 16)[1:]
    p = np.vstack([lado, descida, (descida[:-1] * (-1, 1))[::-1], (lado[1:] * (-1, 1))[::-1]])
    for _ in range(16):
        p = (np.roll(p, 1, 0) + 2 * p + np.roll(p, -1, 0)) / 4
    return p * r


# ---------- sólidos

def esfera(em, raio, cor):
    bm = bmesh.new()
    bmesh.ops.create_uvsphere(bm, u_segments=48, v_segments=24, radius=1)
    ob = _objeto([], [])
    bm.to_mesh(ob.data)
    bm.free()
    r = (raio,) * 3 if isinstance(raio, (int, float)) else raio
    return mover(_pronto(ob, cor), em, escala=tuple(r))


def caixa(em, medidas, raio, cor):
    x, y, z = (m / 2 for m in medidas)
    ob = _objeto([(a, b, c) for a in (-x, x) for b in (-y, y) for c in (-z, z)],
                 [(0, 1, 3, 2), (4, 6, 7, 5), (0, 4, 5, 1), (2, 3, 7, 6), (0, 2, 6, 4), (1, 5, 7, 3)])
    _modificar(ob, "BEVEL", width=raio, segments=8, limit_method="NONE")
    _modificar(ob, "WEIGHTED_NORMAL", weight=100)
    return mover(_pronto(ob, cor), em)


def girar(perfil, cor, onda=None, voltas=128):
    """Torneia o perfil [(raio, z)] em volta de z. `onda(angulo, raio, z)` muda o raio, para nervuras."""
    verts, n = [], len(perfil)
    for i in range(voltas):
        a = i / voltas * 2 * pi
        for r, z in perfil:
            r2 = onda(a, r, z) if onda and r > 0 else r
            verts.append((r2 * math.sin(a), -r2 * math.cos(a), z))
    faces = [(i * n + j, ((i + 1) % voltas) * n + j, ((i + 1) % voltas) * n + j + 1, i * n + j + 1)
             for i in range(voltas) for j in range(n - 1)]
    ob = _objeto(verts, faces)
    bm = bmesh.new()
    bm.from_mesh(ob.data)
    bmesh.ops.remove_doubles(bm, verts=bm.verts, dist=1e-5)
    bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
    bm.to_mesh(ob.data)
    bm.free()
    return _pronto(ob, cor)


def tubo(pontos, raio, cor, fechado=False, pontas=True):
    """`raio` pode ser um número ou um por ponto. As pontas abertas são redondas, a não ser sem `pontas`."""
    raios = np.broadcast_to(np.asarray(raio, float), (len(pontos),))
    c = bpy.data.curves.new("c", "CURVE")
    c.dimensions, c.bevel_depth, c.bevel_resolution, c.use_fill_caps = "3D", 1, 8, True
    s = c.splines.new("POLY")
    s.points.add(len(pontos) - 1)
    for alvo, p, r in zip(s.points, pontos, raios):
        alvo.co, alvo.radius = (*p, 1), r
    s.use_cyclic_u = fechado
    ob = bpy.data.objects.new("o", c)
    bpy.context.collection.objects.link(ob)
    saida = _pronto(ob, cor)
    if pontas and not fechado:
        saida += esfera(pontos[0], raios[0], cor) + esfera(pontos[-1], raios[-1], cor)
    return saida


def placa(contornos, grossura, quina, cor):
    """Chapa de pé, de quinas redondas. Mais de um contorno faz furo."""
    if not isinstance(contornos, list):
        contornos = [contornos]
    c = bpy.data.curves.new("c", "CURVE")
    c.dimensions, c.fill_mode = "2D", "BOTH"
    c.extrude, c.bevel_depth, c.bevel_resolution, c.offset = grossura / 2 - quina, quina, 6, -quina
    for contorno in contornos:
        s = c.splines.new("POLY")
        s.points.add(len(contorno) - 1)
        for alvo, p in zip(s.points, contorno):
            alvo.co = (p[0], p[1], 0, 1)
        s.use_cyclic_u = True
    ob = bpy.data.objects.new("o", c)
    bpy.context.collection.objects.link(ob)
    pecas = _pronto(ob, cor)
    ob = pecas[0]
    _modificar(ob, "WELD", merge_threshold=1e-4)
    _modificar(ob, "WEIGHTED_NORMAL", weight=100)
    return mover(_pronto(ob, cor), giro=(90, 0, 0))


def inflar(contorno, alto, cor, borda=.3, fundo=None, grao=None, fofo=60):
    """Almofadinha: o contorno enche como balão, `alto` de cada lado no meio. `fundo` é a que distância da
    beira ela chega à altura toda, e `fofo`, quanto se alisa o vinco que sobra no meio."""
    contorno = np.asarray(contorno, float)
    medida = np.ptp(contorno, axis=0).max()
    grao = grao or medida / 72
    meia = grao * 3
    ob = mover(placa(contorno, meia * 2, meia * .1, cor), giro=(-90, 0, 0))[0]
    _modificar(ob, "REMESH", mode="VOXEL", voxel_size=grao)
    ob = _pronto(ob, cor)[0]
    n = len(ob.data.vertices)
    v = np.empty(n * 3)
    ob.data.vertices.foreach_get("co", v)
    v = v.reshape(n, 3)
    a, b = contorno, np.roll(contorno, -1, 0)
    ab = b - a
    ap = v[:, None, :2] - a
    t = np.clip((ap * ab).sum(2) / np.maximum((ab * ab).sum(1), 1e-12), 0, 1)
    d = np.linalg.norm(ap - t[..., None] * ab, axis=2).min(1)
    f = 1 - np.clip(d / (fundo or d.max()), 0, 1)
    v[:, 2] *= alto / meia * (borda + (1 - borda) * np.sqrt(1 - f * f))
    ob.data.vertices.foreach_set("co", v.ravel())
    _modificar(ob, "SMOOTH", iterations=12, factor=.5)
    _modificar(ob, "SMOOTH", iterations=fofo, factor=.5, use_x=False, use_y=False)
    _modificar(ob, "SUBSURF", levels=1)
    p = _pronto(ob, cor)
    return mover(p, giro=(90, 0, 0), escala=(1, 1, alto / max(abs(q.co.z) for q in p[0].data.vertices)))


# ---------- enfeites que se repetem

def coracao(em, tam, cor, alto=.32):
    return mover(inflar(contorno_coracao(tam), tam * alto, cor), em)


def osso(cor, comprido=1.5, grosso=.24, cabeca=.36):
    """Osso deitado em x, no centro."""
    m = comprido / 2
    p = tubo([(-m, 0, 0), (m, 0, 0)], grosso, cor)
    for x in (-m, m):
        for z in (-1, 1):
            p += esfera((x + math.copysign(.06, x), 0, z * cabeca * .78), cabeca, cor)
    return fundir(p, cor, grao=.04, suave=8)


def patinha(em, tam, cor, grosso=.22):
    """Pegada: a almofada do meio e quatro dedos."""
    p = inflar(curva([(0, .22), (.32, .02), (.5, -.35), (.3, -.56), (0, -.5), (-.3, -.56), (-.5, -.35), (-.32, .02)], fechado=True),
               grosso, cor)
    for x, z, g in ((-.6, .18, 25), (-.23, .56, 8), (.23, .56, -8), (.6, .18, -25)):
        p += mover(esfera((0, 0, 0), (.17, grosso, .24), cor), (x, 0, z), (0, -g, 0))
    return mover(p, em, escala=tam)


def carinha(em, tam, dormindo=False):
    """Olhinhos, sorriso e bochecha, para o que ganha cara."""
    p = []
    for x in (-.38, .38):
        if dormindo:
            p += tubo([(x + .15 * math.cos(t), 0, .1 - .12 * math.sin(t)) for t in np.linspace(0, pi, 14)], .045, NOITE)
        else:
            p += esfera((x, 0, .08), (.115, .06, .15), NOITE) + esfera((x - .03, -.05, .14), .04, BRANCO)
        p += esfera((x * 1.65, .02, -.14), (.14, .04, .09), "FF7F7F")
    p += tubo([(.17 * math.cos(t), 0, -.08 - .13 * math.sin(t)) for t in np.linspace(.15, pi - .15, 14)], .042, NOITE)
    return mover(p, em, escala=tam)


def gota(em, tam, cor):
    perfil = [(tam * .5 * math.sin(t) * math.sin(t / 2) ** 1.5, tam * .75 * math.cos(t)) for t in np.linspace(0, pi, 24)]
    perfil[0], perfil[-1] = (0, perfil[0][1]), (0, perfil[-1][1])
    return mover(girar(perfil, cor, voltas=32), em)
