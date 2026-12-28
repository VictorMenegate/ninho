"""Ferramentas de traço: curva suave por pontos e contorno com tufos de pelo."""
import math
import random


def suave(pontos, fechado=True, tensao=1.0):
    """Curva que passa pelos pontos (Catmull-Rom), devolvida como lista de cúbicas."""
    n = len(pontos)
    pega = (lambda i: pontos[i % n]) if fechado else (lambda i: pontos[max(0, min(n - 1, i))])
    curvas = []
    for i in range(n if fechado else n - 1):
        a, b, c, d = pega(i - 1), pega(i), pega(i + 1), pega(i + 2)
        k = tensao / 6
        curvas.append((b, (b[0] + (c[0] - a[0]) * k, b[1] + (c[1] - a[1]) * k),
                       (c[0] - (d[0] - b[0]) * k, c[1] - (d[1] - b[1]) * k), c))
    return curvas


def _amostras(curvas, por=16):
    pts = []
    for a, b, c, d in curvas:
        for j in range(por):
            t = j / por
            u = 1 - t
            pts.append(tuple(u**3 * a[k] + 3 * u * u * t * b[k] + 3 * u * t * t * c[k] + t**3 * d[k] for k in (0, 1)))
    pts.append(curvas[-1][3])
    return pts


def _n(v):
    return f"{v:.1f}".rstrip("0").rstrip(".")


def caminho(curvas, fechado=True):
    d = f"M{_n(curvas[0][0][0])},{_n(curvas[0][0][1])}"
    for _, b, c, e in curvas:
        d += "C" + " ".join(f"{_n(p[0])},{_n(p[1])}" for p in (b, c, e))
    return d + ("Z" if fechado else "")


def forma(pontos, fechado=True):
    return caminho(suave(pontos, fechado), fechado)


def elipse(cx, cy, rx, ry, graus=0):
    k = .5523
    r = math.radians(graus)
    g = lambda x, y: (cx + x * math.cos(r) - y * math.sin(r), cy + x * math.sin(r) + y * math.cos(r))
    pts = [((rx, 0), (rx, ry * k), (rx * k, ry), (0, ry)), ((0, ry), (-rx * k, ry), (-rx, ry * k), (-rx, 0)),
           ((-rx, 0), (-rx, -ry * k), (-rx * k, -ry), (0, -ry)), ((0, -ry), (rx * k, -ry), (rx, -ry * k), (rx, 0))]
    return caminho([tuple(g(*p) for p in c) for c in pts])


def _comprimentos(pts):
    soma, saida = 0.0, [0.0]
    for a, b in zip(pts, pts[1:]):
        soma += math.dist(a, b)
        saida.append(soma)
    return saida


class Fio:
    """Um contorno medido em comprimento, para pôr mecha por distância e não por ponto."""

    def __init__(self, pontos, fechado=True):
        self.pts = _amostras(suave(pontos, fechado), 24)
        self.em = _comprimentos(self.pts)
        self.por = 24
        area = sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(self.pts, self.pts[1:] + self.pts[:1]))
        self.fora = 1 if area > 0 else -1

    def ate(self, ponto):
        """Comprimento até o ponto de número [ponto] (pode ser quebrado)."""
        return self.em[min(len(self.em) - 1, int(ponto * self.por))]

    def em_(self, s):
        """Lugar, rumo e lado de fora no comprimento [s]."""
        s %= self.em[-1]
        a, b = 0, len(self.em) - 1
        while b - a > 1:
            m = (a + b) // 2
            a, b = (m, b) if self.em[m] <= s else (a, m)
        p, q = self.pts[a], self.pts[b]
        c = math.dist(p, q) or 1
        k = (s - self.em[a]) / c
        tx, ty = (q[0] - p[0]) / c, (q[1] - p[1]) / c
        return (p[0] + (q[0] - p[0]) * k, p[1] + (q[1] - p[1]) * k), (tx, ty), (ty * self.fora, -tx * self.fora)


def _vira(meio):
    """O mesmo ponto, do outro lado de [meio]."""
    return lambda q: (2 * meio - q[0], q[1])


def _mecha(pts, dentro):
    """Sempre no mesmo sentido, para somar com o contorno em vez de furá-lo."""
    f = lambda q: f"{_n(q[0])},{_n(q[1])}"
    area = sum(u[0] * v[1] - v[0] * u[1] for u, v in zip(pts + [dentro], pts[1:] + [dentro, pts[0]]))
    if area > 0:
        return f"M{f(pts[0])}C{f(pts[1])} {f(pts[2])} {f(pts[3])}C{f(pts[4])} {f(pts[5])} {f(pts[6])}L{f(dentro)}Z"
    return f"M{f(pts[0])}L{f(dentro)}L{f(pts[6])}C{f(pts[5])} {f(pts[4])} {f(pts[3])}C{f(pts[2])} {f(pts[1])} {f(pts[0])}Z"


def tufo(fio, s, comprido, alto, rumo=1, cava=.38, gira=.0, meio=None):
    """
    Uma mecha penteada: sobe rente ao contorno a partir de [s], passa da borda e volta por baixo.
    [rumo] 1 penteia no sentido dos pontos, -1 no contrário; [cava] é quanto a volta entra por baixo da ponta.
    Com [meio], vai outra igual do lado de lá.
    """
    a, ta, na = fio.em_(s)
    p, tp, np = fio.em_(s + rumo * comprido)
    b, _, nb = fio.em_(s + rumo * comprido * (1 - cava))
    ta, tp = (ta[0] * rumo, ta[1] * rumo), (tp[0] * rumo, tp[1] * rumo)
    m = lambda q, t, kt, n, kn: (q[0] + t[0] * kt + n[0] * kn, q[1] + t[1] * kt + n[1] * kn)
    ponta = m(p, tp, 0, np, alto)
    pts = [a, m(a, ta, comprido * .42, na, alto * .1), m(ponta, tp, -comprido * .34, np, alto * (-.02 + gira)), ponta,
           m(ponta, tp, -comprido * cava * .45, np, -alto * .62), m(b, tp, comprido * cava * .1, nb, alto * .12), b]
    dentro = m(a, ta, comprido * .3, na, -alto * .8 - 5)
    if meio is None:
        return _mecha(pts, dentro)
    vira = _vira(meio)
    return _mecha(pts, dentro) + _mecha([vira(q) for q in pts], vira(dentro))


def pelo(pontos, *trechos, fechado=True, so_mechas=False, meio=None):
    """
    Contorno liso com mechas em alguns trechos, num caminho só.
    trecho = (do ponto, ao ponto, quantas, comprido, alto, semente): do ponto maior ao menor, penteia no contrário.
    Com [meio], cada mecha se repete do outro lado dele.
    """
    fio = Fio(pontos, fechado)
    d = "" if so_mechas else forma(pontos if fio.fora > 0 else pontos[::-1])
    for de, ate, quantas, comprido, alto, semente in trechos:
        sorte = random.Random(semente)
        s0, s1 = fio.ate(de), fio.ate(ate)
        rumo = 1 if s1 > s0 else -1
        for i in range(quantas):
            t = (i + sorte.uniform(-.18, .18)) / max(1, quantas - 1) if quantas > 1 else 0
            t = min(1, max(0, t))
            # Uma grande, uma pequena, uma média: tamanhos iguais em fila parecem serra.
            porte = (1, .55, .8, .45, .9)[(i + semente) % 5] * sorte.uniform(.88, 1.12)
            cheio = .5 + .5 * math.sin(math.pi * min(1, max(0, .08 + .84 * t)))
            l = comprido * (.55 + .45 * porte)
            d += tufo(fio, s0 + (s1 - s0) * t - rumo * l * .5, l, alto * porte * cheio, rumo, sorte.uniform(.3, .46), sorte.uniform(-.1, .18), meio)
    return d


def fios(lista):
    """Riscos de pelo por dentro, afinando nas duas pontas, num caminho só: (de, por, ate, largura)."""
    d = ""
    for a, m, b, w in lista:
        dx, dy = b[0] - a[0], b[1] - a[1]
        c = math.hypot(dx, dy) or 1
        nx, ny = -dy / c * w / 2, dx / c * w / 2
        d += (f"M{_n(a[0])},{_n(a[1])}Q{_n(m[0] - nx)},{_n(m[1] - ny)} {_n(b[0])},{_n(b[1])}"
              f"Q{_n(m[0] + nx)},{_n(m[1] + ny)} {_n(a[0])},{_n(a[1])}Z")
    return d


def franja(contorno, dentes, meio=None):
    """
    Uma camada de pelo comprido: [contorno] é o alto, da esquerda para a direita; [dentes] desce mecha por mecha,
    da direita para a esquerda, cada uma como (ponta, volta). Com [meio], os dentes vão só até a ponta do meio, que não
    tem volta, e o lado de lá é igual.
    """
    curvas = []
    x, y = contorno[-1]
    for (px, py), volta in dentes:
        curvas.append(((x, y), (x + (x - px) * .12, y + (py - y) * .5), (px + (x - px) * .42, py - (py - y) * .2), (px, py)))
        if volta:
            vx, vy = volta
            curvas.append(((px, py), (px + (vx - px) * .06, py + (vy - py) * .5), (vx + (px - vx) * .18, vy + (py - vy) * .34), volta))
            x, y = volta
    if meio is not None:
        curvas += [tuple(map(_vira(meio), c[::-1])) for c in curvas[::-1]]
    return caminho(suave(contorno, False) + curvas)


def fita(pontos, largura):
    """Uma mecha comprida: segue a linha suave pelos pontos, nasce fina, engorda antes do meio e acaba em ponta."""
    linha = _amostras(suave(pontos, False), 4)
    lados = ([], [])
    for i, (x, y) in enumerate(linha):
        a, b = linha[max(0, i - 1)], linha[min(len(linha) - 1, i + 1)]
        c = math.dist(a, b) or 1
        t = i / (len(linha) - 1)
        w = largura / 2 * math.sin(math.pi * t ** .8) ** .8 if 0 < t < 1 else 0
        for lado, sinal in zip(lados, (1, -1)):
            lado.append((x - (b[1] - a[1]) / c * w * sinal, y + (b[0] - a[0]) / c * w * sinal))
    ida, volta = suave(lados[0], False), suave(lados[1][::-1], False)
    return caminho(ida, False) + caminho(volta, False).replace("M", "L", 1) + "Z"


def _rumo(guias, x, y):
    """Para onde o pelo aponta em (x, y), pela média das guias (x, y, graus) mais próximas. 90 é para baixo."""
    vx = vy = 0.0
    for gx, gy, graus in guias:
        peso = 1 / ((x - gx) ** 2 + (y - gy) ** 2 + 400)
        vx += math.cos(math.radians(graus)) * peso
        vy += math.sin(math.radians(graus)) * peso
    c = math.hypot(vx, vy) or 1
    return vx / c, vy / c


def _dentro(area, x, y):
    dentro = False
    for (ax, ay), (bx, by) in zip(area, area[1:] + area[:1]):
        if (ay > y) != (by > y) and x < (bx - ax) * (y - ay) / (by - ay) + ax:
            dentro = not dentro
    return dentro


def riscos(contorno, guias, passo, comprido, largo, semente, meio=None):
    """
    Poucas mechas soltas dentro do contorno, no rumo das guias: afinam nas duas pontas e curvam para o mesmo lado que as
    vizinhas. Com [meio], só as da esquerda valem, e se repetem do outro lado.
    """
    sorte = random.Random(semente)
    area = _amostras(suave(contorno), 6)
    xs, ys = [p[0] for p in area], [p[1] for p in area]
    lista = []
    y, linha = min(ys) + passo * .4, 0
    while y < max(ys):
        x = min(xs) + (.3 + .5 * (linha % 2)) * passo
        while x < max(xs):
            px, py = x + sorte.uniform(-.25, .25) * passo, y + sorte.uniform(-.25, .25) * passo
            porte = (1, .6, .85)[(len(lista) + semente) % 3] * sorte.uniform(.9, 1.1)
            x += passo
            if not _dentro(area, px, py) or meio is not None and px > meio - passo / 4:
                continue
            ux, uy = _rumo(guias, px, py)
            c = comprido * porte / 2
            vira = .3 * c * math.sin(px / 70 + py / 55 + semente)
            m = lambda t, n: (px + ux * c * t - uy * n, py + uy * c * t + ux * n)
            risco = [m(-1, vira * .5), m(0, -vira * .5), m(1, vira * .5)]
            for r in [risco] if meio is None else [risco, map(_vira(meio), risco)]:
                lista.append((*r, largo * (.4 + .6 * porte)))
        y += passo * .8
        linha += 1
    return fios(lista)
