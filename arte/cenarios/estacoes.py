"""Primavera e outono: as cerejeiras e o bosque de folhas."""
from natureza import *
from palco import Olho, ambiente, luz_do_dia, olhar, sol

TRONCO = "7E4B45"


def _arvore(semente, cor, larga=1., tronco=TRONCO, enfeites=(), n=0):
    """Copa sorteada, nenhuma igual à outra. `enfeites` são modelos de flor ou folha, `n` ao todo, pousados por cima dela."""
    s = random.Random(semente)
    pende = s.uniform(-.16, .16)
    p = tubo(curva([(0, 0, -.9), (.12 + pende, 0, .55), (-.1 + pende, 0, 1.15), (.05, 0, 2.1)]), np.linspace(.25, .13, 37), tronco, pontas=False)
    for lado in (-1, 1):
        p += tubo(curva([(pende, 0, .95), (lado * .45, -.05, 1.45), (lado * 1.0 * larga, -.05, 1.95)]), np.linspace(.12, .06, 25), tronco)
    bolas = [(0, 0, 2.45, .86), (0, -.4, 2.05, .55)]
    for i in range(9):
        a = i / 8 * pi
        bolas.append((math.cos(a) * 1.25 * larga + s.uniform(-.1, .1), s.uniform(-.2, .15), 2.05 + math.sin(a) * .95 + s.uniform(-.1, .1), s.uniform(.4, .62)))
    for x in (-.62, .1, .72):
        bolas.append((x * larga, -.32, 1.88 + s.uniform(-.1, .1), s.uniform(.34, .44)))
    return p + copa(bolas, cor) + _enfeitar(bolas, enfeites, n, s)


def _enfeitar(bolas, enfeites, n, s):
    lugares, p = na_casca(bolas, n, s) if n else [], []
    for i, modelo in enumerate(enfeites):
        p += semear(modelo, [pousar(q, fora, s.uniform(0, 360), s.uniform(.85, 1.35)) for q, fora in lugares[i::len(enfeites)]])
    return p


def _monte(em, alto, largo):
    """Um cone de barriga para dentro, com a neve escorrida na ponta."""
    perfil = curva([(1, 0), (.66, .2), (.38, .5), (.17, .84), (.1, .97), (0, 1)], 8)
    raio = lambda z: np.interp(z, perfil[:, 1], perfil[:, 0])
    p = girar([(r * largo, z * alto) for r, z in perfil], material("93A9EC", .85))
    verts, n, k = [], 160, 40
    for i in range(n):
        a = i / n * 2 * pi
        pe = .6 + .055 * math.sin(a * 9) + .035 * math.sin(a * 5 + 1)
        for z in np.linspace(pe, 1, k):
            r = (raio(z) + .012 * min(1, (1 - z) * 30)) * largo
            verts.append((r * math.sin(a), -r * math.cos(a), z * alto + .2))
    faces = [(i * k + j, (i + 1) % n * k + j, (i + 1) % n * k + j + 1, i * k + j + 1) for i in range(n) for j in range(k - 1)]
    return mover(p + pronto(objeto(verts, faces), material("F6F7FF", .7, brilho=.04)), em)


def _ponte():
    """Arco de 2,3 de ponta a ponta, com guarda-corpo dos dois lados."""
    m, vermelho, escuro = 1.15, "EE4B3F", "C93A35"
    arco = lambda x: .5 * (1 - (x / m) ** 2)
    p = []
    for i in range(13):
        x = (i - 6) / 6 * (m - .06)
        p += mover(caixa((0, 0, 0), (.165, .8, .09), .03, "F26A55" if i % 2 else vermelho), (x, 0, arco(x)), (0, math.degrees(math.atan(x / m ** 2)), 0))
    xs = np.linspace(-m - .04, m + .04, 30)
    for y in (-.42, .42):
        p += tubo([(x, y, arco(x) - .06) for x in xs], .085, escuro)
        p += tubo([(x, y, arco(x) + .5) for x in xs], .055, vermelho) + tubo([(x, y, arco(x) + .27) for x in xs], .035, vermelho)
        for i, x in enumerate((-m, -.58, 0, .58, m)):
            ponta = i in (0, 4)
            p += tubo([(x, y, arco(x) - (.2 if ponta else .05)), (x, y, arco(x) + (.62 if ponta else .5))], .085 if ponta else .05, vermelho)
            if ponta:
                p += esfera((x, y, arco(x) + .72), (.1, .1, .11), escuro)
    return p


def _lanterna():
    """De pedra, com a luz acesa. 1,3 de altura."""
    pedra, clara = "A9A3C6", "BDB8D6"
    p = girar(arredondar([(0, 0), (.27, 0), (.27, .1), (.16, .17), (0, .17)], .04, fechado=False), pedra)
    p += girar(arredondar([(0, .1), (.1, .1), (.085, .3), (.1, .55), (0, .55)], .04, fechado=False), clara)
    p += girar(arredondar([(0, .52), (.25, .56), (.25, .64), (0, .64)], .03, fechado=False), pedra)
    p += caixa((0, 0, .8), (.36, .36, .34), .05, clara) + caixa((0, -.17, .8), (.2, .06, .2), .03, aceso("FFE08A", 1)) + caixa((.17, 0, .8), (.06, .2, .2), .03, aceso("FFE08A", 1))
    p += girar(arredondar([(0, .94), (.36, .95), (.38, 1.02), (.14, 1.16), (0, 1.2)], .05, fechado=False), pedra)
    return p + esfera((0, 0, 1.26), (.08, .08, .1), clara)


def _florzinha(cor, miolo):
    petalas = [q for i in range(5) for q in esfera((.082 * math.sin(i * 2 * pi / 5), .082 * math.cos(i * 2 * pi / 5), .012), (.062, .062, .026), cor, 16)]
    return petalas + esfera((0, 0, .03), (.036, .036, .026), miolo, 12)


def cerejeiras():
    olho = Olho(2.4)
    olhar(olho)
    luz_do_dia()
    ceu((.02, "62BAF9"), (.3, "A6DBFF"), (.44, "FBE4F1"), (.55, "FFD3E4"))
    nuvem(olho.em(.3, .17, 24), 1.15, semente=3)
    nuvem(olho.em(.83, .145, 22), 1.4, semente=7)

    sem_sombra(_monte(olho.em(.5, .53, 62), 16.2, 15.5))
    morros = [morro(olho, .08, .455, 40, (13, 8, 9), "BFE7B4"), morro(olho, .95, .45, 38, (14, 8, 9), "B3E2AE"), morro(olho, .5, .5, 34, (12, 8, 6), "A6DC9F")]
    for i, (u, v, tam) in enumerate(((.13, .482, .46), (.29, .515, .42), (.69, .515, .46), (.84, .478, .54), (.42, .53, .32), (.985, .485, .44))):
        plantar(olho, morros, u, v, tam, _arvore(20 + i, ("FFC1D8", "FFB2CF")[i % 2]))

    # O riacho passa por baixo da ponte e sai pela direita antes de chegar perto dele.
    ponte = olho.chao(.84, .672)
    meio = lambda y: ponte[0] + .42 * np.clip(ponte[1] - y, 0, 9) ** 1.25 - .3 * np.sin(np.clip(y - ponte[1], 0, 9) * .8)
    relevo = lambda x, y: .05 * np.sin(x * 1.1 + .4) * np.cos(y * .9) - .02 * np.clip(y - 1, 0, 9) ** 2 - .42 * np.exp(-((x - meio(y)) / .56) ** 4)
    terreno(relevo, (-7, 7), (-9, 8), manchado("93DB7E", "7FCE78", 1.6), (280, 300))
    terreno(lambda x, y: x * 0 - .17 - .02 * np.clip(y - 1, 0, 9) ** 2, (-7, 7), (-9, 8), manchado("6FCDF2", "8ADDF7", .7, .25), (60, 80))
    mover(_ponte(), (ponte[0], ponte[1], .02), (0, 0, -8))
    s = random.Random(4)
    for y, lado, r in ((-1.0, -1, .15), (-2.1, -1, .19), (-2.5, -1, .12), (.2, 1, .16), (.7, -1, .13)):
        esfera((meio(y) + lado * .6, y, -.06), (r * 1.3, r, r * .8), ("B9B4CF", "A9A3C6")[s.randrange(2)])

    flores = lambda: (_florzinha("FFC9DE", "FF7FAE"), _florzinha("FFDDE9", "FF8DB4"))
    mover(_arvore(5, manchado("FF9FC6", "FFB6D3", .7, .5), .74, TRONCO, flores(), 70), olho.chao(.015, .662), escala=1.36)
    mover(_arvore(9, manchado("FFA9CB", "FFBED7", .7, .5), .9, TRONCO, flores(), 44), (olho.em(1.03, 0, 1.6)[0], 1.6, -.1), escala=1.12)
    mover(_lanterna(), olho.chao(.165, .69), (0, 0, -18), .92)

    petala = lambda c: esfera((0, 0, 0), (.062, .042, .012), material(c, .6, brilho=.08), 12)
    for j, cor in enumerate(("FFA3C6", "FFC4DA", "FFE4EE")):
        lugares = []
        while len(lugares) < 62:
            u, v = s.random(), s.uniform(.645, .97)
            x, y, _ = olho.chao(u, v)
            # Rala no meio, onde ele senta, e fora da água.
            if s.random() > (abs(u - .5) * 1.9) ** 1.4 + .03 or abs(x - meio(y)) < .62:
                continue
            lugares.append(pousar((x, y, float(relevo(x, y)) + .02), (s.uniform(-.3, .3), s.uniform(-.5, 0), 1), s.uniform(0, 360), s.uniform(.8, 1.4)))
        semear(petala(cor), lugares)
    for u, v in ((.07, .70), (.12, .665), (.3, .672), (.025, .79), (.96, .83), (.9, .93), (.1, .92)):
        x, y, _ = olho.chao(u, v)
        mover(tufo("6CC46E", .72, round(u * 99)), (x, y, float(relevo(x, y))))
    semear(petala("FFB3CF"), [pousar(olho.em(s.choice((s.uniform(.02, .24), s.uniform(.76, .98))), s.uniform(.36, .62), s.uniform(-3, 2)), (s.uniform(-1, 1), -1, s.uniform(-1, 1)), s.uniform(0, 360), s.uniform(1, 1.5)) for _ in range(16)])


OUTONO = "D9483C", "F58A2E", "FFC545", "A33350"
PLATANO = [(90, 1.12), (70, .6), (44, 1.0), (18, .55), (-4, .72), (-40, .42), (-90, .4), (220, .42), (184, .72), (162, .55), (136, 1.0), (110, .6)]
AMENDOA = [(90, 1), (52, .62), (0, .42), (-52, .5), (-90, .72), (232, .5), (180, .42), (128, .62)]


def _folha(cor, forma=PLATANO, tam=.17):
    """Folha caída, leve de malha para poder ser semeada: a beira, um anel e o meio mais alto."""
    beira = arredondar([(r * math.cos(math.radians(g)), r * math.sin(math.radians(g))) for g, r in forma], .12, 4)
    n = len(beira)
    verts = [(x, y, 0) for x, y in beira] + [(x * .5, y * .5, .13) for x, y in beira] + [(0, 0, .17)]
    faces = [(i, (i + 1) % n, n + (i + 1) % n, n + i) for i in range(n)] + [(n + i, n + (i + 1) % n, 2 * n) for i in range(n)]
    p = pronto(objeto(verts, faces), cor) + tubo([(0, -.25, .06), (.03, -.62, .03)], .045, "8A4B3A", pontas=False)
    return mover(p, escala=tam)


def _betula(semente, cor, enfeites=(), n=0):
    """Tronco branco de riscos escuros e copa comprida."""
    s = random.Random(semente)
    tronco = curva([(0, 0, -.9), (.06, 0, 1.0), (-.03, 0, 2.6)], 10)
    p = tubo(tronco, np.linspace(.17, .1, len(tronco)), "F4EEE8", pontas=False)
    for i in range(9):
        z, a = .15 + i * .19, s.uniform(-.9, .9)
        r = .165 - z * .025
        p += esfera((math.sin(a) * r + .04, -math.cos(a) * r, z), (.055, .03, .018), "6A5463", 16)
    bolas = [(0, 0, 2.2, .62), (-.4, 0, 1.85, .46), (.4, -.05, 1.95, .48), (.05, 0, 2.9, .6), (-.3, 0, 3.2, .42), (.28, 0, 3.4, .4), (0, 0, 3.8, .36), (.02, -.3, 1.75, .4)]
    return p + copa(bolas, cor) + _enfeitar(bolas, enfeites, n, s)


def _monte_de_folhas(raio, n, semente):
    s = random.Random(semente)
    p = esfera((0, 0, 0), (raio * .93, raio * .8, raio * .5), "C4562F")
    for cor in OUTONO:
        lugares = []
        for _ in range(n // 4):
            fora = Vector((s.gauss(0, 1), s.gauss(-.3, 1), abs(s.gauss(.2, .8)))).normalized()
            em = (fora.x * raio * .95, fora.y * raio * .82, fora.z * raio * .52)
            lugares.append(pousar(em, fora + Vector((s.uniform(-.5, .5), s.uniform(-.5, .5), s.uniform(-.3, .5))), s.uniform(0, 360), s.uniform(.9, 1.4)))
        p += semear(_folha(cor), lugares)
    return p


def _banco():
    """1,7 de largura; a madeira do assento fica a 0,5 do chão."""
    p = []
    for i in range(3):
        p += caixa((0, -.2 + i * .2, .5), (1.7, .17, .08), .035, ("4FA0A6", "458F98")[i % 2])
        p += mover(caixa((0, 0, 0), (1.7, .07, .17), .035, ("4FA0A6", "458F98")[i % 2]), (0, .33 + i * .045, .68 + i * .2), (-13, 0, 0))
    for x in (-.68, .68):
        p += tubo(curva([(x, -.32, 0), (x, -.27, .42), (x, .22, .44), (x, .32, .62), (x, .45, 1.2)]), .045, "2C5A6E")
        p += tubo([(x, .22, .44), (x, .36, 0)], .045, "2C5A6E") + tubo(curva([(x, -.27, .46), (x, -.3, .72), (x, .05, .78), (x, .36, .8)]), .04, "2C5A6E")
    return p


def _cesto():
    palha, escura = "E3A45C", "C6803F"
    trama = lambda a, r, z: r * (1 + .035 * math.sin(a * 14) * math.cos(z * 60))
    p = girar(arredondar([(0, 0), (.25, 0), (.33, .3), (.29, .3), (.24, .2), (0, .2)], .03, fechado=False), palha, trama)
    for z, r in ((.03, .265), (.3, .33)):
        p += tubo([(r * math.cos(t), r * math.sin(t), z) for t in np.linspace(0, 2 * pi, 40)[:-1]], .035, escura, fechado=True)
    p += tubo([(.31 * math.cos(t), 0, .3 + .36 * math.sin(t)) for t in np.linspace(0, pi, 24)], .03, escura)
    for x, y, z, cor in ((-.15, -.1, .33, "E23B3B"), (.13, -.13, .34, "F0574A"), (0, .1, .36, "E23B3B"), (-.01, -.05, .46, "F0574A"), (.2, .08, .35, "9CCB4E"), (-.2, .1, .34, "F0574A")):
        p += esfera((x, y, z), (.115, .115, .105), material(cor, .3)) + tubo([(x, y, z + .08), (x + .02, y, z + .15)], .012, TERRA)
    return p


def _cogumelo(tam):
    p = girar(arredondar([(0, 0), (.09, 0), (.065, .16), (0, .2)], .03, fechado=False), "FFF3E2", voltas=32)
    p += girar(arredondar([(0, .13), (.17, .14), (.15, .26), (0, .31)], .07, fechado=False), "D9354A", voltas=48)
    for a, z, r in ((0, .22, .15), (.9, .25, .1), (-.8, .24, .12)):
        p += esfera((math.sin(a) * r, -math.cos(a) * r, z), (.028, .028, .02), "FFF3E2", 16)
    return mover(p, escala=tam)


def outono():
    olho = Olho(2.3)
    olhar(olho)
    sol((-.95, -.95, 1.0), 2.7, (1, .87, .64), 14)
    sol((1.2, -.9, .3), .4, (.88, .84, 1), 60)
    sol((.3, .9, .7), .8, (1, .82, .58), 30)
    ambiente("EDE2FF", .6)
    ceu((.03, "7CC2F1"), (.22, "BFE2F0"), (.37, "FFEBC2"), (.52, "FFCB92"))
    astro = olho.em(.47, .315, 90)
    clarao(astro, 17, "FFD98A", .8)
    sem_sombra(esfera((astro[0], 89, astro[2]), 4.2, aceso("FFF6D6", 1)))
    nuvem(olho.em(.74, .165, 24), 1.3, "FFF6EA", semente=2)
    nuvem(olho.em(.2, .15, 26), 1.05, "FFF6EA", semente=6)

    morros = [morro(olho, .2, .435, 44, (17, 8, 9), "E0AE98"), morro(olho, .86, .425, 42, (17, 8, 9), "D2978C"), morro(olho, .5, .487, 34, (15, 8, 7), "8FB48C")]
    # Atrás da cabeça dele só vinho e verde: laranja ali some com o pelo.
    longe = ((.05, .465, .45, "E98A54"), (.2, .46, .4, "D2607A"), (.8, .45, .46, "E7A35A"), (.95, .462, .45, "D2607A"), (.32, .525, .46, "8E3F63"),
             (.46, .535, .4, "9A4A6C"), (.6, .532, .44, "7F3B62"), (.72, .52, .46, "A64A5E"), (.12, .55, .53, "F2A63E"), (.88, .55, .5, "D9503F"))
    for i, (u, v, tam, cor) in enumerate(longe):
        plantar(olho, morros, u, v, tam, _betula(40 + i, cor) if i % 4 == 2 else _arvore(40 + i, cor, .85))

    relevo = lambda x, y: .06 * np.sin(x * .9 + 2) * np.cos(y * .8) - .02 * np.clip(y - 1, 0, 9) ** 2
    terreno(relevo, (-9, 9), (-9, 8), manchado("6FA95A", "57934F", 1.7))
    em = lambda u, v, sobe=0: (lambda x, y, _: (x, y, float(relevo(x, y)) + sobe))(*olho.chao(u, v))

    folhas = lambda *cores: [_folha(c, AMENDOA if i % 2 else PLATANO) for i, c in enumerate(cores)]
    mover(_arvore(63, manchado("F2873A", "E56A35", .8, .5), .8, "74463F", folhas("FFC545", "D9483C", "FFA53A"), 85), em(1.0, .664), escala=1.42)
    mover(_betula(71, manchado("FFC844", "F9AE36", .7, .5), folhas("FFE07A", "F28A33"), 46), em(.055, .652), escala=1.2)
    banco = em(.165, .672)
    mover(_banco(), banco, (0, 0, 14), .9)
    mover(_cesto(), (banco[0] - .36, banco[1] - .1, banco[2] + .49), (0, 0, 10), .84)
    mover(_monte_de_folhas(.62, 150, 3), em(.86, .70))
    mover(_monte_de_folhas(.4, 90, 8), em(.03, .752))
    for u, v, tam in ((.73, .668, 1.1), (.765, .676, .75), (.10, .712, .9)):
        mover(_cogumelo(tam), em(u, v))
    for i, (u, v) in enumerate(((.33, .667), (.65, .668), (.96, .79), (.12, .80), (.88, .93), (.07, .91))):
        mover(tufo("5FA35B", .75, i), em(u, v))
    s = random.Random(12)
    for j, cor in enumerate(OUTONO):
        lugares = []
        while len(lugares) < 40:
            u, v = s.random(), s.uniform(.65, .97)
            if s.random() < (abs(u - .5) * 1.9) ** 1.5 + .02:
                lugares.append(pousar(em(u, v, .02), (s.uniform(-.35, .35), s.uniform(-.5, .1), 1), s.uniform(0, 360), s.uniform(.75, 1.2)))
        semear(_folha(cor, AMENDOA if j == 2 else PLATANO), lugares)
        # As que caem passam longe dele: coladas no focinho pareciam sujeira.
        semear(_folha(cor, AMENDOA if j == 2 else PLATANO), [
            pousar(olho.em(s.choice((s.uniform(.05, .23), s.uniform(.77, .95))), s.uniform(.36, .6), s.uniform(-3, 1)), (s.uniform(-1, 1), -1, s.uniform(-1, 1)), s.uniform(0, 360), .95)
            for _ in range(3)])
