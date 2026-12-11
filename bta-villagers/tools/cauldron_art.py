"""The cauldron redrawn in vanilla style - dark gunmetal, lit rim, recessed side panel - and its
water and broth given gentle movement: 16-frame animated strips with mcmeta, hand-drawn, no Mojang art.

python3 tools/cauldron_art.py
"""
import os, json, math, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/block')
rng = random.Random(11)

G = {0: (27,27,27), 1: (33,33,33), 2: (41,41,41), 3: (48,48,48), 4: (58,58,58), 5: (72,72,72)}
def speck(base, x, y, amt=5):
    n = ((x*7 + y*13) % 11) - 5
    return tuple(max(0, min(255, c + n * amt // 5)) for c in base)

def side():
    a = np.zeros((16,16,4), np.uint8)
    for y in range(16):
        for x in range(16):
            if y == 0: c = G[5]                                   # lit rim edge
            elif y == 1: c = G[4]
            elif y == 2: c = G[3]
            elif y == 3: c = G[1]                                 # rim underside shadow
            elif y <= 12:
                inset = 3 <= x <= 12 and 5 <= y <= 11
                border = (x in (3,12) and 5 <= y <= 11) or (y in (5,11) and 3 <= x <= 12)
                c = G[0] if border else (speck(G[1], x, y) if inset else speck(G[2], x, y))
                if y == 12: c = G[1]
            else:                                                 # legs band
                c = speck(G[1], x, y, 4)
                if x % 4 == 1: c = G[3]                           # leg edge highlight
            a[y, x] = (*c, 255)
    return a

def top():
    a = np.zeros((16,16,4), np.uint8)
    for y in range(16):
        for x in range(16):
            edge = x in (0,15) or y in (0,15)
            c = G[3] if edge else speck(G[4], x, y, 4)
            if (x, y) in ((2,2),(13,2),(2,13),(13,13)): c = G[5]  # corner studs
            a[y, x] = (*c, 255)
    return a

def flat(base, amt=4):
    a = np.zeros((16,16,4), np.uint8)
    for y in range(16):
        for x in range(16):
            a[y, x] = (*speck(base, x, y, amt), 255)
    return a

def liquid(frames, base, crest, trough, murk=None, bubbles=False):
    """a gently breathing surface: two slow travelling waves quantized to four shades"""
    strip = np.zeros((16*frames, 16, 4), np.uint8)
    for f in range(frames):
        t = f / frames
        for y in range(16):
            for x in range(16):
                v = (math.sin(2*math.pi*((x + 2*y)/16.0 + t)) 
                     + 0.7*math.sin(2*math.pi*((2*x - y)/16.0 - 2*t) + 1.3))
                if v > 0.9: c = crest
                elif v > 0.1: c = base
                elif v > -0.9: c = tuple((b+tr)//2 for b, tr in zip(base, trough))
                else: c = trough
                if murk and (x*5 + y*3) % 17 == 0: c = murk
                strip[f*16+y, x] = (*c, 255)
        if bubbles:
            for b in range(2):
                bx, by = (f*5 + b*9) % 14 + 1, (f*3 + b*7) % 14 + 1
                if (f + b) % 3 == 0: strip[f*16+by, bx] = (*crest, 255)
    return strip

os.makedirs(ROOT, exist_ok=True)
Image.fromarray(side()).save(os.path.join(ROOT, 'cauldron_side.png'))
Image.fromarray(top()).save(os.path.join(ROOT, 'cauldron_top.png'))
Image.fromarray(flat(G[2])).save(os.path.join(ROOT, 'cauldron_inner.png'))
Image.fromarray(flat(G[0])).save(os.path.join(ROOT, 'cauldron_bottom.png'))
F = 16
Image.fromarray(liquid(F, (52,95,218), (96,142,245), (34,66,172))).save(os.path.join(ROOT, 'cauldron_water.png'))
Image.fromarray(liquid(F, (116,96,48), (146,126,66), (88,70,36), murk=(70,56,30), bubbles=True)).save(os.path.join(ROOT, 'cauldron_broth.png'))
for name in ('cauldron_water', 'cauldron_broth'):
    with open(os.path.join(ROOT, name + '.png.mcmeta'), 'w') as f:
        json.dump({"animation": {"frametime": 3}}, f)
print('cauldron art done')
