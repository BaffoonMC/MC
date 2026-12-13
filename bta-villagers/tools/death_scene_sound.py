"""Sounds for the death scenes (ScreenDeathScene), all synthesised here: a sinking drone, a single heartbeat (the
screen plays it slower and slower until it stops), a soft quill for the captions, wind and flies, wood creaking and a
rope pulled tight, a body dragged through grass, a blade scraped and a drip, and a low wordless choir.

    python3 tools/death_scene_sound.py -> sounds/death/*.ogg (events death_* in sounds.json)
"""
import os, sys, subprocess
import numpy as np
from scipy.signal import butter, sosfilt
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/death/')
SR = 44100
rng = np.random.default_rng(7)
def t_(d): return np.arange(int(d * SR)) / SR
def lp(x, fc): return sosfilt(butter(2, fc / (SR / 2), output='sos'), x)
def bp(x, lo, hi): return sosfilt(butter(2, [lo / (SR / 2), hi / (SR / 2)], btype='band', output='sos'), x)
def norm(x, peak=0.9): return x / (np.max(np.abs(x)) + 1e-9) * peak
def env(n, a, d):
    e = np.ones(n); A = int(a * SR); D = int(d * SR)
    if A: e[:A] = np.linspace(0, 1, A)
    if D: e[-D:] = np.linspace(1, 0, D)
    return e
LOUD = {'drone': -11.0, 'beat': -12.0, 'quill1': -20.0, 'quill2': -20.0, 'quill3': -20.0, 'flies': -17.0, 'creak': -17.0,
        'drag': -16.0, 'blade': -18.0, 'choir': -12.0}       # RMS targets in dBFS over the sounding part, to sit level with the game's own
def loud(x, target):
    """brought up to a loudness (measured over the sounding part only), soft-limited so the peaks stay under full scale"""
    m = x if x.ndim == 1 else x.mean(1)
    a = np.abs(m); on = a > 0.02 * a.max()
    rms = np.sqrt(np.mean(m[on] ** 2)) + 1e-9
    g = 10 ** (target / 20) / rms
    return np.tanh(x * g * 1.3) / np.tanh(1.3) * 0.98 if g * a.max() > 0.98 else x * g

def write(name, x):
    x = loud(x, LOUD.get(name, -14.0))
    st = x if x.ndim == 2 else x[:, None]
    pcm = (np.clip(st, -1, 1) * 32767).astype('<i2').tobytes()
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-f', 's16le', '-ar', str(SR), '-ac', str(st.shape[1]), '-i', '-',
                    '-map', '0:a:0', '-c:a', 'libvorbis', '-q:a', '4', OUT + name + '.ogg'], input=pcm, check=True)

def drone(d=40.0):
    t = t_(d); x = np.zeros_like(t)
    for f, a in ((41.2, 1.0), (41.6, 0.8), (55.0, 0.5), (61.7, 0.35), (82.4, 0.25), (123.5, 0.12)):
        ph = 2 * np.pi * np.cumsum(f * (1 - 0.02 * np.minimum(t / 26.0, 1.0))) / SR
        x += a * (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph))
    x += lp(rng.normal(0, 1, len(t)), 90) * 3.0
    x *= (0.25 + 0.75 * np.minimum(t / 24.0, 1.0) ** 1.6) * (1 + 0.12 * np.sin(2 * np.pi * 0.13 * t)) * env(len(t), 2.5, 3.0)
    return norm(x, 0.8)

def heartbeat():
    def thump(f, amp, n=0.18):
        tt = t_(n); e = np.exp(-tt * 28)
        return (np.sin(2 * np.pi * f * tt * (1 - 0.35 * tt / n)) * e + lp(rng.normal(0, 1, len(tt)), 900) * np.exp(-tt * 120) * 0.6) * amp
    x = np.zeros(int(0.5 * SR)); a = thump(52, 1.0); b = thump(46, 0.7)
    x[:len(a)] += a; j = int(0.24 * SR); x[j:j + len(b)] += b
    return norm(lp(x, 400), 0.9)

def quill(seed):
    """a soft scratch of the pen: two or three light strokes, dull rather than hissing"""
    r = np.random.default_rng(seed); x = np.zeros(int(0.16 * SR)); tt = 0.0
    for _ in range(r.integers(2, 4)):
        n = int(r.uniform(0.03, 0.05) * SR)
        if int(tt * SR) + n > len(x): break
        seg = bp(r.normal(0, 1, n), 1100, 3000) * np.hanning(n) ** 2 * r.uniform(0.5, 1.0)
        i = int(tt * SR); x[i:i + n] += seg; tt += r.uniform(0.04, 0.06)
    return norm(lp(x, 3200), 0.35)

def wind_flies(d=16.0):
    """a low wind moaning over the hill, and a few flies drifting in close and away again - creeping in, never sudden"""
    t = t_(d)
    w = np.cumsum(rng.normal(0, 1, len(t))); w -= lp(w, 0.3); w = lp(w, 320)
    howl = bp(rng.normal(0, 1, len(t)), 240, 420) * (0.5 + 0.5 * np.sin(2 * np.pi * 0.06 * t)) * 0.25
    w = norm(w * (0.6 + 0.4 * np.sin(2 * np.pi * 0.07 * t + 1)), 0.5) + norm(howl, 0.12)
    L = np.zeros_like(t); R = np.zeros_like(t)
    for k in range(3):
        f0 = rng.uniform(190, 235)
        fr = f0 * (1 + 0.035 * np.sin(2 * np.pi * rng.uniform(0.4, 1.2) * t + k) + 0.01 * np.sin(2 * np.pi * 7.3 * t + k))
        ph = 2 * np.pi * np.cumsum(fr) / SR
        buzz = np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph)          # round, not rasping
        near = np.zeros_like(t); tt = rng.uniform(0.5, 4.0)                   # it comes close for a few seconds, then drifts off
        while tt < d:
            L_ = rng.uniform(2.0, 4.5); i0 = int(tt * SR); n = min(int(L_ * SR), len(t) - i0)
            near[i0:i0 + n] += (0.5 - 0.5 * np.cos(np.linspace(0, 2 * np.pi, n))) * rng.uniform(0.5, 1.0)
            tt += L_ + rng.uniform(1.0, 3.5)
        near = np.clip(near, 0, 1)
        close = bp(buzz, 150, 1800); far = lp(buzz, 450)                       # duller when it is further off
        b = (close * near + far * 0.35 * (1 - near) * 0.5) * (0.15 + 0.85 * near) * 0.07
        pan = 0.5 + 0.45 * np.sin(2 * np.pi * rng.uniform(0.05, 0.12) * t + k * 2.1)
        L += b * (1 - pan); R += b * pan
    e = np.ones(len(t)); fi = int(5.0 * SR); fo = int(3.0 * SR)
    e[:fi] = (np.linspace(0, 1, fi)) ** 2; e[-fo:] = np.linspace(1, 0, fo) ** 1.5      # a long, slow way in
    return np.stack([(w + L) * e, (w + R) * e], 1)

def distant(x, mix=0.28, length=1.1):
    """a little room around it, so it sounds further off than right beside you"""
    n = int(length * SR); ir = rng.normal(0, 1, n) * np.exp(-np.linspace(0, 6, n)); ir = lp(ir, 2500); ir /= np.sqrt(np.sum(ir ** 2))
    from scipy.signal import fftconvolve
    wet = fftconvolve(x, ir)[:len(x)]
    return (1 - mix) * x + mix * wet * (np.max(np.abs(x)) / (np.max(np.abs(wet)) + 1e-9))

def creak(d=5.0):
    x = np.zeros(int(d * SR))
    for start, length, f0, f1 in ((0.3, 1.4, 9, 32), (2.2, 1.1, 14, 26), (3.6, 1.0, 20, 10)):
        tt = t_(length); rate = np.linspace(f0, f1, len(tt)) + 3 * np.sin(2 * np.pi * 3 * tt)
        imp = (np.diff(np.floor(np.cumsum(rate) / SR), prepend=0) > 0).astype(float) * rng.uniform(0.6, 1.0, len(tt))
        y = sum(bp(imp, fr * 0.92, fr * 1.08) * (1.0 if fr < 700 else 0.6) for fr in (330, 610, 940, 1450)) * np.hanning(len(tt))
        i = int(start * SR); x[i:i + len(y)] += y
    n = int(0.9 * SR); u = np.linspace(0, 1, n)
    x[int(1.6 * SR):int(1.6 * SR) + n] += bp(rng.normal(0, 1, n), 900, 3200) * u ** 2 * np.exp(-u * 0.5) * 0.4
    return norm(x, 0.8)

def drag(d=7.0):
    x = np.zeros(int(d * SR)); tt = 0.2
    while tt < d - 1.0:
        L = rng.uniform(0.7, 1.0); n = int(L * SR); e = np.sin(np.linspace(0, np.pi, n)) ** 1.5
        s = bp(rng.normal(0, 1, n), 300, 4000) * e + lp(rng.normal(0, 1, n), 120) * e * 1.5
        i = int(tt * SR); x[i:i + n] += s[:len(x) - i]; tt += L + rng.uniform(0.35, 0.6)
    return norm(x, 0.7)

def blade_drip(d=6.0):
    x = np.zeros(int(d * SR))
    for start, length in ((0.3, 1.8), (2.6, 1.3)):
        tt = t_(length); exc = rng.normal(0, 1, len(tt)) * np.hanning(len(tt))
        y = sum(bp(exc, fr * 0.985, fr * 1.015) * g for fr, g in ((1230, 1.0), (2710, 0.7), (4120, 0.5), (6050, 0.3)))
        i = int(start * SR); x[i:i + len(y)] += y
    for tt0 in (4.4, 5.1, 5.6):
        n = int(0.12 * SR); tt = t_(0.12)
        x[int(tt0 * SR):int(tt0 * SR) + n] += np.sin(2 * np.pi * np.cumsum(np.linspace(900, 2400, n)) / SR) * np.exp(-tt * 55) * 0.9
    return norm(x, 0.75)

def choir(d=10.0):
    t = t_(d); x = np.zeros_like(t)
    for f in (73.4, 87.3, 110.0, 103.8, 146.8):
        for v in range(3):
            ph = 2 * np.pi * np.cumsum(f * (1 + rng.uniform(-0.006, 0.006)) * (1 + 0.004 * np.sin(2 * np.pi * rng.uniform(4.5, 5.5) * t + v))) / SR
            x += sum(np.sin(h * ph) / h for h in range(1, 24)) * 0.15
    y = bp(x, 250, 350) + bp(x, 600, 700) * 0.6 + bp(x, 2300, 2600) * 0.25
    y *= np.clip(t / 3.5, 0, 1) ** 2 * (1 - np.clip((t - (d - 1.5)) / 1.5, 0, 1))
    return norm(y, 0.8)

if __name__ == '__main__':
    os.makedirs(OUT, exist_ok=True)
    write('drone', drone()); write('beat', heartbeat())
    for i in range(3): write('quill%d' % (i + 1), quill(i + 11))
    write('flies', wind_flies()); write('creak', distant(creak())); write('drag', distant(drag(), 0.2)); write('blade', distant(blade_drip(), 0.32)); write('choir', choir())
    print('death scene sounds written to', os.path.normpath(OUT))
