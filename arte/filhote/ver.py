"""Prévia do desenho fora do app: monta um SVG com a pose pedida e converte em PNG."""
import json
import math
import subprocess
import sys


def matriz(osso, pose):
    p = pose.get(osso["id"], {})
    x, y = osso["pivo"]
    dx, dy, graus, cx, cy, escala = osso.get("base", [0, 0, 0, 0, 0, 1])
    base = f"rotate({graus} {cx} {cy}) translate({dx + cx} {dy + cy}) scale({escala}) translate({-cx} {-cy})"
    return (f'{base} translate({x + p.get("x", 0)} {y + p.get("y", 0)}) rotate({p.get("graus", 0)}) '
            f'scale({p.get("sx", 1)} {p.get("sy", 1)}) translate({-x} {-y})')


def svg(desenho, pose=None, lado=640, fundo="#CFE4FF"):
    pose = {**desenho.get("repouso", {}), **(pose or {})}
    ossos = {o["id"]: o for o in desenho["ossos"]}
    defs, corpo = [], []

    def tinta(f, i):
        t = f["tinta"]
        if isinstance(t, str):
            return t
        nome = f"g{i}"
        paradas = "".join(f'<stop offset="{o}" stop-color="{c[:7]}" stop-opacity="{int(c[7:] or "ff", 16) / 255:.3f}"/>' for o, c in t["cores"])
        if t["tipo"] == "linha":
            x1, y1, x2, y2 = t["em"]
            defs.append(f'<linearGradient id="{nome}" gradientUnits="userSpaceOnUse" x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}">{paradas}</linearGradient>')
        else:
            cx, cy, r = t["em"]
            defs.append(f'<radialGradient id="{nome}" gradientUnits="userSpaceOnUse" cx="{cx}" cy="{cy}" r="{r}">{paradas}</radialGradient>')
        return f"url(#{nome})"

    def cadeia(o):
        nomes = []
        while o:
            nomes.insert(0, o)
            o = ossos[o].get("pai")
        return nomes

    bases = {f["id"]: f for f in desenho["formas"] if "id" in f}
    for i, f in enumerate(desenho["formas"]):
        nomes = cadeia(f["osso"])
        alfa = math.prod(pose.get(n, {}).get("alfa", 1) for n in nomes)
        if alfa <= .01:
            continue
        cor = tinta(f, i)
        if "traco" in f:
            estilo = f'fill="none" stroke="{cor}" stroke-width="{f["traco"]}" stroke-linecap="round" stroke-linejoin="round"'
        else:
            estilo = f'fill="{cor}"'
        recorte = ""
        if "dentro" in f:
            defs.append(f'<clipPath id="c{i}"><path d="{bases[f["dentro"]]["d"]}"/></clipPath>')
            recorte = f' clip-path="url(#c{i})"'
        t = " ".join(matriz(ossos[n], pose) for n in nomes)
        corpo.append(f'<g transform="{t}" opacity="{alfa * f.get("alfa", 1):.3f}"><g{recorte}><path d="{f["d"]}" {estilo}/></g></g>')
    x, y, l = desenho["quadro"]
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{lado}" height="{lado}" viewBox="{x} {y} {l} {l}">'
            f'<defs>{"".join(defs)}</defs><rect x="{x}" y="{y}" width="{l}" height="{l}" fill="{fundo}"/>{"".join(corpo)}</svg>')


def png(desenho, pose, saida, lado=640, fundo="#CFE4FF"):
    subprocess.run(["magick", "-background", "none", "svg:-", saida], input=svg(desenho, pose, lado, fundo).encode(), check=True)


if __name__ == "__main__":
    png(json.load(open(sys.argv[1])), {}, sys.argv[2])
