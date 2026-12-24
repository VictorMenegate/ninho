"""A câmera e a luz do conjunto. A luz anda com a câmera, então bate igual nos dois jeitos de olhar."""
import math

import bpy
import numpy as np
from mathutils import Matrix, Vector

# Quanto do quadro o objeto ocupa.
OCUPA = .88
# (graus para a direita, graus para cima)
TRES_QUARTOS, FRENTE, DO_ALTO = (22, 17), (0, 0), (0, 32)


def limpar():
    for ob in list(bpy.data.objects):
        bpy.data.objects.remove(ob)
    for grupo in (bpy.data.meshes, bpy.data.curves, bpy.data.lights, bpy.data.cameras):
        for d in list(grupo):
            grupo.remove(d)


def _sol(olhar, de, forca, cor, tamanho):
    luz = bpy.data.lights.new("luz", "SUN")
    luz.energy, luz.color, luz.angle = forca, cor, math.radians(tamanho)
    ob = bpy.data.objects.new("luz", luz)
    ob.matrix_basis = (olhar @ Vector(de).to_track_quat("Z", "Y").to_matrix()).to_4x4()
    bpy.context.collection.objects.link(ob)


def fotografar(pecas, vista, arquivo, lado, amostras):
    azimute, altura = (math.radians(g) for g in vista)
    olhar = Matrix.Rotation(azimute, 3, "Z") @ Matrix.Rotation(math.pi / 2 - altura, 3, "X")

    # Todo objeto entra no quadro com o mesmo tamanho, centrado, qualquer que seja a medida em que foi feito.
    pontos = []
    for p in pecas:
        v = np.empty(len(p.data.vertices) * 3)
        p.data.vertices.foreach_get("co", v)
        pontos.append(v.reshape(-1, 3) @ np.array(olhar))
    pontos = np.vstack(pontos)
    menor, maior = pontos.min(0), pontos.max(0)
    escala = 2 / (maior - menor)[:2].max()
    m = Matrix.Scale(escala, 4) @ Matrix.Translation(-(olhar @ Vector((menor + maior) / 2)))
    for p in pecas:
        p.data.transform(m)

    cena = bpy.context.scene
    camera = bpy.data.cameras.new("camera")
    camera.type, camera.ortho_scale = "ORTHO", 2 / OCUPA
    ob = bpy.data.objects.new("camera", camera)
    ob.matrix_basis = Matrix.Translation(olhar @ Vector((0, 0, 10))) @ olhar.to_4x4()
    bpy.context.collection.objects.link(ob)
    cena.camera = ob

    _sol(olhar, (-.75, 1.15, 1.2), 2.9, (1, .95, .87), 35)
    _sol(olhar, (1.2, .1, .9), .55, (.9, .92, 1), 60)
    _sol(olhar, (.6, .9, -.8), 1.6, (1, .93, .85), 30)

    mundo = bpy.data.worlds.get("mundo") or bpy.data.worlds.new("mundo")
    mundo.use_nodes = True
    fundo = mundo.node_tree.nodes["Background"].inputs
    fundo[0].default_value, fundo[1].default_value = (1, .95, .95, 1), .55
    cena.world = mundo

    r = cena.render
    r.engine = "BLENDER_EEVEE"
    r.resolution_x = r.resolution_y = lado
    r.film_transparent = True
    r.image_settings.file_format, r.image_settings.color_mode = "PNG", "RGBA"
    r.filepath = arquivo
    cena.view_settings.view_transform = "Standard"
    e = cena.eevee
    e.taa_render_samples = amostras
    e.use_raytracing = True
    e.use_shadows = True
    bpy.ops.render.render(write_still=True)
