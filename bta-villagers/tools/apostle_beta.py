"""The Apostle, beta pass: the same tall figure, rebuilt the way a beta mob is built.

Six plain boxes (head, body, two arms, two legs) and a box of a hood over the head, the face kept as it was. One
flat board for the plank, one stick with a crook for the staff, and the body on the plank left exactly as it is.
Flat colours with a little noise, no trim, no folds, no emblem. The heights are the old ones, so his guard and the
headshot line (MobApostle) still fit him.

Runs over the model and skins apostle_outfit.py made: it keeps the body on the plank and the stuck arrows
(their bones and their pixels) and replaces the rest.

    python3 tools/apostle_beta.py -> models/entity/apostle.geo.json, textures/entity/apostle/<trade>_<state>.png
"""
import os, sys, json, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
GEO = os.path.join(RES, 'models/entity/apostle.geo.json')
TEXDIR = os.path.join(RES, 'textures/entity/apostle')
KEY = 'geometry.btavillagers.apostle'
KEEP = {'corpse', 'corpseHead'} | {'arrow%d' % i for i in range(8)}

old = json.load(open(GEO))
oldbones = {b['name']: b for b in old[KEY]['bones']}

def rect(c):
    w, h, d = [int(np.ceil(v)) for v in c['size']]; u, v = c['uv']
    return (u, v, u + 2 * (w + d), v + d + h)
kept_rects = [rect(c) for n in KEEP for c in oldbones[n].get('cubes', [])]

# ---------- the new boxes ----------
def cube(origin, size, inflate=0.0, mirror=False):
    c = {'origin': list(map(float, origin)), 'size': list(map(float, size))}
    if inflate: c['inflate'] = inflate
    if mirror: c['mirror'] = True
    return c
PARTS = {   # bone: [(cube, painter)]
    'rightLeg': [(cube([-6, 0, -3], [6, 24, 6]), 'leg')],
    'leftLeg': [(cube([0, 0, -3], [6, 24, 6]), 'leg')],
    'body': [(cube([-6, 24, -3], [12, 22, 6]), 'body')],
    'head': [(cube([-5, 46, -5], [10, 12, 10]), 'head'), (cube([-1.5, 44, -7.5], [3, 6, 3]), 'nose'),
             (cube([-5, 46, -5], [10, 12, 10], inflate=1.0), 'hood')],
    'rightArm': [(cube([-13, 24, -3], [6, 22, 6]), 'arm')],
    'leftArm': [(cube([7, 24, -3], [6, 22, 6]), 'arm')],
    'staff': [(cube([-11, 0, -1], [2, 67, 2]), 'stick'), (cube([-11, 65, -8], [2, 2, 7]), 'stick'), (cube([-11, 60, -8], [2, 5, 2]), 'stick')],
    'shield': [(cube([-6, -1, -3], [20, 36, 2]), 'plank')],
}

# shelf-pack the new cubes into the sheet, around what is kept
taken = list(kept_rects)
def free(r):
    x0, y0, x1, y1 = r
    if x1 > 256 or y1 > 256: return False
    return all(x1 <= a or x0 >= c or y1 <= b or y0 >= d for a, b, c, d in taken)
def place(c):
    w, h, d = [int(np.ceil(v)) for v in c['size']]
    W, H = 2 * (w + d), d + h
    for y in range(0, 257 - H):
        for x in range(0, 257 - W):
            if free((x, y, x + W, y + H)):
                taken.append((x, y, x + W, y + H)); return [x, y]
    raise SystemExit('no room for %s' % c)
order = sorted([(b, i) for b in PARTS for i in range(len(PARTS[b]))], key=lambda k: -PARTS[k[0]][k[1]][0]['size'][1])
for b, i in order: PARTS[b][i][0]['uv'] = place(PARTS[b][i][0])

bones = []
def bone(name, parent, pivot, rotation=None, cubes=()):
    d = {'name': name, 'pivot': list(map(float, pivot))}
    if parent: d['parent'] = parent
    if rotation: d['rotation'] = rotation
    if cubes: d['cubes'] = list(cubes)
    bones.append(d)
P = lambda n: [c for c, _ in PARTS.get(n, [])]
bone('waist', None, [0, 24, 0])
bone('rightLeg', 'waist', [-3, 24, 0], cubes=P('rightLeg'))
bone('leftLeg', 'waist', [3, 24, 0], cubes=P('leftLeg'))
bone('body', 'waist', [0, 24, 0], cubes=P('body'))
bone('head', 'body', [0, 46, 0], cubes=P('head'))
bone('rightArm', 'body', [-10, 44, 0], cubes=P('rightArm'))
bone('staff', 'rightArm', [-10, 23, 0], [20.0, 0, 0], P('staff'))
bone('leftArm', 'body', [10, 44, 0], cubes=P('leftArm'))
bone('shield', 'leftArm', [10, 23, 0], [45.0, 0, 0], P('shield'))
for n in ['corpse', 'corpseHead'] + ['arrow%d' % i for i in range(8)]: bones.append(oldbones[n])
old[KEY]['bones'] = bones
json.dump(old, open(GEO, 'w'), indent=1)

# ---------- paint ----------
def pal(*cols):  # (rgb, weight)
    out = []
    for c, w in cols: out += [c] * w
    return out
ROBE = pal(((112, 26, 30), 6), ((100, 22, 26), 3), ((124, 32, 34), 2))
HOOD = pal(((74, 16, 20), 6), ((66, 14, 18), 3), ((84, 20, 24), 2))
BOOT = pal(((42, 32, 28), 5), ((36, 28, 24), 3))
BELT = pal(((58, 40, 28), 5), ((50, 34, 24), 2))
WOOD = pal(((94, 68, 42), 5), ((84, 60, 38), 3), ((104, 76, 46), 2))
PLANK = pal(((148, 116, 72), 6), ((138, 108, 66), 3), ((158, 124, 78), 2))
SEAM = (100, 78, 48)

def paint_cube(T, c, fn, rng):
    w, h, d = [int(np.ceil(v)) for v in c['size']]; u, v = c['uv']
    faces = {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h),
             'front': (u + d, v + d, w, h), 'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}
    for f, (x0, y0, W, H) in faces.items():
        for y in range(H):
            for x in range(W):
                col = fn(f, x, y, W, H, rng)
                T[y0 + y, x0 + x] = (0, 0, 0, 0) if col is None else (tuple(col) + (255,))[:4]

def P_leg(f, x, y, W, H, r):
    if f == 'top': return None
    if f == 'bottom' or y >= H - 3: return r.choice(BOOT)
    return r.choice(ROBE)
def P_body(f, x, y, W, H, r):
    if f in ('top', 'bottom'): return r.choice(ROBE)
    if 14 <= y <= 15: return r.choice(BELT)                       # a plain belt
    if f == 'front' and x == W // 2 and y > 15: return r.choice(HOOD)   # where the robe parts
    return r.choice(ROBE)
def P_arm(f, x, y, W, H, r):
    if f == 'top': return r.choice(ROBE)
    if f == 'bottom' or y >= H - 4: return SKINC(r)
    return r.choice(ROBE)
def P_head(f, x, y, W, H, r):
    if f == 'front': return tuple(FACE[y, x, :3])
    return SKINC(r)
def P_nose(f, x, y, W, H, r):
    c = SKINC(r)
    return tuple(int(v * 0.9) for v in c) if (f == 'front' and y >= H - 2) else c
def P_hood(f, x, y, W, H, r):
    if f == 'bottom': return None
    if f == 'front': return r.choice(HOOD) if (y < 2 or x == 0 or x == W - 1) else None   # open over the face
    return r.choice(HOOD)
def P_stick(f, x, y, W, H, r): return r.choice(WOOD)
def P_plank(f, x, y, W, H, r):
    if f == 'front' or f == 'back':
        if y % 9 == 8: return SEAM                                 # boards laid edge to edge
        return r.choice(PLANK)
    return r.choice(WOOD)
PAINT = {'leg': P_leg, 'body': P_body, 'arm': P_arm, 'head': P_head, 'nose': P_nose, 'hood': P_hood, 'stick': P_stick, 'plank': P_plank}

import apostle_art
FACE = apostle_art.FACE
skin_px = FACE[0:3, :, :3].reshape(-1, 3)
SKINS = [tuple(int(v) for v in s) for s in skin_px]
SKINC = lambda r: r.choice(SKINS)

keepmask = np.zeros((256, 256), bool)
for x0, y0, x1, y1 in kept_rects: keepmask[y0:y1, x0:x1] = True
for fn in sorted(os.listdir(TEXDIR)):
    if not fn.endswith('.png'): continue
    T = np.array(Image.open(os.path.join(TEXDIR, fn)).convert('RGBA'))
    T[~keepmask] = 0
    rng = random.Random(7)                                         # the same man on every skin
    for b in PARTS:
        for c, p in PARTS[b]: paint_cube(T, c, PAINT[p], rng)
    Image.fromarray(T).save(os.path.join(TEXDIR, fn))
print('bones', len(bones), 'new cubes', sum(len(v) for v in PARTS.values()), 'rects used to row', max(r[3] for r in taken))
