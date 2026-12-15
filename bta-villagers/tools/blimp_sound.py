"""Sounds for the cult's blimp, synthesised: the propeller's low beating hum (blimp_hum), and the hiss and creak of
the bungee acolyte's rope paying out (bungee_zip) and hauling back in (bungee_haul), and the propeller's whup (blimp_prop).

    python3 tools/blimp_sound.py -> sounds/entity/blimp/*.ogg (events in sounds.json)
"""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import death_scene_sound as ds
ds.OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/entity/blimp/')
os.makedirs(ds.OUT, exist_ok=True)
SR = ds.SR; rng = np.random.default_rng(11)
ds.LOUD.update({'hum': -19.0, 'zip': -16.0, 'haul': -17.0, 'prop': -18.0})

def hum(d=3.2):
    """a slow wooden propeller: a low thrum beating about six times a second, wind over it, fading in and out"""
    t = ds.t_(d)
    beat = 0.55 + 0.45 * np.sin(2 * np.pi * 6.2 * t) ** 2
    body = np.sin(2 * np.pi * 52 * t) * 0.6 + np.sin(2 * np.pi * 104 * t + 0.4) * 0.25 + np.sin(2 * np.pi * 78 * t) * 0.15
    wind = ds.bp(rng.standard_normal(len(t)), 180, 900) * 0.35
    x = (body + wind) * beat * ds.env(len(t), 0.6, 0.8)
    return ds.lp(x, 1400)

def zip_(d=1.1):
    """rope running out fast: a falling hiss, the fibres ticking against the rail"""
    t = ds.t_(d)
    noise = rng.standard_normal(len(t))
    sweep = np.concatenate([ds.bp(noise[i:i + 2205], 400 + 3000 * (1 - i / len(t)), 900 + 4200 * (1 - i / len(t))) for i in range(0, len(t), 2205)])[:len(t)]
    ticks = np.zeros(len(t))
    for k in range(int(d * 34)):
        i = int(k * SR / 34 * (1 + 0.15 * rng.random()))
        if i < len(t) - 200: ticks[i:i + 120] += np.exp(-np.arange(120) / 18.0) * rng.uniform(0.4, 1.0) * np.sign(rng.standard_normal())
    return (sweep * 0.8 + ds.bp(ticks, 1200, 5000) * 0.6) * ds.env(len(t), 0.02, 0.35)

def haul(d=1.8):
    """hauled back up: hand over hand, the rope creaking taut with each pull"""
    t = ds.t_(d); x = np.zeros(len(t))
    for k in range(5):
        i = int(k * 0.34 * SR)
        n = min(int(0.26 * SR), len(t) - i)
        tt = np.arange(n) / SR
        f = 380 + 160 * np.sin(np.pi * tt / tt[-1])
        creak = np.sign(np.sin(2 * np.pi * np.cumsum(f) / SR)) * (rng.random(n) > 0.35)
        x[i:i + n] += ds.bp(creak, 300, 2600) * np.sin(np.pi * tt / tt[-1]) * 0.8
    return x * ds.env(len(t), 0.02, 0.2)

LOOP = 2.0            # the propeller's loop, in seconds at pitch 1: ten beats. MobBlimp restarts it every LOOP / pitch
TAIL = 0.12           # each copy runs this much past the loop, fading out while the next fades in over the same sound

def _per(x, lo=None, hi=None):
    """filtered as one turn of a loop (through the FFT), so its end runs straight into its start"""
    X = np.fft.rfft(x); f = np.fft.rfftfreq(len(x), 1 / SR); g = np.ones_like(f)
    if lo: g *= 1 / np.sqrt(1 + (lo / np.maximum(f, 1e-3)) ** 4)
    if hi: g *= 1 / np.sqrt(1 + (f / hi) ** 4)
    return np.fft.irfft(X * g, len(x))

def prop():
    """the propeller, close to: wooden blades whupping round five times a second, each beat a soft push of air with a
    knock of the hub in it, over the low thrum. One seamless loop of LOOP seconds (every part of it repeats a whole
    number of times in it), then TAIL more of the same, faded: MobBlimp starts each copy as the last one's loop ends,
    so the copies overlap only in their tails, where they are the same sound, and the beat never doubles or dips."""
    rng = np.random.default_rng(23)                                              # its own, so the other sounds stay as they were
    n = int(LOOP * SR); t = np.arange(n) / SR; beats = int(LOOP * 5); per = n // beats
    air_src = _per(rng.standard_normal(n), 90, 520); x = np.zeros(n)
    for k in range(beats):
        m = int(0.17 * SR); tt = np.arange(m) / SR; idx = (k * per + np.arange(m)) % n
        e = np.sin(np.pi * np.minimum(tt / 0.17, 1)) ** 2 * (0.9 + 0.2 * rng.random())
        x[idx] += air_src[idx] * e * 1.2 + np.sin(2 * np.pi * 118 * tt) * np.exp(-tt / 0.018) * 0.5   # the whup, and the hub
    thrum = (np.sin(2 * np.pi * 47 * t) * 0.35 + np.sin(2 * np.pi * 94 * t) * 0.12) * (0.6 + 0.4 * np.sin(2 * np.pi * 5 * t) ** 2)
    loop = _per(x + thrum, None, 1100)
    m = int(TAIL * SR); out = np.concatenate([loop, loop[:m]])
    out[:m] *= np.linspace(0, 1, m); out[-m:] *= np.linspace(1, 0, m)           # the copies' crossfade (they are in phase)
    return out

if __name__ == '__main__':
    ds.write('hum', hum()); ds.write('zip', zip_()); ds.write('haul', haul()); ds.write('prop', prop())
    print('blimp sounds written')
