"""Câmera, luz e céu dos cenários.

O quadro tem 5,4 de largura por 10,8 de altura medidos em y = 0, que é onde o chão encontra o fundo.
A câmera fica reta (nada de prédio torto) e o quadro é que desce, como numa câmera de fole.
"""
import math

import bpy
import numpy as np
from mathutils import Matrix, Vector

from pecas import linear

LARGO, ALTO, LONGE, HORIZONTE = 5.4, 10.8, 12, .64
TOPO = HORIZONTE * ALTO


class Olho:
    """Converte fração do quadro (u para a direita, v para baixo) em lugar na cena."""

    def __init__(self, altura):
        self.altura = altura

    def em(self, u, v, y=0):
        e = (LONGE + y) / LONGE
        return ((u - .5) * LARGO * e, y, self.altura + (TOPO - v * ALTO - self.altura) * e)

    def chao(self, u, v, z=0):
        d = LONGE * (self.altura - z) / (self.altura - TOPO + v * ALTO)
        return ((u - .5) * LARGO * d / LONGE, d - LONGE, z)

    def no_morro(self, u, v, morros):
        """Onde quem olha para (u, v) encontra o primeiro dos morros, cada um uma bola achatada (centro, raio)."""
        o = np.array((0, -LONGE, self.altura))
        d, perto = np.array(self.em(u, v)) - o, []
        for centro, raio in morros:
            p, q = (o - centro) / raio, d / raio
            a, b, c = q @ q, p @ q, p @ p - 1
            if b * b > a * c:
                perto.append((-b - math.sqrt(b * b - a * c)) / a)
        return tuple(o + d * min(perto))


def limpar():
    for ob in list(bpy.data.objects):
        bpy.data.objects.remove(ob)
    for grupo in (bpy.data.meshes, bpy.data.curves, bpy.data.lights, bpy.data.cameras):
        for d in list(grupo):
            grupo.remove(d)


def _camera(matriz, **campos):
    camera = bpy.data.cameras.new("camera")
    for k, v in campos.items():
        setattr(camera, k, v)
    ob = bpy.data.objects.new("camera", camera)
    ob.matrix_basis = matriz
    bpy.context.collection.objects.link(ob)
    bpy.context.scene.camera = ob


def olhar(olho):
    _camera(Matrix.Translation((0, -LONGE, olho.altura)) @ Matrix.Rotation(math.pi / 2, 4, "X"),
            lens=36 * LONGE / ALTO, sensor_width=36, clip_end=400,
            shift_y=(TOPO - ALTO / 2 - olho.altura) / ALTO)


def olhar_reto(largura, meio, tomba):
    """Sem perspectiva, para as camadas que rolam. `tomba` é quantos graus a câmera olha para baixo."""
    giro = Matrix.Rotation(math.pi / 2 - math.radians(tomba), 4, "X")
    _camera(Matrix.Translation(giro.to_3x3() @ Vector((0, 0, 60)) + Vector((0, 0, meio))) @ giro,
            type="ORTHO", ortho_scale=largura, clip_end=400)


def sol(de, forca, cor, tamanho, sombra=True):
    luz = bpy.data.lights.new("luz", "SUN")
    luz.energy, luz.color, luz.angle, luz.use_shadow = forca, cor, math.radians(tamanho), sombra
    ob = bpy.data.objects.new("luz", luz)
    ob.matrix_basis = Vector(de).to_track_quat("Z", "Y").to_matrix().to_4x4()
    bpy.context.collection.objects.link(ob)


def lampada(em, forca, cor, tamanho=.3):
    luz = bpy.data.lights.new("luz", "POINT")
    luz.energy, luz.shadow_soft_size = forca, tamanho
    luz.color = linear(cor)[:3]
    ob = bpy.data.objects.new("luz", luz)
    ob.location = em
    bpy.context.collection.objects.link(ob)


def ambiente(cor, forca):
    mundo = bpy.data.worlds.get("mundo") or bpy.data.worlds.new("mundo")
    mundo.use_nodes = True
    fundo = mundo.node_tree.nodes["Background"].inputs
    fundo[0].default_value, fundo[1].default_value = linear(cor), forca
    bpy.context.scene.world = mundo


def luz_do_dia(forca=1.):
    """A mesma dos objetos: sol macio da esquerda, um azulado da direita e um brilho por trás."""
    sol((-.75, -1.0, 1.25), 2.5 * forca, (1, .95, .86), 18)
    sol((1.2, -.9, .3), .35 * forca, (.9, .92, 1), 60)
    sol((.6, .8, .9), .55 * forca, (1, .93, .85), 30)
    ambiente("F2F0FF", .66 * forca)


def fotografar(arquivo, largura, altura, amostras, transparente=False):
    cena = bpy.context.scene
    r = cena.render
    r.engine = "BLENDER_EEVEE"
    r.resolution_x, r.resolution_y = largura, altura
    r.film_transparent = transparente
    r.image_settings.file_format = "PNG"
    r.image_settings.color_mode = "RGBA" if transparente else "RGB"
    r.filepath = arquivo
    cena.view_settings.view_transform = "Standard"
    e = cena.eevee
    e.taa_render_samples = amostras
    e.use_raytracing = True
    e.use_shadows = True
    bpy.ops.render.render(write_still=True)
