"""The Sphere's voice: not a language, a pressure. Built from a sub-bass fundamental, formant
resonances swept between vowel-shapes that no throat makes, a 13Hz tremor, breath, and a long dark
tail. Also its pain, its dying, and the whispers it leaks while it hunts.

python3 tools/sphere_voice.py  -> writes ogg files into assets/btavillagers/sounds/entity/sphere/
"""
import os, subprocess, numpy as np

SR = 22050
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/sounds/entity/sphere')
os.makedirs(OUT, exist_ok=True)
rng = np.random.default_rng(13)

def formant_voice(dur, f0_curve, syllables, tremor=13.0, breath=0.12, sub=0.5):
    """additive god-speech: harmonics weighted by moving formant gaussians"""
    n = int(dur * SR); t = np.arange(n) / SR
    f0 = np.interp(t, np.linspace(0, dur, len(f0_curve)), f0_curve)
    phase = 2 * np.pi * np.cumsum(f0) / SR
    # formant tracks: list of (time, F1, F2, F3) -> interpolate
    st = np.array([s[0] for s in syllables])
    F = np.stack([np.interp(t, st, [s[k] for s in syllables]) for k in (1, 2, 3)])
    BW = (90.0, 140.0, 220.0)
    v = np.zeros(n)
    for h in range(1, 42):
        fh = f0 * h
        amp = np.zeros(n)
        for k in range(3):
            amp += np.exp(-((fh - F[k]) ** 2) / (2 * BW[k] ** 2)) * (1.0, 0.55, 0.3)[k]
        amp *= 1.0 / (1 + 0.12 * h)
        v += amp * np.sin(phase * h + 0.13 * h)
    # amplitude per syllable: raised-cosine humps between syllable times
    env = np.zeros(n)
    for i, s in enumerate(syllables):
        t0 = s[0]; t1 = syllables[i + 1][0] if i + 1 < len(syllables) else dur
        m = (t >= t0) & (t < t1)
        x = (t[m] - t0) / max(1e-6, (t1 - t0))
        env[m] = np.sin(np.clip(x, 0, 1) * np.pi) ** 0.6 * s[4]
    v *= env * (1 + 0.25 * np.sin(2 * np.pi * tremor * t))              # the tremor of something too large
    v += sub * env * np.sin(phase * 0.5)                                # the sub-octave, felt not heard
    br = rng.normal(0, 1, n)
    br = np.convolve(br, np.ones(40) / 40, 'same') * env * breath       # breath through no mouth
    v += br
    return v

def reverb(v, taps=((0.09, 0.5), (0.21, 0.32), (0.37, 0.2), (0.61, 0.12))):
    out = np.copy(v)
    for d, g in taps:
        k = int(d * SR)
        out[k:] += v[:-k] * g
    return out

def norm(v, peak=0.92):
    return (v / (np.max(np.abs(v)) + 1e-9) * peak)

def write(name, v):
    import wave
    w = norm(v)
    pcm = (w * 32767).astype(np.int16)
    wav = os.path.join('/tmp', name + '.wav')
    with wave.open(wav, 'wb') as f:
        f.setnchannels(1); f.setsampwidth(2); f.setframerate(SR)
        f.writeframes(pcm.tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav,
                    '-c:a', 'libvorbis', '-q:a', '3', os.path.join(OUT, name + '.ogg')], check=True)
    print(name, round(len(v) / SR, 2), 's')

# --- I AM MADE WHOLE: five vast syllables, falling pitch, the last one held ---
v = formant_voice(4.6,
    [62, 66, 58, 64, 55, 52, 48],
    [(0.0, 320, 800, 2400, 1.0), (0.8, 700, 1100, 2500, 1.1), (1.5, 420, 1900, 2600, 0.9),
     (2.1, 300, 700, 2300, 1.15), (2.9, 500, 1000, 2400, 1.3)],
    tremor=11.0)
boom_t = np.arange(int(1.2 * SR)) / SR
boom = np.sin(2 * np.pi * (40 - 18 * boom_t) * boom_t) * np.exp(-boom_t * 2.2) * 1.4
v[:len(boom)] += boom
write('voice_awaken', reverb(v))

# --- pain: two roars, pitch torn upward then collapsing ---
for i, (f0s, syl) in enumerate(((
        [70, 95, 88, 60], [(0.0, 600, 1200, 2600, 1.2), (0.5, 800, 1400, 2700, 1.3), (1.0, 400, 900, 2400, 0.8)]),(
        [64, 90, 74, 52], [(0.0, 700, 1300, 2500, 1.3), (0.4, 500, 1000, 2600, 1.1), (0.9, 350, 800, 2300, 0.9)]))):
    r = formant_voice(1.6, f0s, syl, tremor=17.0, breath=0.3)
    r += rng.normal(0, 0.12, len(r)) * np.exp(-np.arange(len(r)) / (0.25 * SR))
    write('voice_hurt%d' % (i + 1), reverb(r, (((0.07, 0.4), (0.19, 0.22)))))

# --- dying: one long unravelling groan, 70Hz down to 26, syllables melting together ---
v = formant_voice(5.2,
    [70, 62, 55, 46, 38, 30, 26],
    [(0.0, 500, 1000, 2400, 1.1), (1.0, 400, 850, 2300, 1.0), (2.0, 330, 700, 2200, 0.9),
     (3.2, 280, 600, 2100, 0.75), (4.2, 240, 520, 2000, 0.5)],
    tremor=8.0, breath=0.2, sub=0.7)
fade = np.linspace(1, 0, len(v)) ** 1.5
thud_t = np.arange(int(0.8 * SR)) / SR
thud = np.sin(2 * np.pi * 34 * thud_t) * np.exp(-thud_t * 5) * 1.2
v = v * fade
v[int(4.3 * SR):int(4.3 * SR) + len(thud)] += thud
write('voice_death', reverb(v))

# --- whispers: no pitch, just shaped breath that almost says something ---
for i in range(2):
    n = int(2.6 * SR); t = np.arange(n) / SR
    w = rng.normal(0, 1, n)
    # sweep a narrow comb of resonances through it like sibilants
    out = np.zeros(n)
    for k, (a, b) in enumerate(((1800, 900), (2600, 1400), (3400, 600))):
        f = a + b * np.sin(2 * np.pi * (0.5 + 0.3 * k + i * 0.2) * t + k)
        out += np.sin(2 * np.pi * np.cumsum(f) / SR + np.pi * k / 3) * w * (0.5 - 0.12 * k)
    syl = np.clip(np.sin(2 * np.pi * (2.1 + 0.4 * i) * t) - 0.2, 0, 1) ** 0.5
    out = np.convolve(out * syl, np.ones(14) / 14, 'same')
    write('whisper%d' % (i + 1), reverb(out, (((0.13, 0.45), (0.31, 0.25)))) * 0.7)
