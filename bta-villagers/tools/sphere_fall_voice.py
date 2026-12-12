"""The Sphere's command: "FALL." - then, quieter and closer, "You are alone, child."
Same throat as tools/sphere_voice.py (its synthesis functions are reused as-is).

python3 tools/sphere_fall_voice.py  -> sounds/entity/sphere/voice_fall.ogg
"""
import os, numpy as np
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sphere_voice.py')).read()
exec(src[:src.index('# --- I AM MADE WHOLE')])          # the instrument, without re-rendering the old lines

# a reversed-reverb swell into the word, the word itself (one long falling syllable with a hit under it),
# half a second of nothing, then six low syllables, the last one sinking
swell_n = int(0.9 * SR); st = np.arange(swell_n) / SR
swell = rng.normal(0, 1, swell_n); swell = np.convolve(swell, np.ones(60) / 60, 'same')
swell = swell * (st / 0.9) ** 3 * 2.2 + 0.5 * np.sin(2 * np.pi * (38 + 30 * st) * st) * (st / 0.9) ** 2

fall = formant_voice(2.0, [74, 70, 58, 44, 36],
                     [(0.0, 720, 1150, 2500, 1.5), (0.9, 520, 900, 2350, 1.0), (1.5, 380, 760, 2250, 0.5)],
                     tremor=9.0, breath=0.18, sub=0.9)
ht = np.arange(int(1.6 * SR)) / SR
hit = np.sin(2 * np.pi * (46 - 20 * ht) * ht) * np.exp(-ht * 1.8) * 2.0
fall[:len(hit)] += hit

line = formant_voice(3.4, [52, 55, 50, 53, 47, 44, 38],
                     [(0.0, 330, 900, 2300, 0.8),      # you
                      (0.45, 640, 1100, 2450, 0.9),    # are
                      (0.9, 560, 1050, 2400, 0.8),     # a-
                      (1.3, 420, 800, 2300, 1.0),      # -lone
                      (2.1, 600, 1500, 2500, 0.9),     # chi-
                      (2.6, 360, 1200, 2350, 0.75)],   # -ld
                     tremor=7.0, breath=0.3, sub=0.6) * 0.62

gap = np.zeros(int(0.55 * SR))
v = np.concatenate([swell * 0.35, reverb(fall), gap, reverb(line, ((0.11, 0.42), (0.27, 0.26), (0.48, 0.14))), np.zeros(int(0.8 * SR))])
write('voice_fall', v)
print('word starts at %.2fs, line at %.2fs' % (0.9, 0.9 + 2.0 + 0.55))
