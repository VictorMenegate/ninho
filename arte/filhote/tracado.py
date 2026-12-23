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


def peluda(pontos, trechos, semente=1, fechado=True):
    """
    Contorno suave com tufos nos trechos pedidos.
    trecho = (ponto inicial, ponto final, altura, largura, inclinação): a inclinação puxa a ponta para
    a frente (positiva) ou para trás no sentido do contorno, como pelo penteado.
    """
    sorte = random.Random(semente)
    por = 16
    curvas = suave(pontos, fechado)
    pts = _amostras(curvas, por)
    area = sum(p[0] * q[1] - q[0] * p[1] for p, q in zip(pts, pts[1:] + pts[:1]))
    fora = 1 if area > 0 else -1
    d = f"M{_n(pts[0][0])},{_n(pts[0][1])}"
    i, fim = 0, len(pts) - 1
    while i < fim:
        trecho = next((t for t in trechos if t[0] * por <= i < t[1] * por), None)
        if trecho is None:
            i += 1
            d += f"L{_n(pts[i][0])},{_n(pts[i][1])}"
            continue
        _, ate, altura, largura, inclina = trecho
        alvo = largura * sorte.uniform(.7, 1.35)
        j, corda = i, 0.0
        while j < min(fim, ate * por) and corda < alvo:
            corda += math.dist(pts[j], pts[j + 1])
            j += 1
        a, b = pts[i], pts[j]
        cx, cy = b[0] - a[0], b[1] - a[1]
        c = math.hypot(cx, cy) or 1
        tx, ty = cx / c, cy / c
        nx, ny = ty * fora, -tx * fora
        # Os tufos crescem no meio do trecho e somem nas pontas, senão a emenda aparece.
        meio = math.sin(math.pi * min(1, max(0, (i / por - trecho[0]) / (trecho[1] - trecho[0]))))
        h = altura * sorte.uniform(.6, 1.15) * (.3 + .7 * meio)
        # Mecha penteada: a ponta passa do fim da base, a barriga fica por fora e o lado de dentro afunda.
        if inclina >= 0:
            base, volta, sinal = a, b, 1
        else:
            base, volta, sinal = b, a, -1
        k = abs(inclina)
        ponta = (volta[0] + nx * h + tx * sinal * h * k, volta[1] + ny * h + ty * sinal * h * k)
        barriga = (base[0] + tx * sinal * c * .55 + nx * h * .85, base[1] + ty * sinal * c * .55 + ny * h * .85)
        dentro = (volta[0] + nx * h * .32 + tx * sinal * h * k * .12, volta[1] + ny * h * .32 + ty * sinal * h * k * .12)
        q1, q2 = (barriga, dentro) if inclina >= 0 else (dentro, barriga)
        d += f"Q{_n(q1[0])},{_n(q1[1])} {_n(ponta[0])},{_n(ponta[1])}Q{_n(q2[0])},{_n(q2[1])} {_n(b[0])},{_n(b[1])}"
        i = j
    return d + ("Z" if fechado else "")


def mecha(x, y, comprimento, largura, graus, curva=.25):
    """Uma mecha solta: nasce fina, engorda e termina em ponta."""
    r = math.radians(graus)
    ux, uy = math.cos(r), math.sin(r)
    nx, ny = -uy, ux
    p = lambda t, s: (x + ux * comprimento * t + nx * s, y + uy * comprimento * t + ny * s)
    k = curva * comprimento
    ponta = p(1, k)
    a1, a2 = p(.35, largura / 2 + k * .1), p(.75, largura / 2.4 + k * .6)
    b1, b2 = p(.75, -largura / 4 + k * .6), p(.35, -largura / 2 + k * .1)
    f = lambda q: f"{_n(q[0])},{_n(q[1])}"
    return f"M{f((x, y))}C{f(a1)} {f(a2)} {f(ponta)}C{f(b1)} {f(b2)} {f((x, y))}Z"


def elipse(cx, cy, rx, ry, graus=0):
    k = .5523
    r = math.radians(graus)
    g = lambda x, y: (cx + x * math.cos(r) - y * math.sin(r), cy + x * math.sin(r) + y * math.cos(r))
    pts = [((rx, 0), (rx, ry * k), (rx * k, ry), (0, ry)), ((0, ry), (-rx * k, ry), (-rx, ry * k), (-rx, 0)),
           ((-rx, 0), (-rx, -ry * k), (-rx * k, -ry), (0, -ry)), ((0, -ry), (rx * k, -ry), (rx, -ry * k), (rx, 0))]
    return caminho([tuple(g(*p) for p in c) for c in pts])
