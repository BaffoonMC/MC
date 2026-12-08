"""The Sphere's battle theme: ~76s, three movements of eight bars, built to loop.
Brood (drone + sub pulse + bells) -> march (taiko + choir) -> fury (stabs, double taiko, high choir).
The choir uses the same formant trick as the god's voice, so the music and the monster share a throat.

python3 tools/sphere_music.py -> assets/btavillagers/sounds/music/sphere_theme.ogg
"""
import os, subprocess, numpy as np

SR = 22050
BPM = 76.0
BEAT = 60.0 / BPM
BAR = BEAT * 4
BARS = 24
DUR = BAR * BARS
N = int(DUR * SR)
t = np.arange(N) / SR
rng = np.random.default_rng(7)
mix = np.zeros(N)

D2 = 73.42
# roots per 2 bars (semitones from D): D D Bb B | D D Bb B | D F G# A | D F G# A (x fury)
ROOTS = [0, 0, -4, -3, 0, 0, -4, -3, 0, 3, 6, 7]
def root_hz(bar):
    return D2 * 2 ** (ROOTS[(bar // 2) % 12] / 12.0)

def seg(b0, b1):
    i0, i1 = int(b0 * BAR * SR), min(N, int(b1 * BAR * SR))
    return i0, i1

def add(sig, i0=0):
    mix[i0:i0 + len(sig)] += sig[:max(0, N - i0)]

# ---- 1. the drone: detuned pair + fifth, dark additive, whole piece ----
for bar in range(BARS):
    i0, i1 = seg(bar, bar + 1); n = i1 - i0; tt = np.arange(n) / SR
    f = root_hz(bar)
    v = np.zeros(n)
    for df, g in ((1.0, 1.0), (1.003, 0.6), (1.5, 0.35), (0.5, 0.8)):
        for h in range(1, 9):
            v += g * np.sin(2 * np.pi * f * df * h * tt + h) / h ** 1.4
    env = np.minimum(1, np.minimum(tt / 0.4, (n / SR - tt) / 0.25))
    add(v * env * 0.11, i0)

# ---- 2. the sub pulse: gated eighth-notes, swelling across each movement ----
for bar in range(BARS):
    f = root_hz(bar) / 2
    for e in range(8):
        i0 = int((bar * BAR + e * BEAT / 2) * SR); n = int(BEAT / 2 * SR * 0.9)
        tt = np.arange(n) / SR
        g = 0.14 + 0.10 * (bar / BARS) + (0.06 if e % 2 == 0 else 0)
        add(np.sin(2 * np.pi * f * tt) * np.exp(-tt * 7) * g, i0)

# ---- 3. bells: inharmonic partials tolling every fourth bar ----
for bar in range(0, BARS, 4):
    i0, _ = seg(bar, bar); f = root_hz(bar) * 4
    n = int(4.0 * SR); tt = np.arange(n) / SR
    v = sum(np.sin(2 * np.pi * f * p * tt + k) * g * np.exp(-tt * (1.1 + k * 0.5))
            for k, (p, g) in enumerate(((1.0, 1.0), (2.76, 0.55), (5.40, 0.3), (8.93, 0.18))))
    add(v * 0.10, i0)

# ---- 4. taiko: enters bar 8; doubles at bar 16 ----
def thump(i0, g):
    n = int(0.35 * SR); tt = np.arange(n) / SR
    v = np.sin(2 * np.pi * (52 - 30 * tt / 0.35) * tt) * np.exp(-tt * 11)
    v += rng.normal(0, 0.4, n) * np.exp(-tt * 70)
    add(v * g, i0)
for bar in range(8, BARS):
    hits = (0.0, 1.5, 3.0) if bar < 16 else (0.0, 1.0, 1.5, 2.5, 3.0, 3.5)
    for k, h in enumerate(hits):
        thump(int((bar * BAR + h * BEAT) * SR), 0.5 if h == 0.0 else 0.3)

# ---- 5. the choir: formant chords, enters bar 8, climbs an octave at 16 ----
def choir(i0, n, f, formants, g):
    tt = np.arange(n) / SR
    v = np.zeros(n)
    for note in (1.0, 2 ** (3 / 12.0), 2 ** (7 / 12.0)):               # minor triad
        f0 = f * note
        for h in range(1, 26):
            fh = f0 * h
            a = sum(np.exp(-((fh - F) ** 2) / (2 * B * B)) * w for F, B, w in formants)
            v += a * np.sin(2 * np.pi * fh * tt + 0.37 * h) / (1 + 0.1 * h)
    env = np.minimum(1, np.minimum(tt / 1.2, (n / SR - tt) / 0.8)) ** 0.8
    env *= 1 + 0.12 * np.sin(2 * np.pi * 5.1 * tt)
    add(v * env * g, i0)
for bar in range(8, BARS, 2):
    i0, i1 = seg(bar, bar + 2)
    f = root_hz(bar) * (2 if bar < 16 else 4)
    fm = ((420, 90, 1.0), (950, 150, 0.5), (2400, 260, 0.22)) if bar % 4 < 2 else \
         ((300, 80, 1.0), (700, 130, 0.6), (2200, 250, 0.2))
    choir(i0, i1 - i0, f, fm, 0.045 if bar < 16 else 0.06)

# ---- 6. fury stabs from bar 16: root + tritone + minor ninth, choked ----
for bar in range(16, BARS):
    for h in (0.0, 0.75, 2.0, 2.75, 3.5):
        i0 = int((bar * BAR + h * BEAT) * SR); n = int(0.22 * SR); tt = np.arange(n) / SR
        f = root_hz(bar) * 2
        v = np.zeros(n)
        for note in (1.0, 2 ** (6 / 12.0), 2 ** (13 / 12.0)):
            for df in (1.0, 1.01):
                sa = (2 * ((f * note * df * tt) % 1.0) - 1)            # raw saw
                v += sa * 0.33
        add(v * np.exp(-tt * 18) * 0.16, i0)

# ---- 7. risers: the last bar of each movement inhales ----
for bar in (7, 15, 23):
    i0, i1 = seg(bar, bar + 1); n = i1 - i0; tt = np.arange(n) / SR
    w = rng.normal(0, 1, n)
    f = 400 + 2800 * (tt / (n / SR)) ** 2
    v = np.sin(2 * np.pi * np.cumsum(f) / SR) * w
    v = np.convolve(v, np.ones(10) / 10, 'same')
    add(v * (tt / (n / SR)) ** 2 * 0.12, i0)

# ---- glue: saturation, reverb, loop-safe fade ----
v = np.tanh(mix * 1.5)
out = np.copy(v)
for d, g in ((0.11, 0.4), (0.27, 0.25), (0.52, 0.14)):
    k = int(d * SR); out[k:] += v[:-k] * g
out[:int(0.1 * SR)] *= np.linspace(0, 1, int(0.1 * SR))
out[-int(0.35 * SR):] *= np.linspace(1, 0, int(0.35 * SR))
out = out / (np.max(np.abs(out)) + 1e-9) * 0.9

import wave
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/sounds/music')
os.makedirs(OUT, exist_ok=True)
with wave.open('/tmp/sphere_theme.wav', 'wb') as fw:
    fw.setnchannels(1); fw.setsampwidth(2); fw.setframerate(SR)
    fw.writeframes((out * 32767).astype(np.int16).tobytes())
subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', '/tmp/sphere_theme.wav',
                '-c:a', 'libvorbis', '-q:a', '4', os.path.join(OUT, 'sphere_theme.ogg')], check=True)
print('sphere_theme.ogg', round(DUR, 1), 's')
