"""Na Lua: foguete, bandeira com pata e a Terra no céu."""
from natureza import *
from palco import Olho, ambiente, lampada, olhar, sol


def _foguete():
    """Três pernas no chão e 3,3 de altura."""
    perfil = curva([(.3, 0), (.5, .42), (.56, .95), (.49, 1.55), (.3, 2.15), (.05, 2.62), (0, 2.64)], 10)
    corte = 1.72
    raio = lambda z: float(np.interp(z, perfil[:, 1], perfil[:, 0]))
    parte = lambda de, ate: [(raio(z), z) for z in np.linspace(de, ate, 26)]
    p = girar([(0, 0)] + parte(0, corte), "F4F2FF") + girar(parte(corte, 2.63) + [(0, 2.64)], CORAL)
    for z, grosso, cor in ((corte, .05, dourado()), (.3, .045, dourado())):
        p += tubo([(raio(z) * math.cos(a), raio(z) * math.sin(a), z) for a in np.linspace(0, 2 * pi, 60)[:-1]], grosso, cor, fechado=True)
    p += girar(arredondar([(0, .06), (.2, .06), (.3, -.2), (.24, -.2), (0, -.05)], .04, fechado=False), "5A5490")
    p += esfera((0, 0, 2.68), (.07, .07, .1), dourado())
    asa = arredondar([(.4, 1.0), (.86, .42), (.98, -.42), (.78, -.45), (.62, -.02), (.36, .18)], .14)
    for graus in (0, 180, 268):
        p += mover(placa(asa, .13, .05, CORAL), giro=(0, 0, graus))
    z, r = 1.22, .23
    p += mover(tubo([(r * math.cos(a), 0, r * math.sin(a)) for a in np.linspace(0, 2 * pi, 40)[:-1]], .055, dourado(), fechado=True), (0, -raio(z) - .01, z), (5, 0, 0))
    p += esfera((0, .02 - raio(z), z), (r, .07, r), material("4FB4FF", .15, brilho=.15)) + esfera((-r * .35, -raio(z) - .045, z + r * .35), (r * .24, .02, r * .17), "EAF7FF", 20)
    return mover(p, (0, 0, .45))


def pata(cor, tam=1.):
    """Marca de pata de pé, virada para a frente."""
    p = esfera((0, 0, -.05), (.125, .03, .1), cor, 32)
    for x, z, r in ((-.15, .05, .048), (-.055, .135, .055), (.055, .135, .055), (.15, .05, .048)):
        p += esfera((x, 0, z), (r, .028, r * 1.25), cor, 24)
    return mover(p, escala=tam)


def _bandeira():
    p = tubo([(0, 0, -.1), (0, 0, 1.6)], .035, "EDEBFA") + esfera((0, 0, 1.63), .07, dourado())
    onda = lambda x: .1 * np.sin(x * 4.6) * np.clip(x * 1.6, 0, 1)
    xs, zs = np.linspace(0, 1.25, 40), np.linspace(.71, 1.53, 24)
    verts = [(x, float(onda(x)), z - .05 * x) for x in xs for z in zs]
    ob = objeto(verts, [(i * 24 + j, (i + 1) * 24 + j, (i + 1) * 24 + j + 1, i * 24 + j + 1) for i in range(39) for j in range(23)])
    s = ob.modifiers.new("s", "SOLIDIFY")
    s.thickness, s.offset = .05, 0
    s = ob.modifiers.new("b", "BEVEL")
    s.width, s.segments = .02, 3
    p += pronto(ob, CORAL)
    return p + mover(pata("FFF3DC", 1.35), (.64, float(onda(.64)) - .035, 1.07), (0, 2, -14))


def _terra(em, r):
    """Mar, continentes em relevo e nuvens, com o contorno de ar em volta."""
    ex, y, ez = em
    clarao((ex, y + r, ez), r * 1.75, "5FA8FF", .75)
    p = esfera(em, r, material("2F86EE", .35, brilho=.12), 128)

    def no_globo(a, b, sobe=0.):
        a, b = math.radians(a), math.radians(b)
        return Vector((math.sin(a) * math.cos(b), -math.cos(a) * math.cos(b), math.sin(b))) * r * (1 + sobe) + Vector(em)
    for terras in (((-48, 44, .3), (-34, 34, .3), (-22, 44, .22), (-26, 20, .16), (-18, 12, .12)), ((-14, -4, .22), (-6, -18, .24), (-8, -32, .16), (-10, -44, .1)),
                   ((22, 34, .24), (36, 40, .26), (50, 30, .24), (40, 22, .2)), ((26, 2, .22), (34, -12, .24), (32, -28, .15)), ((-62, -28, .2), (-52, -36, .14)), ((58, -38, .14), (66, -30, .12))):
        bolas = [q for a, b, t in terras for q in esfera(no_globo(a, b, -.055), r * t, FOLHA, 24)]
        p += fundir(bolas, material("55C76B", .55, brilho=.08), grao=r * .032, suave=5)
    for a, b, t in ((-44, 8, .2), (-56, 2, .15), (4, 52, .17), (16, 57, .14), (10, 16, .15), (20, 12, .12), (52, 4, .15), (-20, -56, .17), (48, -52, .13), (-34, -14, .1)):
        q = no_globo(a, b, .035)
        nuvem = esfera((0, 0, 0), (r * t, r * t * .5, r * .045), material("FFFFFF", .7, brilho=.18), 32)
        for n in nuvem:
            n.matrix_basis = pousar(q, q - Vector(em), 0)
        p += nuvem
    return sem_sombra(p)


def lua():
    olho = Olho(2.5)
    olhar(olho)
    sol((-1.0, -.9, .95), 3.0, (1, .97, .92), 8)
    sol((1.1, -.7, .4), .5, (.55, .72, 1), 50)
    sol((.3, 1, .6), .7, (.7, .78, 1), 30, sombra=False)
    ambiente("93A4E8", .44)
    ceu((.03, "070B2C"), (.28, "0F1A50"), (.45, "1F3485"), (.57, "4460BE"))
    s = random.Random(21)
    claros = [olho.em(s.random(), s.uniform(.02, .52), 120) for _ in range(120)]
    for raio, um in ((.1, 0), (.15, 1), (.22, 2)):
        sem_sombra(semear(esfera((0, 0, 0), raio, aceso(("CFCBFF", "FFF6DC", "FFFFFF")[um], 1), 12), [Matrix.Translation(Vector(q)) for q in claros[um::3 + um * 2]]))
    for u, v, tam in ((.1, .12, 2.6), (.9, .17, 3.0), (.76, .43, 2.4), (.3, .2, 2.0), (.68, .13, 1.8)):
        mover(inflar(contorno_estrela(4, .3, .1, .05), .06, aceso("FFF3C4")), olho.em(u, v, 118), escala=tam)
    _terra(olho.em(.53, .315, 60), 5.7)

    longe = [morro(olho, u, v, y, r, cor) for u, v, y, r, cor in ((.16, .5, 40, (13, 8, 8), "6E80BC"), (.9, .485, 38, (13, 8, 8), "667AB8"), (.52, .55, 30, (13, 8, 6), "8595CB"))]
    for u, v, tam in ((.3, .575, .16), (.64, .58, .2), (.82, .52, .13)):
        x, y, z = olho.no_morro(u, v, longe)
        e = tam * (1 + y / 12)
        sem_sombra(mover(tubo([(math.cos(a), 0, math.sin(a) * .34) for a in np.linspace(0, 2 * pi, 40)[:-1]], .16, "94A3D6", fechado=True), (x, y, z), escala=e) + mover(esfera((0, .1, 0), (.95, .1, .3), "6072AE"), (x, y, z), escala=e))

    crateras = [(*olho.chao(u, v)[:2], r) for u, v, r in ((.3, .668, .42), (.7, .665, .5), (.94, .755, .62), (.06, .80, .55), (.83, .9, .5), (.2, .93, .42), (.5, .655, .25), (.62, .705, .16), (.24, .735, .15), (.98, .665, .3))]

    def relevo(x, y):
        z = .05 * np.sin(x * .8 + 1) * np.cos(y * .7) - .02 * np.clip(y - 1, 0, 9) ** 2
        for cx, cy, r in crateras:
            d = np.hypot(x - cx, y - cy) / r
            z = z - .34 * r * np.clip(1 - d ** 3, 0, 1) + .2 * r * np.exp(-((d - 1.05) / .3) ** 2)
        return z
    terreno(relevo, (-7, 7), (-9, 8), manchado("BFC6E2", "A9B1D5", 1.5, .8), (420, 480))
    em = lambda u, v, sobe=0: (lambda x, y, _: (x, y, float(relevo(x, y)) + sobe))(*olho.chao(u, v))

    mover(_foguete(), em(.145, .69, -.03), (0, 0, 12), 1.06)
    mover(_bandeira(), em(.735, .685), (0, 0, 6), 1.02)
    for u, v, r in ((.9, .69, .17), (.95, .7, .11), (.03, .715, .13), (.335, .655, .09), (.98, .83, .16), (.12, .875, .12)):
        q = em(u, v)
        mover(copa([(0, 0, 0, 1), (.7, .1, -.2, .7), (-.6, .2, -.25, .6)], "9BA5CF"), q, (0, 0, u * 400), r)
    # Pegadas dele, do foguete até onde está sentado.
    for i, (u, v) in enumerate(((.262, .708), (.315, .728), (.272, .757), (.33, .782), (.29, .818), (.355, .848))):
        x, y, z = em(u, v, .006)
        achatada = mover(pata("7C86B8", .95), giro=(-90, 0, (-10, 14)[i % 2] + 170))
        mover(achatada, (x, y, z), escala=(1, 1, .25))
