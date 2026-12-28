"""O que o casal compra e o que faz junto: a lista de mercado, os tipos de programa e o sorteio."""
import numpy as np

from pecas import *

CASCA, MIOLO, PAPELAO, TOMATE = "D98A3D", "FFE6B8", "D9A56C", "F0574A"


# ---------- mercado

def pao():
    """A fatia, de frente: a casca em volta e o miolo claro."""
    fatia = curva([(-.98, .5), (-.86, .98), (-.3, 1.12), (.3, 1.12), (.86, .98), (.98, .5), (.8, .16), (.84, -.98), (0, -1.05), (-.84, -.98), (-.8, .16)], fechado=True)
    miolo = mover(inflar(fatia * .84, .1, MIOLO, borda=.75, fundo=.2), (0, -.31, .01))
    furos = []
    for x, z, r in ((-.32, .52, .07), (.36, .3, .09), (-.1, -.12, .06), (.3, -.5, .06), (-.4, -.52, .08)):
        furos += esfera((x, -.4, z), (r, .02, r * .8), "F2CB8C")
    return mover(placa(fatia, .62, .2, CASCA) + miolo + furos, giro=(0, -7, 0))


def leite():
    caixinha = arredondar([(-.68, -1.2), (.68, -1.2), (.68, .42), (.14, .86), (.14, 1.22), (-.14, 1.22), (-.14, .86), (-.68, .42)], .09)
    faixa = caixa((0, 0, -.5), (1.4, 1.28, .84), .06, CEU)
    pingo = mover(gota((0, 0, 0), .62, BRANCO), (0, -.62, -.47), escala=(1, .28, 1))
    tampa = mover(girar(arredondar([(0, 0), (.24, 0), (.24, .2), (0, .2)], .06, fechado=False), AZUL), (.41, -.12, .62), (0, 51, 0))
    return placa(caixinha, 1.22, .08, BRANCO) + faixa + pingo + tampa


def _ovo(cor):
    return girar([(.4 * math.sin(t) * (1 + .16 * math.cos(t) * -1), .54 * math.cos(t)) for t in np.linspace(0, pi, 40)], cor, voltas=64)


def ovos():
    ninhos, claros = [], ("F6C9A0", "FFF3E2", "EDB78A")
    for i, x in enumerate((-.74, 0, .74)):
        ninhos += mover(_ovo(claros[i]), (x, 0, .32 + (.05 if i == 1 else 0)), (0, (6, 0, -8)[i], 0))
    berco = arredondar([(-1.2, -.62), (1.2, -.62), (1.32, .12), (.98, .02), (.74, -.1), (.5, .02), (.37, .12), (.24, .02), (0, -.1), (-.24, .02), (-.37, .12), (-.5, .02), (-.74, -.1), (-.98, .02), (-1.32, .12)], .12)
    return ninhos + placa(berco, 1.02, .12, "8FA6D8")


def cafe():
    caneca = girar(arredondar([(0, -.82), (.74, -.82), (.84, .62), (.72, .62), (.66, .4), (0, .4)], .1, fechado=False), CORAL)
    liquido = girar([(0, .46), (.7, .46), (.7, .4)], "5A3222")
    asa = tubo(curva([(.74, 0, .34), (1.18, 0, .3), (1.24, 0, -.16), (.98, 0, -.46), (.72, 0, -.42)]), .13, CORAL)
    fumaca = []
    for x, y, alto in ((-.26, .1, .9), (.2, -.06, 1.06)):
        z = np.linspace(.74, .74 + alto * .62, 26)
        fumaca += tubo([(x + .11 * math.sin((q - .74) * 7.5), y, q) for q in z], np.concatenate([np.linspace(.03, .085, 13), np.linspace(.085, .03, 13)]), BRANCO)
    return mover(caneca + liquido + asa + coracao((0, -.8, -.12), .36, BRANCO), giro=(0, 0, -16)) + fumaca


def feira():
    """A sacola de papel cheia: a lista de mercado."""
    sacola = arredondar([(-.86, -1.2), (.86, -1.2), (.96, .3), (-.96, .3)], .08)
    boca = mover(placa(arredondar([(-.9, -.06), (.9, -.06), (.9, .06), (-.9, .06)], .05), 1.04, .05, "8C5F36"), (0, 0, .28))
    baguete = mover(fundir(esfera((0, 0, 0), (.24, .24, .98), "E6A14B") + esfera((0, 0, .5), (.25, .25, .5), "E6A14B"), "E6A14B"), (-.5, .12, .62), (0, -13, 0))
    cortes = []
    for z in (.72, .98, 1.24):
        cortes += mover(tubo([(-.13, 0, -.05), (.13, 0, .05)], .04, MIOLO), (-.58 - (z - .72) * .23, -.13, z), (0, -13, 0))
    folha = curva([(0, 0), (.24, .34), (.27, .74), (0, 1.06), (-.27, .74), (-.24, .34)], fechado=True)
    verdura = []
    for x, y, g, e in ((.12, .16, -14, .98), (.4, .2, 12, 1.0), (.2, .02, 4, .82)):
        verdura += mover(inflar(folha, .13, FOLHA, borda=.5), (x, y, .2), (0, g, 0), e)
    tomate = esfera((.52, -.18, .44), (.36, .34, .33), TOMATE)
    selo = mover(coracao((0, 0, 0), .4, BRANCO, .2), (0, -.55, -.5))
    return placa(sacola, 1.08, .08, PAPELAO) + boca + baguete + cortes + verdura + tomate + selo


# ---------- programas

def pipoca():
    perfil = arredondar([(0, -1.18), (.62, -1.18), (.9, .3), (.8, .34), (0, .3)], .05, fechado=False)
    listra = lambda lado: lambda a, r, z: r * (1 + .012 * math.copysign(1, lado * math.cos(a * 7)))
    balde = girar(perfil, TOMATE, listra(1), voltas=252) + girar(perfil, BRANCO, listra(-1), voltas=252)
    aba = tubo([(.9 * math.sin(t), -.9 * math.cos(t), .32) for t in np.linspace(0, 2 * pi, 90)[:-1]], .07, BRANCO, fechado=True)
    estouradas, amarelos = [], ("FFF4D2", "FFE9AE", "FFD978")
    for i in range(30):
        f = (i + .5) / 30
        r, a = .86 * math.sqrt(f), i * 2.39996
        em, tam = (r * math.cos(a), r * math.sin(a), .4 + .52 * (1 - f)), .2 + .03 * (i % 3)
        for k in range(4):
            b = i + k * 1.7
            estouradas += esfera((em[0] + tam * .5 * math.cos(b), em[1] + tam * .5 * math.sin(b), em[2] + tam * .45 * math.sin(b * 1.9)), tam * (.62 + .08 * (k % 2)), amarelos[(i + (k == 3)) % 3])
    solta = esfera((.62, -.5, 1.16), .15, amarelos[0]) + esfera((.76, -.46, 1.24), .13, amarelos[1]) + esfera((.63, -.42, 1.32), .13, amarelos[0])
    return balde + aba + estouradas + solta


def pizza():
    fatia = arredondar([(-.98, .72), (.98, .72), (0, -1.24)], .16)
    queijo = mover(inflar(fatia, .15, "FFC744", borda=.72, fundo=.3), (0, -.08, 0))
    pingos = tubo([(-.42, -.12, -.3), (-.42, -.12, -.72)], .13, "FFC744") + tubo([(.52, -.12, -.1), (.52, -.12, -.44)], .12, "FFC744")
    queijo = fundir(queijo + pingos, "FFC744", grao=.03, suave=6)
    borda = tubo(curva([(-1.08, 0, .74), (-.6, 0, .92), (0, 0, .98), (.6, 0, .92), (1.08, 0, .74)]), .24, "D98A3D")
    rodelas = []
    for x, z, r in ((-.4, .38, .25), (.38, .3, .23), (-.02, -.34, .24)):
        rodelas += esfera((x, -.24, z), (r, .07, r), "D8402F") + esfera((x - .07, -.3, z + .06), (r * .3, .03, r * .3), "F27B66")
    folha = curva([(0, -.16), (.1, 0), (0, .2), (-.1, 0)], fechado=True)
    manjericao = mover(inflar(folha, .05, FOLHA, borda=.5), (.08, -.27, .52), (0, 40, 0), 1.2) + mover(inflar(folha, .05, FOLHA, borda=.5), (.2, -.26, -.06), (0, -50, 0), 1.1)
    return mover(placa(fatia * .98, .22, .08, "E9A95A") + queijo + borda + rodelas + manjericao, giro=(0, 14, 0))


def tenis():
    """De lado, como ele traria na boca."""
    cano = curva([(-1.02, -.46), (-1.1, .16), (-1.04, .86), (-.66, .94), (-.36, .66), (.06, .4), (.56, .24), (.98, .04), (1.16, -.46)], passos=10)
    pano = inflar(np.vstack([cano, [(.6, -.54), (-.6, -.54)]]), .5, AZUL, borda=.7, fundo=.4)
    boca = mover(esfera((0, 0, 0), (.3, .27, .1), "1B3FA8"), (-.84, 0, .9), (0, 12, 0))
    sola = placa(retangulo(2.5, .4, .19, .06, -.62), 1.1, .12, BRANCO)
    risca = placa(retangulo(2.54, .09, .04, .06, -.62), 1.13, .03, CORAL)
    bico = esfera((.8, 0, -.3), (.44, .49, .3), BRANCO)
    cadarco = []
    for x, z in ((-.3, .62), (.0, .44), (.31, .33)):
        cadarco += tubo([(x + .05 * math.cos(t), -.4 * math.cos(t), z - .06 + .15 * math.sin(t)) for t in np.linspace(0, pi, 16)], .066, BRANCO)
    onda = tubo(curva([(-.92, -.49, -.14), (-.5, -.52, -.2), (-.02, -.51, -.02), (.26, -.46, .14)]), np.linspace(.05, .1, 37), MEL)
    return mover(pano + boca + sola + risca + bico + cadarco + onda, giro=(0, -12, 0))


def dado():
    """O sorteio."""
    lado, corpo = .84, caixa((0, 0, 0), (1.68, 1.68, 1.68), .3, BRANCO)
    d = .42
    faces = {
        "frente": [(-d, d), (d, d), (0, 0), (-d, -d), (d, -d)],
        "direita": [(-d, d), (0, 0), (d, -d)],
        "alto": [(-d, -d), (d, d)],
    }
    pintas = []
    for x, z in faces["frente"]:
        pintas += esfera((x, -lado, z), (.17, .05, .17), CORAL)
    for y, z in faces["direita"]:
        pintas += esfera((lado, y, z), (.05, .17, .17), AZUL) + esfera((-lado, y, z), (.05, .17, .17), AZUL)
    for x, y in faces["alto"]:
        pintas += esfera((x, y, lado), (.17, .17, .05), ROXO)
    return mover(corpo + pintas, giro=(0, -10, 0))


OBJETOS = dict(pao=pao, leite=leite, ovos=ovos, cafe=cafe, feira=feira, pipoca=pipoca, pizza=pizza, tenis=tenis, dado=dado)
