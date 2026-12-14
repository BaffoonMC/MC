"""Sounds for the cult's blimp, synthesised: the propeller's low beating hum (blimp_hum), and the hiss and creak of
the bungee acolyte's rope paying out (bungee_zip) and hauling back in (bungee_haul); the propeller's whup (blimp_prop),
the hide drum the crew beat as they hunt (blimp_drum, blimp_drum_hard), and the creak of the gondola taking the
strain (blimp_creak).

    python3 tools/blimp_sound.py -> sounds/entity/blimp/*.ogg (events in sounds.json)
"""
import os, sys
import numpy as np
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import death_scene_sound as ds
ds.OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/entity/blimp/')
os.makedirs(ds.OUT, exist_ok=True)
SR = ds.SR; rng = np.random.default_rng(11)
ds.LOUD.update({'hum': -19.0, 'zip': -16.0, 'haul': -17.0, 'prop': -18.0, 'drum1': -14.0, 'drum2': -13.0,
                'creak1': -19.0, 'creak2': -19.0, 'creak3': -19.0})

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

def prop(d=1.6):
    """the propeller, close to: wooden blades whupping round five times a second, each beat a soft push of air with a
    knock of the hub in it, over the low thrum; played over and over, overlapping, pitched up the faster it goes"""
    t = ds.t_(d); x = np.zeros(len(t)); per = int(SR / 5.0)
    for k in range(int(d * 5) + 1):
        i = k * per; n = min(int(0.17 * SR), len(t) - i)
        if n <= 0: break
        tt = np.arange(n) / SR; e = np.sin(np.pi * np.minimum(tt / 0.17, 1)) ** 2
        air = ds.bp(rng.standard_normal(n), 90, 520) * e * 1.2                        # the whup
        knock = np.sin(2 * np.pi * 118 * tt) * np.exp(-tt / 0.018) * 0.5                 # the hub, wood on iron
        x[i:i + n] += air + knock
    thrum = (np.sin(2 * np.pi * 47 * t) * 0.35 + np.sin(2 * np.pi * 94 * t) * 0.12) * (0.6 + 0.4 * np.sin(2 * np.pi * 5 * t) ** 2)
    return ds.lp(x + thrum, 1100) * ds.env(len(t), 0.25, 0.45)

def drum(accent):
    """a hand drum of stretched hide, beaten with the palm: a dull low boom and the slap of the skin. The accent is
    struck harder, lower, with a buzz of the loose lacing"""
    d = 0.9; t = ds.t_(d)
    f0 = 74 if accent else 88
    f = f0 * (1 + 0.5 * np.exp(-t / 0.025))                                            # the skin's pitch drops as it settles
    boom = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t / (0.32 if accent else 0.22))
    over = np.sin(2 * np.pi * np.cumsum(f * 1.59) / SR) * np.exp(-t / 0.07) * 0.35
    slap = ds.bp(rng.standard_normal(len(t)), 250, 2400) * np.exp(-t / 0.012) * (0.9 if accent else 0.6)
    x = boom + over + slap
    if accent: x += ds.bp(rng.standard_normal(len(t)), 900, 3000) * np.exp(-t / 0.09) * 0.12 * (np.sin(2 * np.pi * 37 * t) > 0)
    return ds.lp(x, 3000)

def creak(seed, d):
    """timber and rope taking the strain: a slow stick-slip groan that rises and sags"""
    r = np.random.default_rng(seed); t = ds.t_(d)
    f = r.uniform(70, 110) * (1 + 0.35 * np.sin(np.pi * t / d) + 0.05 * np.sin(2 * np.pi * r.uniform(2, 5) * t))
    ph = np.cumsum(f) / SR
    pulses = (np.mod(ph, 1.0) < 0.12).astype(float) * (r.random(len(t)) > 0.15)      # the stick-slip catches
    x = ds.bp(pulses, 180, 2200) * 1.0 + ds.bp(r.standard_normal(len(t)), 300, 900) * 0.06
    return x * np.sin(np.pi * t / d) ** 0.7 * ds.env(len(t), 0.05, 0.12)

if __name__ == '__main__':
    ds.write('prop', prop()); ds.write('drum1', drum(False)); ds.write('drum2', drum(True))
    ds.write('creak1', creak(1, 1.1)); ds.write('creak2', creak(2, 1.5)); ds.write('creak3', creak(3, 0.9))
    ds.write('hum', hum()); ds.write('zip', zip_()); ds.write('haul', haul())
    print('blimp sounds written')
