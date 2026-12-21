"""Generate short damped impacts for SoundPool using a filtered noise burst."""
from math import exp, sin, tau
from pathlib import Path
from random import Random
import struct
import wave

RATE = 44100
OUT = Path(__file__).resolve().parents[1] / "app/src/main/res/raw"


def hit(freq, decay, cutoff, seed):
    rng = Random(seed)
    low = body = 0
    alpha = 1 - exp(-tau * cutoff / RATE)
    for i in range(int(RATE * .12)):
        t = i / RATE
        low += alpha * (rng.uniform(-1, 1) - low)
        body += alpha * (low - body)
        attack = 1 - exp(-t * 1450)
        knock = sin(tau * (freq * t - 0.21 * exp(-180*t)))
        yield attack * (knock * exp(-decay*t) + 5 * body * exp(-decay*1.6*t))


def write(name, samples, peak):
    scale = peak / max(map(abs, samples))
    with wave.open(str(OUT / (name + ".wav")), "wb") as file:
        file.setparams((1, 2, RATE, 0, "NONE", "NONE"))
        file.writeframes(b"".join(struct.pack("<h", round(s*scale)) for s in samples))


write("wood", list(hit(355, 80, 980, 14)), 21500)
write("tick", list(hit(530, 145, 1650, 17)), 19000)
write("flag", list(hit(485, 65, 960, 8)) + [0]*2205 + list(hit(323, 54, 780, 9)), 24000)

# Shorter, less resonant alternatives for the prototype listening screen.
write("felt", list(hit(290, 155, 650, 32)), 22500)
write("knock", list(hit(422, 122, 1140, 7)), 21800)
write("pair", list(hit(355, 98, 750, 32)) + list(hit(355, 98, 750, 42)), 23000)

# Fixed low-time warning: three short high ticks, clearly unlike the single move impact and the falling end pair.
write("warn", sum(([*hit(880, 170, 2100, seed), *[0] * 3300] for seed in (51, 52, 53)), []), 20000)
