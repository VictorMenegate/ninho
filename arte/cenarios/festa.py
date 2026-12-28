"""Parque de diversões: luzinhas e lona listrada."""
from natureza import *
from palco import Olho, ambiente, lampada, olhar, sol


def gomos(perfil, n, cores, bojo=0.):
    """Torneia o perfil [(raio, z)] em `n` gomos de lona, com as cores em rodízio. `bojo` estufa ou murcha o meio de cada um."""
    p, k = [], len(perfil)
    for c, cor in enumerate(cores):
        verts, faces = [], []
        for g in range(c, n, len(cores)):
            base = len(verts)
            for i in range(9):
                a, f = (g + i / 8) / n * 2 * pi, 1 + bojo * math.sin(i / 8 * pi)
                verts += [(r * f * math.sin(a), -r * f * math.cos(a), z) for r, z in perfil]
            faces += [(base + i * k + j, base + (i + 1) * k + j, base + (i + 1) * k + j + 1, base + i * k + j + 1) for i in range(8) for j in range(k - 1)]
        p += pronto(objeto(verts, faces), cor)
    return p


def luzinhas(pontos, raio, cores=("FFF0B8",), halos=0., forca=.45):
    """Lâmpadas acesas. Com `halos`, cada uma ganha um clarão desse tamanho."""
    p = []
    for i, cor in enumerate(cores):
        p += semear(esfera((0, 0, 0), raio, material(cor, .4, brilho=.8), 16), [Matrix.Translation(Vector(q)) for q in pontos[i::len(cores)]])
    for i, q in enumerate(pontos if halos else ()):
        clarao((q[0], q[1] + raio, q[2]), halos, cores[i % len(cores)], forca)
    return sem_sombra(p)


def varal(a, b, cai, n=40):
    """Fio que pende `cai` no meio entre dois pontos."""
    a, b, t = np.array(a, float), np.array(b, float), np.linspace(0, 1, n)[:, None]
    return a + (b - a) * t - np.array((0, 0, 1)) * cai * 4 * t * (1 - t)


def _babado(larg, alto, cor):
    """Meia-lua de lona, pendurada pela borda de cima."""
    return placa(np.array([(larg / 2 * math.cos(a), alto * math.sin(a)) for a in np.linspace(pi, 2 * pi, 18)]), .05, .02, cor)


def _tenda(cores):
    """Lona de circo: 2,6 de largura e 2,5 de altura até a bandeirola."""
    teto = curva([(1.28, .98), (.95, 1.16), (.5, 1.52), (.07, 2.08)], 8)
    p = gomos([(1.12, 0), (1.12, 1.0)], 16, cores, .012) + gomos(teto, 16, cores, -.03)
    for g in range(16):
        a = (g + .5) / 16 * 2 * pi
        p += mover(_babado(.51, .22, cores[g % 2]), (1.265 * math.sin(a), -1.265 * math.cos(a), 1.0), (0, 0, math.degrees(a)))
    p += tubo([(1.29 * math.cos(t), 1.29 * math.sin(t), 1.01) for t in np.linspace(0, 2 * pi, 60)[:-1]], .045, dourado(), fechado=True)
    arco = lambda l, h: np.array([(-l, 0), (l, 0)] + [(l * math.cos(q), h + l * math.sin(q)) for q in np.linspace(0, pi, 20)])
    p += mover(placa(arco(.4, .42), .1, .03, aceso("FFD479", 1)), (0, -1.1, 0))
    for lado in (-1, 1):
        cortina = arredondar([(lado * .1, .8), (lado * .46, .8), (lado * .5, 0), (lado * .36, 0), (lado * .3, .42)], .08)
        p += mover(inflar(cortina, .05, cores[0], borda=.6), (0, -1.17, 0))
    p += tubo([(0, 0, 2.0), (0, 0, 2.5)], .028, "FFF3DC") + esfera((0, 0, 2.52), .05, dourado())
    p += mover(placa(arredondar([(0, 0), (.42, .13), (0, .26)], .04), .04, .015, dourado()), (.02, 0, 2.2))
    return p + luzinhas([(1.33 * math.sin(a), -1.33 * math.cos(a), 1.02) for a in np.linspace(-1.35, 1.35, 13)], .042)


def _roda():
    """Roda-gigante de raio 1, com o eixo no zero."""
    creme, p = "FFEEDB", []
    volta = lambda r, y: [(r * math.cos(t), y, r * math.sin(t)) for t in np.linspace(0, 2 * pi, 90)[:-1]]
    for y in (-.1, .1):
        p += tubo(volta(1, y), .026, "FF7FA6", fechado=True) + tubo(volta(.66, y), .015, creme, fechado=True)
        for lado in (-1, 1):
            p += tubo([(0, y * 1.7, 0), (lado * .8, y * 2.9, -2.4)], .042, "C9B2FF")
    n = 12
    for i in range(n):
        a = (i + .5) / n * 2 * pi
        c, s = math.cos(a), math.sin(a)
        for y in (-.1, .1):
            p += tubo([(.08 * c, y, .08 * s), (c, y, s)], .012, creme)
        p += tubo([(c, -.12, s), (c, .12, s)], .022, dourado())
        cor = (CORAL, dourado(), "4C9DFF", "5FD08A", ROSA, "9A6BFF")[i % 6]
        cabine = girar(arredondar([(0, -.27), (.09, -.27), (.13, -.13), (.11, -.13), (0, -.15)], .04, fechado=False), cor, voltas=40)
        cabine += girar(arredondar([(0, -.05), (.15, -.045), (.13, -.01), (0, .04)], .03, fechado=False), cor, voltas=40)
        for x in (-.09, .09):
            cabine += tubo([(x, 0, -.15), (x, 0, -.03)], .012, creme)
        p += mover(cabine, (c, 0, s), escala=1.12)
    p += esfera((0, 0, 0), (.13, .2, .13), dourado())
    return p + mover(inflar(contorno_estrela(5, .1, .048, .02), .03, "FFF6DC"), (0, -.21, 0))


def _pipoca(em, raio, n, semente):
    """Monte de pipoca: bolinhas grudadas, claras e amanteigadas."""
    s, p = random.Random(semente), esfera(em, (raio, raio * .8, raio * .55), "FFE9B0")
    lugares = []
    for _ in range(n):
        d = Vector((s.gauss(0, 1), s.gauss(-.2, 1), abs(s.gauss(.1, 1)))).normalized()
        lugares.append(pousar((em[0] + d.x * raio, em[1] + d.y * raio * .8, em[2] + d.z * raio * .55), d, s.uniform(0, 360), s.uniform(.8, 1.3)))
    for i, cor in enumerate(("FFF8E2", "FFE8A6")):
        grao = esfera((0, 0, 0), .05, cor, 12) + esfera((.045, .01, .015), .04, cor, 12) + esfera((-.03, .035, .02), .038, cor, 12)
        p += semear(grao, lugares[i::2])
    return p


def _carrinho():
    """Carrinho de pipoca: 1,2 de largura e 1,9 de altura."""
    creme = "FFF3DC"
    p = caixa((0, 0, .66), (1.1, .66, .5), .07, "E9463F") + caixa((0, 0, .94), (1.2, .74, .08), .035, dourado())
    p += mover(placa(retangulo(.62, .3, .1), .06, .025, creme), (0, -.34, .66))
    p += mover(inflar(contorno_estrela(5, .11, .05, .02), .03, dourado()), (0, -.38, .66))
    for x in (-.36, .36):
        roda = tubo([(.25 * math.cos(t), 0, .25 * math.sin(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]], .042, dourado(), fechado=True) + esfera((0, 0, 0), .065, "E9463F")
        for i in range(6):
            roda += tubo([(0, 0, 0), (.24 * math.cos(i * pi / 3), 0, .24 * math.sin(i * pi / 3))], .018, creme)
        p += mover(roda, (x, -.4, .28))
        for y in (-.28, .28):
            p += tubo([(x * 1.36, y, .96), (x * 1.36, y, 1.56)], .032, creme)
    p += _pipoca((0, 0, .99), .44, 150, 5)
    for i in range(7):
        x = (i - 3) * .19
        cor = ("E9463F", creme)[i % 2]
        p += caixa((x, 0, 1.62), (.192, .92, .09), .03, cor) + mover(_babado(.19, .17, cor), (x, -.45, 1.63))
    p += tubo(curva([(-.55, .1, .8), (-.82, .1, .86), (-.86, .1, .98)]), .035, dourado())
    return p + luzinhas([((i - 2.5) * .19, -.49, 1.6) for i in range(6)], .032)


def _baldinho():
    p = gomos([(.17, 0), (.24, .42)], 14, ("E9463F", "FFF3DC")) + tubo([(.24 * math.cos(t), .24 * math.sin(t), .42) for t in np.linspace(0, 2 * pi, 30)[:-1]], .02, "FFF3DC", fechado=True)
    return p + _pipoca((0, 0, .42), .22, 46, 9)


def _baloes(em, preso):
    p = []
    for x, y, z, cor in ((0, 0, 0, CORAL), (-.34, .1, -.3, "4C9DFF"), (.33, .1, -.22, "FFC94F"), (-.12, .15, .42, "5FD08A"), (.3, .2, .34, ROSA)):
        q = (em[0] + x, em[1] + y, em[2] + z)
        p += esfera(q, (.24, .24, .29), material(cor, .25)) + esfera((q[0], q[1], q[2] - .3), (.035, .035, .03), cor, 16)
        p += tubo(curva([(q[0], q[1], q[2] - .31), ((q[0] + preso[0]) / 2 + x * .15, preso[1], (q[2] + preso[2]) / 2 - .1), preso], 10), .008, "FFF3DC", pontas=False)
    return p


def parque():
    olho = Olho(2.3)
    olhar(olho)
    sol((-1.0, -1.0, .75), 2.4, (1, .78, .66), 18)
    sol((1.1, -.8, .5), .7, (.72, .66, 1), 50)
    sol((-.2, 1, .5), 1.0, (1, .55, .5), 30, sombra=False)
    ambiente("A892F0", .62)
    ceu((.03, "4B2E95"), (.2, "8142AE"), (.34, "DB5F9C"), (.45, "FF9A74"), (.54, "FFC27C"))
    nuvem(olho.em(.15, .3, 40), 2.4, "F7899F", semente=5)
    nuvem(olho.em(.9, .345, 42), 2.1, "F98E93", semente=9)
    s = random.Random(8)
    luzinhas([olho.em(s.random(), s.uniform(.02, .2), 100) for _ in range(26)], .13, ("FFF1D6", "E7CFFF"))

    morros = [morro(olho, .14, .455, 40, (17, 8, 9), "A3539F"), morro(olho, .9, .45, 38, (17, 8, 9), "93499C"), morro(olho, .5, .525, 30, (17, 8, 7), "5F3F9C")]
    for u, v, tam, cor in ((.29, .53, .34, "4F3590"), (.7, .53, .4, "553995"), (.4, .55, .27, "4A328A"), (.61, .548, .29, "4F3590"), (.98, .52, .46, "4A328A"), (.8, .478, .3, "7B4398"), (.24, .478, .26, "84479B")):
        plantar(olho, morros, u, v, tam, copa([(0, 0, .7, .75), (-.6, 0, .4, .55), (.62, 0, .45, .58), (.1, 0, 1.25, .5)], cor))
    eixo = olho.em(.5, .335, 20)
    clarao((eixo[0], 23, eixo[2]), 7, "FFC9A0", .5)
    mover(_roda(), eixo, (0, 0, 16), 3.55)
    giro = lambda a, r: (eixo[0] + 3.55 * r * math.cos(a) * math.cos(math.radians(16)), 19.4 + r * math.cos(a), eixo[2] + 3.55 * r * math.sin(a))
    luzinhas([giro(i / 36 * 2 * pi, 1) for i in range(36)], .085, ("FFF3C2", "FFD0E0"), .34, .5)

    terreno(lambda x, y: x * 0 - .02 * np.clip(y - 1, 0, 9) ** 2, (-9, 9), (-9, 8), manchado("7B61C6", "6A50B6", 1.8), (60, 60))
    mover(_tenda(("EE5A5A", "FFF0DC")), olho.chao(.1, .645), (0, 0, 8), 1.12)
    x, y, _ = olho.chao(.1, .645)
    lampada((x + .15, y - 1.9, .6), 24, "FFC879", .3)
    x, y, _ = olho.chao(.865, .688)
    mover(_carrinho(), (x, y, 0), (0, 0, -14), 1.02)
    lampada((x - .1, y - .7, 1.35), 12, "FFD58A", .2)
    _baloes((x + .1, y + .75, 2.85), (x + .4, y + .3, 1.0))
    mover(_baldinho(), olho.chao(.715, .688), escala=.8)

    # O picadeiro: é onde ele senta, e a estrela da noite é ele.
    x, y, _ = olho.chao(.5, .75)
    mover(girar(arredondar([(0, 0), (1.74, 0), (1.74, .13), (0, .13)], .05, fechado=False), "5A40AC") + girar(arredondar([(0, .1), (1.58, .1), (1.58, .16), (0, .16)], .03, fechado=False), "9479E2"), (x, y, 0))
    luzinhas([(x + 1.78 * math.cos(a), y + 1.78 * math.sin(a), .085) for a in np.linspace(0, 2 * pi, 45)[:-1]], .04, ("FFF0B8", "FFC3DA"))
    for j, cor in enumerate((MEL, "FF8DB4", "7FD8FF", "FFF3DC")):
        lugares = []
        while len(lugares) < 20:
            u, v = s.random(), s.uniform(.66, .97)
            q = olho.chao(u, v, .02)
            if math.hypot(q[0] - x, q[1] - y) > 1.95 and abs(u - .5) > .2:
                lugares.append(pousar(q, (s.uniform(-.4, .4), s.uniform(-.6, 0), 1), s.uniform(0, 360), s.uniform(.8, 1.3)))
        semear(caixa((0, 0, 0), (.09, .055, .014), .006, cor) if j % 2 else esfera((0, 0, 0), (.042, .042, .01), cor, 16), lugares)
