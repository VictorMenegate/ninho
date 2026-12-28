"""O que o sentado e o de pé têm igual, vistos de frente: as pernas da frente e o peito. As medidas são as do sentado, com o meio dele no EIXO."""
from cabeca import CLARO, PATA, espelho, linha, pelagem, roda
from tracado import elipse, fios, fita, forma, franja

EIXO = 348
SOME = CLARO + "00"
PELO = pelagem(EIXO, 500, 320)
# A luz vem de trás: os dois lados do corpo clareiam por igual, e a perna continua a luz do tronco.
LADOS = linha(184, 0, 512, 0, (0, CLARO), (.22, SOME), (.78, SOME), (1, CLARO))


def dedos(d, onde, pata, lista):
    """Os riscos entre os dedos: (x, y, quanto abre)."""
    for x, y, c in lista:
        d.f(onde, fios([((x - c, y), (x - c * 2, y + 13), (x, y + 28), 6)]), "#9A5426", dentro=pata, alfa=.75)


def pernas(d, contorno, pata):
    """As da frente: a pata, no osso [pata], por baixo e a perna, em braco_e, por cima, clara do lado de fora e na sombra do lado de dentro."""
    f = d.f
    f(pata, forma([(319, 604), (315, 634), (301, 653), (281, 662), (259, 660), (239, 663), (219, 661), (201, 651), (190, 632), (194, 608), (211, 588), (273, 584)]),
      linha(195, 600, 337, 664, *PATA), id="pata_e")
    dedos(d, pata, "pata_e", [(223, 634, 3), (252, 636, 0), (281, 634, -3)])
    if pata != "braco_e":
        d.espelhar(pata, pata[:-1] + "d", EIXO)
    d.peca("braco_e", "braco_e", contorno, PELO, [(12.6, 9)], guias=[(215, 500, 104), (268, 560, 90)], semente=5,
           veus=[(LADOS, .85), (linha(203, 596, 259, 548, (0, CLARO), (1, SOME)), .9), (roda(337, 548, 104, (0, "#BE7236"), (.5, "#C67C3C88"), (1, "#D1833E00")), .6),
                 (linha(0, 540, 0, 640, (0, SOME), (1, CLARO)), .8)])
    # Embaixo o pelo cai em pontas sobre a pata.
    f("braco_e", franja([(195, 600), (209, 578), (266, 570), (307, 578), (313, 600)], [((301, 634), (287, 616)), ((269, 644), (255, 620)), ((237, 642), (223, 616)), ((205, 634), (195, 600))]),
      linha(0, 584, 0, 640, (0, "#FAD59E00"), (.5, "#FAD59E"), (1, CLARO)))
    d.espelhar("braco_e", "braco_d", EIXO)


def peito(d, sobe=0):
    """O pelo desce dos ombros para o meio e acaba em pontas mais claras, na sombra da cabeça. [sobe] é quanto ele fica acima do lugar do sentado."""
    f = d.f
    p = lambda *pontos: [(x, y - sobe) for x, y in pontos]
    alto = p((262, 438), (244, 396), (246, 348), (274, 306))
    dentes = [p(*dente) for dente in (((412, 488), (398, 464)), ((380, 524), (367, 492)))]
    pelo = franja([*alto, *p((EIXO, 284)), *espelho(alto[::-1], EIXO)], [*dentes, (*p((EIXO, 552)), None)], EIXO)
    f("tronco", pelo, PELO, id="peito")
    f("tronco", pelo, linha(0, 400 - sobe, 0, 550 - sobe, (0, SOME), (1, CLARO)), alfa=.75)
    for pontos, largura, cor, alfa in (  # por onde passa, largura, cor, força
        (p((300, 316), (289, 370), (310, 420), (330, 480)), 30, "#CC8445", .3),
        (p((266, 336), (260, 384), (282, 428), (306, 480)), 28, CLARO, .5),
        (p((338, 300), (322, 360), (341, 430), (347, 532)), 24, CLARO, .6),
    ):
        d.par(EIXO, "tronco", fita(pontos, largura), linha(0, pontos[0][1], 0, pontos[-1][1], (0, cor + "00"), (.4, cor), (1, cor)), dentro="peito", alfa=alfa)
    # Sombra da cabeça no pescoço: escura debaixo do queixo, sem apagar o pelo claro dos lados.
    f("tronco", elipse(EIXO, 286 - sobe, 170, 170), roda(EIXO, 286 - sobe, 170, (0, "#A05A27"), (.45, "#AD6730EE"), (.68, "#C0773A99"), (.86, "#D1833E33"), (1, "#E2A15900")), dentro="tronco", alfa=.85)
