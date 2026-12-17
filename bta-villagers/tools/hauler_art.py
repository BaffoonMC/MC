"""The Hauler (working name): the cult's four-legged beast of burden - a hulking golem-like thing, its head hung
low in front with a heavy nose, a harness collar round its neck (with rings for reins, for the rider it will carry
later) and a big sack roped onto its back. Model (geo json), its skins and the spawn-egg icon.

Four forms - the Hauler itself (long body, four thick legs), the Brute (an ape-like knuckle-walker), the Crawler
(low and wide as a tortoise) and the Strider (tall on long legs, a long rearing neck) - each in five kinds, one skin
each (MobHauler picks a form and a kind when it is made):
  0 flesh  - the mod's stitched skin, greyed like a corpse, raw below the knee (the flesh block texture)
  1 stone  - cracked grey stone, moss on its back and creeping up its legs, eyes glowing amber
  2 clay   - fired red clay, dried and split, the cult's circle pressed into its brow, eyes like embers
  3 iron   - riveted iron plates, rust running from every seam, a cold blue light in its eyes
  4 mud    - packed earth bound with roots, stones pushed into it, grass on its back, a green glow
Leather, iron, rope and sacking are painted here; everything else is drawn here too or comes from the mod.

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
KINDS = ['flesh', 'stone', 'clay', 'iron', 'mud']

# ---------- helpers ----------
def px(c): return np.array(list(c) + [255], np.uint8)
def shade(F, k):
    F = F.copy(); F[..., :3] = (F[..., :3].astype(float) * k).clip(0, 255).astype(np.uint8); return F
def tiled(src, w, h, rng):
    ox, oy = rng.randrange(src.shape[1]), rng.randrange(src.shape[0])
    ys = (np.arange(h) + oy) % src.shape[0]; xs = (np.arange(w) + ox) % src.shape[1]
    return src[ys][:, xs].copy()
def noise_fill(w, h, cols, rng):
    F = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            F[y, x] = px(rng.choice(cols))
    return F
def make_tile(cols, seed, n=32, blotch=None, blotches=10):
    """a seamless tile: speckled colours, with soft clumps of darker and lighter (and odd bits pushed into it)"""
    r = random.Random(seed); T = noise_fill(n, n, cols, r)
    for _ in range(blotches):
        cx, cy, rad = r.randrange(n), r.randrange(n), r.uniform(1.2, 3.2); k = r.choice([0.86, 0.9, 1.08, 1.12])
        for y in range(-4, 5):
            for x in range(-4, 5):
                if x * x + y * y <= rad * rad and r.random() < 0.85:
                    yy, xx = (cy + y) % n, (cx + x) % n
                    T[yy, xx] = shade(T[yy:yy + 1, xx:xx + 1], k)[0, 0]
    if blotch:
        for _ in range(blotches // 2):
            cx, cy = r.randrange(n), r.randrange(n)
            for _ in range(r.randrange(3, 7)):
                T[cy % n, cx % n] = px(r.choice(blotch)); cx += r.choice((-1, 0, 1)); cy += r.choice((-1, 0, 1))
    return T

def grey_hide(src):
    """the stitched skin with its stitches picked out, greyed and cooled like a corpse left out"""
    a = src.astype(float); lum = a[..., :3].mean(-1); med = np.median(lum)
    clean = a.copy(); r = random.Random(7); n = a.shape[0]
    for y in range(n):
        for x in range(n):
            if lum[y, x] < 0.8 * med:
                while True:
                    yy, xx = (y + r.randint(-2, 2)) % n, (x + r.randint(-2, 2)) % n
                    if lum[yy, xx] >= 0.8 * med: break
                clean[y, x] = a[yy, xx]
    g = clean[..., :3].mean(-1, keepdims=True)
    clean[..., :3] = (0.3 * clean[..., :3] + 0.7 * g) * np.array([0.74, 0.73, 0.75])
    return clean.clip(0, 255).astype(np.uint8)

LEATHER = [(74, 48, 32), (66, 42, 28), (82, 54, 36), (60, 38, 26)]
IRON = [(150, 150, 154), (128, 128, 134), (170, 170, 172)]
ROPE = [(150, 122, 78), (132, 106, 66), (164, 136, 90)]
STITCH = (52, 40, 36)

# ---------- the five kinds ----------
def kind(i):
    """what a skin is made of: its surface, its lower legs and underside, its seams, its eyes, its sack"""
    if i == 0:
        return dict(surf=grey_hide(load('textures/block/flesh_stitched_skin.png')), lower=load('textures/block/flesh_block.png'),
                    under_k=0.62, seam='stitch', socket=(30, 22, 22), eye=(196, 182, 120), glow=None,
                    nose_k=0.5, teeth=(214, 204, 168), gum=(70, 30, 32), mouth=(64, 26, 28), top=None,
                    sack=[(176, 156, 116), (160, 140, 102), (188, 168, 128)], patch=(150, 120, 84))
    if i == 1:
        return dict(surf=make_tile([(118, 118, 116), (106, 106, 104), (128, 127, 123), (98, 98, 96)], 11),
                    lower=make_tile([(84, 90, 70), (76, 84, 62), (92, 100, 74), (70, 76, 60)], 12, blotch=[(70, 98, 42), (84, 112, 50)]),
                    under_k=0.7, seam='crack', socket=(28, 24, 20), eye=(255, 190, 70), glow=(255, 232, 160),
                    nose_k=0.72, teeth=(176, 174, 168), gum=(40, 36, 34), mouth=(30, 26, 24), top='moss',
                    sack=[(150, 132, 98), (136, 118, 86), (162, 144, 108)], patch=(118, 98, 70))
    if i == 2:
        return dict(surf=make_tile([(160, 92, 64), (150, 84, 58), (170, 100, 70), (142, 80, 56)], 21),
                    lower=make_tile([(96, 64, 44), (86, 56, 38), (104, 70, 48)], 22),
                    under_k=0.72, seam='clay', socket=(40, 20, 14), eye=(236, 84, 46), glow=(255, 190, 120),
                    nose_k=0.72, teeth=(200, 160, 126), gum=(70, 34, 24), mouth=(46, 22, 16), top=None,
                    sack=[(196, 184, 156), (182, 170, 142), (206, 194, 166)], patch=(150, 110, 80))
    if i == 3:
        return dict(surf=make_tile([(96, 98, 104), (88, 90, 96), (104, 106, 112)], 31, blotches=6),
                    lower=make_tile([(120, 74, 44), (104, 64, 38), (90, 70, 60), (132, 84, 50)], 32),
                    under_k=0.72, seam='plate', socket=(18, 20, 26), eye=(150, 220, 255), glow=(225, 248, 255),
                    nose_k=0.66, teeth=(170, 172, 178), gum=(44, 44, 50), mouth=(28, 28, 32), top=None,
                    sack=[(120, 124, 100), (108, 112, 90), (132, 136, 110)], patch=(150, 140, 104))
    return dict(surf=make_tile([(92, 70, 50), (82, 62, 44), (100, 78, 56), (88, 66, 48)], 41, blotch=[(128, 128, 122), (110, 110, 106)]),
                lower=make_tile([(64, 48, 36), (56, 42, 30), (72, 54, 40)], 42),
                under_k=0.72, seam='root', socket=(26, 20, 14), eye=(170, 255, 120), glow=(225, 255, 200),
                nose_k=0.72, teeth=(140, 136, 126), gum=(44, 32, 24), mouth=(30, 22, 16), top='grass',
                sack=[(176, 156, 116), (160, 140, 102), (188, 168, 128)], patch=(120, 124, 100))
K = None                                                   # the kind being painted

# ---------- seams, cracks, rivets, roots: the kind's marks ----------
def mark_h(F, y, x0, x1, rng):
    s = K['seam']; h = F.shape[0]
    if s == 'stitch':
        for x in range(x0, x1):
            F[y, x] = shade(F[y:y+1, x:x+1], 0.7)[0, 0]
            if (x - x0) % 2 == 0:
                F[y, x] = px(STITCH)
                if y > 0: F[y - 1, x] = px(STITCH)
                if y + 1 < h: F[y + 1, x] = px(STITCH)
    elif s in ('crack', 'clay'):                           # a crack wanders across
        yy = y
        for x in range(x0, x1):
            F[yy, x] = px((44, 42, 40) if s == 'crack' else (92, 48, 32))
            if rng.random() < 0.3: yy = max(0, min(h - 1, yy + rng.choice((-1, 1))))
    elif s == 'plate':                                     # a plate's edge, riveted, rust running down from it
        for x in range(x0, x1):
            F[y, x] = px((60, 62, 68))
            if (x - x0) % 3 == 1 and y + 1 < h:
                F[y + 1, x] = px(IRON[2])
                for d in range(2, 2 + rng.randrange(0, 5)):
                    if y + d < h and rng.random() < 0.8: F[y + d, x] = px(rng.choice([(130, 70, 40), (110, 60, 34)]))
    elif s == 'root':                                      # a root bound round it
        yy = y
        for x in range(x0, x1):
            F[yy, x] = px((140, 110, 70))
            if yy + 1 < h: F[yy + 1, x] = px((104, 80, 50))
            if rng.random() < 0.25: yy = max(0, min(h - 2, yy + rng.choice((-1, 1))))
def mark_v(F, x, y0, y1, rng):
    T = np.ascontiguousarray(np.transpose(F, (1, 0, 2))); mark_h(T, x, y0, y1, rng); F[:] = np.transpose(T, (1, 0, 2))

def top_growth(F, rng, edge_rows=0):
    """moss or grass on its back; a little hanging over the top edges of the sides"""
    if K['top'] is None: return F
    cols = [(70, 98, 42), (84, 112, 50), (60, 88, 38)] if K['top'] == 'moss' else [(92, 140, 52), (78, 124, 44), (106, 152, 60)]
    h, w = F.shape[:2]
    for y in range(h):
        for x in range(w):
            if edge_rows:
                if y < edge_rows - (0 if rng.random() < 0.5 else 1) or (y < edge_rows + 2 and rng.random() < 0.15): F[y, x] = px(rng.choice(cols))
            elif rng.random() < 0.72: F[y, x] = px(rng.choice(cols))
    return F

def surf(w, h, rng): return tiled(K['surf'], w, h, rng)

def eyes(F, ex, ey):
    F[ey:ey + 3, ex:ex + 3] = px(K['socket'])
    if K['glow']:
        F[ey + 1, ex:ex + 3] = px(K['eye']); F[ey + 1, ex + 1] = px(K['glow']); F[ey + 2, ex + 1] = px(K['eye'])
    else:
        F[ey + 1, ex + 1] = px(K['eye'])
    F[ey, ex:ex + 3] = px(tuple(min(255, c + 14) for c in K['socket']))

# ---------- painters: (face, w, h, rng) -> h x w x 4 ----------
def body(face, w, h, rng):
    if face == 'bottom': return shade(tiled(K['lower'], w, h, rng), K['under_k'])
    F = surf(w, h, rng)
    if face == 'top':
        mark_v(F, w // 2, 0, h, rng); return top_growth(F, rng)
    if face in ('west', 'east') and (w < 15 or h < 11):
        mark_v(F, w // 2, 2, h - 2, rng); F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
        if K['top']: top_growth(F, rng, edge_rows=2)
    elif face in ('west', 'east'):
        x0 = rng.randrange(3, w - 11); y0 = rng.randrange(2, h - 8)
        if K['seam'] in ('stitch', 'plate'):                   # a patch / a plate, edged
            F[y0:y0 + 6, x0:x0 + 8] = shade(surf(8, 6, rng), 1.1)
            mark_h(F, y0, x0, x0 + 8, rng); mark_h(F, y0 + 5, x0, x0 + 8, rng)
            mark_v(F, x0, y0, y0 + 6, rng); mark_v(F, x0 + 7, y0, y0 + 6, rng)
        else:
            mark_h(F, y0 + 2, x0, x0 + 10, rng); mark_v(F, x0 + 4, y0, y0 + 8, rng)
        mark_v(F, (x0 + 15) % (w - 3), 3, h - 3, rng)
        F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
        if K['top']: top_growth(F, rng, edge_rows=2)
    if face == 'back': mark_h(F, 4, w // 2 - 3, w // 2 + 3, rng)
    if face == 'front' and K['top']: top_growth(F, rng, edge_rows=2)
    return F

def belly(face, w, h, rng): return shade(tiled(K['lower'], w, h, rng), K['under_k'])

def leg(face, w, h, rng):
    if face == 'top': return surf(w, h, rng)
    if face == 'bottom':
        return noise_fill(w, h, [(58, 30, 30), (48, 24, 24), (66, 36, 34)] if K['seam'] == 'stitch' else [(48, 46, 44), (40, 38, 36)], rng)
    F = surf(w, h, rng); Fl = tiled(K['lower'], w, h, rng)
    if h < 14: return shade(Fl, 0.92)                     # a fist or a stub: all worn
    for x in range(w):                                     # worn through / grown over below the knee, ragged
        edge = h - rng.choice([8, 9, 9, 10, 11])
        F[edge:, x] = Fl[edge:, x]
        F[edge - 1, x] = shade(F[edge - 1:edge, x:x + 1], 0.6)[0, 0]
        if rng.random() < 0.25: F[edge - 2, x] = shade(F[edge - 2:edge - 1, x:x + 1], 0.75)[0, 0]
    if K['seam'] == 'plate': mark_h(F, 4, 0, w, rng)           # a band of iron at the knee
    if K['seam'] == 'root': mark_h(F, rng.randrange(3, 8), 0, w, rng)
    F[h - 2:, :] = shade(F[h - 2:, :], 0.72)
    return F

def neck(face, w, h, rng):
    F = surf(w, h, rng)
    if face in ('west', 'east', 'top', 'bottom'):
        for y in range(2, h, 3): F[y, :] = shade(F[y:y+1, :], 0.8)[0]
    return F

def head(face, w, h, rng):
    F = surf(w, h, rng)
    if face == 'front':                                    # 16 x 17
        F[0:3, :] = shade(F[0:3, :], 0.78)                 # the brow, heavy and low
        F[3, 1:w - 1] = shade(F[3:4, 1:w - 1], 0.55)[0]
        if K['seam'] == 'clay':                            # the cult's circle, pressed into the clay and glowing
            for (y, x) in ((0, 7), (0, 8), (1, 6), (1, 9), (2, 7), (2, 8)): F[y, x] = px((255, 120, 70))
        else:
            mark_v(F, w // 2, 0, 3, rng)
        el = max(1, w // 2 - 5); eyes(F, el, 4); eyes(F, w - 3 - el, 4)
        F[min(12, h - 4):h, :] = shade(F[min(12, h - 4):h, :], 0.88)
        mark_h(F, h - 3, 1, w - 1, rng)
        if K['top']: top_growth(F, rng, edge_rows=1)
    if face in ('west', 'east'):
        F[0:3, :] = shade(F[0:3, :], 0.85)
        mark_v(F, 3 if face == 'west' else w - 4, 4, h - 2, rng)
        cx = w // 2; F[4:7, cx:cx + 3] = shade(F[4:7, cx:cx + 3], 0.7)
        if K['top']: top_growth(F, rng, edge_rows=1)
    if face == 'top':
        mark_h(F, h // 2, 1, w - 1, rng); top_growth(F, rng)
    return F

def nose(face, w, h, rng):
    F = shade(surf(w, h, rng), K['nose_k'])
    if face == 'bottom':
        F[:] = shade(F, 0.75); F[1:, 0] = F[1:, w - 1] = px((28, 18, 18))
    if face == 'front':
        F[h - 3:, :] = shade(F[h - 3:, :], 0.8); F[h - 2, 0] = F[h - 2, w - 1] = px((30, 20, 20))
    return F

def jaw(face, w, h, rng):
    F = shade(surf(w, h, rng), 0.7)
    if face == 'front':                                    # 14 x 4: a gum line, a few crooked teeth
        F[0, :] = px(K['gum'])
        for x in [t for t in (1, 3, 6, 9, 12) if t < w - 1]:
            F[0, x] = px(K['teeth'])
            if x in (3, 9): F[1, x] = px(tuple(int(c * 0.9) for c in K['teeth']))
        F[h - 1, :] = shade(F[h - 1:h, :], 0.8)[0]
    if face == 'top': F[:] = px(K['mouth'])
    return F

def collar(face, w, h, rng):
    F = noise_fill(w, h, LEATHER, rng)
    if face in ('west', 'east', 'front', 'back'):
        F[0, :] = F[h - 1, :] = px((46, 30, 20))
        for x in range(1, w - 1, 3): F[2, x] = F[h - 3, x] = px(IRON[0])
    if face in ('west', 'east'):                           # the iron rings, for the reins to come
        cy, cx = h // 2, w // 2
        for (y, x) in ((cy - 2, cx), (cy + 2, cx), (cy, cx - 2), (cy, cx + 2), (cy - 1, cx - 1), (cy - 1, cx + 1), (cy + 1, cx - 1), (cy + 1, cx + 1)):
            if 0 <= y < h and 0 <= x < w: F[y, x] = px(rng.choice(IRON))
    if face in ('top', 'bottom'): F[1:h - 1, 1:w - 1] = surf(w - 2, h - 2, rng)
    return F

def sack(face, w, h, rng):
    """the big sack: coarse weave, bulging, patched, a seam sewn up it"""
    F = noise_fill(w, h, K['sack'], rng)
    for y in range(0, h, 2): F[y, ::2] = shade(F[y:y+1, ::2], 0.9)[0]
    for x in range(0, w, 3): F[:, x] = shade(F[:, x:x+1], 0.95)[:, 0]
    if face in ('west', 'east', 'back', 'front'):
        F[h - 1, :] = shade(F[h - 1:h, :], 0.7)[0]; F[h - 2, :] = shade(F[h - 2:h - 1, :], 0.85)[0]
        F[0, :] = shade(F[0:1, :], 1.08)[0]
    if face in ('west', 'east') and w >= 11 and h >= 7:    # a patch sewn on
        x0, y0 = rng.randrange(2, w - 8), rng.randrange(1, h - 5)
        F[y0:y0 + 4, x0:x0 + 6] = noise_fill(6, 4, [K['patch'], tuple(int(c * 0.92) for c in K['patch'])], rng)
        for x in range(x0, x0 + 6, 2): F[y0, x] = F[y0 + 3, x] = px(STITCH)
        for y in range(y0, y0 + 4, 2): F[y, x0] = F[y, x0 + 5] = px(STITCH)
    if face == 'top':                                      # the seam down its length
        for y in range(1, h - 1, 2): F[y, w // 2] = px(STITCH)
    return F

def sack_top(face, w, h, rng): return shade(sack(face, w, h, rng), 1.06)

def knot(face, w, h, rng):                                 # the gathered, tied end hanging off the back
    F = noise_fill(w, h, K['sack'], rng)
    for x in range(0, w, 2): F[:, x] = shade(F[:, x:x+1], 0.82)[:, 0]
    if face in ('front', 'back', 'west', 'east'): F[1, :] = px(ROPE[1])
    return F

def rope(face, w, h, rng):
    if face in ('front', 'back'):                          # seen end on: only its edges, the rest is inside it
        F = np.zeros((h, w, 4), np.uint8)
        F[0, :] = px(ROPE[0]); F[:, 0] = px(ROPE[1]); F[:, w - 1] = px(ROPE[1])
        return F
    if face == 'bottom': return np.zeros((h, w, 4), np.uint8)
    F = noise_fill(w, h, ROPE, rng)
    for y in range(h):                                     # twisted
        for x in range(w):
            if (x + y) % 3 == 0: F[y, x] = shade(F[y:y+1, x:x+1], 0.78)[0, 0]
    return F

# ---------- the four forms ----------
# Each form: its bones (name, parent, pivot) and its boxes (bone, origin, size, painter, uv key, mirror). Boxes with
# the same uv key share their place on the sheet (a mirrored leg uses its twin's). Places are packed automatically.
def sack_on(bone, o, s, ropes_z, rope_lo, knot_at, top=None):
    """a sack and its ropes: the sack at o/s, a bulge on top, its tied end, each rope over it then round the body"""
    x0, y0, z0 = o; w, h, d = s
    out = [(bone, [x0, y0, z0], [w, h, d], sack, 'sack', False)]
    if top: out.append((bone, top[0], top[1], sack_top, 'sacktop', False))
    out.append((bone, knot_at, [5, 6, 3], knot, 'knot', False))
    rw = w + 1; lo_y, lo_w = rope_lo
    for z in ropes_z:
        out.append((bone, [-rw / 2, y0 - 0.5, z], [rw, h + 1 + (top[1][1] if top else 0), 1], rope, 'ropeU', False))
        out.append((bone, [-(lo_w + 1) / 2, lo_y - 0.5, z], [lo_w + 1, y0 - lo_y + 1, 1], rope, 'ropeL', False))
    return out

FORMS = {}
# 0 the Hauler: long body on four thick legs, head hung low in front
FORMS['hauler'] = dict(bones=[
    ('body', None, [0, 21, 3]), ('sack', 'body', [0, 36, 4]), ('neck', 'body', [0, 29, -10]), ('head', 'neck', [0, 29, -13]),
    ('jaw', 'head', [0, 18, -14]), ('rightFrontLeg', None, [-5, 23, -6]), ('leftFrontLeg', None, [5, 23, -6]),
    ('rightHindLeg', None, [-5, 23, 10]), ('leftHindLeg', None, [5, 23, 10])],
    cubes=[('body', [-9, 21, -10], [18, 16, 26], body, 'body', False),
           ('body', [-7, 17, -7], [14, 4, 20], belly, 'belly', False),
           *sack_on('sack', [-10, 36, -7], [20, 13, 22], (-6, 12), (21, 18), [-2.5, 40, 15], top=([-8, 49, -3], [16, 3, 13])),
           ('neck', [-5, 24, -17], [10, 10, 8], neck, 'neck', False),
           ('neck', [-5.5, 23.5, -13], [11, 11, 3], collar, 'collar', False),
           ('head', [-8, 18, -28], [16, 17, 15], head, 'head', False),
           ('head', [-2, 20, -31], [4, 9, 3], nose, 'nose', False),
           ('jaw', [-7, 14, -27], [14, 4, 13], jaw, 'jaw', False),
           ('rightFrontLeg', [-9, 0, -10], [8, 23, 8], leg, 'legF', False), ('leftFrontLeg', [1, 0, -10], [8, 23, 8], leg, 'legF', True),
           ('rightHindLeg', [-9, 0, 6], [8, 23, 8], leg, 'legH', False), ('leftHindLeg', [1, 0, 6], [8, 23, 8], leg, 'legH', True)])
# 1 the Brute: an ape-like knuckle-walker, huge chest and shoulders, long arms to the ground, short hind legs,
#   its head slung low under its shoulders; the sack slung across its hips
FORMS['brute'] = dict(bones=[
    ('body', None, [0, 16, 4]), ('sack', 'body', [0, 26, 8]), ('neck', 'body', [0, 32, -10]), ('head', 'neck', [0, 30, -13]),
    ('jaw', 'head', [0, 22, -14]), ('rightArm', 'body', [-15, 37, -4]), ('leftArm', 'body', [15, 37, -4]),
    ('rightLeg', None, [-5, 16, 10]), ('leftLeg', None, [5, 16, 10])],
    cubes=[('body', [-11, 20, -10], [22, 20, 14], body, 'chest', False),
           ('body', [-8, 14, 2], [16, 12, 14], body, 'hips', False),
           *sack_on('sack', [-9, 26, 0], [18, 11, 17], (3, 12), (14, 16), [-2.5, 27, 17], top=([-7, 37, 3], [14, 3, 11])),
           ('neck', [-5, 27, -14], [10, 9, 5], neck, 'neck', False),
           ('neck', [-5.5, 26.5, -13], [11, 10, 3], collar, 'collar', False),
           ('head', [-7, 22, -26], [14, 15, 13], head, 'head', False),
           ('head', [-2, 23, -29], [4, 9, 3], nose, 'nose', False),
           ('jaw', [-6, 18, -25], [12, 4, 11], jaw, 'jaw', False),
           ('rightArm', [-19, 6, -8], [8, 33, 8], leg, 'arm', False), ('leftArm', [11, 6, -8], [8, 33, 8], leg, 'arm', True),
           ('rightArm', [-19.5, 0, -9], [9, 6, 10], leg, 'fist', False), ('leftArm', [10.5, 0, -9], [9, 6, 10], leg, 'fist', True),
           ('rightLeg', [-9, 0, 6], [8, 16, 8], leg, 'legH', False), ('leftLeg', [1, 0, 6], [8, 16, 8], leg, 'legH', True)])
# 2 the Crawler: low and wide as a tortoise, stubby legs splayed out, its head carried just off the ground; a pile of
#   two sacks roped onto its broad back
FORMS['crawler'] = dict(bones=[
    ('body', None, [0, 12, 2]), ('sack', 'body', [0, 22, 3]), ('neck', 'body', [0, 15, -11]), ('head', 'neck', [0, 13, -16]),
    ('jaw', 'head', [0, 6, -17]), ('rightFrontLeg', None, [-11, 14, -6]), ('leftFrontLeg', None, [11, 14, -6]),
    ('rightHindLeg', None, [-11, 14, 10]), ('leftHindLeg', None, [11, 14, 10])],
    cubes=[('body', [-12, 10, -12], [24, 12, 28], body, 'body', False),
           ('body', [-10, 7, -10], [20, 3, 24], belly, 'belly', False),
           *sack_on('sack', [-11, 22, -9], [22, 11, 24], (-3, 9), (10, 24), [-2.5, 24, 15]),
           ('sack', [-7, 33, -4], [14, 8, 14], sack_top, 'sack2', False),
           ('sack', [-7.5, 32.5, 2], [15, 9, 1], rope, 'rope2', False),
           ('neck', [-5, 11, -17], [10, 8, 6], neck, 'neck', False),
           ('neck', [-5.5, 10.5, -15], [11, 9, 3], collar, 'collar', False),
           ('head', [-7, 6, -28], [14, 13, 12], head, 'head', False),
           ('head', [-2, 7, -31], [4, 8, 3], nose, 'nose', False),
           ('jaw', [-6, 3, -27], [12, 3, 10], jaw, 'jaw', False),
           ('rightFrontLeg', [-16, 0, -10], [9, 14, 9], leg, 'legF', False), ('leftFrontLeg', [7, 0, -10], [9, 14, 9], leg, 'legF', True),
           ('rightHindLeg', [-16, 0, 6], [9, 14, 9], leg, 'legH', False), ('leftHindLeg', [7, 0, 6], [9, 14, 9], leg, 'legH', True)])
# 3 the Strider: tall on four long legs, a small high body, a long neck rearing up in front with the head hung
#   forward off the top of it; one long sack along its back
FORMS['strider'] = dict(bones=[
    ('body', None, [0, 36, 2]), ('sack', 'body', [0, 46, 3]), ('neck', 'body', [0, 40, -15]), ('head', 'neck', [0, 52, -20]),
    ('jaw', 'head', [0, 46, -21]), ('rightFrontLeg', None, [-5, 36, -7]), ('leftFrontLeg', None, [5, 36, -7]),
    ('rightHindLeg', None, [-5, 36, 10]), ('leftHindLeg', None, [5, 36, 10])],
    cubes=[('body', [-8, 34, -11], [16, 12, 26], body, 'body', False),
           ('body', [-6, 31, -8], [12, 3, 20], belly, 'belly', False),
           *sack_on('sack', [-7, 46, -6], [14, 9, 18], (-3, 7), (34, 16), [-2.5, 47, 12]),
           ('neck', [-4, 38, -20], [8, 16, 10], neck, 'neck', False),
           ('neck', [-4.5, 41.5, -20.5], [9, 6, 11], collar, 'collar', False),
           ('head', [-6, 46, -32], [12, 12, 12], head, 'head', False),
           ('head', [-1.5, 45, -35], [3, 9, 3], nose, 'nose', False),
           ('jaw', [-5, 43, -31], [10, 3, 10], jaw, 'jaw', False),
           ('rightFrontLeg', [-8, 0, -10], [6, 36, 6], leg, 'legF', False), ('leftFrontLeg', [2, 0, -10], [6, 36, 6], leg, 'legF', True),
           ('rightHindLeg', [-8, 0, 7], [6, 36, 6], leg, 'legH', False), ('leftHindLeg', [2, 0, 7], [6, 36, 6], leg, 'legH', True)])
FORM_NAMES = ['hauler', 'brute', 'crawler', 'strider']

# faces as the game lays them out on the sheet (as ~/tools/geo_render.py draws them):
# west (-x) at (u, v+d), front (-z) at (u+d, v+d), east (+x) at (u+d+w, v+d), back (+z) at (u+2d+w, v+d),
# top at (u+d, v), bottom at (u+d+w, v); every side face with its first row at the top of the box
def face_rects(uv, s):
    u, v = uv; w, h, d = s
    return {'west': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h),
            'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}

def isize(s): return [int(round(v)) for v in s]
def pack(cubes):
    """shelf-pack each uv key's region (2d+2w by d+h), tallest first, into a 256-wide sheet"""
    regions = {}
    for bone, o, s, p, key, m in cubes:
        w, h, d = isize(s); regions.setdefault(key, (2 * d + 2 * w, d + h))
    order = sorted(regions, key=lambda k: -regions[k][1])
    uv, x, y, shelf = {}, 0, 0, 0
    for k in order:
        rw, rh = regions[k]
        if x + rw > TW: x, y, shelf = 0, y + shelf, 0
        uv[k] = (x, y); x += rw; shelf = max(shelf, rh)
    th = y + shelf; th = 128 if th <= 128 else 256
    assert y + shelf <= th
    return uv, th

def skin(form, i, uv, th):
    global K
    K = kind(i)
    T = np.zeros((th, TW, 4), np.uint8); done = set()
    for n, (bone, o, s, paint, key, mirror) in enumerate(FORMS[form]['cubes']):
        if key in done: continue
        done.add(key)
        rng = random.Random(1000 + n + 97 * i + 7919 * FORM_NAMES.index(form))
        for face, (x, y, w, h) in face_rects(uv[key], isize(s)).items():
            if w > 0 and h > 0: T[y:y + h, x:x + w] = paint(face, w, h, rng)
    return T

def geo_name(f): return 'geometry.btavillagers.hauler' + ('' if f == 0 else '_' + FORM_NAMES[f])
def geo_file(f): return 'models/entity/hauler%s.geo.json' % ('' if f == 0 else '_' + FORM_NAMES[f])

def build():
    for old in os.listdir(os.path.join(RES, 'textures/entity')):
        if old.startswith('hauler') and old.endswith('.png'): os.remove(os.path.join(RES, 'textures/entity', old))
    for f, form in enumerate(FORM_NAMES):
        uv, th = pack(FORMS[form]['cubes'])
        for i in range(len(KINDS)):
            Image.fromarray(skin(form, i, uv, th)).save(os.path.join(RES, 'textures/entity/hauler_%d_%d.png' % (f, i)))
        bones = []
        for name, parent, piv in FORMS[form]['bones']:
            b = {'name': name, 'pivot': piv}
            if parent: b['parent'] = parent
            cs = [{'origin': o, 'size': s, 'uv': list(uv[k]), **({'mirror': True} if m else {})}
                  for (bn, o, s, p, k, m) in FORMS[form]['cubes'] if bn == name]
            if cs: b['cubes'] = cs
            bones.append(b)
        geo = {'format_version': '1.10.0', geo_name(f): {'texturewidth': TW, 'textureheight': th,
               'visible_bounds_width': 4, 'visible_bounds_height': 4.5, 'visible_bounds_offset': [0, 1.8, 0], 'bones': bones}}
        json.dump(geo, open(os.path.join(RES, geo_file(f)), 'w'), indent=1)
        print(form, 'sheet', TW, 'x', th)
    Image.fromarray(ct.egg((128, 122, 118), (168, 40, 44), 11)).save(os.path.join(RES, 'textures/item/egg_hauler.png'))

if __name__ == '__main__':
    build()
