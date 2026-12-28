"""Gera os efeitos sonoros do app: python3 gerar.py [pasta]. Precisa de numpy e ffmpeg.

Tudo é síntese: soma de senos, ruído filtrado e envelopes. Volumes já saem equilibrados entre si.
"""
import pathlib
import subprocess
import sys
import wave

import numpy as np

TAXA = 44_100
sorte = np.random.default_rng(7)


def tempo(s):
    return np.arange(int(TAXA * s)) / TAXA


def env(t, ataque, queda):
    """Sobe em `ataque` segundos e cai pela metade a cada `queda`."""
    return np.minimum(1, t / ataque) * .5 ** (np.maximum(0, t - ataque) / queda)


def fase(hz):
    """Fase de um tom cuja altura muda a cada amostra."""
    return 2 * np.pi * np.cumsum(hz) / TAXA


def faixa(x, de, ate):
    """Passa-faixa por Fourier, com bordas macias."""
    f = np.fft.rfftfreq(len(x), 1 / TAXA)
    ganho = 1 / (1 + (de / np.maximum(f, 1)) ** 6) / (1 + (f / ate) ** 6)
    return np.fft.irfft(np.fft.rfft(x) * ganho, len(x))


def ruido(s, de, ate):
    x = faixa(sorte.standard_normal(int(TAXA * s)), de, ate)
    return x / np.abs(x).max()


def juntar(*partes):
    """Cada parte é (começo em segundos, som, volume)."""
    fim = max(int(c * TAXA) + len(x) for c, x, _ in partes)
    y = np.zeros(fim)
    for c, x, v in partes:
        i = int(c * TAXA)
        y[i:i + len(x)] += x * v
    return y


def nota(hz, s=.5, queda=.09):
    """Xilofone de brinquedo: os parciais altos somem antes."""
    t = tempo(s)
    return sum(v * np.sin(2 * np.pi * hz * m * t) * env(t, .002, queda / d) for m, v, d in ((1, 1, 1), (3.93, .28, 2.4), (9.2, .08, 5)))


def do_re(semitons):
    return 523.25 * 2 ** (semitons / 12)


def latido(alto, s=.19):
    """Voz curta de filhote: a garganta desce depressa e a boca abre e fecha (dois formantes)."""
    t = tempo(s)
    p = t / s
    hz = alto * (1 + .32 * np.exp(-p * 9) - .38 * p ** 2)
    voz = sum(np.sin(fase(hz * k)) / k ** .7 for k in range(1, 16))
    voz = voz + .5 * ruido(s, 900, 5000)
    abre = np.sin(np.pi * np.clip(p * 1.15, 0, 1))
    boca = faixa(voz, 500, 1300) + abre * faixa(voz, 1500, 2900) * .9
    return np.tanh(boca / np.abs(boca).max() * 2.2) * env(t, .008, .05) * (1 - p ** 4)


def rosnado(s=.7):
    t = tempo(s)
    voz = sum(np.sin(fase(92 + 9 * np.sin(2 * np.pi * 5 * t)) * k) / k ** .5 for k in range(1, 22))
    treme = .55 + .45 * np.sign(np.sin(2 * np.pi * 27 * t)) * .7
    return faixa(voz * treme + .6 * ruido(s, 200, 1200), 180, 1300) * np.sin(np.pi * t / s) ** .6


def estalo(hz_de, hz_ate, s=.09, queda=.022):
    t = tempo(s)
    return np.sin(fase(hz_de + (hz_ate - hz_de) * (t / s) ** .6)) * env(t, .002, queda)


def mordida():
    return juntar(*((c, ruido(.05, 1400, 6500) * env(tempo(.05), .001, .009), v) for c, v in ((0, 1), (.028, .7), (.07, .85), (.1, .4))),
                  (0, estalo(210, 120, .08, .02), .6))


def agua():
    s = 1.0
    t = tempo(s)
    chia = ruido(s, 1200, 7500) * (.8 + .2 * np.sin(2 * np.pi * 7 * t))
    pingos = [(c, estalo(h, h * 1.7, .05, .012), .35) for c, h in zip(np.linspace(.05, .9, 14), sorte.uniform(700, 1700, 14))]
    # Repete sem emenda: o começo entra por cima do fim.
    y = juntar((0, chia, .6), *pingos)[:len(t)]
    n = int(.12 * TAXA)
    r = np.linspace(0, 1, n)
    y[:n] = y[:n] * r + y[-n:] * (1 - r)
    return y[:-n]


def mergulho():
    s = .42
    t = tempo(s)
    return juntar((0, ruido(s, 350, 3800) * env(t, .012, .075), 1), (.06, estalo(320, 900, .1, .03), .5), (.13, estalo(420, 1200, .08, .025), .4))


def envio():
    s = .36
    t = tempo(s)
    x = sorte.standard_normal(len(t))
    p = t / s
    sobe = faixa(x, 500, 1300) * (1 - p) + faixa(x, 1500, 4200) * p
    return juntar((0, sobe / np.abs(sobe).max() * np.sin(np.pi * p) ** 1.5, .9), (.27, nota(do_re(12), .4, .07), .5))


def foto():
    """Máquina de brinquedo: a cortina abre, fecha, e um sininho."""
    def clique(s):
        return ruido(s, 1300, 7000) * env(tempo(s), .001, .008)
    return juntar((0, clique(.05), 1), (.004, estalo(260, 140, .06, .015), .7), (.1, clique(.06), .8), (.104, estalo(200, 110, .06, .015), .6),
                  (.13, nota(do_re(24), .35, .05), .3))


def ronco():
    s = 1.1
    t = tempo(s)
    return faixa(ruido(s, 90, 700) * (.5 + .5 * np.sin(2 * np.pi * 24 * t)), 90, 600) * np.sin(np.pi * np.clip(t / s * 1.2, 0, 1)) ** 2


def bocejo():
    """Um uivinho que sobe e desce enquanto a boca abre e fecha."""
    s = 1.25
    t = tempo(s)
    p = t / s
    hz = 330 + 270 * np.sin(np.pi * p ** .8) ** 1.2 - 90 * p
    voz = sum(np.sin(fase(hz * k)) / k ** 1.1 for k in range(1, 10)) + .35 * ruido(s, 700, 3500)
    boca = faixa(voz, 350, 1100) + np.sin(np.pi * p) ** 1.3 * faixa(voz, 1100, 2400)
    return boca / np.abs(boca).max() * np.sin(np.pi * p) ** .8 * (1 + .12 * np.sin(2 * np.pi * 6 * t) * p)


def espirro():
    """O ar sai de uma vez, e sobra um guincho."""
    return juntar((0, ruido(.2, 2200, 8500) * env(tempo(.2), .006, .03), 1), (.045, latido(880, .16), .55))


def melodia(notas, passo, queda=.1):
    return juntar(*((i * passo, nota(do_re(n), .7, queda), 1) for i, n in enumerate(notas)))


SONS = {
    # nome: (som, pico de 0 a 1)
    "toque": (estalo(620, 880, .06, .012), .22),
    "certo": (melodia((7, 12), .085), .45),
    "nao": (melodia((3, 0), .1, .05), .35),
    "ossinho": (melodia((16, 21), .06, .07), .45),
    "premio": (melodia((0, 4, 7, 12, 16), .075), .55),
    "nivel": (juntar((0, melodia((0, 4, 7), .09), 1), (.32, sum(nota(do_re(n), 1.0, .2) for n in (12, 16, 19)) / 2, 1)), .65),
    # O segundo au cai na segunda abertura da boca da animação de latir.
    "latido": (juntar((0, latido(560), 1), (.456, latido(610, .17), .9)), .5),
    "au": (latido(590), .5),
    "rosnado": (rosnado(), .5),
    "mordida": (mordida(), .55),
    "bolha": (estalo(480, 1500, .07, .02), .32),
    "agua": (agua(), .3),
    "sacode": (ruido(.75, 500, 3200) * (.5 + .5 * np.sin(2 * np.pi * 13 * tempo(.75))) ** 2 * np.sin(np.pi * tempo(.75) / .75), .4),
    "quique": (estalo(330, 150, .11, .025), .55),
    "pulo": (estalo(300, 760, .16, .05), .4),
    "mergulho": (mergulho(), .55),
    "puxao": (ruido(.13, 250, 1500) * env(tempo(.13), .01, .03), .4),
    "envio": (envio(), .5),
    "estrela": (nota(do_re(19), .5, .08), .4),
    "ronco": (ronco(), .35),
    "terra": (juntar(*((c, ruido(.07, 300, 2600) * env(tempo(.07), .004, .016), v) for c, v in ((0, 1), (.05, .6), (.09, .8)))), .45),
    "foto": (foto(), .5),
    "bocejo": (bocejo(), .35),
    "espirro": (espirro(), .5),
}


def gravar(nome, som, pico, pasta):
    # Nada começa nem termina no meio da onda: seria um estalo.
    n = int(.004 * TAXA)
    som = som.copy()
    if nome != "agua":
        som[:n] *= np.linspace(0, 1, n)
        som[-n:] *= np.linspace(1, 0, n)
    som = (som / np.abs(som).max() * pico * 32767).astype("<i2")
    wav = pasta / f"som_{nome}.wav"
    with wave.open(str(wav), "wb") as w:
        w.setparams((1, 2, TAXA, 0, "NONE", ""))
        w.writeframes(som.tobytes())
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", "3", wav.with_suffix(".ogg")], check=True)
    wav.unlink()


if __name__ == "__main__":
    pasta = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).parents[2] / "app/src/main/res/raw"
    pasta.mkdir(parents=True, exist_ok=True)
    for nome, (som, pico) in SONS.items():
        gravar(nome, som, pico, pasta)
        print(f"{nome:10} {len(som) / TAXA:.2f} s")
