"""Cultist skins and spawn eggs, painted panel by panel in the vanilla style: a small palette per material, folds,
hems and edge light, a little dithering - no recoloured noise.

  0.png Acolyte, 2.png High Priest - the robed model (geometry.btavillagers.cultist), villager layout:
      head 0,0 . nose 24,0 . hood 32,0 . body 16,20 . robe 0,38 . sleeves 44,22 . folded arms 40,38 . legs 0,22
      peak 3x2x4 at 28,48 . orb 4x4x4 at 44,56
  1.png Flayer - the vindicator-like model (geometry.btavillagers.flayer):
      head 0,0 . nose 24,0 . hood 32,0 . body 16,20 . coat 0,38 . arms 4x12x4 at 44,22 . legs 0,22
The cult's face is its own: grey skin, heavy angled brows, green eyes, a long grey nose, grey hands.

python3 tools/cultist_textures.py
"""
import json, math, os, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')
VILLAGER = np.array(Image.open(os.path.join(ROOT, 'entity/villager/2.png')).convert('RGBA'))

# the cult's face: grey, heavy-browed, green-eyed - not a villager's any more
GREY = [(92, 97, 94), (118, 123, 119), (144, 149, 144), (156, 161, 155), (170, 175, 169)]
MOTTLE = [(136, 146, 141), (150, 160, 154)]            # the faint green in the grey
BROW = [(36, 36, 35), (60, 61, 58)]
MOUTH = [(82, 88, 84), (104, 109, 105)]
EYE_WHITE, IRIS, IRIS_DARK = (246, 246, 242), (46, 104, 56), (30, 74, 38)

# palettes: deep shadow, shadow, base, light, highlight
RED = [(70, 10, 14), (102, 16, 22), (136, 24, 30), (164, 38, 40), (192, 60, 56)]
GOLD = [(128, 88, 22), (186, 140, 40), (232, 192, 82), (250, 226, 140)]
COAT = [(30, 30, 35), (42, 42, 48), (56, 56, 63), (72, 72, 80), (92, 92, 100)]
TROUSER = [(34, 28, 28), (46, 38, 36), (58, 48, 44)]
LEATHER = [(46, 30, 20), (70, 46, 28), (96, 64, 38), (124, 86, 52)]
BLOOD = [(62, 6, 8), (92, 12, 12), (122, 20, 18)]
PALE = [(176, 160, 128), (214, 198, 164), (236, 224, 196)]

def px(a, x, y, c):
    a[y, x] = list(c) + [255]

def faces(u, v, w, h, d):
    """box UV: where each face of a w x h x d cube sits, from (u, v)"""
    return {'e': (u + d + w, v + d, d, h), 'w': (u, v + d, d, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
            'n': (u + d, v + d, w, h), 's': (u + 2 * d + w, v + d, w, h)}

def cloth(a, x0, y0, w, h, pal, r, folds=3, top_light=True, hem=True, dither=0.12):
    """a panel of cloth: base tone, a fold every few pixels (shadow with a lit edge beside it), lit top, dark hem"""
    for y in range(h):
        for x in range(w):
            c = 2
            if folds and w >= 4 and (x % folds) == folds - 1: c = 1
            elif folds and w >= 4 and (x % folds) == 0 and x > 0: c = 3
            if top_light and y == 0: c = 3
            if hem and y == h - 1: c = 0 if c <= 1 else 1
            if r.random() < dither: c = max(0, min(len(pal) - 1, c + r.choice((-1, 1))))
            px(a, x0 + x, y0 + y, pal[c])

def box(a, u, v, w, h, d, paint):
    for f, (x, y, fw, fh) in faces(u, v, w, h, d).items():
        if fw > 0 and fh > 0: paint(f, x, y, fw, fh)

def keep_villager(a, x0, y0, x1, y1):
    a[y0:y1, x0:x1] = VILLAGER[y0:y1, x0:x1]

def head(a, seed, closed=False):
    """the 8x10x8 head at (0,0) and the 2x4x2 nose at (24,0): mottled grey-green skin, thick brows in a frown,
    green eyes set low, a dark mouth under the long nose"""
    r = random.Random(seed)
    def skin_panel(x0, y0, w, h, darker=False):
        for y in range(h):
            for x in range(w):
                n = r.random()
                c = GREY[1] if darker and n < .5 else GREY[2] if n < .55 else GREY[3] if n < .82 else MOTTLE[r.randrange(2)] if n < .92 else GREY[1]
                px(a, x0 + x, y0 + y, c)
    for f, (x, y, fw, fh) in faces(0, 0, 8, 10, 8).items():
        skin_panel(x, y, fw, fh, darker=f in ('s', 'down'))
    fx, fy = faces(0, 0, 8, 10, 8)['n'][:2]
    face = ['........',
            '........',
            '........',
            '.ssssss.',
            'BBb..bBB',
            'KBB..BBK',
            '.WI..IW.',
            'S......S',
            'S.MmmM.S',
            'SSMmmMSS']
    pal = {'B': BROW[1], 'b': GREY[1], 'K': BROW[0], 'W': EYE_WHITE, 'I': IRIS, 's': GREY[2], 'S': GREY[1],
           'M': MOUTH[0], 'm': MOUTH[1]}
    for yy, row in enumerate(face):
        for xx, ch in enumerate(row):
            if ch in pal: px(a, fx + xx, fy + yy, pal[ch])
    if closed:                                               # mid-chant: the eyes fall shut
        for xx in (1, 2, 5, 6):
            px(a, fx + xx, fy + 6, GREY[3])                  # the lid, a soft bulge
            px(a, fx + xx, fy + 7, BROW[0])                  # the lashes beneath
    for f, (x, y, fw, fh) in faces(24, 0, 2, 4, 2).items():  # the long nose, darker than the face
        for yy in range(fh):
            for xx in range(fw):
                c = MOUTH[1] if (f in ('n', 'w') and xx == 0) or f == 'up' else MOUTH[0]
                if yy == fh - 1 and f != 'up': c = GREY[0]
                px(a, x + xx, y + yy, c)

def grey_hands(a, x0, y0, x1, y1):
    """bare skin to the cult's grey (blood and cloth left alone)"""
    for y in range(y0, y1):
        for x in range(x0, x1):
            if a[y, x, 3] and skin(a[y, x]):
                l = a[y, x, :3].mean()
                px(a, x, y, GREY[1] if l < 120 else GREY[2] if l < 150 else GREY[3])

def eye_symbol(a, x0, y0, ring, dark):
    sym = ['..ooo..', '.o...o.', 'o..k..o', 'o.kkk.o', 'o..k..o', '.o...o.', '..ooo..']
    for yy, row in enumerate(sym):
        for xx, ch in enumerate(row):
            if ch == 'o': px(a, x0 + xx, y0 + yy, ring)
            if ch == 'k': px(a, x0 + xx, y0 + yy, dark)

def hood(a, r, trim=None):
    """8x10x8 at (32,0): cloth all round, open at the front with a hem round the opening"""
    def paint(f, x, y, fw, fh):
        cloth(a, x, y, fw, fh, RED, r, folds=0 if f in ('up', 'down') else 4, top_light=f not in ('up', 'down'), hem=f != 'up')
        if f == 'up':
            for xx in range(fw): px(a, x + xx, y, RED[3])
    box(a, 32, 0, 8, 10, 8, paint)
    for yy in range(9, 18):                                  # the opening
        for xx in range(41, 47): a[yy, xx, 3] = 0
    for xx in range(40, 48): px(a, xx, 8, trim[1] if trim else RED[1])
    for yy in range(9, 18):
        px(a, 40, yy, trim[1] if trim else RED[1]); px(a, 47, yy, trim[0] if trim else RED[0])

def blood(a, r, regions, n):
    """drips: a splash, then a run down"""
    for _ in range(n):
        x0, y0, x1, y1 = regions[r.randrange(len(regions))]
        x, y = r.randrange(x0, x1), r.randrange(y0, y1)
        for k in range(r.randint(1, 4)):
            if y + k < y1 and a[y + k, x, 3]: px(a, x, y + k, BLOOD[0 if k else r.randrange(1, 3)])

def raised_arm(a, r, gold=False):
    """the chanting arm's box UV at (44,46), 4x12x4: a red sleeve ending in a grey hand"""
    for f, (x, y, fw, fh) in faces(44, 46, 4, 12, 4).items():
        for yy in range(fh):
            for xx in range(fw):
                if f in ('up', 'down'):
                    c = GREY[2] if f == 'down' else RED[1]   # the palm shows at the hand's end
                elif yy >= fh - 3:
                    c = GREY[2] if (xx + yy) % 3 else GREY[1]   # the hand
                elif yy == fh - 4:
                    c = GOLD[1] if gold else RED[0]             # the cuff
                else:
                    n = r.random()
                    c = RED[2] if n < .7 else RED[1] if n < .88 else RED[3]
                px(a, x + xx, y + yy, c)

def robed(rank, seed, closed=False):
    r = random.Random(seed)
    a = np.zeros((64, 64, 4), np.uint8)
    head(a, seed, closed)
    raised_arm(a, r, gold=rank == 2)
    trim = GOLD if rank == 2 else None
    hood(a, r, trim)
    box(a, 16, 20, 8, 12, 6, lambda f, x, y, fw, fh: cloth(a, x, y, fw, fh, RED, r, folds=4))
    def robe(f, x, y, fw, fh):
        cloth(a, x, y, fw, fh, RED, r, folds=3 if f in ('n', 's') else 4)
        if trim and f in ('n', 's', 'e', 'w'):
            for xx in range(fw): px(a, x + xx, y + fh - 1, GOLD[1]); px(a, x + xx, y + fh - 2, GOLD[0])
    box(a, 0, 38, 8, 18, 6, robe)
    fx, fy = faces(0, 38, 8, 18, 6)['n'][:2]                 # the front: rope belt, the Eye on the skirt
    for xx in range(8): px(a, fx + xx, fy + 10, PALE[0] if xx % 2 else PALE[1])
    if trim:
        for yy in range(0, 10): px(a, fx + 3, fy + yy, GOLD[1] if yy % 3 else GOLD[2]); px(a, fx + 4, fy + yy, GOLD[0])
        for xx in range(8): px(a, fx + xx, fy + 10, GOLD[1] if xx % 2 else GOLD[2])
    eye_symbol(a, fx, fy + 11, (GOLD[2] if trim else PALE[1]), (24, 8, 8))
    box(a, 44, 22, 4, 8, 4, lambda f, x, y, fw, fh: cloth(a, x, y, fw, fh, RED, r, folds=0))   # sleeves
    a[38:46, 40:64] = VILLAGER[38:46, 40:64]                 # folded arms: the hands as the villager has them...
    for yy in range(38, 46):                                 # ...the cloth of the folded sleeves in red
        for xx in range(40, 64):
            p = a[yy, xx]
            if p[3] and not skin(p): px(a, xx, yy, RED[2] if (xx + yy) % 5 else RED[1])
    grey_hands(a, 40, 38, 64, 46)
    def legs(f, x, y, fw, fh):                               # under the robe: dark hose and shoes
        for yy in range(fh):
            for xx in range(fw):
                c = LEATHER[0] if yy >= fh - 2 else TROUSER[1] if (xx + yy) % 4 else TROUSER[0]
                px(a, x + xx, y + yy, c)
    box(a, 0, 22, 4, 12, 4, legs)
    box(a, 28, 48, 3, 2, 4, lambda f, x, y, fw, fh: cloth(a, x, y, fw, fh, RED, r, folds=0, hem=False))   # the priest's peak
    def orb(f, x, y, fw, fh):
        for yy in range(fh):
            for xx in range(fw): px(a, x + xx, y + yy, (20, 10, 14) if (xx in (0, fw - 1) or yy in (0, fh - 1)) else (36, 14, 20))
        if f in ('n', 's', 'e', 'w'):                        # a red eye glowing in the black
            px(a, x + 1, y + 1, (255, 140, 100)); px(a, x + 2, y + 1, (232, 62, 44)); px(a, x + 1, y + 2, (232, 62, 44)); px(a, x + 2, y + 2, (176, 30, 26))
        if f == 'up': px(a, x + 1, y + 1, (120, 30, 40))
    box(a, 28, 56, 4, 4, 4, orb)
    return a

def flayer(seed, closed=False):
    r = random.Random(seed)
    a = np.zeros((64, 64, 4), np.uint8)
    head(a, seed, closed)
    hood(a, r)
    box(a, 16, 20, 8, 12, 6, lambda f, x, y, fw, fh: cloth(a, x, y, fw, fh, COAT, r, folds=4))
    def coat(f, x, y, fw, fh):
        cloth(a, x, y, fw, fh, COAT, r, folds=4)
        if f == 'n':
            for yy in range(fh): px(a, x + 3, y + yy, COAT[0]); px(a, x + 4, y + yy, COAT[3])     # the opening down the front
            for yy in range(0, 4): px(a, x + 2 - (yy > 1), y + yy, COAT[4]); px(a, x + 5 + (yy > 1), y + yy, COAT[1])   # lapels
            for xx in range(fw): px(a, x + xx, y + 11, LEATHER[1] if xx % 3 else LEATHER[2])      # the belt
            px(a, x + 3, y + 11, GOLD[1]); px(a, x + 4, y + 11, GOLD[2])                           # its buckle
            for xx in range(fw):                                                                   # a red sash under it
                px(a, x + xx, y + 10, RED[2] if xx % 2 else RED[1])
        if f in ('e', 'w', 's'):
            for xx in range(fw): px(a, x + xx, y + 11, LEATHER[1])
    box(a, 0, 38, 8, 18, 6, coat)
    def arm(f, x, y, fw, fh):
        cloth(a, x, y, fw, fh, COAT, r, folds=0)
        if f in ('n', 's', 'e', 'w'):
            for xx in range(fw):
                px(a, x + xx, y + fh - 4, COAT[4])                                                 # the cuff
                for yy in range(fh - 3, fh): a[y + yy, x + xx] = VILLAGER[20 + (yy % 3), 10 + (xx % 4)]   # bare hands, skin tone
        if f == 'down':
            for yy in range(fh):
                for xx in range(fw): a[y + yy, x + xx] = VILLAGER[19, 10 + (xx % 4)]
    box(a, 44, 22, 4, 12, 4, arm)
    def legs(f, x, y, fw, fh):
        for yy in range(fh):
            for xx in range(fw):
                c = LEATHER[1] if yy >= fh - 4 else TROUSER[1] if (xx + yy) % 5 else TROUSER[0]
                if yy == fh - 4: c = LEATHER[2]
                if yy == fh - 1: c = LEATHER[0]
                px(a, x + xx, y + yy, c)
    box(a, 0, 22, 4, 12, 4, legs)
    coat_front = faces(0, 38, 8, 18, 6)
    regions = [(fx, fy + 6, fx + fw, fy + fh) for (fx, fy, fw, fh) in (coat_front['n'], coat_front['e'], coat_front['w'])]
    blood(a, r, regions, 34)
    arms = [(fx, fy + 6, fx + fw, fy + fh - 3) for (fx, fy, fw, fh) in faces(44, 22, 4, 12, 4).values() if fh == 12]
    grey_hands(a, 44, 22, 60, 38)
    blood(a, r, arms, 5)
    for (fx, fy, fw, fh) in faces(44, 22, 4, 12, 4).values():                                      # blood on the hands
        if fh == 12:
            for xx in range(fw):
                if r.random() < .5: px(a, fx + xx, fy + fh - 1 - r.randrange(3), BLOOD[1])
    return a

def skin(p):
    r, g, b = int(p[0]), int(p[1]), int(p[2])
    return r > 110 and 25 < r - g < 80 and 8 < g - b < 50

def egg(base, spot, seed):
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
    Image.fromarray(robed(0, 3)).save(os.path.join(ROOT, 'entity/cultist/0.png'))
    Image.fromarray(flayer(4)).save(os.path.join(ROOT, 'entity/cultist/1.png'))
    Image.fromarray(robed(2, 5)).save(os.path.join(ROOT, 'entity/cultist/2.png'))
    Image.fromarray(robed(0, 3, closed=True)).save(os.path.join(ROOT, 'entity/cultist/3.png'))   # the chant faces
    Image.fromarray(flayer(4, closed=True)).save(os.path.join(ROOT, 'entity/cultist/4.png'))
    Image.fromarray(robed(2, 5, closed=True)).save(os.path.join(ROOT, 'entity/cultist/5.png'))
    with open(os.path.join(ROOT, 'entity/cultist/variants.json'), 'w') as f: json.dump({'skins': 6}, f)
    for name, base, spot, s in (('acolyte', RED[2], PALE[1], 1), ('flayer', COAT[2], BLOOD[2], 2), ('high_priest', RED[2], GOLD[2], 3)):
        Image.fromarray(egg(base, spot, s)).save(os.path.join(ROOT, 'item/egg_cultist_%s.png' % name))
    print('written')
