"""The Hauler (working name): the cult's other beast of burden - a hulking four-legged thing, its head hung low
in front with a heavy nose, a harness collar round its neck (with a ring for reins, for the rider it will carry
later) and a wicker pack strapped on its rump. Model (geo json), skin and spawn-egg icon.

Built from the mod's own textures: its hide is the stitched-skin block texture, greyed like a corpse; its legs
are raw below the knee (the flesh block texture), where the hide has worn through. Leather, iron and wicker are
painted here.

Model pixels, 16 to a block, front at -z.

    python3 tools/hauler_art.py
"""
import os, sys, json, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import cultist_textures as ct
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def load(p): return np.array(Image.open(os.path.join(RES, p)).convert('RGBA'))

TW, TH = 256, 128

# ---------- materials ----------
def grey_hide(src):
    """the stitched skin with its stitches picked out (they are sewn back in only where this beast has seams),
    greyed and cooled like a corpse left out"""
    a = src.astype(float); lum = a[..., :3].mean(-1); med = np.median(lum)
    clean = a.copy(); r = random.Random(7); n = a.shape[0]
    for y in range(n):
        for x in range(n):
            if lum[y, x] < 0.8 * med:                                    # a stitch: take a nearby bit of skin
                while True:
                    yy, xx = (y + r.randint(-2, 2)) % n, (x + r.randint(-2, 2)) % n
                    if lum[yy, xx] >= 0.8 * med: break
                clean[y, x] = a[yy, xx]
    g = clean[..., :3].mean(-1, keepdims=True)
    clean[..., :3] = (0.3 * clean[..., :3] + 0.7 * g) * np.array([0.74, 0.73, 0.75])
    return clean.clip(0, 255).astype(np.uint8)
HIDE = grey_hide(load('textures/block/flesh_stitched_skin.png'))
FLESH = load('textures/block/flesh_block.png')
STITCH = np.array([52, 40, 36, 255], np.uint8)          # the dark thread in the hide texture

def tiled(src, w, h, rng):
    ox, oy = rng.randrange(16), rng.randrange(16)
    ys = (np.arange(h) + oy) % src.shape[0]; xs = (np.arange(w) + ox) % src.shape[1]
    return src[ys][:, xs].copy()

def shade(F, k):
    F = F.copy(); F[..., :3] = (F[..., :3].astype(float) * k).clip(0, 255).astype(np.uint8); return F

def noise_fill(w, h, cols, rng):
    F = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            F[y, x] = list(rng.choice(cols)) + [255]
    return F

LEATHER = [(74, 48, 32), (66, 42, 28), (82, 54, 36), (60, 38, 26)]
IRON = [(150, 150, 154), (128, 128, 134), (170, 170, 172)]
WICKER = [(168, 128, 70), (150, 112, 60), (184, 142, 80), (136, 100, 52)]
BURLAP = [(176, 156, 116), (160, 140, 102), (188, 168, 128)]

def stitches_h(F, y, x0, x1, step=2):                    # a sewn seam across: thread line with cross stitches
    for x in range(x0, x1):
        F[y, x] = shade(F[y:y+1, x:x+1], 0.7)[0, 0]
        if (x - x0) % step == 0:
            F[y, x] = STITCH
            if y > 0: F[y - 1, x] = STITCH
            if y + 1 < F.shape[0]: F[y + 1, x] = STITCH
def stitches_v(F, x, y0, y1, step=2):
    for y in range(y0, y1):
        F[y, x] = shade(F[y:y+1, x:x+1], 0.7)[0, 0]
        if (y - y0) % step == 0:
            F[y, x] = STITCH
            if x > 0: F[y, x - 1] = STITCH
            if x + 1 < F.shape[1]: F[y, x + 1] = STITCH

# ---------- the boxes: (bone, origin, size, uv, painter) ----------
BONES = [
    ('body', None, [0, 21, 3]),
    ('strap', 'body', [0, 21, 7]),
    ('pack', 'body', [0, 37, 8]),
    ('neck', 'body', [0, 29, -10]),
    ('head', 'neck', [0, 29, -13]),
    ('jaw', 'head', [0, 18, -14]),
    ('rightFrontLeg', None, [-5, 23, -6]),
    ('leftFrontLeg', None, [5, 23, -6]),
    ('rightHindLeg', None, [-5, 23, 10]),
    ('leftHindLeg', None, [5, 23, 10]),
]
CUBES = []
def cube(bone, o, s, uv, paint, mirror=False): CUBES.append((bone, o, s, uv, paint, mirror))

# faces as the game lays them out on the sheet (see tools in ~/tools/geo_render.py):
# west (-x) at (u, v+d), front (-z) at (u+d, v+d), east (+x) at (u+d+w, v+d), back (+z) at (u+2d+w, v+d),
# top at (u+d, v), bottom at (u+d+w, v); every side face with its first row at the top of the box
def face_rects(uv, s):
    u, v = uv; w, h, d = s
    return {'west': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h),
            'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}

# ---- painters: (face, w, h, rng) -> h x w x 4
def hide(face, w, h, rng):
    F = tiled(HIDE, w, h, rng)
    return shade(F, 0.86) if face == 'bottom' else F

def body(face, w, h, rng):
    if face == 'bottom': return shade(tiled(FLESH, w, h, rng), 0.8)      # the raw underside
    F = tiled(HIDE, w, h, rng)
    if face == 'top':                                                  # one long seam down the spine (w across, h along)
        stitches_v(F, w // 2, 0, h, 3)
    if face in ('west', 'east'):                                       # a sewn-on patch of paler hide, and a scar
        x0 = rng.randrange(3, w - 11); y0 = rng.randrange(2, h - 8)
        P = shade(tiled(HIDE, 8, 6, rng), 1.12); F[y0:y0 + 6, x0:x0 + 8] = P
        stitches_h(F, y0, x0, x0 + 8); stitches_h(F, y0 + 5, x0, x0 + 8)
        stitches_v(F, x0, y0, y0 + 6); stitches_v(F, x0 + 7, y0, y0 + 6)
        x1 = (x0 + 13) % (w - 4)
        for y in range(3, h - 3): F[y, x1 + (y // 4) % 2] = shade(F[y:y+1, x1:x1+1], 0.62)[0, 0]
        F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
    if face == 'back':                                                 # its rump, where a tail was sewn off
        stitches_h(F, 4, w // 2 - 2, w // 2 + 3, 2)
    return F

def belly(face, w, h, rng):
    return shade(tiled(FLESH, w, h, rng), 0.62)

def leg(face, w, h, rng):
    if face == 'top': return tiled(HIDE, w, h, rng)
    if face == 'bottom':                                               # a hard, dark sole
        return noise_fill(w, h, [(58, 30, 30), (48, 24, 24), (66, 36, 34)], rng)
    F = tiled(HIDE, w, h, rng); Fl = tiled(FLESH, w, h, rng)
    for x in range(w):                                                 # worn through below the knee, ragged
        edge = h - rng.choice([8, 9, 9, 10, 11])
        F[edge:, x] = Fl[edge:, x]
        F[edge - 1, x] = shade(F[edge - 1:edge, x:x + 1], 0.6)[0, 0]  # the torn rim of the hide
        if rng.random() < 0.25: F[edge - 2, x] = shade(F[edge - 2:edge - 1, x:x + 1], 0.75)[0, 0]
    F[h - 2:, :] = shade(F[h - 2:, :], 0.72)                           # dark, scuffed at the ground
    return F

def neck(face, w, h, rng):
    F = tiled(HIDE, w, h, rng)
    if face in ('west', 'east', 'top', 'bottom'):
        for y in range(2, h, 3): F[y, :] = shade(F[y:y+1, :], 0.78)[0]   # folds of loose skin
    return F

def head(face, w, h, rng):
    F = tiled(HIDE, w, h, rng)
    if face == 'front':                                                # 16 x 17
        F[0:3, :] = shade(F[0:3, :], 0.78)                             # the brow, heavy and low
        F[3, 1:w - 1] = shade(F[3:4, 1:w - 1], 0.55)[0]
        stitches_v(F, w // 2, 0, 3, 2)                                 # sewn up the middle of the forehead
        for ex in (3, w - 6):                                          # small eyes, deep under the brow
            F[4:7, ex:ex + 3] = np.array([30, 22, 22, 255], np.uint8)
            F[5, ex + 1] = np.array([196, 182, 120, 255], np.uint8)    # a dull, yellowed eye
            F[4, ex:ex + 3] = np.array([44, 32, 30, 255], np.uint8)
        F[12:h, :] = shade(F[12:h, :], 0.88)                           # the muzzle, either side of the nose
        stitches_h(F, h - 3, 1, w - 1, 2)                              # its lips sewn to its jaw
    if face in ('west', 'east'):
        F[0:3, :] = shade(F[0:3, :], 0.85)
        stitches_v(F, 3 if face == 'west' else w - 4, 4, h - 2, 3)     # where its cheek was sewn on
        cx = w // 2; F[4:7, cx:cx + 3] = shade(F[4:7, cx:cx + 3], 0.7) # a stump of an ear
    if face == 'top': stitches_h(F, h // 2, 1, w - 1, 3)
    return F

def nose(face, w, h, rng):
    F = shade(tiled(HIDE, w, h, rng), 0.5)                             # dark and leathery, like an old saddle
    F[..., 0] = (F[..., 0].astype(int) + 8).clip(0, 255)
    if face == 'bottom':                                               # nostrils
        F[:] = shade(F, 0.75); F[1:, 0] = F[1:, w - 1] = np.array([28, 18, 18, 255], np.uint8)
    if face == 'front':
        F[h - 3:, :] = shade(F[h - 3:, :], 0.78); F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
        F[h - 2, 0] = F[h - 2, w - 1] = np.array([30, 20, 20, 255], np.uint8)
    return F

def jaw(face, w, h, rng):
    F = shade(tiled(HIDE, w, h, rng), 0.7)
    if face == 'front':                                                # 14 x 4: a gum line, a few crooked teeth
        F[0, :] = np.array([70, 30, 32, 255], np.uint8)
        for x in (1, 3, 6, 9, 12):
            F[0, x] = np.array([214, 204, 168, 255], np.uint8)
            if x in (3, 9): F[1, x] = np.array([196, 186, 150, 255], np.uint8)
        F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
    if face == 'top': F[:] = np.array([64, 26, 28, 255], np.uint8)     # inside its mouth
    return F

def collar(face, w, h, rng):
    F = noise_fill(w, h, LEATHER, rng)
    if face in ('west', 'east', 'front', 'back'):
        F[0, :] = F[h - 1, :] = np.array([46, 30, 20, 255], np.uint8)  # edges
        for x in range(1, w - 1, 3): F[2, x] = F[h - 3, x] = np.array(list(IRON[0]) + [255], np.uint8)   # rivets
    if face in ('west', 'east'):                                       # the iron rings, for the reins to come
        cy, cx = h // 2, w // 2
        for (y, x) in ((cy - 2, cx), (cy + 2, cx), (cy, cx - 2), (cy, cx + 2), (cy - 1, cx - 1), (cy - 1, cx + 1), (cy + 1, cx - 1), (cy + 1, cx + 1)):
            if 0 <= y < h and 0 <= x < w: F[y, x] = np.array(list(rng.choice(IRON)) + [255], np.uint8)
    if face in ('top', 'bottom'):                                      # the band's inside is the neck
        F[1:h - 1, 1:w - 1] = tiled(HIDE, w - 2, h - 2, rng)
    return F

def strap(face, w, h, rng):
    if face in ('front', 'back'):                                      # the band's edges seen end on, its inside the body
        F = tiled(HIDE, w, h, rng)
        F[0:2, :] = noise_fill(w, 2, LEATHER, rng)[:2]
        F[:, 0:1] = noise_fill(1, h, LEATHER, rng); F[:, w - 1:w] = noise_fill(1, h, LEATHER, rng)
        return F
    F = noise_fill(w, h, LEATHER, rng)
    if face in ('west', 'east'):                                       # 2 wide x 17 tall: a buckle halfway down
        F[:, 0] = shade(F[:, 0:1], 0.8)[:, 0]
        F[h // 2 - 1:h // 2 + 2, :] = np.array(list(IRON[1]) + [255], np.uint8)
    return F

def pack(face, w, h, rng):
    if face == 'top':                                                  # the basket's dark inside, round the sack
        return noise_fill(w, h, [(52, 36, 22), (44, 30, 18)], rng)
    F = noise_fill(w, h, WICKER, rng)
    for y in range(h):                                                 # woven: rows of strands, uprights between
        for x in range(w):
            if (x + (y // 2) % 2 * 2) % 4 == 0: F[y, x] = shade(F[y:y+1, x:x+1], 0.72)[0, 0]
            if y % 2 == 1: F[y, x] = shade(F[y:y+1, x:x+1], 0.9)[0, 0]
    F[0, :] = shade(F[0:1, :], 0.8)[0]; F[h - 1, :] = shade(F[h - 1:h, :], 0.7)[0]
    return F

def sack(face, w, h, rng):
    F = noise_fill(w, h, BURLAP, rng)
    for y in range(0, h, 2): F[y, ::2] = shade(F[y:y+1, ::2], 0.9)[0]
    if face == 'top':
        F[h // 2 - 1:h // 2 + 1, w // 2 - 1:w // 2 + 1] = np.array([96, 70, 44, 255], np.uint8)   # tied off
    return F

# body, belly; the strap round its middle; the basket and its sack
cube('body', [-9, 21, -10], [18, 16, 26], (0, 0), body)
cube('body', [-7, 17, -7], [14, 4, 20], (150, 0), belly)
cube('strap', [-9.5, 20.5, 6], [19, 17, 2], (64, 76), strap)
cube('pack', [-6, 37, 3], [12, 8, 11], (178, 26), pack)
cube('pack', [-4.5, 44, 4.5], [9, 3, 8], (178, 45), sack)
# the neck, collared; the head hung low in front of it, the nose hanging off its face, and its jaw
cube('neck', [-5, 24, -17], [10, 10, 8], (142, 32), neck)
cube('neck', [-5.5, 23.5, -13], [11, 11, 3], (212, 45), collar)
cube('head', [-8, 18, -28], [16, 17, 15], (88, 0), head)
cube('head', [-2, 20, -31], [4, 9, 3], (222, 0), nose)
cube('jaw', [-7, 14, -27], [14, 4, 13], (88, 32), jaw)
# legs: thick, under its corners
cube('rightFrontLeg', [-9, 0, -10], [8, 23, 8], (0, 42), leg)
cube('leftFrontLeg', [1, 0, -10], [8, 23, 8], (0, 42), leg, mirror=True)
cube('rightHindLeg', [-9, 0, 6], [8, 23, 8], (32, 42), leg)
cube('leftHindLeg', [1, 0, 6], [8, 23, 8], (32, 42), leg, mirror=True)

def build():
    T = np.zeros((TH, TW, 4), np.uint8)
    used = set()
    for i, (bone, o, s, uv, paint, mirror) in enumerate(CUBES):
        if uv in used: continue
        used.add(uv)
        rng = random.Random(1000 + i)
        for face, (x, y, w, h) in face_rects(uv, [int(round(v)) for v in s]).items():
            if w <= 0 or h <= 0: continue
            T[y:y + h, x:x + w] = paint(face, w, h, rng)
    Image.fromarray(T).save(os.path.join(RES, 'textures/entity/hauler.png'))
    bones = []
    for name, parent, piv in BONES:
        b = {'name': name, 'pivot': piv}
        if parent: b['parent'] = parent
        cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'mirror': True} if m else {})}
              for (bn, o, s, uv, p, m) in CUBES if bn == name]
        if cs: b['cubes'] = cs
        bones.append(b)
    geo = {'format_version': '1.10.0', 'geometry.btavillagers.hauler': {'texturewidth': TW, 'textureheight': TH,
           'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0], 'bones': bones}}
    json.dump(geo, open(os.path.join(RES, 'models/entity/hauler.geo.json'), 'w'), indent=1)
    Image.fromarray(ct.egg((128, 122, 118), (168, 40, 44), 11)).save(os.path.join(RES, 'textures/item/egg_hauler.png'))

if __name__ == '__main__':
    build()
