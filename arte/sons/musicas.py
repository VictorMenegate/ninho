"""Compõe e grava as músicas do app: python3 musicas.py [pasta] [nome ...]. Precisa de numpy e ffmpeg.

Tudo é síntese: cordas dedilhadas (Karplus-Strong), xilofone, caixinha de música, assobio e percussão de ruído. Cada
faixa mora num anel do tamanho exato dela: o que passa do fim cai no começo, e ela se repete sem emenda.
"""
import pathlib
import re
import subprocess
import sys
import wave

import numpy as np

from gerar import TAXA, env, faixa, fase, latido, ruido, tempo

sorte = np.random.default_rng(11)
NOTAS = {"c": 0, "d": 2, "e": 4, "f": 5, "g": 7, "a": 9, "b": 11}


def altura(nome):
    """`f#5` ou `bb4` em hertz; número é a nota MIDI."""
    if isinstance(nome, str):
        letra, sinal, oitava = re.fullmatch(r"([a-g])([#b]?)(\d)", nome).groups()
        nome = 12 * (int(oitava) + 1) + NOTAS[letra] + {"#": 1, "b": -1, "": 0}[sinal]
    return 440 * 2 ** ((nome - 69) / 12)


# ---- instrumentos ----

def corda(hz, s=1.6, macio=.5, dura=.9):
    """Corda de náilon dedilhada: um ruído que dá voltas e perde brilho a cada uma."""
    n = max(2, round(TAXA / hz))
    volta = faixa(sorte.uniform(-1, 1, n * 8), 60, 900 + 5200 * (1 - macio))[:n]
    volta -= volta.mean()
    # Puxada perto do meio, a corda soa redonda: falta-lhe metade dos parciais.
    volta -= .6 * np.roll(volta, n // 3)
    perde = .001 ** (1 / (hz * dura * 1.6))
    y = np.empty(int(TAXA * s) + 2 * n)
    y[:n] = volta
    y[n:2 * n] = volta
    for i in range(2 * n, len(y), n):
        antes = y[i - n - 1:i]
        novo = perde * (.5 * antes[1:] + .5 * antes[:-1])
        y[i:i + n] = novo[:len(y) - i]
    # O atraso é inteiro; esticar um fio põe a corda no tom.
    y = np.interp(np.arange(int(TAXA * s)) * hz * (n + .5) / TAXA, np.arange(len(y)), y)
    y = y + .5 * faixa(y, 180, 420)
    return y / np.abs(y).max() * np.minimum(1, (s - tempo(s)) / .05)


def lamina(hz, s=1.4, queda=.22, parciais=((1, 1, 1), (2, .10, 1.6), (3.93, .16, 3.2), (9.2, .04, 8))):
    """Kalimba, xilofone e caixinha: lâmina batida, com os parciais altos sumindo antes."""
    t = tempo(s)
    y = sum(v * np.sin(2 * np.pi * hz * m * t) * env(t, .002, queda / d) for m, v, d in parciais if hz * m < 15_000)
    return y * np.minimum(1, (s - t) / .05)


XILOFONE = dict(s=.7, queda=.085, parciais=((1, 1, 1), (3.0, .30, 2.0), (6.1, .10, 5)))
CAIXINHA = dict(s=2.6, queda=.42, parciais=((1, 1, 1), (2.0, .22, 1.3), (4.1, .16, 2.6), (6.8, .07, 5)))


def almofada(notas, s):
    """Acorde de fundo que entra e sai devagar."""
    t = tempo(s)
    y = 0
    for n in notas:
        for desvio in (-.0018, 0, .0021):
            f = fase(np.full(len(t), altura(n) * (1 + desvio))) + sorte.uniform(0, 6)
            y = y + np.sin(f) + .22 * np.sin(2 * f) + .10 * np.sin(3 * f)
    return y / len(notas) / 3 * np.minimum(1, t / .45) * np.minimum(1, (s - t) / .55)


def baixo(hz, s=.6, queda=.22):
    t = tempo(s)
    f = 2 * np.pi * hz * t
    y = np.sin(f) + .42 * np.sin(2 * f) * env(t, .003, queda * .6) + .16 * np.sin(3 * f) * env(t, .003, queda * .35)
    return .72 * y * env(t, .006, queda) * np.minimum(1, (s - t) / .04)


def assobio(hz, s):
    t = tempo(s)
    entra = np.minimum(1, t / .05)
    tom = hz * (1 - .045 * np.exp(-t / .028)) * (1 + .006 * np.sin(2 * np.pi * 5.4 * t) * np.clip((t - .18) / .2, 0, 1))
    ar = faixa(sorte.standard_normal(len(t)), hz * .8, hz * 1.25)
    y = np.sin(fase(tom)) + .06 * np.sin(2 * fase(tom)) + .10 * ar / np.abs(ar).max()
    return y * entra * np.minimum(1, (s - t) / .07)


def bumbo():
    t = tempo(.26)
    return np.sin(fase(52 + 95 * np.exp(-t / .028))) * env(t, .002, .055)


def palma():
    s = .16
    bate = sum(np.where(tempo(s) >= c, .5 ** (np.maximum(0, tempo(s) - c) / q), 0) for c, q in ((0, .005), (.011, .005), (.022, .022)))
    return ruido(s, 900, 3600) * bate / 1.6


def chocalho():
    return ruido(.06, 5200, 12_000) * env(tempo(.06), .008, .009)


def bloco(hz=900):
    t = tempo(.09)
    return (np.sin(2 * np.pi * hz * t) + .5 * np.sin(2 * np.pi * hz * 1.52 * t)) * env(t, .001, .013) / 1.4


# ---- papel ----

class Faixa:
    """Um anel de [compassos] em [bpm], com [tempos] por compasso. O tempo das notas é contado em colcheias."""

    def __init__(self, bpm, compassos, tempos=4):
        self.colcheia = 30 / bpm
        self.por_compasso = tempos * 2
        self.n = round(TAXA * self.colcheia * self.por_compasso * compassos)
        self.canais = np.zeros((2, self.n))

    def por(self, quando, som, volume, lado=0., solto=.004):
        """[quando] em colcheias desde o começo, com o tremor de quem toca à mão. [lado] vai de -1 a 1."""
        i = round((quando * self.colcheia + sorte.normal(0, solto)) * TAXA)
        volume *= 1 + sorte.normal(0, .07 if solto else 0)
        onde = (i + np.arange(len(som))) % self.n
        for canal, forca in enumerate((np.cos((lado + 1) * np.pi / 4), np.sin((lado + 1) * np.pi / 4))):
            np.add.at(self.canais[canal], onde, som * volume * forca)

    def melodia(self, papel, instrumento, volume, comeco=0., lado=0., solto=.004):
        """[papel] é como `c5:2 -:1 e5:1`: nota e quantas colcheias dura. A barra só separa compassos, e confere a conta."""
        quando = comeco * self.por_compasso
        for compasso in papel.split("|"):
            antes = quando
            for nota in compasso.split():
                nome, dura = nota.split(":")
                if nome != "-":
                    self.por(quando, instrumento(altura(nome), float(dura) * self.colcheia), volume, lado, solto)
                quando += float(dura)
            assert abs(quando - antes - self.por_compasso) < 1e-6, f"compasso torto: {compasso}"

    def pronta(self, molhado=.2, cauda=1.1):
        """Põe a faixa numa sala (o eco também dá a volta no anel) e acerta o volume."""
        t = tempo(cauda * 1.4)
        saida = []
        for canal in self.canais:
            sala = np.zeros(self.n)
            eco = faixa(sorte.standard_normal(len(t)), 250, 5200) * .001 ** (t / cauda) * np.minimum(1, t / .012)
            sala[:len(eco)] = eco / np.sqrt((eco ** 2).sum())
            volta = np.fft.irfft(np.fft.rfft(canal) * np.fft.rfft(sala), self.n)
            y = canal + molhado * volta
            f = np.fft.rfftfreq(self.n, 1 / TAXA)
            y = np.fft.irfft(np.fft.rfft(y) / (1 + (55 / np.maximum(f, 1)) ** 4) / (1 + (f / 11_500) ** 6), self.n)
            saida.append(y)
        # O volume se mede no meio da escala, que é o que o alto-falante do celular toca.
        meio = np.sqrt(np.mean([(faixa(y, 300, 6000) ** 2).mean() for y in saida]))
        return np.tanh(np.array(saida) / meio * .085)


# As formas de mão do ukulele, corda por corda, em notas MIDI.
MAO = {
    "F": (69, 60, 65, 69), "Fmaj7": (69, 64, 65, 72), "Am7": (67, 60, 64, 69), "Am": (69, 60, 64, 69), "Bbmaj7": (70, 62, 65, 69), "C": (67, 60, 64, 72),
    "C7": (67, 60, 64, 70), "Dm7": (69, 60, 65, 69), "Dm": (69, 62, 65, 69), "Gm7": (67, 62, 65, 70), "G": (67, 62, 67, 71), "D": (69, 62, 66, 69),
    "D7": (69, 62, 66, 72), "Em": (67, 64, 67, 71), "A7": (67, 61, 64, 69), "D/F#": (69, 66, 62, 69), "A": (69, 61, 64, 69), "Bm": (71, 62, 66, 71),
}
GRAVE = {"F": "f2", "Fmaj7": "f2", "Am7": "a2", "Am": "a2", "Bbmaj7": "bb2", "C": "c3", "C7": "c3", "Dm7": "d3", "Dm": "d3", "Gm7": "g2", "G": "g2",
         "D": "d3", "D7": "d3", "Em": "e3", "A7": "a2", "D/F#": "f#2", "A": "a2", "Bm": "b2"}


def cifras(texto):
    """`F | Dm Gm` em (compasso onde entra, acorde, quantos compassos dura)."""
    for i, compasso in enumerate(texto.split("|")):
        partes = compasso.split()
        for j, acorde in enumerate(partes):
            yield i + j / len(partes), acorde, 1 / len(partes)


def batida(m, quando, acorde, volume, sobe=False, dura=.5, lado=-.25):
    """A mão passa pelas quatro cordas, uma logo depois da outra."""
    cordas = MAO[acorde][::-1] if sobe else MAO[acorde]
    for i, n in enumerate(cordas):
        m.por(quando + i * .011 / m.colcheia, corda(altura(n), .9, macio=.35, dura=dura), volume * (.8 if sobe else 1), lado, solto=.002)


# ---- as faixas ----

def casa():
    """Tarde em casa: ukulele dedilhado, kalimba e um acorde macio por baixo."""
    m = Faixa(bpm=78, compassos=16)
    acordes = "Fmaj7 | Am7 | Bbmaj7 | C7 | Fmaj7 | Dm7 | Gm7 | C7 | Bbmaj7 | Am7 | Gm7 | Fmaj7 | Bbmaj7 | Am7 | Gm7 C7 | F"
    for onde, acorde, dura in cifras(acordes):
        c = onde * 8
        colcheias = round(dura * 8)
        for i, qual in enumerate((0, 2, 3, 1, 2, 3, 1, 2)[:colcheias]):
            m.por(c + i, corda(altura(MAO[acorde][qual] - (12 if qual == 0 and i == 0 else 0)), 1.7, macio=.62), .30 if i % 4 == 0 else .21, -.3)
        m.por(c, almofada([n for n in MAO[acorde][1:]], colcheias * m.colcheia + .5), .13)
        m.por(c, baixo(altura(GRAVE[acorde]), 1.3, .42), .34)
        if colcheias == 8:
            m.por(c + 5, baixo(altura(GRAVE[acorde]), .7, .25), .17)
    kalimba = lambda hz, s: lamina(hz, 1.6, .26)
    m.melodia("""c5:2 a4:1 c5:1 f5:2 e5:2 | c5:3 a4:1 -:4 | d5:2 bb4:1 d5:1 g5:2 f5:2 | e5:3 c5:1 -:4
               | c5:2 a4:1 c5:1 f5:2 g5:2 | a5:3 f5:1 -:2 e5:1 f5:1 | g5:2 f5:1 d5:1 bb4:2 d5:2 | c5:4 -:4
               | d5:1 f5:1 a5:3 g5:1 f5:2 | e5:2 c5:2 -:4 | d5:1 f5:1 g5:3 f5:1 d5:2 | c5:2 a4:2 -:4
               | bb4:1 d5:1 f5:2 g5:1 f5:1 d5:2 | c5:2 e5:2 g5:2 e5:2 | f5:2 d5:2 e5:2 g4:2 | f5:4 -:4""", kalimba, .27, lado=.25)
    for c in range(16):
        for i in (2, 6):
            m.por(c * 8 + i, chocalho(), .045, .5)
    return m.pronta(molhado=.26, cauda=1.5)


def brincar():
    """Correria: xilofone, baixo pulando e ukulele no contratempo."""
    m = Faixa(bpm=118, compassos=16)
    acordes = "C | C | F | G | C | Am | Dm G | C | F | C | G | C | F | C | D7 | G"
    for onde, acorde, dura in cifras(acordes):
        c = onde * 8
        grave = altura(GRAVE[acorde])
        for i in range(0, round(dura * 8), 4):
            m.por(c + i, baixo(grave if i % 8 == 0 else grave * (1.5 if grave < 120 else .75), .32, .1), .42)
            batida(m, c + i + 2, acorde, .115, dura=.16)
            batida(m, c + i + 3, acorde, .06, sobe=True, dura=.12)
    xilofone = lambda hz, s: lamina(hz, **XILOFONE)
    m.melodia("""e5:1 g5:1 -:1 g5:1 a5:1 g5:1 e5:2 | c5:1 e5:1 -:1 e5:1 g5:2 -:2 | f5:1 a5:1 -:1 a5:1 c6:1 a5:1 f5:2 | d5:1 g5:1 b5:1 g5:1 d5:2 -:2
               | e5:1 g5:1 -:1 g5:1 a5:1 g5:1 e5:2 | c5:1 e5:1 a5:1 e5:1 c5:2 b4:1 c5:1 | d5:1 f5:1 a5:1 f5:1 g5:1 f5:1 d5:1 b4:1 | c5:2 g5:1 e5:1 c5:2 -:2
               | a5:2 f5:1 a5:1 c6:2 a5:2 | g5:2 e5:1 g5:1 c6:2 -:2 | b5:1 a5:1 g5:1 f5:1 d5:2 g5:2 | e5:1 f5:1 e5:1 d5:1 c5:2 -:2
               | a5:2 f5:1 a5:1 c6:2 a5:2 | g5:2 e5:1 c5:1 e5:2 g5:2 | f#5:1 a5:1 c6:1 a5:1 f#5:2 d5:2 | g5:1 a5:1 b5:1 d6:1 g5:2 -:2""", xilofone, .30, lado=.2)
    for c in range(16):
        for i in range(8):
            m.por(c * 8 + i, chocalho(), .10 if i % 2 else .05, .45)
        m.por(c * 8, bumbo(), .34)
        m.por(c * 8 + 4, bumbo(), .26)
        if c % 4 == 3:
            for i, v in ((5, .16), (6, .2), (7, .13)):
                m.por(c * 8 + i, bloco(980 if i != 6 else 760), v, -.5)
        if c >= 8:
            m.por(c * 8 + 2, palma(), .13, .15)
            m.por(c * 8 + 6, palma(), .15, .15)
    return m.pronta(molhado=.13, cauda=.7)


def passeio():
    """Caminhada: alguém assobia, o ukulele marca o passo."""
    m = Faixa(bpm=104, compassos=16)
    acordes = "G | D/F# | Em | C | G | D | C D | G | C | G | Am | D | C | G | A7 | D7"
    for onde, acorde, dura in cifras(acordes):
        c = onde * 8
        for i, v, sobe in ((0, .13, False), (2, .10, False), (3, .065, True), (5, .065, True), (6, .10, False), (7, .06, True)):
            if i < dura * 8:
                batida(m, c + i, acorde, v, sobe, dura=.34)
        m.por(c, baixo(altura(GRAVE[acorde]), .5, .18), .36)
        if dura == 1:
            m.por(c + 4, baixo(altura(GRAVE[acorde]) * (1.5 if altura(GRAVE[acorde]) < 120 else .75), .45, .15), .27)
    m.melodia("""b4:2 d5:1 g5:3 f#5:1 e5:1 | d5:3 a4:1 -:2 b4:1 c5:1 | b4:2 g4:1 b4:1 e5:2 d5:2 | c5:3 e5:1 -:4
               | b4:2 d5:1 g5:3 a5:1 b5:1 | a5:3 f#5:1 d5:4 | e5:1 f#5:1 g5:2 f#5:1 e5:1 d5:2 | g5:4 -:4
               | e5:2 g5:2 c6:3 b5:1 | b5:2 g5:2 d5:4 | c5:1 e5:1 a5:3 g5:1 e5:2 | f#5:2 d5:2 a4:4
               | e5:2 g5:2 c6:3 a5:1 | b5:2 d6:2 g5:4 | a5:1 g5:1 e5:2 c#5:2 e5:2 | d5:4 -:2 d5:2""", lambda hz, s: assobio(hz * 2, s * .96), .10, lado=.15)
    for c in range(16):
        m.por(c * 8, bumbo(), .28)
        m.por(c * 8 + 4, bumbo(), .20)
        for i in (2, 6):
            m.por(c * 8 + i, chocalho(), .12, .4)
        for i in (3, 7):
            m.por(c * 8 + i, chocalho(), .06, .4)
        if c % 8 == 7:
            for i, h in ((4, 700), (5, 860), (6, 1040)):
                m.por(c * 8 + i, bloco(h), .15, -.4)
    return m.pronta(molhado=.2, cauda=1.0)


def dormir():
    """Caixinha de música, em três tempos."""
    m = Faixa(bpm=66, compassos=16, tempos=3)
    acordes = "D | D | G | D | Bm | Em | A | A7 | D | D | G | D | G | A7 | D | D"
    for onde, acorde, _ in cifras(acordes):
        c = onde * 6
        m.por(c, almofada(MAO[acorde][1:], 6 * m.colcheia + .6), .11)
        m.por(c, corda(altura(GRAVE[acorde]) * 2, 2.2, macio=.85, dura=1.4), .22, -.2)
        for i, qual in ((2, 2), (4, 3)):
            m.por(c + i, corda(altura(MAO[acorde][qual]), 1.8, macio=.85, dura=1.2), .13, -.2)
    caixinha = lambda hz, s: lamina(hz, **CAIXINHA)
    m.melodia("""f#5:4 a5:2 | d6:6 | b5:4 g5:2 | a5:6 | f#5:4 d5:2 | e5:4 g5:2 | f#5:2 e5:2 d5:2 | e5:6
               | f#5:4 a5:2 | d6:4 c#6:2 | b5:4 d6:2 | a5:6 | b5:2 a5:2 g5:2 | e5:4 c#5:2 | d5:6 | -:6""", caixinha, .20, lado=.2, solto=.01)
    return m.pronta(molhado=.34, cauda=2.0)


def danca():
    """A do jogo de dança: 120 por minuto, dois compassos de entrada, dezesseis de jogo e dois para acabar."""
    m = Faixa(bpm=120, compassos=20)
    riff = """c5:1 e5:1 g5:1 a5:1 g5:2 e5:2 | c5:1 e5:1 a5:1 c6:1 a5:2 e5:2 | f5:1 a5:1 c6:1 a5:1 f5:2 c5:2 | g5:1 b5:1 d6:1 b5:1 g5:1 a5:1 b5:1 d6:1"""
    meio = """a5:2 c6:2 a5:1 g5:1 f5:2 | b5:2 d6:2 b5:1 a5:1 g5:2 | g5:2 b5:2 g5:1 e5:1 b4:2 | a5:1 c6:1 e6:2 c6:2 a5:2"""
    volta = " | ".join(["C | Am | F | G"] * 2 + ["F | G | Em | Am"] + ["C | Am | F | G"])
    xilofone = lambda hz, s: lamina(hz, **XILOFONE)
    for comeco, papel in ((2, riff), (6, riff), (10, meio), (14, riff)):
        m.melodia(papel, xilofone, .27, comeco, lado=.2, solto=.002)
    m.melodia(riff.replace("5:", "6:").replace("d7", "d6"), lambda hz, s: lamina(hz / 2 if hz > 2200 else hz, .5, .05), .07, 14, lado=-.4, solto=.002)
    for onde, acorde, _ in cifras(volta):
        c = (onde + 2) * 8
        grave = altura(GRAVE[acorde])
        for i, v, oitava in ((0, .46, 1), (3, .34, 1), (4, .2, 2), (6, .4, 1), (7, .24, 2)):
            m.por(c + i, baixo(grave * oitava, .24, .09), v, solto=.001)
        for i in (1, 3, 5, 7):
            batida(m, c + i, acorde, .075, dura=.1)
    for i, v in ((0, .46), (3, .34), (6, .4), (8, .46), (11, .34), (14, .4)):
        m.por(i, baixo(altura("c3"), .24, .09), v, solto=.001)
    for c in range(18):
        for i in range(4):
            if c != 13 or i < 2:
                m.por(c * 8 + i * 2, bumbo(), .44, solto=0)
            m.por(c * 8 + i * 2 + 1, chocalho(), .17, .3, solto=.001)
        if c > 0:
            m.por(c * 8 + 2, palma(), .27, solto=0)
            m.por(c * 8 + 6, palma(), .27, solto=0)
    for i in range(4):
        m.por(13 * 8 + 4 + i, palma(), .16 + .04 * i, solto=0)
    # Os latidos dizem quando começa e quando acaba.
    for quando, tom in ((12, 560), (14, 640), (18 * 8 + 6, 600)):
        m.por(quando, latido(tom), .24, solto=0)
    for quando, dura in ((0, 2), (3, 2), (6, 8)):
        c = 18 * 8 + quando
        batida(m, c, "C", .2, dura=.12 if dura == 2 else .9)
        m.por(c, baixo(altura("c3"), .3 if dura == 2 else 1.2, .1 if dura == 2 else .35), .5, solto=0)
        m.por(c, bumbo(), .5, solto=0)
        m.por(c, lamina(altura("c6" if quando else "g5"), **XILOFONE), .3, solto=0)
    return m.pronta(molhado=.12, cauda=.8)


FAIXAS = {"casa": casa, "brincar": brincar, "passeio": passeio, "dormir": dormir, "danca": danca}


def gravar(nome, som, pasta):
    wav = pasta / f"musica_{nome}.wav"
    with wave.open(str(wav), "wb") as w:
        w.setparams((2, 2, TAXA, 0, "NONE", ""))
        w.writeframes((som.T * 32767).clip(-32767, 32767).astype("<i2").tobytes())
    # O aparelho lê esta marca e emenda o fim no começo sem buraco.
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-i", wav, "-c:a", "libvorbis", "-q:a", "1", "-metadata:s:a:0", "ANDROID_LOOP=true",
                    *([] if nome != "danca" else ["-metadata:s:a:0", "ANDROID_LOOP="]), wav.with_suffix(".ogg")], check=True)
    wav.unlink()


if __name__ == "__main__":
    pasta = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path(__file__).parents[2] / "app/src/main/res/raw"
    pasta.mkdir(parents=True, exist_ok=True)
    for nome in sys.argv[2:] or FAIXAS:
        som = FAIXAS[nome]()
        gravar(nome, som, pasta)
        print(f"{nome:8} {som.shape[1] / TAXA:.1f} s, pico {np.abs(som).max():.2f}, {(pasta / f'musica_{nome}.ogg').stat().st_size // 1024} KB")
