"""Primavera: as cerejeiras."""
from natureza import *
from palco import Olho, luz_do_dia, olhar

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
                p += esfera((x, y, arco(x) + .72), (.1, .1, .11), MEL)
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
    semear(petala("FFB3CF"), [pousar(olho.em(s.choice((s.uniform(.02, .36), s.uniform(.64, .98))), s.uniform(.36, .62), s.uniform(-3, 2)), (s.uniform(-1, 1), -1, s.uniform(-1, 1)), s.uniform(0, 360), s.uniform(1, 1.5)) for _ in range(16)])
