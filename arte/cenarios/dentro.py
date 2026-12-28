"""A sala e o quarto de noite."""
from natureza import *
from festa import luzinhas, varal
from palco import Olho, ambiente, lampada, olhar, sol


def _janela(em, larg=1.3, alto=1.75, vidro=((.2, "8FD6FF"), (.36, "FFF3C4"))):
    def arco(borda):
        a, t = larg / 2 - borda, np.linspace(0, pi, 24)
        base = [(-a, borda), (a, borda)]
        return np.array(base + [(a * math.cos(q), alto - larg / 2 + a * math.sin(q)) for q in t])

    p = placa([arco(0), arco(.15)], .24, .06, BRANCO)
    p += mover(placa(arco(.1), .04, .01, degrade(*vidro)), (0, .06, 0))
    p += caixa((0, -.02, alto / 2), (.07, .1, alto - .2), .03, BRANCO) + caixa((0, -.02, .86), (larg - .2, .1, .07), .03, BRANCO)
    return mover(p + caixa((0, -.12, -.03), (larg + .3, .42, .13), .05, BRANCO), em)


def _vasinho(em):
    vaso = girar(arredondar([(0, 0), (.13, 0), (.17, .24), (.1, .24), (0, .2)], .03, fechado=False), CORAL)
    vaso += copa([(0, 0, .36, .16), (-.12, 0, .3, .11), (.12, 0, .3, .12)], FOLHA)
    for x, z in ((-.12, .42), (.04, .52), (.15, .4)):
        vaso += esfera((x, -.12, z), .045, ROSA)
    return mover(vaso, em)


def _planta():
    p = girar(arredondar([(0, 0), (.36, 0), (.48, .72), (.38, .72), (.36, .6), (0, .6)], .07, fechado=False), ROXO)
    p += girar(arredondar([(.4, .6), (.53, .6), (.55, .78), (.42, .78)], .05), ROXO)
    p += esfera((0, 0, .62), (.38, .38, .06), TERRA)
    for i, (graus, comprida, gira) in enumerate(((-48, 1.05, 10), (46, 1.1, -12), (-22, 1.5, 0), (20, 1.42, 6), (0, 1.75, 0), (-70, .7, 0), (68, .75, 0))):
        folha = arredondar([(0, 0), (.27, .4), (.2, .85), (0, 1.1), (-.2, .85), (-.27, .4)], .3)
        f = mover(inflar(folha, .045, "3DAE67" if i % 2 else "2F9A5C", borda=.6), escala=comprida * .92)
        f += mover(tubo([(0, 0, -.35), (0, -.03, .9)], np.linspace(.03, .016, 2), "57C47E"), escala=comprida * .92)
        p += mover(f, (0, -.12 * (i % 3), .82), (-8 + 6 * (i % 3), graus, gira))
    return p


def _caminha():
    p = tubo([(1.05 * math.cos(t), .72 * math.sin(t), .3) for t in np.linspace(0, 2 * pi, 60)[:-1]], .3, "5B6FE8", fechado=True)
    p += esfera((0, 0, .2), (.95, .64, .2), CREME)
    p += mover(osso(BRANCO, .34, .07, .1), (.25, -1.0, .32), (10, 0, 0))
    almofada = inflar(retangulo(.8, .55, .2), .17, CORAL)
    return p + mover(almofada, (-.1, .25, .62), (-24, 8, 0))


def _tapete(em, raio):
    p, z = [], 0
    for r, cor in ((1, CREME), (.86, "F2766B"), (.66, CREME), (.54, "F2766B")):
        z += .02
        p += girar(arredondar([(0, z), (raio * r, z), (raio * r, z + .06), (0, z + .06)], .03, fechado=False), cor)
    for i in range(44):
        a = i / 44 * 2 * pi
        p += esfera((raio * 1.02 * math.cos(a), raio * 1.02 * math.sin(a), .05), .075, CREME)
    return mover(p, em)


def sala():
    olho = Olho(3.6)
    olhar(olho)
    parede = placa(np.array([(-6, -.5), (6, -.5), (6, 12), (-6, 12)]), .1, .01, material("8FA6F2", .7))
    p = mover(parede, (0, .12, 0))
    for i in range(-6, 7):
        p += caixa((i * .56, .02, .85), (.53, .12, 1.7), .045, "C9D5FF")
    p += caixa((0, -.05, 1.78), (12, .26, .16), .06, BRANCO) + caixa((0, -.05, .14), (12, .22, .3), .06, BRANCO)
    tons = ["C27B48", "CC8650", "B97243", "C67F4B"]
    for i in range(-9, 10):
        p += caixa((i * .62, -4, -.1), (.6, 9, .2), .035, material(tons[i * 7 % 4], .5))

    # O vão das tábuas vê isto, e não a luz do ambiente.
    p += caixa((0, -4, -.3), (14, 10, .1), .01, "6E4026")
    janela = olho.em(.5, .32)
    clarao((janela[0], .04, janela[2]), 2.1, "FFEFC2", .5)
    x, _, z = olho.em(.5, .395)
    p += _janela((x, 0, z)) + _vasinho((x + .36, -.16, z + .03))
    x, y, _ = olho.chao(.5, .748)
    p += _tapete((x, y, 0), 1.72)
    p += mover(_caminha(), olho.chao(.13, .668), (0, 0, 8))
    p += mover(_planta(), olho.chao(.9, .662), escala=1.02)

    bola = esfera((0, 0, 0), .24, MEL) + tubo([(.243 * math.cos(t), .243 * math.sin(t), 0) for t in np.linspace(0, 2 * pi, 40)[:-1]], .03, CORAL, fechado=True)
    x, y, _ = olho.chao(.915, .745)
    p += mover(bola, (x, y, .24), (25, 35, 0))

    sol((-.75, -1.0, 1.1), 2.25, (1, .94, .84), 22)
    sol((1.2, -.9, .3), .35, (.9, .92, 1), 60)
    ambiente("FFF0EA", .62)
    lampada(olho.em(.5, .3, -1.2), 14, "FFE2A0", .6)


LOMBADAS = "E8705F", "FFC94F", "5FB7A8", "7C8FE8", "F6EBDD", "C65A7C", "4F86C9", "F2A15A"


def _livros(x0, x1, z, semente):
    s, p, x = random.Random(semente), [], x0
    while True:
        larg, alto, cor = s.uniform(.09, .16), s.uniform(.42, .62), s.choice(LOMBADAS)
        if x + larg > x1:
            return p
        livro = caixa((0, 0, alto / 2), (larg - .012, .34, alto), .02, cor)
        livro += caixa((0, -.165, alto * s.choice((.25, .72))), (larg - .02, .03, .05), .01, "FFF1DC" if cor != "F6EBDD" else "C65A7C")
        p += mover(livro, (x + larg / 2, 0, z), (0, s.choice((0, 0, 0, 4)), 0))
        x += larg


def _estante():
    """1,6 de largura e 3,3 de altura, com a frente em y = 0."""
    madeira, p = "E9CDB4", []
    for x in (-.8, .8):
        p += caixa((x, .24, 1.66), (.1, .5, 3.32), .035, madeira)
    for z in (.14, .92, 1.72, 2.52, 3.32):
        p += caixa((0, .24, z), (1.62, .5, .09), .035, madeira)
    p += caixa((0, .47, 1.66), (1.6, .04, 3.3), .015, "B98F86")
    p += mover(_livros(-.72, .18, .19, 1) + _livros(-.72, .12, .97, 5) + _livros(-.72, .06, 1.77, 9) + _livros(.02, .72, 2.57, 14), (0, .2, 0))
    # Uma nuvem acesa, uma caixa, um vaso e a jiboia que cai do alto.
    luz = material("FFE7A8", .6, brilho=.9)
    p += mover(fundir(esfera((0, 0, .16), (.2, .14, .17), luz) + esfera((-.18, 0, .1), (.13, .11, .11), luz) + esfera((.19, 0, .11), (.14, .11, .12), luz), luz, grao=.025), (.42, .1, .97))
    p += caixa((.46, .16, .37), (.46, .32, .34), .06, "5FB7A8") + caixa((.46, .13, .56), (.5, .36, .07), .03, "4A9C90")
    vaso = girar(arredondar([(0, 0), (.13, 0), (.17, .24), (.11, .24), (0, .2)], .03, fechado=False), CORAL)
    p += mover(vaso + copa([(0, 0, .36, .17), (-.13, 0, .3, .12), (.13, 0, .31, .13), (0, 0, .5, .11)], "4FB56C"), (.42, .12, 1.77))
    p += mover(girar(arredondar([(0, 0), (.17, 0), (.23, .3), (.16, .3), (0, .25)], .04, fechado=False), "F6EBDD"), (-.38, .16, 2.57))
    s = random.Random(3)
    for k, (dx, comp) in enumerate(((-.3, .95), (-.12, 1.3), (.1, .8), (.26, .5))):
        linha = curva([(-.38 + dx * .3, .1, 2.84), (-.38 + dx * .8, -.08, 2.92), (-.38 + dx * 1.1, -.14, 2.75), (-.38 + dx * 1.25, -.13, 2.85 - comp)], 10)
        p += tubo(linha, .014, "3C9A5B")
        for j in range(3, len(linha), 4):
            folha = esfera((0, 0, -.075), (.07, .022, .095), ("4FB56C", "62C67C")[(j + k) % 2], 20)
            p += mover(folha, linha[j], (s.uniform(-20, 10), s.uniform(-38, 38), 0), s.uniform(.85, 1.15))
    return p


def _cama():
    """Encostada na parede, com o pé virado para cá: 1,8 por 2,4."""
    n = 40
    cabeceira = np.array([(-.95, 0), (.95, 0), (.95, 1.2)] + [(.95 * math.cos(a), 1.2 + .42 * math.sin(a)) for a in np.linspace(.12, pi - .12, n)] + [(-.95, 1.2)])
    p = mover(placa(cabeceira, .2, .08, "E8705F"), (0, -.12, 0))
    p += caixa((0, -1.3, .24), (1.84, 2.3, .36), .1, "E9CDB4") + caixa((0, -1.28, .55), (1.74, 2.2, .34), .14, "FFF6EC")
    p += caixa((0, -1.72, .6), (1.9, 1.46, .44), .17, "6CC2B4") + caixa((0, -.98, .76), (1.88, .34, .2), .09, "FFF3E2")
    for y in (-1.5, -1.95):
        p += caixa((0, y, .6), (1.92, .13, .455), .06, "FFF3E2")
    for x, cor, gira in ((-.44, "FFF6EC", 5), (.44, "FFF6EC", -4)):
        p += mover(inflar(retangulo(.82, .56, .2), .17, cor), (x, -.44, .98), (-32, gira, 0))
    return p + mover(inflar(_coracao(.3), .13, "F28BA8"), (-.12, -.74, .98), (-26, -8, 0))


def _coracao(tam):
    t = np.linspace(0, 2 * pi, 61)[:-1]
    return np.stack([16 * np.sin(t) ** 3, 13 * np.cos(t) - 5 * np.cos(2 * t) - 2 * np.cos(3 * t) - np.cos(4 * t)], 1) / 16 * tam


def _cortina(larg, alto, lado, cor):
    """Pregas presas a um terço da altura, puxadas para fora."""
    xs, zs = np.linspace(0, 1, 90), np.linspace(0, 1, 40)
    verts = []
    for x in xs:
        for z in zs:
            aperto = 1 - .5 * math.exp(-((z - .3) / .2) ** 2)
            verts.append((lado * (larg / 2 - (1 - x) * larg * aperto), -.06 * math.sin(x * 34) * (.6 + .4 * aperto), z * alto))
    ob = objeto(verts, [(i * 40 + j, (i + 1) * 40 + j, (i + 1) * 40 + j + 1, i * 40 + j + 1) for i in range(89) for j in range(39)])
    ob.modifiers.new("s", "SOLIDIFY").thickness = .035
    p = pronto(ob, cor)
    return p + tubo([(lado * larg * a, -.1, alto * .3 + b) for a, b in ((.02, .02), (.25, -.03), (.5, .04))], .035, "FFF1DC")


def _chuva(em, larg, alto, s):
    """O que se vê pelo vidro: morro, luzes longe, riscos de chuva e gotas escorrendo."""
    x0, y0, z0 = em
    dentro = lambda x, z, b: abs(x) < larg / 2 - b and (z < alto - larg / 2 or math.hypot(x, z - alto + larg / 2) < larg / 2 - b)
    pontos = [(x, z) for x, z in ((s.uniform(-larg / 2, larg / 2), s.uniform(.18, alto)) for _ in range(900)) if dentro(x, z, .2)]
    beira = [(x, .42 + .1 * math.sin(x * 4 + 1) + .05 * math.sin(x * 9)) for x in np.linspace(larg / 2 - .12, -larg / 2 + .12, 30)]
    p = mover(placa(np.array([(-larg / 2 + .12, .12), (larg / 2 - .12, .12)] + beira), .01, .003, aceso("22386F", 1)), (0, .03, 0))
    casas = [(x, .2 + abs(z) * .1) for x, z in pontos[:11]]
    p += semear(esfera((0, 0, 0), (.034, .006, .034), aceso("FFD98A", 1), 16), [Matrix.Translation((x, .022, z)) for x, z in casas])
    p += semear(tubo([(-.028, 0, -.1), (.028, 0, .1)], .0055, aceso("7FA3DE", .75), pontas=False), [Matrix.Translation((x, .018, z)) for x, z in pontos[11:75] if dentro(x, z + .1, .2)])
    gota = esfera((0, 0, 0), (.017, .008, .024), material("CFEAFF", .1, brilho=.3), 14)
    p += semear(gota, [Matrix.LocRotScale(Vector((x, .012, z)), None, Vector((e, 1, e))) for (x, z), e in zip(pontos[75:135], np.linspace(.6, 1.7, 60))])
    return mover(p, (x0, y0, z0))


def quarto():
    olho = Olho(3.6)
    olhar(olho)
    s = random.Random(6)
    mover(placa(np.array([(-6, -.5), (6, -.5), (6, 12), (-6, 12)]), .1, .01, material("2F5C7A", .75)), (0, .12, 0))
    for i in range(-10, 11):
        caixa((i * .56, .055, 5.5), (.05, .04, 12), .015, "37678A")
    caixa((0, -.05, .16), (12, .2, .34), .06, "E9CDB4")
    tons = ["7D4C5E", "874F62", "744658", "81495F"]
    for i in range(-9, 10):
        caixa((i * .62, -4, -.1), (.6, 9, .2), .035, material(tons[i * 7 % 4], .5))
    caixa((0, -4, -.3), (14, 10, .1), .01, "3D2338")

    larg, alto = 1.72, 2.2
    x, _, z = olho.em(.5, .402)
    clarao((x, .03, z + 1.1), 2.0, "7FB0FF", .35)
    _janela((x, 0, z), larg, alto, ((.2, "16245A"), (.33, "2E4B8F"), (.4, "4F70B5")))
    _chuva((x, 0, z), larg, alto, s)
    _vasinho((x + .5, -.17, z + .03))
    caneca = girar(arredondar([(0, 0), (.1, 0), (.11, .22), (.085, .22), (.08, .05), (0, .05)], .02, fechado=False), "F6EBDD", voltas=48)
    caneca += tubo([(.1 + .07 * math.sin(a), 0, .11 + .07 * math.cos(a)) for a in np.linspace(.2, pi - .2, 14)], .018, "F6EBDD") + esfera((0, 0, .17), (.085, .085, .012), "7A4A3A", 24)
    mover(caneca, (x - .52, -.17, z + .03))
    for lado in (-1, 1):
        mover(_cortina(.62, alto + .46, lado, "EE7F74"), (x + lado * 1.06, -.16, z - .22))
    tubo([(x - 1.5, -.2, z + alto + .27), (x + 1.5, -.2, z + alto + .27)], .045, "FFF1DC")
    fio = [olho.em(-.06, .15, -.12), olho.em(.2, .135, -.12), olho.em(.5, .12, -.12), olho.em(.8, .135, -.12), olho.em(1.06, .15, -.12)]
    luzes = []
    for a, b in zip(fio, fio[1:]):
        pontos = varal(a, b, .34, 40)
        tubo(pontos, .013, "1F3F57")
        luzes += [tuple(q - np.array((0, 0, .06))) for q in pontos[3::6]]
    luzinhas(luzes, .05, ("FFE9A8",), .24, .6)

    mover(_estante(), (olho.em(.085, 0)[0], -.62, 0), (0, 0, 5))
    mover(_cama(), (olho.em(.955, 0)[0], -.02, 0), (0, 0, -3))
    q = olho.em(.875, .425, -.05)
    clarao((q[0], .0, q[2]), 1.0, "FF7FA8", .55)
    sem_sombra(tubo([(q[0] + a, q[1], q[2] + b) for a, b in _coracao(.3)], .035, aceso("FFB3CB", 1.05), fechado=True))

    x, y, _ = olho.chao(.5, .748)
    voltas = ("FFF1DC", "4F7FD0", "4F7FD0", "A9C8F7", "4F7FD0", "4F7FD0", "4F7FD0", "A9C8F7", "FFF1DC", "4F7FD0", "4F7FD0", "A9C8F7", "4F7FD0")
    mover(girar([(0, .02), (1.7, .02), (1.7, .05), (0, .05)], "4F7FD0"), (x, y, 0))
    for i, cor in enumerate(voltas):
        r = 1.72 - i * .135
        ponto = [((r + .012 * math.sin(k * pi)) * math.cos(a), (r + .012 * math.sin(k * pi)) * math.sin(a), .05 + .012 * (k % 2)) for k, a in enumerate(np.linspace(0, 2 * pi, 2 * round(r * 26) + 1)[:-1])]
        mover(tubo(ponto, .07, cor, fechado=True), (x, y, 0), escala=(1, 1, .9))

    mover(inflar(contorno_estrela(5, .42, .24, .12), .16, "F28BA8"), olho.chao(.215, .69, .34), (-24, -10, 12))
    mover(inflar(retangulo(.66, .62, .22), .19, "5FB7A8"), olho.chao(.115, .70, .3), (-30, 14, -10))
    sol((-.75, -1.0, 1.1), 1.7, (1, .88, .74), 24)
    sol((1.2, -.9, .4), .4, (.66, .74, 1), 60)
    ambiente("C6BDEC", .52)
    lampada(olho.em(.17, .53, -1.5), 18, "FFD08A", .4)
    lampada(olho.em(.5, .17, -1.0), 16, "FFD9A0", .8)
