"""The abandoned village's soundscape - synthesised here (the distant chant is the mod's own chant, pushed far off).

    wind        a low, hollow wind with gusts in it (laid under everything while you are there)
    creak1-3    a shutter or a door somewhere, moving in that wind
    flies1-2    the buzz around the staked bodies
    chant_far1-2  the cult's chant, from far away and no clear direction
    sting       what you hear as you walk in: a low drone that swells and sinks

    python3 tools/village_ambience_sound.py -> sounds/ambient/village/*.ogg
"""
import os, subprocess, wave
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(HERE, 'bearer_sound.py')).read()
exec(src[:src.index('# ---------------- always going')])        # noise, filters, creak(), reverb(), write() ...
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/ambient/village')
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(77)

def smooth_noise(d, rate):
    """a slow random curve, `rate` wobbles a second"""
    n = int(d * SR); k = max(2, int(d * rate) + 2)
    pts = rng.uniform(0, 1, k)
    return np.interp(np.linspace(0, k - 1, n), np.arange(k), pts)

# wind: band-passed noise whose centre and loudness drift; a hollow whistle comes and goes in the gusts
d = 11.0; t = T(d); x = N(d)
gust = smooth_noise(d, 0.35) ** 1.6
v = np.zeros(len(t))
for k in range(0, len(t), 1024):
    fc = 220 + 380 * gust[k]
    seg = x[max(0, k - 2048):k + 1024 + 2048]
    f = bp(seg, fc * 0.6, fc * 1.6)
    off = k - max(0, k - 2048)
    v[k:k + 1024] = f[off:off + 1024][:len(v[k:k + 1024])]
v *= 0.35 + 0.65 * gust
whistle = np.sin(2 * np.pi * np.cumsum(520 + 160 * gust) / SR) * np.maximum(0, gust - 0.55) ** 2 * 0.5
v = lp(v + whistle + lp(N(d), 120) * 0.25, 2200)
v[:int(1.2 * SR)] *= np.linspace(0, 1, int(1.2 * SR)); v[-int(1.2 * SR):] *= np.linspace(1, 0, int(1.2 * SR))   # crossfades into itself
write('wind', v, peak=0.6, reel=False)

for i in range(3):                                                   # a shutter or door in the wind: a slow groan, sometimes a knock
    d = rng.uniform(1.3, 2.2); v = silence(d)
    place(v, creak(d * 0.8, (8 + 4 * i, 22 + 6 * i), (310 + 60 * i, 640 + 90 * i, 1180), q=26) * 0.9, 0.05)
    if i != 1: place(v, thump(0.25, 140, 90, 22) * 0.35, d * 0.82); place(v, slap(0.05, 400, 2400, 80) * 0.3, d * 0.82)
    write('creak%d' % (i + 1), reverb(v, ((0.07, 0.35), (0.16, 0.2), (0.3, 0.1))), peak=0.7, reel=False)

for i in range(2):                                                   # flies: a few wingbeat tones wandering in pitch and distance
    d = 2.6; t = T(d); v = np.zeros(len(t))
    for _ in range(4):
        f0 = rng.uniform(170, 240); wob = smooth_noise(d, 2.5)
        fly = np.sin(2 * np.pi * np.cumsum(f0 * (0.85 + 0.3 * wob)) / SR)
        fly = np.sign(fly) * np.abs(fly) ** 0.4                      # buzzy
        v += fly * (0.3 + 0.7 * smooth_noise(d, 1.5)) * rng.uniform(0.4, 1.0)
    v = bp(v, 150, 3000); v[:2000] *= np.linspace(0, 1, 2000); v[-4000:] *= np.linspace(1, 0, 4000)
    write('flies%d' % (i + 1), v, peak=0.5, reel=False)

CH = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds')
for i in (1, 2):                                                     # the chant, far off: dulled, smeared, echoing
    w = '/tmp/chant%d_src.wav' % i
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', os.path.join(CH, 'chant%d.ogg' % i), '-ac', '1', '-ar', str(SR), w], check=True)
    with wave.open(w) as f: c = np.frombuffer(f.readframes(f.getnframes()), np.int16) / 32767
    c = lp(c, 900)
    c = reverb(c, ((0.11, 0.6), (0.23, 0.45), (0.37, 0.35), (0.52, 0.25), (0.71, 0.18), (0.95, 0.12)))
    c = np.concatenate([silence(0.3), c, silence(1.2)])
    c = reverb(c, ((0.6, 0.3), (1.1, 0.15)))
    write('chant_far%d' % i, c, peak=0.55, reel=False)

# the sting: a cluster of low detuned tones swelling out of nothing, a sub under it, then sinking away
d = 7.0; t = T(d)
env = np.minimum(1, (t / 2.6) ** 2) * np.exp(-np.maximum(0, t - 2.8) / 1.9)
v = np.zeros(len(t))
for f, a in ((55, 1.0), (58.3, 0.8), (82.4, 0.55), (87.3, 0.45), (110, 0.3), (116.5, 0.25)):
    ph = 2 * np.pi * np.cumsum(f * (1 - 0.02 * t / d)) / SR       # everything sags a little as it goes
    v += a * (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph))
v += np.sin(2 * np.pi * 36 * t) * 0.9                                # felt more than heard
air = bp(N(d), 300, 1400) * smooth_noise(d, 0.6) * 0.4               # a breath of noise through it
v = (v / np.max(np.abs(v)) + air) * env
v = reverb(lp(v, 1800), ((0.13, 0.4), (0.29, 0.28), (0.47, 0.18), (0.8, 0.1)))
write('sting', v, peak=0.8, reel=False)
