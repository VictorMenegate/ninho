"""Ícones do app: abas, botões, datas e recompensas."""
import numpy as np

from pecas import *


def pata():
    dedos = [(-.74, .3), (-.27, .72), (.27, .72), (.74, .3)]
    luva = esfera((0, 0, -.3), (.88, .42, .72), MEL)
    for x, z in dedos:
        luva += esfera((x, 0, z), (.34, .38, .38), MEL)
    return fundir(luva, MEL, grao=.045) + patinha((0, -.36, -.22), 1.02, "FF7F86", .12)


def lapis():
    def faces(a, r, z):
        dobra = (a + pi / 6) % (pi / 3) - pi / 6
        return r * min(1.04, .93 / math.cos(dobra)) if r > .43 and -.7 < z < .8 else r

    corpo = girar([(.44, z) for z in np.linspace(-.72, .82, 12)], MEL, faces)
    ponta = girar(arredondar([(0, -1.42), (.12, -1.36), (.465, -.7), (.42, -.66), (0, -.66)], .05, fechado=False), CREME)
    grafite = girar(arredondar([(0, -1.62), (.09, -1.58), (.21, -1.2), (0, -1.16)], .08, fechado=False), AZUL)
    anel = girar(arredondar([(0, .76), (.49, .76), (.49, 1.06), (0, 1.06)], .06, fechado=False), PRATA)
    borracha = girar(arredondar([(0, 1.0), (.45, 1.0), (.45, 1.5), (0, 1.5)], .26, fechado=False), CORAL)
    return mover(corpo + ponta + grafite + anel + borracha, giro=(0, 42, 0))


def ossinho():
    return mover(osso(OURO, 1.35, .27, .38), giro=(0, -38, 0))


def calendario():
    folha = placa(retangulo(1.9, 1.85, .34), .42, .1, BRANCO)
    topo = placa(arredondar([(-.98, .35), (.98, .35), (.98, 1), (-.98, 1)], .3), .5, .1, CORAL)
    argolas = []
    for x in (-.5, .5):
        argolas += tubo([(x, -.06 + .3 * math.cos(t), .95 + .27 * math.sin(t)) for t in np.linspace(0, 2 * pi, 30)[:-1]],
                        .085, NOITE, fechado=True)
    return folha + topo + argolas + coracao((0, -.2, -.33), .5, AZUL)


def coracao_grande():
    return inflar(contorno_coracao(1), .42, CORAL, borda=.35)


def estrela():
    return inflar(contorno_estrela(5, 1.1, .58, .3), .4, MEL, borda=.35)


def sacola():
    corpo = placa(arredondar([(-.8, -.85), (.8, -.85), (.92, .75), (-.92, .75)], .22), .95, .14, VERDE)
    alcas = []
    for y in (-.3, .3):
        alcas += tubo([(.42 * math.cos(t), y, .7 + .62 * math.sin(t)) for t in np.linspace(0, pi, 30)], .085, MEL)
    return corpo + alcas + patinha((0, -.49, -.05), .82, BRANCO, .1)


def envelope():
    corpo = placa(retangulo(2.1, 1.5, .26), .34, .13, "FFF6E6")
    dobras = tubo([(-.9, -.17, -.62), (-.16, -.17, .02)], .03, "EBCB98") + tubo([(.9, -.17, -.62), (.16, -.17, .02)], .03, "EBCB98")
    aba = mover(placa(arredondar([(-1.0, .74), (1.0, .74), (0, -.3)], .42), .16, .05, "FFD98F"), (0, -.2, 0))
    return corpo + dobras + aba + coracao((0, -.32, -.1), .46, CORAL)


def presente():
    corpo = caixa((0, 0, -.35), (1.55, 1.55, 1.15), .16, CORAL)
    tampa = caixa((0, 0, .32), (1.78, 1.78, .42), .15, "FF7466")
    fitas = caixa((0, 0, -.35), (.36, 1.6, 1.16), .06, MEL) + caixa((0, 0, .32), (.36, 1.83, .46), .06, MEL)
    fitas += caixa((0, 0, -.35), (1.6, .36, 1.16), .06, MEL) + caixa((0, 0, .32), (1.83, .36, .46), .06, MEL)
    lacos = espelhar(mover(tubo(curva([(0, 0, 0), (.42, 0, .42), (.75, 0, .3), (.62, 0, .02), (0, 0, 0)]), .13, MEL), (0, 0, .62),
                           escala=(1, 1.7, 1)))
    return corpo + tampa + fitas + lacos + esfera((0, 0, .64), (.2, .24, .19), MEL)


def engrenagem():
    pontos = []
    for i in range(8):
        for g, r in ((-15, .74), (-10, 1.05), (10, 1.05), (15, .74)):
            a = math.radians(i * 45 + g)
            pontos.append((r * math.sin(a), r * math.cos(a)))
    roda = placa([arredondar(pontos, .13), redondo(.36)], .5, .11, "8C9CCB")
    anel = tubo([(.44 * math.cos(t), -.2, .44 * math.sin(t)) for t in np.linspace(0, 2 * pi, 60)[:-1]], .13, MEL, fechado=True)
    return roda + anel


def lista():
    """O que um pediu ao outro. Só duas linhas, grossas: na barra ela aparece com 30 px."""
    prancheta = placa(retangulo(2.0, 2.2, .42), .3, .13, MADEIRA)
    papel = mover(placa(retangulo(1.64, 1.72, .26), .12, .05, BRANCO), (0, -.17, -.12))
    clipe = mover(placa(retangulo(1.0, .4, .19), .36, .13, AZUL), (0, -.15, .98)) + mover(esfera((0, 0, 0), (.3, .17, .26), AZUL), (0, -.15, 1.17))
    visto = tubo([(-.6, -.3, .3), (-.42, -.3, .11), (-.1, -.3, .52)], .125, VERDE)
    linhas = tubo([(.2, -.27, .3), (.56, -.27, .3)], .1, PRATA) + tubo([(.2, -.27, -.46), (.56, -.27, -.46)], .1, PRATA)
    return prancheta + papel + clipe + visto + linhas + coracao((-.36, -.27, -.44), .36, CORAL)


def fogo():
    fora = curva([(.12, 1.25), (.3, .75), (.52, .5), (.68, .62), (.9, .1), (.78, -.55), (.35, -.92), (-.35, -.92), (-.78, -.55),
                  (-.86, 0), (-.62, .5), (-.18, .85)], fechado=True)
    dentro = curva([(.08, .32), (.3, .02), (.5, -.3), (.4, -.68), (0, -.82), (-.4, -.68), (-.52, -.3), (-.28, .02)], fechado=True)
    chama = inflar(fora, .42, "FF6B35", borda=.35)
    miolo = mover(inflar(dentro, .16, "FFD04F", borda=.35), (0, -.36, 0))
    return chama + miolo + carinha((0, -.52, -.42), .62)


def mala():
    corpo = caixa((0, 0, 0), (2.05, .8, 1.4), .26, AZUL)
    cintas = caixa((-.55, 0, 0), (.24, .86, 1.45), .1, MEL) + caixa((.55, 0, 0), (.24, .86, 1.45), .1, MEL)
    alca = tubo(arredondar([(-.38, 0, .66), (-.38, 0, 1.02), (.38, 0, 1.02), (.38, 0, .66)], .2, fechado=False), .1, NOITE)
    pes = esfera((-.7, 0, -.72), .13, NOITE) + esfera((.7, 0, -.72), .13, NOITE)
    return corpo + cintas + alca + pes + coracao((0, -.43, -.02), .29, BRANCO)


def alianca():
    def anel():
        return girar(np.array([(.62 + .13 * math.cos(t), .19 * math.sin(t)) for t in np.linspace(0, 2 * pi, 28)]), material(OURO, .25, .2))

    tras = mover(anel(), (.38, .16, -.12), (90, 0, 24))
    frente = mover(anel(), (-.38, -.1, 0), (90, 0, -24))
    pedra = girar(arredondar([(0, 0), (.3, .3), (.2, .44), (0, .44)], .06, fechado=False), CEU, voltas=8)
    return tras + frente + mover(pedra, (-.38, -.1, .72))


def lua():
    t = np.linspace(-2.25, 2.25, 26)
    fora = np.stack([-np.cos(t), np.sin(t)], 1)
    x, z = fora[-1]
    u = np.linspace(1.75, -1.75, 20)
    dentro = np.stack([x + .5 * (math.cos(1.75) - np.cos(u)), z * .97 * np.sin(u) / math.sin(1.75)], 1)
    corpo = inflar(arredondar(np.vstack([fora, dentro[1:-1]]), .12, 4), .36, "FFD766", borda=.4)
    return corpo + mover(carinha((0, 0, 0), .5, dormindo=True), (-.44, -.37, -.08)) \
        + mover(inflar(contorno_estrela(5, .36, .19, .1), .14, CEU), (.62, 0, .12))


def sol():
    raios = []
    for i in range(10):
        raio = inflar(arredondar([(-.23, .7), (.23, .7), (.06, 1.2), (-.06, 1.2)], .14), .17, "FF9A3D", borda=.6)
        raios += mover(raio, giro=(0, i * 36, 0))
    return raios + esfera((0, 0, 0), (.78, .42, .78), "FFCB3D") + carinha((0, -.41, 0), .78)


def balao():
    perfil = [(.8 * math.sin(t) * (1 - .1 * math.cos(t) ** 2 + .06 * math.cos(t)), .92 * math.cos(t) - (.12 if t > 2 else 0) * (t - 2))
              for t in np.linspace(0, pi, 50)]
    bexiga = girar(perfil, CORAL)
    no = girar(arredondar([(0, -.96), (.09, -1.0), (.24, -1.22), (0, -1.22)], .05, fechado=False), "D8443A")
    fio = tubo([(.08 * math.sin(k * 9), 0, -1.2 - k * .75) for k in np.linspace(0, 1, 40)], .042, BRANCO)
    return mover(bexiga + no + fio + coracao((0, -.8, .05), .36, "FFC9C2", .2), giro=(0, 8, 0))


def borboleta():
    cima = curva([(.05, .1), (.35, .72), (.88, .95), (1.12, .6), (.9, .16), (.45, -.04)], fechado=True)
    baixo = curva([(.05, -.02), (.5, -.08), (.85, -.3), (.72, -.78), (.36, -.82), (.12, -.4)], fechado=True)
    asa = inflar(cima, .14, LARANJA, borda=.5) + inflar(baixo, .13, CORAL, borda=.5)
    asa += esfera((.78, -.13, .56), (.17, .05, .17), "FFE9A8") + esfera((.5, -.12, -.45), (.13, .05, .13), "FFE9A8")
    asa += tubo(curva([(.04, -.05, .5), (.12, -.05, .8), (.32, -.05, .98)]), .035, NOITE) + esfera((.34, -.05, 1.0), .075, NOITE)
    asas = espelhar(mover(asa, giro=(0, 0, -20)))
    corpo = tubo([(0, 0, z) for z in np.linspace(-.62, .3, 12)], np.linspace(.08, .16, 12), NOITE) + esfera((0, 0, .44), .2, NOITE)
    return mover(asas + corpo, giro=(0, 12, 0))


def moldura():
    # O furo vai de 22% a 78% do quadro e a moldura inteira ocupa 88%: em medidas daqui, .56 e .88.
    fora, furo = .88, .56
    madeira = placa([retangulo(fora, fora, .12), retangulo(.63, .63, .05)], .13, .04, MEL)
    passe = mover(placa([retangulo(.68, .68, .05), retangulo(furo, furo, .035)], .09, .02, BRANCO), (0, -.012, 0))
    cantos = []
    for x in (-1, 1):
        for z in (-1, 1):
            cantos += coracao((x * .357, -.075, z * .357), .045, CORAL)
    return madeira + passe + cantos


def camera():
    corpo = caixa((0, 0, -.12), (2.1, .8, 1.36), .26, CORAL)
    corpo += caixa((0, 0, -.16), (2.13, .83, .54), .25, BRANCO)
    corpo += caixa((.02, 0, .62), (.78, .62, .4), .14, CORAL)
    botao = girar(arredondar([(0, 0), (.2, 0), (.2, .2), (0, .2)], .08, fechado=False), MEL)
    corpo += mover(botao, (-.72, 0, .52))
    # Aros para fora, um dentro do outro, até o vidro.
    def aro(raio, y, grosso, cor):
        return tubo([(raio * math.cos(t), y, -.14 + raio * math.sin(t)) for t in np.linspace(0, 2 * pi, 60)[:-1]], grosso, cor, fechado=True)
    lente = aro(.5, -.5, .13, MEL) + esfera((0, -.4, -.14), (.5, .2, .5), NOITE) + esfera((0, -.5, -.14), (.33, .17, .33), CEU)
    lente += esfera((-.13, -.66, .0), (.09, .04, .09), BRANCO)
    return corpo + lente + esfera((.74, -.36, .36), (.13, .1, .1), "FFE9A8")


def _figurinha():
    borda = inflar(contorno_estrela(5, .74, .42, .2), .14, BRANCO, borda=.6)
    return borda + mover(inflar(contorno_estrela(5, .56, .3, .16), .17, MEL, borda=.4), (0, -.08, 0))


def album():
    capa = placa(retangulo(1.72, 2.06, .24), .52, .1, CEU)
    folhas = mover(placa(retangulo(1.62, 1.92, .16), .36, .05, BRANCO), (.1, 0, 0))
    lombada = mover(placa(retangulo(.36, 2.08, .14), .56, .1, AZUL), (-.74, 0, 0))
    return capa + folhas + lombada + mover(mover(_figurinha(), (.16, -.26, .02)), giro=(0, 8, 0))


def livro():
    """O álbum deitado no chão da casa, com as folhas à mostra."""
    capas = []
    for y in (-.22, .22):
        capas += mover(placa(retangulo(1.8, 2.06, .2), .13, .06, CEU), (.04, y, 0))
    folhas = mover(placa(retangulo(1.62, 1.86, .1), .34, .03, "FFF6E4"), (.04, 0, 0))
    lombada = mover(placa(retangulo(.34, 2.08, .14), .6, .13, AZUL), (-.8, 0, 0))
    figurinha = mover(mover(_figurinha(), giro=(0, 8, 0)), (.16, -.27, .02))
    return mover(mover(capas + folhas + lombada + figurinha, giro=(-90, 0, 0)), giro=(0, 0, 24))


def aviao():
    """De papel, subindo: é a aba de mandar."""
    def folha(a, b, cor, fundo):
        # O bico é fino: a quina grossa das outras chapas se cruzaria nele.
        return mover(placa(arredondar([(1.15, 1.05), a, b], .34), .26, .05, cor), (0, fundo, 0))

    asas = folha((-1.35, .5), (-.5, -.3), CEU, .2) + folha((-.18, -.36), (.42, -1.3), CEU, -.2)
    return asas + folha((-.5, -.12), (-.36, -1.02), AZUL, 0) + mover(coracao((0, 0, 0), .32, CORAL), (-.34, .02, .33), (0, -14, 0))


OBJETOS = dict(pata=pata, lapis=lapis, ossinho=ossinho, fogo=fogo, calendario=calendario, coracao=coracao_grande, estrela=estrela, sacola=sacola,
               envelope=envelope, presente=presente, engrenagem=engrenagem, lista=lista, mala=mala, alianca=alianca,
               lua=lua, sol=sol, balao=balao, borboleta=borboleta, moldura=moldura,
               camera=camera, album=album, livro=livro, aviao=aviao)
