"""Cultist skins (0 Acolyte, 1 Flayer, 2 High Priest) and their spawn eggs, built from the mod's priest villager skin.

The extras the cultist model adds live in the skin's unused space (box UV, like vanilla hats):
  hood 8x10x8 at (32,0) . peak 3x2x4 at (28,48) . knife blade 1x6x2 at (44,48), handle 1x2x1 at (50,48)
  candle 2x3x2 at (54,48), flame 1x1x1 at (54,54) . orb 4x4x4 at (44,56)

python3 tools/cultist_textures.py
"""
import math, os, random, json
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')
BASE = np.array(Image.open(os.path.join(ROOT, 'entity/villager/2.png')).convert('RGBA'))
RED = [(64, 8, 12), (104, 14, 20), (140, 22, 28), (176, 36, 40), (206, 64, 62)]
GOLD = [(122, 86, 18), (196, 150, 40), (240, 204, 90)]
BLOOD = [(70, 10, 10), (104, 16, 14)]

def is_skin(p):
    r, g, b = int(p[0]), int(p[1]), int(p[2])
    return r > 120 and 32 < r - g < 70 and 12 < g - b < 45

def shaded(w, h, base, hi, lo):
    a = np.zeros((h, w, 4), np.uint8); a[...] = list(base) + [255]
    if w > 1 and h > 1: a[0, :, :3] = hi; a[:, 0, :3] = hi; a[-1, :, :3] = lo; a[:, -1, :3] = lo
    return a

def box(a, u, v, w, h, d, paint):
    for face, (x, y, fw, fh) in {'e': (u + d + w, v + d, d, h), 'w': (u, v + d, d, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
                                 'n': (u + d, v + d, w, h), 's': (u + 2 * d + w, v + d, w, h)}.items():
        a[y:y + fh, x:x + fw] = paint(fw, fh, face)

def orb(w, h, face):
    a = shaded(w, h, (22, 12, 16), (90, 20, 26), (10, 6, 8))
    if face in ('n', 's', 'e', 'w') and w >= 3:
        a[1:h - 1, 1:w - 1, :3] = (236, 60, 40); a[h // 2 - (1 if h % 2 == 0 else 0):h // 2 + 1, w // 2 - (1 if w % 2 == 0 else 0):w // 2 + 1, :3] = (20, 0, 0)
    return a

def skin(rank, seed):
    r = random.Random(seed); a = BASE.copy()
    for y in range(64):
        for x in range(64):
            if a[y, x, 3] == 0 or (y < 18 and x < 32) or is_skin(a[y, x]): continue
            l = a[y, x, :3].mean()
            a[y, x, :3] = RED[1 if l < 55 else 2 if l < 115 else 3]
    for y in range(8, 18):                                   # the face, in the hood's shadow
        for x in range(8, 16):
            p = a[y, x]; green = int(p[1]) > int(p[0]) + 20
            if green and rank == 2: a[y, x, :3] = (255, 60, 40) if (x + y) % 2 else (255, 140, 90)
            elif green: a[y, x, :3] = (40, 110, 52)
            else: a[y, x, :3] = (p[:3] * 0.5).astype(np.uint8)
    for y in range(0, 4):
        for x in range(24, 32):
            if a[y, x, 3]: a[y, x, :3] = (a[y, x, :3] * 0.7).astype(np.uint8)
    for y in range(0, 18):                                   # the hood, open at the front
        for x in range(32, 64):
            n = r.random(); a[y, x] = list(RED[2] if n < .78 else RED[1] if n < .9 else RED[3]) + [255]
    for y in range(9, 18):
        for x in range(41, 47): a[y, x, 3] = 0
    for x in range(40, 48): a[8, x, :3] = GOLD[1] if rank == 2 else RED[0]
    if rank == 2:
        for y in range(9, 18): a[y, 40, :3] = GOLD[1]; a[y, 47, :3] = GOLD[1]
    sym = ['..oooo..', '.o....o.', 'o..oo..o', 'o.oKKo.o', 'o..oo..o', '.o....o.', '..oooo..']   # the Eye of the Sphere
    for yy, row in enumerate(sym):
        for xx, ch in enumerate(row):
            if ch == 'o': a[53 + yy, 6 + xx, :3] = GOLD[1] if rank else (210, 190, 150)
            if ch == 'K': a[53 + yy, 6 + xx, :3] = (20, 10, 10)
    if rank == 2:
        for y in range(44, 53): a[y, 10, :3] = GOLD[0] if y % 3 else GOLD[2]
        for x in range(0, 28): a[61, x, :3] = GOLD[1]
    if rank == 1:
        for _ in range(60):
            x, y = r.randrange(0, 64), r.randrange(20, 64)
            if a[y, x, 3] and not is_skin(a[y, x]) and not (44 <= x and y >= 48) and not (28 <= x < 42 and 48 <= y < 54):
                for k in range(r.randint(1, 4)):
                    if y + k < 64 and a[y + k, x, 3] and not (y + k >= 48 and x >= 28): a[y + k, x, :3] = BLOOD[r.randrange(2)]
        for y in range(38, 46):
            for x in range(40, 64):
                if a[y, x, 3] and is_skin(a[y, x]) and r.random() < .5: a[y, x, :3] = BLOOD[1]
    # the extras
    box(a, 28, 48, 3, 2, 4, lambda w, h, f: shaded(w, h, RED[2], RED[3], RED[1]))
    box(a, 44, 48, 1, 6, 2, lambda w, h, f: shaded(w, h, (206, 210, 216), (236, 240, 244), (130, 134, 140)))
    box(a, 50, 48, 1, 2, 1, lambda w, h, f: shaded(w, h, (90, 60, 36), (120, 86, 52), (60, 40, 24)))
    box(a, 54, 48, 2, 3, 2, lambda w, h, f: shaded(w, h, (214, 206, 186), (236, 230, 214), (170, 160, 140)))
    box(a, 54, 54, 1, 1, 1, lambda w, h, f: shaded(w, h, (255, 190, 60), (255, 240, 160), (230, 110, 30)))
    box(a, 44, 56, 4, 4, 4, orb)
    return a

def egg(base, spot, seed):
    """a spawn egg in the cult's colours, from the mod's villager egg's shape"""
    src = np.array(Image.open(os.path.join(ROOT, 'item/egg_villager.png')).convert('RGBA')); r = random.Random(seed)
    out = src.copy()
    for y in range(16):
        for x in range(16):
            if not src[y, x, 3]: continue
            l = src[y, x, :3].mean() / 255
            out[y, x, :3] = np.clip(np.array(base) * (0.55 + 0.7 * l), 0, 255)
    for _ in range(9):
        x, y = r.randrange(3, 13), r.randrange(3, 14)
        if src[y, x, 3] and src[y, x - 1, 3]: out[y, x, :3] = spot
    return out

if __name__ == '__main__':
    os.makedirs(os.path.join(ROOT, 'entity/cultist'), exist_ok=True)
    for rank in range(3):
        Image.fromarray(skin(rank, rank + 3)).save(os.path.join(ROOT, 'entity/cultist/%d.png' % rank))
    with open(os.path.join(ROOT, 'entity/cultist/variants.json'), 'w') as f: json.dump({'skins': 3}, f)
    for name, base, spot, s in (('acolyte', RED[2], (214, 196, 160), 1), ('flayer', RED[1], BLOOD[0], 2), ('high_priest', RED[2], GOLD[1], 3)):
        Image.fromarray(egg(base, spot, s)).save(os.path.join(ROOT, 'item/egg_cultist_%s.png' % name))
    print('written')
