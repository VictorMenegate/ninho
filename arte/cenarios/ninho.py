"""O ninho: os fundos onde as peças do casal vão sendo postas. Prontos já vazios, e sem nada grande onde vai uma peça."""
from estacoes import _florzinha
from natureza import *
from palco import Olho, ambiente, luz_do_dia, olhar, sol


def _pisar(olho, relevo):
    """Troca (u, v) do quadro pelo ponto do chão que se vê ali, já na altura do relevo."""
    def em(u, v, sobe=0.):
        x, y, _ = olho.chao(u, v)
        return x, y, float(relevo(np.array([x]), np.array([y]))[0]) + sobe
    return em


def _pelos_lados(em, n, s, alto, cheio):
    """`n` lugares no chão, da altura `alto` do quadro para baixo: raros no meio, que é dele, e longe do que já está em `cheio`."""
    lugares = []
    while len(lugares) < n:
        u, v = s.random(), s.uniform(alto, .985)
        if s.random() < abs(u - .5) * 1.8 + .1 and all(math.hypot(u - a, (v - b) * 3.4) > .085 for a, b in cheio):
            cheio.append((u, v))
            lugares.append(em(u, v))
    return lugares


def _suave(a, b, t):
    """De 0 em `a` até 1 em `b`, sem quina."""
    t = np.clip((t - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


def _ate(linha, fechada=False):
    """Distância de cada (x, y) até uma linha. Fechada, ela é a beira de uma forma: positiva dentro, negativa fora."""
    a = np.array(linha)
    ab = np.roll(a, -1, 0) - a
    if not fechada:
        a, ab = a[:-1], ab[:-1]

    def longe(x, y):
        perto, dentro = np.full(np.shape(x), 1e9), np.zeros(np.shape(x), bool)
        for (ax, ay), (bx, by) in zip(a, ab):
            t = np.clip(((x - ax) * bx + (y - ay) * by) / (bx * bx + by * by), 0, 1)
            perto = np.minimum(perto, np.hypot(x - ax - t * bx, y - ay - t * by))
            if by:
                dentro ^= ((ay > y) != (ay + by > y)) & (x < ax + (y - ay) * bx / by)
        return np.where(dentro, perto, -perto) if fechada else perto
    return longe


def _tingir(pecas, cor, valor, de, ate):
    """Pinta uma malha de material `manchado` com a `cor`, que vai de nada onde `valor(x, y)` é `de` até cobrir tudo em `ate`."""
    malha = pecas[0].data
    v = np.empty(len(malha.vertices) * 3)
    malha.vertices.foreach_get("co", v)
    x, y, _ = v.reshape(-1, 3).T
    nome = f"tinta{len(malha.attributes)}"
    malha.attributes.new(nome, "FLOAT", "POINT").data.foreach_set("value", valor(x, y).astype(np.float32))
    arvore = malha.materials[0].node_tree
    p = arvore.nodes["Principled BSDF"].inputs
    # A malha leva a distância e é o material que faz a passagem: feita nos vértices, a beira sai serrilhada.
    lido, passa, mistura = (arvore.nodes.new(f"ShaderNode{n}") for n in ("Attribute", "MapRange", "MixRGB"))
    lido.attribute_name, passa.interpolation_type = nome, "SMOOTHSTEP"
    passa.inputs["From Min"].default_value, passa.inputs["From Max"].default_value = de, ate
    mistura.inputs[2].default_value = linear(cor)
    arvore.links.new(lido.outputs["Fac"], passa.inputs["Value"])
    arvore.links.new(passa.outputs[0], mistura.inputs[0])
    arvore.links.new(p["Base Color"].links[0].from_socket, mistura.inputs[1])
    for entrada in ("Base Color", "Emission Color"):
        arvore.links.new(mistura.outputs[0], p[entrada])
    return pecas


# ---------- o lago

NIVEL = -.06


def _junco(semente):
    """Taboas gordinhas e as folhas delas. 1,2 de altura."""
    s, p = random.Random(semente), []
    for i, (x, alto) in enumerate(((-.2, .95), (.04, 1.2), (.26, .82))):
        pende = s.uniform(-.08, .08)
        haste = curva([(x, 0, -.1), (x + pende * .4, 0, alto * .5), (x + pende, 0, alto)], 6)
        p += tubo(haste, .034, "3E9E5C")
        p += tubo([(x + pende, 0, alto - .3), (x + pende * 1.1, 0, alto - .05)], .082, "A8683C")
    for i in range(7):
        a = (i - 3) * .24 + s.uniform(-.07, .07)
        h = s.uniform(.55, .95)
        folha = curva([(a * .35, .06, -.1), (a * .5, .06, h * .55), (a * 1.05, .06, h)], 6)
        p += tubo(folha, np.linspace(.065, .032, len(folha)), ("49B36A", "3FA560")[i % 2])
    return p


def _ninfeia(gira, cor=None):
    """Folha redonda com um corte, deitada na água, com ou sem flor."""
    t = np.linspace(.22, 2 * pi - .22, 40)
    beira = np.vstack([np.stack([np.cos(t), np.sin(t)], 1), [(.16, 0)]])
    p = mover(placa(arredondar(beira, .06, 4), .06, .025, "46B874"), giro=(-90, 0, 0))
    p += mover(tubo([(x * .97, y * .97, .03) for x, y in beira[:-1]], .05, "74D693"), escala=(1, 1, .8))
    p = mover(p, giro=(0, 0, gira))
    for andar, (n, r, tomba) in enumerate(((7, .3, 38), (5, .17, 66))) if cor else ():
        for i in range(n):
            petala = mover(esfera((0, 0, 0), (.27, .12, .045), cor if andar else BRANCO, 20), (.2, 0, 0), (0, -tomba, 0))
            p += mover(petala, (0, 0, .1 + andar * .04), (0, 0, i * 360 / n + andar * 30))
    return p + (esfera((0, 0, .24), (.09, .09, .08), MEL, 20) if cor else [])


def _riscos(em, largo, cor):
    """O brilho parado da água: dois traços deitados, o de trás mais curto. Largos no fundo, porque se vê a água de raspão."""
    p = []
    for x, y, tam in ((0, 0, 1), (.42, .3, .46)):
        p += mover(placa(retangulo(largo * tam, largo * .17, largo * .08), .012, .004, material(cor, .4, brilho=.25)), (x * largo, y * largo, 0), (-90, 0, 0))
    return sem_sombra(mover(p, em))


def ninho_lago():
    olho = Olho(2.4)
    olhar(olho)
    luz_do_dia()
    ceu((.04, "55B9F8"), (.24, "9FDFFF"), (.38, "DFF6F6"), (.46, "FFF4D3"))
    clarao(olho.em(.44, .43, 88), 17, "FFF1BE", .75)
    nuvem(olho.em(.15, .13, 22), 1.3, semente=2)
    nuvem(olho.em(.85, .118, 24), 1.15, semente=5)
    nuvem(olho.em(.6, .255, 40), 1.1, semente=8)

    # O lago toma o fundo e a esquerda, contorna o morrinho e sai num braço para a direita, por onde passa a ponte.
    perto = curva([(-.3, .688), (-.05, .692), (.12, .697), (.26, .692), (.36, .676), (.45, .660), (.54, .648), (.62, .641), (.675, .645),
                   (.71, .660), (.75, .680), (.82, .699), (.92, .712), (1.05, .720), (1.3, .726)], 10)
    longe = curva([(1.3, .690), (1.06, .686), (.96, .676), (.905, .660), (.875, .643), (.83, .627), (.77, .615), (.715, .603),
                   (.685, .588), (.69, .573), (.73, .564), (.80, .561), (1.0, .56), (1.6, .56)], 10)
    agua = _ate([olho.chao(u, v, NIVEL)[:2] for u, v in (*perto, *longe)] + [(90, 8), (90, 120), (-90, 120), (-90, 8)], fechada=True)

    def relevo(x, y):
        f = agua(x, y)
        terra = .05 * np.sin(x * 1.1 + .4) * np.cos(y * .9)
        terra = terra + .82 * np.exp(-((x - 2.6) / 1.75) ** 2 - ((y - 3.2) / 1.9) ** 2) * _suave(.15, 1.3, -f)
        # Uma rampa só dos dois lados da linha da água: com quebra ali, a beira sairia mordida.
        rampa = NIVEL - .15 * f
        return np.where(f > 0, rampa - .6 * np.clip(f - .2, 0, .9), rampa + (terra - rampa) * _suave(.12, .65, -f))
    grama = terreno(relevo, (-7, 7), (-9, 9), manchado("6FD173", "5CC46C", 1.6), (300, 380))
    _tingir(grama, "F9E6BC", agua, -.38, -.3)

    for y, passos in (((-3.5, 9), (260, 260)), ((9, 120), (3, 3))):
        azul = manchado("1FB4D3", "2CC1DA", 2.4, .12)
        azul.node_tree.nodes["Principled BSDF"].inputs["Specular IOR Level"].default_value = .5
        lamina = terreno(lambda x, y: x * 0 + NIVEL, (-7, 7) if y[0] < 0 else (-90, 90), y, azul, passos)
        _tingir(lamina, "93F0DF", agua, 1.3, .05)

    em = _pisar(olho, relevo)
    boiar = lambda u, v: (*olho.chao(u, v, NIVEL)[:2], NIVEL + .02)
    morros = [morro(olho, .0, .405, 62, (22, 8, 12), "B5E3E6"), morro(olho, 1.0, .4, 58, (24, 8, 12), "A9DDE0"), morro(olho, .47, .447, 70, (22, 8, 9), "C6EBE6"),
              morro(olho, -.02, .435, 24, (8.5, 6, 5), "8AD8A0"), morro(olho, .44, .482, 25, (8, 6, 3), "A3E4B0"), morro(olho, 1.02, .443, 25, (9.5, 6, 5), "84D49A")]
    for i, (u, v, tam) in enumerate(((.03, .490, .46), (.115, .502, .36), (.185, .511, .27), (.44, .511, .26), (.51, .504, .33), (.585, .512, .23))):
        plantar(olho, morros, u, v, tam, pinheiro(("3FA585", "4DB08C")[i % 2]))
    for i, (u, v, tam) in enumerate(((.92, .457, .18), (.985, .449, .24), (.75, .48, .17))):
        plantar(olho, morros, u, v, tam, copa([(0, 0, .7, .75), (-.6, 0, .4, .55), (.62, 0, .45, .58), (.1, 0, 1.25, .5)], ("6CC48A", "79CC93")[i % 2]))

    mover(_junco(1), em(.69, .597), escala=.62)
    for u, v, tam, gira, cor in ((.5, .637, .3, 30, ROSA), (.575, .628, .22, 200, None), (.07, .655, .3, -40, None), (.2, .672, .24, 100, ROSA)):
        mover(_ninfeia(gira, cor), boiar(u, v), escala=tam)
    for u, v, largo in ((.08, .555, 1.1), (.3, .55, .8), (.6, .556, .9), (.24, .60, .8), (.04, .618, .7), (.42, .622, .6), (.33, .655, .55), (.80, .664, .5), (.93, .697, .4)):
        _riscos(boiar(u, v), largo, "BDF5EE")

    for i, (u, v, r) in enumerate(((.655, .656, .13), (.692, .669, .09), (.395, .684, .12), (.36, .690, .075), (.93, .722, .12), (.985, .729, .08), (.025, .707, .12))):
        x, y, z = em(u, v)
        esfera((x, y, z + r * .25), (r * 1.3, r, r * .75), ("B9B4CF", "A9A3C6")[i % 2])
    tufos = (.04, .735), (.33, .708), (.6, .674), (.96, .782), (.2, .93), (.8, .95), (.8, .572)
    for i, (u, v) in enumerate(tufos):
        mover(tufo("4DBB69", .8 if i < 6 else .5, i), em(u, v))
    flores = ((.44, .695), BRANCO), ((.485, .688), BRANCO), ((.545, .682), ROSA), ((.83, .755), ROSA), ((.885, .79), MEL), ((.945, .835), BRANCO), ((.065, .90), CORAL)
    for onde, cor in flores:
        mover(flor(cor, CORAL if cor == MEL else MEL, .62), em(*onde))
    # Livre também um pouco acima do pé: atrás da flor alta a miúda sumiria.
    s, cheio = random.Random(9), [(u, v - sobe) for u, v in (*tufos, *(onde for onde, _ in flores)) for sobe in (0, .03, .06)]
    semear(tufo("58C46F", 1, 3), [pousar(q, gira=s.uniform(-25, 25), escala=s.uniform(.24, .36)) for q in _pelos_lados(em, 14, s, .76, cheio)])
    for cor in (BRANCO, "FFD3E2"):
        semear(_florzinha(cor, MEL), [pousar(q, (s.uniform(-.2, .2), -.35, 1), s.uniform(0, 360), s.uniform(.5, .72)) for q in _pelos_lados(em, 10, s, .75, cheio)])


# ---------- a pracinha

def _deitar(contorno, alto, quina, cor):
    """Chapa deitada no chão, com `contorno` em (x, y) e o topo em `alto`."""
    return mover(placa(contorno, alto, quina, cor), (0, 0, alto / 2), (-90, 0, 0))


def _anel_de_pedra(de, ate, n, cores, alto=.05):
    """Uma volta de `n` pedras em cunha, com as cores em rodízio."""
    p, meia = [], pi / n
    arco = lambda r: [(r * math.sin(t), r * math.cos(t)) for t in np.linspace(-meia + .014 / r, meia - .014 / r, max(2, round(meia * r / .09)))]
    cunha = arredondar(arco(ate - .014) + arco(de + .014)[::-1], .05, 5)
    for i, cor in enumerate(cores):
        p += semear(_deitar(cunha, alto, .018, cor), [Matrix.Rotation(k * 2 * pi / n, 4, "Z") for k in range(i, n, len(cores))])
    return p


def _piso(raio):
    """O círculo onde ele senta: pedra clara em voltas e, no meio, uma flor das cores dos dois."""
    claro, meio, fresta = "EAE3F8", "DCD2F2", "C6B8E2"
    disco = lambda r, z, cor: girar(arredondar([(0, 0), (r, 0), (r, z), (0, z)], .015, fechado=False), cor)
    p = disco(raio - .1, .03, fresta) + disco(raio * .335, .055, claro)
    p += _anel_de_pedra(raio * .35, raio * .58, 12, (claro, meio)) + _anel_de_pedra(raio * .58, raio * .64, 36, ("FFF3E2",)) + _anel_de_pedra(raio * .64, raio * .92, 20, (meio, claro))
    p += _anel_de_pedra(raio * .92, raio, 40, ("FFF6EC",), .1)
    petala = curva([(0, .1), (.066, .18), (.084, .26), (0, .318), (-.084, .26), (-.066, .18)], fechado=True) * raio
    for i, cor in enumerate(("C3AAFA", "A6C1FF")):
        p += semear(_deitar(petala, .075, .015, cor), [Matrix.Rotation((k + i / 2) * pi / 2, 4, "Z") for k in range(4)])
    return p + _deitar(np.array([(raio * .085 * math.cos(t), raio * .085 * math.sin(t)) for t in np.linspace(0, 2 * pi, 40)[:-1]]), .08, .02, "FFE3A6")


def _poste():
    """Lampião aceso, 2,5 de altura."""
    ferro, ouro = "4A4F9C", dourado()
    p = girar(arredondar([(0, 0), (.2, 0), (.19, .12), (.09, .24), (.06, .4), (.052, 1.86), (0, 1.86)], .05, fechado=False), ferro)
    p += esfera((0, 0, .42), (.09, .09, .05), ouro, 24) + esfera((0, 0, 1.6), (.08, .08, .045), ouro, 24)
    p += girar(arredondar([(0, 1.82), (.13, 1.86), (.15, 1.93), (0, 1.93)], .03, fechado=False), ferro)
    p += girar(arredondar([(0, 1.92), (.13, 1.92), (.2, 2.26), (0, 2.26)], .02, fechado=False), material("FFE7A6", .3, brilho=.75))
    for i in range(6):
        a = (i + .5) * pi / 3
        p += tubo([(.135 * math.sin(a), -.135 * math.cos(a), 1.92), (.205 * math.sin(a), -.205 * math.cos(a), 2.27)], .02, ferro)
    p += girar(arredondar([(0, 2.44), (.05, 2.42), (.27, 2.3), (.27, 2.25), (0, 2.25)], .04, fechado=False), ferro)
    return p + esfera((0, 0, 2.47), .055, ouro, 24)


def _canteiro(centro, raio, de, ate, semente):
    """Moita baixa e florida dentro de uma guia, num arco em volta de `centro`; os ângulos partem do fundo, em graus."""
    s, a0, a1 = random.Random(semente), math.radians(de), math.radians(ate)
    ponto = lambda r, a: (centro[0] + r * math.sin(a), centro[1] + r * math.cos(a))
    volta = [ponto(raio - .4, a) for a in np.linspace(a0, a1, 24)] + [ponto(raio + .4, a) for a in np.linspace(a1, a0, 24)]
    p = tubo([(x, y, .07) for x, y in arredondar(volta, .25, 6)], .1, "FFF1E2", fechado=True)
    bolas = []
    for i, a in enumerate(np.linspace(a0, a1, round(raio * abs(a1 - a0) / .36))[1:-1]):
        bolas += [(*ponto(raio - .1 + s.uniform(-.03, .03), a), .14 + .05 * (i % 2), s.uniform(.25, .29)), (*ponto(raio + .14, a + .03), .24 + .08 * (i % 2), s.uniform(.27, .33))]
    p += copa(bolas, "4DB967")
    # Só na parte de cima: embaixo elas ficariam cravadas na guia.
    lugares = [q for q in na_casca(bolas, 60, s, .17) if q[0].z > .2]
    for i, (cor, miolo) in enumerate((("FF8DB4", MEL), (BRANCO, MEL), ("FFD15C", CORAL), ("B79BFF", "FFF3DC"))):
        p += semear(_florzinha(cor, miolo), [pousar(q, fora, s.uniform(0, 360), s.uniform(.62, .8)) for q, fora in lugares[i::4]])
    return p


def _torrinha():
    """A mais alta da cidade: telhado de chapéu e um coração na parede. 2,6 de altura."""
    p = girar(arredondar([(0, 0), (.36, 0), (.33, 1.5), (0, 1.5)], .03, fechado=False), "FFE9D6") + girar(arredondar([(0, 2.5), (.03, 2.5), (.5, 1.5), (0, 1.46)], .06, fechado=False), "E59AA6")
    p += esfera((0, 0, 2.52), .06, "FFE2A8", 20)
    t = np.linspace(0, 2 * pi, 40)[:-1]
    coracao = np.stack([16 * np.sin(t) ** 3, 13 * np.cos(t) - 5 * np.cos(2 * t) - 2 * np.cos(3 * t) - np.cos(4 * t)], 1) * .0095
    return p + mover(placa(coracao, .06, .02, "F08C9B"), (0, -.36, 1.12))


def _redonda(cor, semente):
    """Árvore de copa redonda, 2,5 de altura."""
    s = random.Random(semente)
    p = tubo(curva([(0, 0, -.2), (.02, 0, .5), (0, 0, 1.2)]), np.linspace(.15, .1, 25), "A9694A", pontas=False)
    volta = [(.46 * math.cos(a), -.1, 1.66 + .44 * math.sin(a), s.uniform(.4, .47)) for a in np.linspace(.2, 2 * pi + .2, 8)[:-1]]
    return p + copa([(0, 0, 1.66, .72), (-.12, -.42, 1.8, .46)] + volta, cor)


def ninho_praca():
    olho = Olho(2.4)
    olhar(olho)
    sol((-.95, -1.0, 1.05), 2.55, (1, .89, .74), 16)
    sol((1.2, -.9, .3), .38, (.92, .88, 1), 60)
    sol((.4, .9, .7), .6, (1, .84, .7), 30)
    ambiente("F1E9FF", .64)
    ceu((.03, "67B8F7"), (.22, "A7DAFC"), (.36, "FFE9E0"), (.47, "FFD3C2"))
    nuvem(olho.em(.16, .14, 24), 1.3, "FFF4EE", semente=3)
    nuvem(olho.em(.86, .11, 22), 1.2, "FFF4EE", semente=9)
    nuvem(olho.em(.46, .262, 42), 1.3, "FFE8E2", semente=4)

    meio = olho.chao(.5, .75)
    longe_dele = lambda x, y: np.hypot(x - meio[0], y - meio[1])
    relevo = lambda x, y: (.06 * np.sin(x * .9 + 1) * np.cos(y * .8) - .02 * np.clip(y - 2, 0, 9) ** 2) * _suave(2.7, 4.2, longe_dele(x, y))
    grama = terreno(relevo, (-9, 9), (-9, 9), manchado("8EDB79", "79CE6D", 1.6), (300, 300))
    # O caminho sai do piso, abre uma roda atrás dele e vai para a cidade.
    trilha = _ate(curva([(0, -2), (0, .6), (.3, 2.6), (.05, 5), (-.35, 9)], 8))
    ao_caminho = lambda x, y: np.minimum(trilha(x, y) - .5, np.hypot(x, y - .1) - 1.02)
    _tingir(grama, "FFF1E2", ao_caminho, .08, .05)
    _tingir(grama, "E2D8F3", ao_caminho, -.03, -.06)
    mover(_piso(2.7), meio)

    morros = [morro(olho, .02, .47, 42, (15, 8, 9), "D8DCC8"), morro(olho, .98, .465, 40, (15, 8, 9), "D2DAC4"), morro(olho, .5, .515, 34, (17, 8, 7), "C3DDB0")]
    paredes = "FFD6CC", "D5E2FF", "FFEBC4", "E2D6FA", "D2EDDD", "FFDCE6"
    telhados = "EE9F9A", "9FB4EC", "C0A4EA", "94CDBB", "F2A7BD"
    casas = ((.03, .478, .52), (.11, .476, .6), (.195, .484, .5), (.27, .5, .52), (.345, .517, .46), (.42, .523, .5), (.57, .522, .46), (.64, .518, .54), (.715, .506, .5), (.79, .488, .56), (.875, .476, .5), (.955, .474, .58))
    for i, (u, v, tam) in enumerate(casas):
        plantar(olho, morros, u, v, tam, mover(casinha(paredes[i % 6], telhados[i * 2 % 5], "C98F9A", acesa=True), giro=(0, 0, (12, -9, 7, -13)[i % 4]), escala=(1, 1, (1, 1.3, 1.1)[i % 3])))
    plantar(olho, morros, .495, .526, .52, _torrinha())
    # O resto do caminho, colado no morro.
    rumo = curva([(.507, .612), (.492, .595), (.478, .575), (.492, .555), (.497, .535)], 8)
    lados = [olho.no_morro(u + lado * larga, v, morros) for (u, v), larga in zip(rumo, np.linspace(.05, .012, len(rumo))) for lado in (-1, 1)]
    faixa = objeto([(x, y - .05, z + .03) for x, y, z in lados], [(i, i + 1, i + 3, i + 2) for i in range(0, len(lados) - 2, 2)])
    sem_sombra(pronto(faixa, material("E9E0EE", .8)))
    for i, (u, v, tam) in enumerate(((.07, .492, .3), (.155, .492, .26), (.31, .518, .27), (.38, .53, .22), (.68, .522, .26), (.755, .507, .3), (.915, .488, .3))):
        plantar(olho, morros, u, v, tam, copa([(0, 0, .7, .75), (-.6, 0, .4, .55), (.62, 0, .45, .58), (.1, 0, 1.25, .5)], ("A5D3A0", "B4DAA6")[i % 2]))

    for u, y, tam, cor in ((.02, 4.6, 1.0, "5CBF6B"), (.215, 6.2, .92, "79CC72"), (.80, 6.6, .95, "6CC76E"), (.985, 4.8, 1.05, "58BB68")):
        x = olho.em(u, 0, y)[0]
        mover(_redonda(cor, round(u * 100)), (x, y, float(relevo(np.array(x), np.array(y)))), escala=tam)
    for lado in (-1, 1):
        _canteiro(meio, 4.75, lado * 14, lado * 42, 6 + lado)
        x, y, _ = olho.chao(.5 + lado * .435, .6395)
        mover(_poste(), (x, y, 0), escala=.98)
        clarao((x, y + .3, 2.08), .75, "FFE3A0", .55)
    em = _pisar(olho, relevo)
    for i, (u, v) in enumerate(((.06, .945), (.93, .935), (.28, .965), (.02, .69), (.975, .69))):
        mover(tufo("5DBE62", .72, i), em(u, v))
    for i, (u, v) in enumerate(((.14, .955), (.86, .955), (.02, .915), (.985, .91))):
        mover(flor((ROSA, BRANCO, BRANCO, "FFD15C")[i], (MEL, MEL, MEL, CORAL)[i], .55), em(u, v))


# ---------- a noite

def _serra(olho, u, v, y, larga, cor, luar, semente):
    """Montanha com o alto em (u, v) e o luar escorrido na ponta, como neve."""
    s = random.Random(semente)
    x, _, z = olho.em(u, v, y)
    alto = z + 3
    perfil = curva([(1.5, 0), (.96, .12), (.6, .3), (.35, .56), (.155, .84), (.07, .97), (0, 1)], 8)
    raio = lambda q: np.interp(q, perfil[:, 1], perfil[:, 0])
    f = [s.uniform(0, 6) for _ in range(3)]
    onda = lambda a, r, q: r * (1 + .1 * math.sin(3 * a + f[0]) + .06 * math.sin(7 * a + f[1]))
    p = girar([(r * larga, q * alto) for r, q in perfil], material(cor, .9), onda)
    verts, n, k = [], 160, 30
    for i in range(n):
        a = i / n * 2 * pi
        pe = .62 + .07 * math.sin(a * 8 + f[2]) + .04 * math.sin(a * 5)
        for q in np.linspace(pe, 1, k):
            r = onda(a, (raio(q) + .014 * min(1, (1 - q) * 25)) * larga, q)
            verts.append((r * math.sin(a), -r * math.cos(a), q * alto + .12))
    faces = [(i * k + j, (i + 1) % n * k + j, (i + 1) % n * k + j + 1, i * k + j + 1) for i in range(n) for j in range(k - 1)]
    return sem_sombra(mover(p + pronto(objeto(verts, faces), material(luar, .85, brilho=.12)), (x, y, -3)))


def _bruma(em, largo, alto, cor, forca, tomba=0):
    """Clarão esticado: a névoa entre um plano e outro, a poeira de estrelas."""
    p = clarao(em, 1, cor, forca)
    p[0].scale, p[0].rotation_euler.y = (largo, 1, alto), math.radians(tomba)
    return p


def ninho_noite():
    olho = Olho(2.3)
    olhar(olho)
    ceu((.03, "101A58"), (.22, "243084"), (.38, "4B41AC"), (.5, "8468D2"), (.58, "B795E8"))
    for u, v, largo, alto, cor, forca in ((.95, .08, 26, 9, "8A5FE6", .42), (.7, .15, 26, 10, "A763DD", .34), (.46, .205, 26, 9, "6C78F4", .36), (.2, .28, 26, 9, "8A5FE6", .32)):
        _bruma(olho.em(u, v, 130), largo, alto, cor, forca, -28)
    s = random.Random(23)
    pontos = [olho.em(s.random(), s.uniform(.015, .44), 120) for _ in range(80)]
    # Mais juntas na faixa de poeira, que atravessa o céu.
    pontos += [olho.em(t, .335 - .27 * t + s.gauss(0, .035), 120) for t in (s.random() for _ in range(70))]
    for i, (raio, cor) in enumerate(((.1, "CBD4FF"), (.15, "FFF6DC"), (.21, "FFFFFF"))):
        sem_sombra(semear(esfera((0, 0, 0), raio, aceso(cor), 12), [Matrix.Translation(Vector(q)) for q in pontos[i::3 + i * 2]]))
    for u, v, tam in ((.07, .115, 2.4), (.4, .075, 2.0), (.9, .10, 3.0), (.63, .375, 2.0), (.97, .36, 2.4), (.06, .3, 1.8)):
        mover(inflar(contorno_estrela(4, .3, .1, .05), .06, aceso("FFF3C4")), olho.em(u, v, 118), escala=tam)

    lua = olho.em(.265, .378, 60)
    clarao((lua[0], 68, lua[2]), 17, "8FA6FF", .55)
    clarao((lua[0], 66, lua[2]), 8.4, "FFF0C6", .65)
    esfera(lua, 4.1, material("FFF1C9", .8, brilho=.66), 128)
    for a, b, r in ((-1.4, 1.5, .85), (1.5, .6, .65), (-.2, -1.6, .75), (1.5, 2.3, .4), (-2.4, -.5, .5), (1.9, -1.6, .45)):
        fundo = math.sqrt(4.1 ** 2 - a * a - b * b)
        mover(esfera((0, 0, 0), (r, r * .85, .1), material("FFDFA0", .8, brilho=.62)), (lua[0] + a, 60 - fundo, lua[2] + b),
              [math.degrees(q) for q in Vector((a, -fundo, b)).to_track_quat("Z", "Y").to_euler()])

    for i, (u, v, y, larga) in enumerate(((.7, .392, 54, 11), (.93, .415, 50, 10), (.5, .44, 48, 8), (1.12, .4, 52, 11), (.06, .43, 50, 10), (.33, .462, 46, 7))):
        _serra(olho, u, v, y, larga, ("6260C8", "5A58BF")[i % 2], ("C3C0FB", "B7B6F6")[i % 2], i + 1)
    _bruma(olho.em(.5, .525, 34), 17, 2.8, "C3AEFF", .6)
    morros = [morro(olho, .06, .5, 30, (13, 7, 7), "5550AE"), morro(olho, .95, .495, 28, (13, 7, 7), "4F4BA8"), morro(olho, .5, .54, 24, (13, 6, 5), "4F5CB0")]
    for i, (u, v, tam) in enumerate(((.02, .54, .62), (.09, .545, .44), (.155, .55, .54), (.225, .553, .36), (.29, .558, .28), (.69, .557, .3), (.75, .552, .42), (.82, .545, .54), (.89, .545, .42), (.965, .54, .64))):
        # Enterrados até a saia: o tronco vermelho não combina com o luar.
        plantar(olho, morros, u, v, tam, mover(pinheiro(("2F5B96", "2A5089")[i % 2]), (0, 0, -.72)))
    _bruma(olho.em(.5, .6, 9), 9, 1.1, "A9B4FF", .42)

    colina = lambda x, y: .07 * np.sin(x * 1.0 + .5) * np.cos(y * .8) - .03 * np.clip(y - .5, 0, 9) ** 2
    relva = terreno(colina, (-9, 9), (-9, 7), manchado("4A9FAE", "3C8CA3", 1.7), (200, 200))
    x0, y0, _ = olho.chao(.5, .75)
    _tingir(relva, "7CCBCB", lambda x, y: np.hypot((x - x0) * .8, y - y0), 4.2, 0)
    em = _pisar(olho, colina)
    for i, (u, y, tam) in enumerate(((.0, .7, .7), (.17, 1.0, .5), (.8, .9, .56), (.99, .6, .74))):
        x = olho.em(u, 0, y)[0]
        mover(moita(("2E7C93", "34879A")[i % 2], tam, i + 3), (x, y, float(colina(np.array(x), np.array(y)))))
    tufos, flores = ((.05, .70), (.31, .69), (.70, .688), (.965, .70), (.1, .90), (.88, .92), (.3, .965)), ((.04, .86), (.16, .93), (.95, .875), (.81, .955), (.36, .675), (.66, .672))
    for i, (u, v) in enumerate(tufos):
        mover(tufo("55B4B6", .78, i), em(u, v))
    semear(tufo("74CDC9", 1, 3), [pousar(q, gira=s.uniform(-25, 25), escala=s.uniform(.26, .4)) for q in _pelos_lados(em, 28, s, .69, [*tufos, *flores])])
    for i, (u, v) in enumerate(flores):
        cor = ("D9CCFF", "FFB3D6", "BFE0FF")[i % 3]
        mover(flor(material(cor, .45, brilho=.14), material("FFE08A", .4, brilho=.5), .6, "2F8590"), em(u, v))
    for u, v in ((.06, .47), (.3, .51), (.42, .56), (.13, .585), (.72, .5), (.63, .575), (.93, .47), (.87, .6), (.03, .655), (.97, .645), (.52, .6), (.24, .635)):
        q = olho.em(u, v, -1.6)
        clarao(q, .2, "FFE97E", .8)
        sem_sombra(esfera(q, .034, aceso("FFFBD0"), 20))

    sol((-.8, .55, 1.1), 1.7, (.8, .86, 1), 25)
    sol((-.5, -1.1, 1.0), 1.25, (.76, .82, 1), 40)
    ambiente("93A4F4", .6)
