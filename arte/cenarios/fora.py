"""Quintal, praia, neve e a noite de estrelas."""
from natureza import *
from palco import Olho, ambiente, lampada, luz_do_dia, olhar, sol


def _na_grama(olho, pontos, faz, z=lambda x, y: 0):
    p = []
    for i, (u, v) in enumerate(pontos):
        x, y, _ = olho.chao(u, v)
        p += mover(faz(i), (x, y, z(x, y)))
    return p


def _casa_do_filhote():
    p = placa(arredondar([(-.85, 0), (.85, 0), (.85, 1.1), (0, 1.8), (-.85, 1.1)], .08), 1.3, .07, "4C7DFF")
    for lado in (-1, 1):
        for i in range(3):
            p += mover(caixa((0, 0, 0), (.46, 1.62, .15), .065, CORAL), (lado * (.2 + i * .36), 0, 1.72 - i * .31 + (i == 0) * .02), (0, lado * 40, 0))
    p += caixa((0, 0, 1.92), (.26, 1.66, .16), .07, "D9483C")
    porta = [(-.42, 0), (.42, 0), (.42, .5)] + [(.42 * math.cos(t), .55 + .42 * math.sin(t)) for t in np.linspace(.1, pi - .1, 16)] + [(-.42, .5)]
    p += mover(placa(np.array(porta), .06, .02, "2B3F9E"), (0, -.65, .02))
    p += mover(tubo([(x, 0, z) for x, z in porta], .055, BRANCO), (0, -.68, .02))
    return p + mover(osso(BRANCO, .3, .065, .095), (0, -.7, 1.22))


def jardim():
    """O quintal sem a casinha e sem a árvore: no esconde-esconde elas são peças do jogo."""
    olho = Olho(2.4)
    olhar(olho)
    luz_do_dia()
    p = ceu((.1, "4FB2F7"), (.42, "9ADBFF"), (.62, "DDF6FF"))
    p += sem_sombra(esfera((-9, 34, -5.2), (15, 8, 9.6), material("9FE0B4", .8)) + esfera((11, 30, -5), (14, 8, 8.4), material("86D6A6", .8)))
    p += nuvem(olho.em(.18, .155, 20), 1.5, semente=1) + nuvem(olho.em(.88, .2, 22), 1.25, semente=2)

    onda = lambda x, y: .05 * np.sin(x * 1.1 + .4) * np.cos(y * .9) - .02 * np.clip(y - 1, 0, 9) ** 2
    p += terreno(onda, (-9, 9), (-9, 8), manchado("63CB70", "52BD68", 1.6))
    p += cerca(-4.6, 4.6, .9, "FFF6EC", .52, 1.25)
    for u, y, tam, s in ((.33, .45, .55, 1), (.63, .5, .62, 2), (.76, .4, .5, 3)):
        p += mover(moita("3DAE67", tam, s), (olho.em(u, 0, y)[0], y, 0))
    p += _na_grama(olho, [(.04, .72), (.11, .785), (.3, .69), (.7, .685), (.95, .755), (.86, .80), (.2, .93), (.8, .95)],
                   lambda i: tufo("4DBB69", .8, i), onda)
    cores = (BRANCO, ROSA, MEL, BRANCO, CORAL, ROSA, BRANCO)
    p += _na_grama(olho, [(.07, .755), (.8, .70), (.9, .775), (.32, .665), (.83, .735), (.03, .84), (.96, .86)],
                   lambda i: flor(cores[i], MEL if cores[i] != MEL else CORAL, .8), onda)
    return olho


def quintal():
    olho = jardim()
    mover(_casa_do_filhote(), olho.chao(.16, .672), (0, 0, 20))
    mover(arvore("3BB368", TERRA, [(-.5, -.5, 2.0), (.15, -.75, 2.45), (-.2, -.78, 1.9), (.55, -.5, 2.6)]), olho.chao(.93, .655), escala=1.28)


def praia():
    olho = Olho(1.7)
    olhar(olho)
    luz_do_dia()
    ceu((.08, "3FB4F5"), (.36, "92DEFF"), (.5, "FFF1D2"))
    nuvem(olho.em(.8, .21, 20), 1.35, semente=4)
    nuvem(olho.em(.12, .3, 24), 1.0, semente=5)
    mar = degrade((.498, "2FA9D8"), (.56, "35C3DC"), (.625, "8DEBE4"))
    terreno(lambda x, y: x * 0 - .22, (-90, 90), (-.5, 140), mar, (3, 3))
    esfera(olho.em(.36, .507, 60), (4.6, 3, 2.5), material("6FCF9A", .8))
    esfera(olho.em(.29, .507, 58), (3.2, 3, 3.6), material("5CC48C", .8))

    costa = lambda x: .75 + .3 * np.sin(x * .85 + 1) + .1 * np.sin(x * 2.1)
    # Desce devagar até a água: mais íngreme que isso, a própria areia esconde a beira do mar.
    areia = lambda x, y: .03 * np.sin(x * 1.3) * np.cos(y * 1.2) * (y < -1) - .22 * np.clip((y + 1.6) / (costa(x) + 1.6), 0, 2) ** 1.4
    terreno(areia, (-8, 8), (-9, 3.5), manchado("FFE0B8", "FAD2A4", 1.3, .8), (160, 160))
    for longe, grosso, cor in ((.02, .13, "FFFFFF"), (.75, .07, "D5FAF5")):
        xs = np.linspace(-6, 6, 160)
        ys = costa(xs) + longe
        mover(tubo([(x, y, 0) for x, y in zip(xs, ys)], grosso, material(cor, .5)), (0, 0, -.22), escala=(1, 1, .4))

    _coqueiro(olho.chao(.04, .672))
    _guarda_sol(olho.chao(.88, .668))
    _toalha(olho.chao(.5, .755))
    balde = girar(arredondar([(0, 0), (.2, 0), (.27, .42), (.22, .42), (.19, .3), (0, .3)], .03, fechado=False), CORAL)
    balde += esfera((0, 0, .36), (.22, .22, .13), "F1C58F")
    balde += tubo([(.26 * math.cos(t), 0, .4 + .24 * math.sin(t)) for t in np.linspace(0, pi, 24)], .025, BRANCO)
    mover(balde, olho.chao(.075, .70), (0, 0, 25), .95)
    estrela = mover(inflar(contorno_estrela(5, .27, .14, .08), .08, LARANJA, borda=.4), giro=(-82, 0, 20))
    mover(estrela, olho.chao(.9, .705, .06))
    x, y, _ = olho.chao(.7, .672)
    esfera((x, y, .05), (.13, .1, .08), ROSA)


def _coqueiro(em):
    tronco = curva([(0, 0, -.2), (.12, 0, 1.2), (.42, 0, 2.4), (.95, 0, 3.4)], 14)
    p = tubo(tronco, np.linspace(.23, .15, len(tronco)), "C08552", pontas=False)
    for i in range(3, len(tronco) - 2, 5):
        anel = [(tronco[i][0] + (.235 - i * .002) * math.cos(t), (.235 - i * .002) * math.sin(t), tronco[i][2]) for t in np.linspace(0, 2 * pi, 24)[:-1]]
        p += tubo(anel, .035, "A56D3F", fechado=True)
    topo = tronco[-1]
    for i, (graus, comp) in enumerate(((0, 1.5), (52, 1.55), (105, 1.35), (155, 1.5), (205, 1.55), (258, 1.4), (308, 1.5))):
        a = math.radians(graus + 12)
        dx, dy = math.cos(a), math.sin(a) * .8
        linha = curva([(0, 0, 0), (dx * comp * .45, dy * comp * .45, .34), (dx * comp * .85, dy * comp * .85, .08), (dx * comp * 1.05, dy * comp * 1.05, -.42)], 8)
        n = len(linha)
        for lado in (-1, 1):
            faixa = [(x - dy * lado * .1, y + dx * lado * .1, z - .05) for x, y, z in linha]
            p += mover(tubo(faixa, [.03 + .15 * math.sin(pi * min(1, j / (n - 1) * .93 + .05)) ** .8 for j in range(n)], "2FA866" if i % 2 else "3DBB73"), topo)
    for a in (.3, 2.2, 4.4):
        p += esfera((topo[0] + .2 * math.cos(a), .2 * math.sin(a) - .1, topo[2] - .16), .16, "8A5430")
    return mover(p, em)


def _guarda_sol(em):
    n, p = 8, []
    for i in range(n):
        gomo = []
        for a in np.linspace(i / n * 2 * pi, (i + 1) / n * 2 * pi, 9):
            for t in np.linspace(0, 1, 14):
                r = 1.2 * math.sin(t * pi / 2) * (1 - .05 * math.sin((a * n / 2 / pi % 1) * pi) * t)
                gomo.append((r * math.cos(a), r * math.sin(a), .72 * math.cos(t * pi / 2)))
        faces = [(j * 14 + k, j * 14 + k + 1, (j + 1) * 14 + k + 1, (j + 1) * 14 + k) for j in range(8) for k in range(13)]
        ob = objeto(gomo, faces)
        s = ob.modifiers.new("s", "SOLIDIFY")
        s.thickness, s.offset = .06, 0
        p += pronto(ob, CORAL if i % 2 else "FFF6EC")
    for i in range(n):
        a0, a1 = i / n * 2 * pi, (i + 1) / n * 2 * pi
        beira = [(a, 1.2 * (1 - .05 * math.sin((a - a0) / (a1 - a0) * pi))) for a in np.linspace(a0, a1, 10)]
        p += tubo([(r * math.cos(a), r * math.sin(a), 0) for a, r in beira], .055, CORAL if i % 2 else "FFF6EC")
    p = mover(p, (0, 0, 1.75)) + tubo([(0, 0, -.2), (0, 0, 2.5)], .05, BRANCO) + esfera((0, 0, 2.52), .09, MEL)
    return mover(p, em, (12, -11, 0), 1.02)


def _toalha(em):
    p = []
    for i in range(7):
        y = (i - 3) * .3
        p += caixa((0, y, 0), (2.36, .31, .07), .03, "FFF6EC" if i % 2 else "3F7BFF")
    for y in np.linspace(-.95, .95, 11):
        for x in (-1.24, 1.24):
            p += tubo([(x - math.copysign(.08, x), y, 0), (x + math.copysign(.06, x), y, -.01)], .035, "FFF6EC")
    return mover(p, (em[0], em[1], .06))


def neve():
    olho = Olho(2.2)
    olhar(olho)
    luz_do_dia(.84)
    ceu((.08, "6FA8F2"), (.36, "A9C9FF"), (.6, "F3DDF7"))
    branco = lambda a, b: manchado(a, b, 2.2, .7, .04)
    sem_sombra(esfera((-8, 40, -7), (15, 8, 12.5), material("C9D6FA", .8)))
    sem_sombra(esfera((9, 36, -7), (15, 8, 11.2), material("BCCDF8", .8)))
    for u, y, tam in ((.08, 22, 1.5), (.2, 24, 1.25), (.86, 21, 1.4), (.74, 23, 1.1), (.97, 20, 1.7)):
        mover(pinheiro("7CB6C9", "EEF3FF"), (olho.em(u, 0, y)[0], y, -.1 + (22 - y) * .1), escala=tam)
    sem_sombra(esfera((-5.4, 9, -2.2), (8, 5, 4.2), branco("DEE7FF", "D2DEFF")))
    sem_sombra(esfera((6, 10, -2.4), (8.5, 5, 4.3), branco("DEE7FF", "D2DEFF")))
    mover(casinha("E8735F", "F6F8FF", "7A4630", 1.35, acesa=True), (olho.em(.27, 0, 5)[0], 5.2, 1.2))
    fofo = lambda x, y: .09 * np.sin(x * .9 + 1) * np.cos(y * .7) - .02 * np.clip(y, 0, 9) ** 2
    terreno(fofo, (-9, 9), (-9, 7), branco("F1F5FF", "DCE6FF"))

    mover(pinheiro("2E9C86", "FBFCFF"), olho.chao(.03, .652), escala=1.45)
    mover(pinheiro("38AB8E", "FBFCFF"), olho.chao(.2, .643), escala=.85)
    mover(pinheiro("2E9C86", "FBFCFF"), olho.chao(1.0, .645), escala=1.6)
    mover(_boneco(), olho.chao(.85, .69), (0, 0, 10))
    for u, v, r in ((.05, .735, .34), (.95, .775, .3), (.27, .672, .2)):
        x, y, _ = olho.chao(u, v)
        esfera((x, y, -.02), (r * 1.3, r, r * .75), material("F6F8FF", .7, brilho=.05))
    s = random.Random(5)
    for _ in range(46):
        esfera(olho.em(s.uniform(0, 1), s.uniform(.13, .6), s.uniform(1, 9)), s.uniform(.022, .05), aceso("FFFFFF", .97))


def _boneco():
    gelo = material("F8FAFF", .6, brilho=.06)
    p = esfera((0, 0, .5), (.62, .58, .56), gelo) + esfera((0, 0, 1.28), (.46, .43, .43), gelo)
    for x in (-.15, .15):
        p += esfera((x, -.4, 1.4), (.055, .04, .07), NOITE) + esfera((x * 1.7, -.37, 1.24), (.07, .03, .045), "FFA3A3")
    p += tubo([(.12 * math.cos(t), -.425, 1.22 - .08 * math.sin(t)) for t in np.linspace(.2, pi - .2, 12)], .02, NOITE)
    p += mover(girar([(0, .42), (.03, .4), (.075, .05), (0, 0)], LARANJA, voltas=32), (0, -.4, 1.31), (90, 0, 0))
    for z in (.42, .66):
        p += esfera((0, -.55 + abs(z - .5) * .1, z), .055, NOITE)
    p += tubo([(.4 * math.cos(t), .38 * math.sin(t), .98) for t in np.linspace(0, 2 * pi, 40)[:-1]], .115, CORAL, fechado=True)
    p += mover(placa(retangulo(.2, .5, .06), .12, .05, CORAL), (.2, -.5, .72), (6, 8, 0))
    p += mover(girar(arredondar([(0, 0), (.36, 0), (.38, .1), (.3, .3), (0, .46)], .1, fechado=False), "3F6BFF"), (0, .02, 1.58), (0, 9, 0))
    p += tubo([(.36 * math.cos(t), .35 * math.sin(t) + .02, 1.6 - .055 * math.cos(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]], .075, BRANCO, fechado=True)
    p += esfera((.08, .02, 2.06), .12, BRANCO)
    for lado in (-1, 1):
        p += tubo(curva([(lado * .5, 0, .75), (lado * .78, -.05, .95), (lado * .95, -.05, 1.22)], 6), .035, TERRA)
        p += tubo([(lado * .82, -.05, 1.0), (lado * .98, -.05, .98)], .025, TERRA)
    return p


def estrelas():
    olho = Olho(2.2)
    olhar(olho)
    ceu((.05, "1A1650"), (.34, "3A2C93"), (.56, "7A52C7"), (.66, "B77BD8"))
    s = random.Random(11)
    for _ in range(80):
        u, v = s.uniform(0, 1), s.uniform(.03, .52)
        if math.hypot((u - .5) * .5, v - .31) > .13:
            esfera(olho.em(u, v, 120), s.choice((.12, .16, .24)), aceso(s.choice(("FFF6D8", "D7D4FF", "B9B2F5"))))
    for u, v, tam in ((.12, .17, 3.2), (.87, .2, 2.6), (.24, .43, 2.2), (.8, .44, 2.8)):
        mover(inflar(contorno_estrela(4, .3, .1, .05), .06, aceso("FFF3C4")), olho.em(u, v, 118), escala=tam)

    lua = olho.em(.5, .315, 60)
    clarao((lua[0], 66, lua[2]), 13, "C9A8FF", .55)
    clarao((lua[0], 64, lua[2]), 8, "FFE9B0", .6)
    esfera(lua, 4.5, material("FFE9AE", .8, brilho=.72), 128)
    for a, b, r in ((-1.6, 1.4, .95), (1.5, .3, .7), (-.3, -1.7, .8), (1.9, 2.1, .45), (-2.6, -.7, .5)):
        fundo = math.sqrt(4.5 ** 2 - a * a - b * b)
        mover(esfera((0, 0, 0), (r, r * .8, .12), material("FFD98C", .8, brilho=.7)), (lua[0] + a, 60 - fundo, lua[2] + b),
              [math.degrees(q) for q in Vector((a, -fundo, b)).to_track_quat("Z", "Y").to_euler()])

    sem_sombra(esfera((-8, 34, -6.5), (14, 8, 10.4), material("4B3C9E", .9)))
    sem_sombra(esfera((10, 30, -6), (13, 8, 9.2), material("43358F", .9)))
    for u, y, tam in ((.1, 21, 2.2), (.24, 23, 1.7), (.79, 21, 2.0), (.93, 20, 2.5)):
        mover(pinheiro("37308A"), (olho.em(u, 0, y)[0], y, -2.2), escala=tam)
    colina = lambda x, y: .06 * np.sin(x * 1.1) * np.cos(y * .8) - .035 * np.clip(y, 0, 9) ** 2 - .012 * x * x * (y > -2)
    terreno(colina, (-9, 9), (-9, 6), manchado("1F9482", "1A7C7A", 1.7))

    x, y, _ = olho.chao(.87, .672)
    mover(_barraca(), (x, y, -.05), (0, 0, -14))
    lampada((x, y + .1, .5), 26, "FFC766", .3)
    lampada((x - .25, y - 1.3, .45), 30, "FFC766", .3)
    mover(arvore("2C7F86", "4B3566"), olho.chao(.04, .655), escala=1.2)
    _na_grama(olho, [(.07, .72), (.16, .79), (.3, .685), (.95, .78), (.72, .685), (.25, .94)], lambda i: tufo("2BA58C", .8, i), colina)
    _na_grama(olho, [(.12, .745), (.9, .755), (.04, .80)], lambda i: flor(("C9B8FF", "FF9EC4", "C9B8FF")[i], MEL, .8, "2C8A7E"), colina)
    for u, v in ((.1, .56), (.22, .52), (.27, .615), (.05, .655), (.78, .54), (.67, .6), (.93, .5), (.17, .70), (.62, .47), (.36, .475), (.88, .735)):
        em = olho.em(u, v, -1.6)
        clarao(em, .2, "FFE36E", .8)
        sem_sombra(esfera(em, .036, aceso("FFFBD0", 1)))

    sol((.1, 1.2, 1.3), 1.5, (.82, .78, 1), 25)
    sol((-.6, -1.1, 1.0), 1.0, (.72, .74, 1), 40)
    ambiente("8C84E8", .5)


def _barraca():
    p = []
    lona = [(-1.0, 0), (1.0, 0), (.06, 1.45), (-.06, 1.45)]
    porta = [(-.42, .0), (.42, .0), (.05, 1.12), (-.05, 1.12)]
    for i in range(5):
        p += mover(placa(arredondar(lona, .06), .29, .02, CORAL if i % 2 == 0 else "FFEFD6"), (0, i * .28, 0), escala=(1, 1, 1))
    p += mover(placa(arredondar(porta, .05), .03, .01, aceso("FFD071", 1)), (0, -.15, .02))
    for lado in (-1, 1):
        p += tubo([(lado * 1.02, -.12, 0), (-lado * .1, -.12, 1.58)], .04, MADEIRA)
    return p
