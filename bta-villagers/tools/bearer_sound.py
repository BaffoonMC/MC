"""The Bearer's sounds, and its rider's - all synthesised here, nothing sampled.

It is two dead men sewn into one body, so it has two voices that never quite agree (the same additive
formant throat as the Sphere's, tools/sphere_voice.py, pitched as two slightly detuned men). Its mouth is
stitched, so its breath whistles and bubbles through the thread. It carries a saddle and a chain, so
every step creaks and rattles.

    python3 tools/bearer_sound.py   -> sounds/entity/bearer/*.ogg, and /tmp/bearer_reel.wav (all of them in a row)
"""
import os, subprocess, wave
import numpy as np
from scipy.signal import butter, sosfilt

HERE = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(HERE, 'sphere_voice.py')).read()
exec(src[:src.index('# --- I AM MADE WHOLE')])            # formant_voice, reverb, SR, rng (as the Sphere uses them)
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/entity/bearer')
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(41)
REEL = []

# ---------------- building blocks ----------------
def T(d): return np.arange(int(d * SR)) / SR
def N(d): return rng.normal(0, 1, int(d * SR))
def filt(x, kind, f, order=2):
    return sosfilt(butter(order, f, btype=kind, fs=SR, output='sos'), x)
def bp(x, lo, hi): return filt(x, 'bandpass', [lo, hi])
def lp(x, f): return filt(x, 'lowpass', f)
def hp(x, f): return filt(x, 'highpass', f)
def place(buf, x, at):
    i = int(at * SR); j = min(len(buf), i + len(x)); buf[i:j] += x[:j - i]; return buf
def silence(d): return np.zeros(int(d * SR))
def fade(x, a=0.004, r=0.03):
    x = x.copy(); na, nr = int(a * SR), int(r * SR)
    if na: x[:na] *= np.linspace(0, 1, na)
    if nr: x[-nr:] *= np.linspace(1, 0, nr)
    return x

def thump(d=0.6, f0=48, f1=24, decay=7.0):
    t = T(d); f = f1 + (f0 - f1) * np.exp(-t * 14)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * decay)
def slap(d=0.12, lo=300, hi=3200, decay=45):
    return bp(N(d), lo, hi) * np.exp(-T(d) * decay)
def slosh(d=0.45, amt=1.0):
    t = T(d); x = lp(N(d), 520) * (0.5 + 0.5 * np.sin(2 * np.pi * 9 * t + rng.uniform(0, 6))) * np.exp(-t * 6)
    for _ in range(int(4 * amt)):                                     # bubbles: short rising chirps
        bt = rng.uniform(0.02, d * 0.7); bd = rng.uniform(0.02, 0.05); tt = T(bd)
        b = np.sin(2 * np.pi * np.cumsum(rng.uniform(220, 380) + 2600 * tt) / SR) * np.sin(np.pi * tt / bd) * 0.35
        place(x, b, bt)
    return x * amt
def creak(d=0.25, rate=(35, 60), res=(380, 760, 1250), q=40):
    """stick-slip: a jittery train of clicks rung through a few resonances - leather or wood under strain"""
    n = int(d * SR); x = np.zeros(n); tt = 0.0
    while tt < d:
        r = np.interp(tt / d, [0, 1], rate); i = int(tt * SR)
        if i < n: x[i] += rng.uniform(0.5, 1.0)
        tt += 1.0 / r * rng.uniform(0.7, 1.3)
    out = np.zeros(n)
    for f in res: out += bp(x, f * (1 - 1 / q), f * (1 + 1 / q))
    return out * np.sin(np.pi * np.clip(T(d) / d, 0, 1)) ** 0.5 * 6
def ping(f=1300, d=0.09):
    t = T(d); return sum(a * np.sin(2 * np.pi * f * k * t) for k, a in ((1, 1), (2.76, 0.5), (5.4, 0.25))) * np.exp(-t * 55)
def rattle(d=0.3, count=6, fmin=900, fmax=1700, gain=0.25):
    x = silence(d + 0.1)
    for _ in range(count): place(x, ping(rng.uniform(fmin, fmax)) * rng.uniform(0.4, 1.0), rng.uniform(0, d))
    return x * gain
def pop(f=1600):
    t = T(0.04); return (np.sin(2 * np.pi * f * t) * np.exp(-t * 120) + hp(N(0.04), 2000) * np.exp(-t * 400) * 0.6)
def tear(d=0.28):
    """thread tearing: crackle that thickens, then lets go"""
    x = silence(d); n = int(60 * d)
    for k in range(n):
        at = d * (k / n) ** 0.6; place(x, hp(N(0.006), 1500) * rng.uniform(0.3, 1.0), at)
    return bp(x, 900, 5000) * 1.4
def breath(d=0.9, inhale=True, whistle=True, wet=0.5, f_whistle=2100):
    """air forced through a sewn mouth: aspirated vowel, a thin whistle past the stitches, wet crackle"""
    t = T(d); x = N(d); a = np.sin(np.pi * np.clip(t / d, 0, 1)) ** (0.8 if inhale else 0.5)
    v = bp(x, 450, 650) * 1.0 + bp(x, 1300, 1700) * 0.6 + bp(x, 2300, 2800) * 0.3
    v *= a * (0.6 if inhale else 1.0)
    if whistle:
        f = f_whistle * (1 + 0.04 * np.sin(2 * np.pi * 5.5 * t) + (0.06 if inhale else -0.05) * t / d)
        v += np.sin(2 * np.pi * np.cumsum(f) / SR) * a ** 2 * 0.08
    for _ in range(int(wet * 14 * d)):
        place(v, lp(N(0.004), 3000) * rng.uniform(0.1, 0.4), rng.uniform(0, d))
    return lp(v, 3600)
def two_voices(dur, f0, syl, detune=1.06, tremor=6.0, breath_=0.25, sub=0.5, rough=0.0, skew=0.04):
    """the two men: the same cry from two throats, a little apart in pitch, formants and time"""
    a = formant_voice(dur, f0, syl, tremor=tremor, breath=breath_, sub=sub)
    syl2 = [(s[0], s[1] * 0.92, s[2] * 1.08, s[3], s[4] * 0.8) for s in syl]
    b = formant_voice(dur, [f * detune for f in f0], syl2, tremor=tremor * 1.3, breath=breath_, sub=sub * 0.6)
    v = a + np.concatenate([silence(skew), b])[:len(a)]
    if rough:                                                         # the rasp: the voice beating against itself
        t = T(dur); v *= 1 + rough * 0.5 * np.tanh(3 * np.sin(2 * np.pi * 27 * t))
        v = np.tanh(v * (1 + rough * 2))
    return lp(v, 4200)                                                # no digital fizz above a throat's reach
def beast(dur, f0, syl, rough=0.4, detune=1.04, sub=1.2, growl=0.5, att=0.15, rel=0.45, skew=0.03):
    """the throat it has now: a chest-deep growl, mostly below 1 kHz, throbbing about ten times a second,
    with the noise of air dragged over a ruined larynx riding on every pulse - still two of them, just apart"""
    lo = [(t, F1 * 0.62, F2 * 0.7, F3 * 0.62, g) for (t, F1, F2, F3, g) in syl]
    a = formant_voice(dur, f0, lo, tremor=10.0, breath=0.08, sub=sub)
    lo2 = [(t, F1 * 0.94, F2 * 1.06, F3, g * 0.75) for (t, F1, F2, F3, g) in lo]
    b = formant_voice(dur, [f * detune for f in f0], lo2, tremor=8.6, breath=0.08, sub=sub * 0.7)
    v = a + np.concatenate([silence(skew), b])[:len(a)]
    t = T(dur); n = len(t)
    fm = np.interp(t, np.linspace(0, dur, len(f0)), f0)
    ph = 2 * np.pi * np.cumsum(fm) / SR
    gn = bp(N(dur), 120, 2000) * (0.5 + 0.5 * np.sin(ph)) ** 2 * growl      # turbulence pulsing with each glottal beat
    chest = sum(np.sin(ph * h + 0.4 * h) / h ** 0.7 for h in range(1, 5))  # the chest: the fundamental and its first few
    rum = np.sin(ph * 0.5) * 0.3                                             # the floor under it
    shape = np.minimum(1, t / att) * np.exp(-np.maximum(0, t - att) / max(rel, 1e-3) * 0.9)
    shape *= 1 + 0.35 * np.sin(2 * np.pi * 10.2 * t + 1.0)                 # the throb
    v = (v / (np.max(np.abs(v)) + 1e-9) * 1.5 + chest / (np.max(np.abs(chest)) + 1e-9) * 1.1
         + gn / (np.max(np.abs(gn)) + 1e-9) * 1.3 * (0.6 + growl) + rum) * shape
    if rough: v = np.tanh(v * (1.2 + rough * 2.0))
    v = v + bp(v, 260, 1100) * 1.6                                           # the throat's middle, where a growl reads as a voice
    return lp(v, 2300)
OPEN = lambda t, g=1.0: (t, 760, 1200, 2500, g)
ROUND = lambda t, g=1.0: (t, 560, 880, 2400, g)
SHUT = lambda t, g=1.0: (t, 380, 760, 2200, g)

def write(name, v, peak=0.9, reel=True):
    v = fade(v); v = v / (np.max(np.abs(v)) + 1e-9) * peak
    wav = '/tmp/%s.wav' % name
    with wave.open(wav, 'wb') as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((v * 32767).astype(np.int16).tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4', os.path.join(globals()['OUT'], name + '.ogg')], check=True)
    if reel: REEL.append((name, v))
    print('%-16s %.2fs' % (name, len(v) / SR))

AH = lambda t, g=1.0: (t, 700, 1150, 2500, g)
OH = lambda t, g=1.0: (t, 480, 820, 2400, g)
UH = lambda t, g=1.0: (t, 560, 1000, 2450, g)
MM = lambda t, g=1.0: (t, 300, 900, 2200, g)

# ---------------- always going ----------------
for i in range(3):                                                    # idle: a snort through the stitches, then a grunt
    inh = breath(rng.uniform(0.35, 0.5), True, f_whistle=rng.uniform(1700, 2100), wet=0.6) * 0.45
    g = beast(rng.uniform(0.7, 1.0), [62 + 6 * i, 70 + 4 * i, 58], [SHUT(0, 0.6), ROUND(0.25, 1.0), SHUT(0.6, 0.5)], rough=0.35, att=0.12, rel=0.4)
    v = np.concatenate([inh, silence(0.05), g])
    if i == 1: v = np.concatenate([v, silence(0.18), breath(0.3, False, whistle=False, wet=1.2) * 0.5])   # a huff after
    if i == 2: v = np.concatenate([v, silence(0.25), beast(0.6, [56, 60, 50], [SHUT(0, 0.5), ROUND(0.3, 0.8)], rough=0.3, att=0.1, rel=0.3) * 0.7])
    write('idle%d' % (i + 1), v)

for i in range(3):                                                    # footstep: weight, slosh, saddle, chain
    d = 0.7; v = silence(d)
    place(v, thump(0.65, 42 - 3 * i, 18, 7) * 1.4, 0)
    place(v, slap(0.08, 200, 1500, 60) * 0.5, 0)
    place(v, slosh(0.45, 0.6), 0.02)
    place(v, creak(0.16, (40, 70), (330, 650, 1100)) * 0.35, 0.05)
    place(v, rattle(0.22, 4, gain=0.12), 0.03)
    write('step%d' % (i + 1), np.tanh(v * 1.5))

v = silence(0.6)                                                      # stitches straining
place(v, creak(0.35, (25, 55), (420, 900, 1600)) * 0.6, 0)
place(v, pop(1500), 0.33); place(v, pop(1900) * 0.7, 0.44)
write('stitch', v)

# ---------------- when you hit it ----------------
for i in range(3):
    d = 0.75; v = silence(d)
    place(v, thump(0.4, 70, 30, 12) * 0.9, 0); place(v, slap(0.1) * 0.8, 0)
    g = beast(0.6, [84 + 6 * i, 74, 60], [OPEN(0, 1.0), ROUND(0.3, 0.6)], rough=0.7, att=0.04, rel=0.3, growl=0.7)
    place(v, g * 0.9, 0.03)
    if i == 2: place(v, tear(0.25) * 0.5, 0.06)                       # a big one tears a seam
    write('hurt%d' % (i + 1), v)

v = np.concatenate([breath(0.45, True, wet=1.5) * 0.6, breath(0.35, False, wet=2.0),     # low health: ragged, bubbling
                    breath(0.4, True, wet=1.5) * 0.6, breath(0.5, False, wet=2.5)])
gurgle = silence(len(v) / SR)
for _ in range(18):
    tt = T(0.035); place(gurgle, np.sin(2 * np.pi * np.cumsum(rng.uniform(260, 600) + 3000 * tt) / SR) * np.sin(np.pi * tt / 0.035) * 0.25, rng.uniform(0, len(v) / SR - 0.05))
write('lowhp', v + gurgle)

d = 3.4; v = silence(d)                                               # death: the two voices come apart, the thread goes
g = beast(2.3, [78, 72, 60, 46, 34], [ROUND(0, 0.8), OPEN(0.5, 1.0), ROUND(1.2, 0.8), SHUT(1.9, 0.4)], rough=0.6, detune=1.03, att=0.2, rel=1.6, sub=1.4)
g2 = beast(2.3, [80, 78, 70, 62, 54], [ROUND(0, 0.5), OPEN(0.5, 0.8), OPEN(1.2, 0.6), SHUT(1.9, 0.3)], rough=0.5, detune=1.0, att=0.25, rel=1.4)
place(v, reverb(g + np.concatenate([silence(0.0), g2 * np.linspace(0, 1, len(g2))])) * 0.85, 0)     # the second voice pulls away, rising
for k, at in enumerate((1.7, 1.86, 1.95, 2.1, 2.16, 2.3)): place(v, pop(rng.uniform(1300, 2200)) * 0.6, at)
place(v, tear(0.3) * 0.4, 1.75)
place(v, thump(1.0, 46, 20, 4) * 1.6, 2.35); place(v, slap(0.14, 200, 1800, 30) * 0.7, 2.35); place(v, slosh(0.6, 1.0), 2.37)
place(v, creak(0.4, (20, 45), (330, 650, 1100)) * 0.4, 2.7)
write('death', np.tanh(v * 1.3))

# ---------------- attacks ----------------
v = silence(0.8)                                                      # slam: the stake goes up (strain)...
g = beast(0.75, [58, 64, 76, 86], [SHUT(0, 0.4), ROUND(0.25, 0.9), OPEN(0.55, 1.0)], rough=0.6, att=0.4, rel=0.5)
place(v, g * 0.8, 0); place(v, creak(0.5, (20, 50), (420, 900, 1600)) * 0.4, 0.1)
write('slam_raise', v)
d = 1.4; v = silence(d)                                               # ...and comes down
place(v, thump(1.3, 60, 18, 3.2) * 1.6, 0)
place(v, lp(N(0.5), 1600) * np.exp(-T(0.5) * 9) * 0.9, 0)
grav = silence(0.9)
for k in range(160):
    at = 0.85 * (rng.random() ** 1.8); place(grav, lp(N(0.005), 3000) * rng.uniform(0.1, 0.5) * (1 - at), at)
place(v, grav * 0.7, 0.04)
place(v, rattle(0.3, 5, gain=0.15), 0.02)
write('slam', np.tanh(v * 1.4))

d = 1.0; v = silence(d)                                               # lunge, aiming: wood straining, one deep breath in
place(v, creak(0.95, (18, 70), (650, 1300, 2200), q=30) * 0.7, 0)
place(v, breath(0.85, True, whistle=True, wet=0.3, f_whistle=1800) * 0.8, 0.05)
place(v, beast(0.9, [44, 48, 54], [SHUT(0, 0.4), SHUT(0.5, 0.7)], rough=0.3, att=0.6, rel=0.4, growl=0.8) * 0.6, 0.1)
write('lunge_aim', v)
d = 0.75; v = silence(d)                                              # lunge, the thrust: the breath out as a roar, and the stake through the air
g = beast(0.65, [92, 100, 86, 66], [OPEN(0, 1.0), OPEN(0.3, 0.9), ROUND(0.5, 0.5)], rough=1.0, att=0.03, rel=0.35, growl=0.9)
place(v, g, 0)
w = N(0.4); tt = T(0.4); fc = 300 + 1600 * np.sin(np.pi * tt / 0.4)
ws = np.zeros(len(w))
for k in range(0, len(w), 256): ws[k:k + 256] = bp(w[k:k + 256 + 512], max(150, fc[k] * 0.7), fc[k] * 1.3)[:len(ws[k:k + 256])]
place(v, ws * np.sin(np.pi * tt / 0.4) * 0.8, 0.02)
write('lunge_thrust', v)
d = 0.6; v = silence(d)                                               # ...and what it goes through
place(v, thump(0.35, 90, 40, 14) * 1.2, 0); place(v, slap(0.1, 250, 2600, 40), 0)
sq = lp(N(0.3), 900) * np.exp(-T(0.3) * 10); place(v, sq * 0.6, 0.03)
place(v, slosh(0.4, 0.8), 0.05)
write('lunge_hit', np.tanh(v * 1.5))

v = reverb(beast(1.4, [66, 84, 94, 82, 62], [ROUND(0, 0.6), OPEN(0.3, 1.0), OPEN(0.8, 0.9), ROUND(1.1, 0.5)], rough=0.8, att=0.25, rel=0.9))
write('bellow', v)                                                    # whipped into a charge

# ---------------- the rider dies ----------------
d = 2.8; v = silence(d)
for k in range(9): place(v, ping(rng.uniform(700, 1300), 0.12) * (0.5 - k * 0.04), 0.03 + k * 0.07 * (1 + k * 0.1))
place(v, thump(0.3, 140, 90, 18) * 0.3, 0.0)
g = beast(2.1, [76, 92, 98, 88, 66], [ROUND(0, 0.5), OPEN(0.4, 1.0), OPEN(1.2, 0.9), SHUT(1.8, 0.4)], rough=0.8, detune=1.0, att=0.3, rel=1.3)
g2 = beast(2.1, [78, 100, 110, 102, 80], [ROUND(0, 0.4), OPEN(0.4, 0.9), OPEN(1.2, 0.8), SHUT(1.8, 0.3)], rough=0.7, detune=1.0, att=0.3, rel=1.2)
place(v, reverb(g + g2, ((0.12, 0.45), (0.3, 0.3), (0.55, 0.18))), 0.55)                # two throats, out of tune with each other
write('rider_lost', v)

v = silence(1.6)                                                      # berserk idle: snarling, huffing
place(v, beast(1.0, [54, 60, 52, 58], [SHUT(0, 0.6), ROUND(0.4, 0.9), SHUT(0.8, 0.6)], rough=1.1, att=0.08, rel=0.7, growl=1.0) * 0.9, 0)
for at in (1.0, 1.2, 1.38): place(v, breath(0.16, False, whistle=False, wet=1.0) * 0.9, at)
write('berserk', v)

# ---------------- the rider ----------------
d = 0.55; v = silence(d)                                              # the whip
tt = T(0.12); sw = hp(N(0.12), 1500) * (tt / 0.12) ** 2 * 0.4; place(v, sw, 0)
cr = hp(N(0.012), 2500) * np.exp(-T(0.012) * 300) * 2.5; place(v, cr, 0.12)
place(v, cr * 0.25, 0.2)
write('whip', v)
v = reverb(formant_voice(0.6, [150, 165, 130], [AH(0, 1.0), (0.3, 300, 2200, 2900, 0.0), AH(0.34, 0.8)], tremor=4, breath=0.4, sub=0.1))
write('rider_bark', np.tanh(v * 1.6))                                 # "HAH-ya!"
d = 0.9; v = silence(d)                                               # the rider's death: a thin cry, cut off
c = formant_voice(0.5, [210, 280, 300], [AH(0, 0.6), (0.2, 650, 1700, 2700, 1.0)], tremor=8, breath=0.35, sub=0.05)
c[-int(0.01 * SR):] *= np.linspace(1, 0, int(0.01 * SR))
place(v, c, 0); place(v, thump(0.3, 80, 40, 14) * 0.4, 0.56)
write('rider_death', v)

# all of it in a row, to listen to
gap = silence(0.7)
reel = np.concatenate([np.concatenate([x / (np.max(np.abs(x)) + 1e-9) * 0.85, gap]) for _, x in REEL])
with wave.open('/tmp/bearer_reel.wav', 'wb') as f:
    f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR); f.writeframes((reel * 32767).astype(np.int16).tobytes())
t0 = 0.0
with open('/tmp/bearer_reel.txt', 'w') as f:
    for name, x in REEL:
        f.write('%5.1fs  %s\n' % (t0, name)); t0 += len(x) / SR + 0.7
print('reel %.1fs' % (len(reel) / SR))
