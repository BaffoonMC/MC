"""The Apostle's outfit, redone to sit with the game's own illagers: the same face, the same plank and body, the same
bones and grips (MobRendererApostle is unchanged), but a cleaner build and cloth painted with intent.

  - a cowl, not a stepped spire: the hood fits his head, rises to a low crown and falls to a tail down his back
  - a black capelet over the shoulders, trimmed in bone and fringed at its edge
  - a crimson robe with real folds, darker towards the hem, bone trim down its front and round its hem
  - an ivory tabard hanging from his belt with the cult's mark; a leather belt with a bone buckle
  - sleeves that end in black cuffs, and hands - grey, long-fingered - holding what he holds
  - boots under the robe; the staff dark wood bound in iron, its crook bone

Every cloth face is shaded the way the game's textures are: a few tones of one colour, lighter towards the top,
darker in the folds and at the edges, with no speckle.

    python3 tools/apostle_outfit.py -> models/entity/apostle.geo.json, textures/entity/apostle/<trade>_<state>.png
"""
import os, sys, json, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import apostle_art as aa
RES = aa.RES
r = random.Random(31)

CRIMSON = [(46, 10, 16), (70, 16, 24), (96, 24, 32), (122, 34, 42), (148, 50, 56), (168, 66, 68)]
BLACK = [(14, 12, 16), (22, 19, 24), (31, 27, 33), (41, 36, 43), (53, 47, 55), (66, 59, 68)]
IVORY = [(122, 110, 86), (154, 142, 112), (186, 174, 142), (210, 200, 170), (228, 220, 194), (240, 234, 214)]
LEATHER = [(24, 17, 14), (36, 26, 20), (50, 36, 27), (64, 46, 34), (80, 58, 42), (96, 70, 50)]
DARK = [(20, 18, 20), (28, 26, 28), (38, 35, 38), (48, 45, 48), (58, 55, 58), (70, 66, 70)]
WOOD = [(36, 24, 16), (48, 32, 22), (60, 42, 28), (74, 52, 34), (88, 62, 42), (102, 74, 50)]
IRONC = [(56, 56, 60), (76, 76, 80), (98, 98, 102), (122, 122, 126), (146, 146, 150), (170, 170, 172)]
SKINC = [(70, 72, 68), (88, 90, 84), (106, 108, 100), (124, 126, 118), (140, 142, 134), (156, 158, 150)]

def tone(v, pal):
    return np.array(list(pal[int(np.clip(v, 0, 0.999) * len(pal))]) + [255], np.uint8)

def field(w, h, face, folds=4, top=0.72, bottom=0.22, grad=0.22, base=0.5, edge=0.1, seed=0):
    """how light each texel of a cloth face is: lit from above, folds running down it, darker at its edges"""
    rr = random.Random(seed)
    V = np.zeros((h, w))
    if face == 'top': V[:] = top
    elif face == 'bottom': V[:] = bottom
    else:
        # folds at uneven spacing, deepening towards the bottom of the cloth, each lit on one side
        cols, x = set(), rr.randrange(1, max(2, folds))
        while folds and x < w:
            cols.add(x); x += rr.randrange(max(2, folds - 1), folds + 3)
        starts = {c: rr.randrange(0, max(1, h // 3)) for c in cols}
        for y in range(h):
            for x in range(w):
                v = base + grad * (0.5 - y / max(1, h - 1))
                depth = 0.4 + 0.6 * y / max(1, h - 1)
                if x in cols and y >= starts[x]: v -= 0.17 * depth
                elif x - 1 in cols and y >= starts[x - 1]: v += 0.07 * depth
                if x == 0 or x == w - 1: v -= edge
                V[y, x] = v
    # a gentle unevenness, in blocks, never speckle
    for _ in range(max(1, w * h // 40)):
        x, y = rr.randrange(w), rr.randrange(h); d = rr.choice((-0.06, 0.05))
        V[y:y + 2, x:x + 1] += d
    return V

def paint(V, pal):
    h, w = V.shape; F = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w): F[y, x] = tone(V[y, x], pal)
    return F

def trim_row(F, y, pal=IVORY, v=0.62):
    if 0 <= y < F.shape[0]: F[y, :] = tone(v, pal)

# ---------- painters: (face, w, h) -> h x w x 4 ----------
def p_skirt(face, w, h):
    V = field(w, h, face, folds=3, seed=1, grad=0.3)
    F = paint(V, CRIMSON)
    if face not in ('top', 'bottom'):
        trim_row(F, h - 3, BLACK, 0.3); trim_row(F, h - 2, IVORY, 0.62); trim_row(F, h - 1, IVORY, 0.4)   # the hem
        if face == 'front':                                            # bone trim down either side of the opening
            for y in range(h - 3):
                F[y, w // 2 - 4] = tone(0.62, IVORY); F[y, w // 2 + 3] = tone(0.55, IVORY)
    return F

def p_torso(face, w, h):
    V = field(w, h, face, folds=5, seed=2, grad=0.2, base=0.55)
    F = paint(V, CRIMSON)
    if face == 'front':
        for y in range(h):
            F[y, 3] = tone(0.62, IVORY); F[y, w - 4] = tone(0.55, IVORY)
        e = aa.EMBLEM; F[4:4 + e.shape[0], w // 2 - e.shape[1] // 2:w // 2 - e.shape[1] // 2 + e.shape[1]] = e   # the mark on his chest
    return F

def p_capelet(face, w, h):
    V = field(w, h, face, folds=3, seed=3, grad=0.25, base=0.55, top=0.62)
    F = paint(V, BLACK)
    if face not in ('top', 'bottom'):
        trim_row(F, h - 3, IVORY, 0.6)
        for x in range(w):                                             # fringed: every other thread hangs a row lower
            F[h - 1, x] = tone(0.3, BLACK) if x % 2 == 0 else np.array([0, 0, 0, 0], np.uint8)
            F[h - 2, x] = tone(0.4, BLACK)
    if face == 'bottom': F[1:h - 1, 1:w - 1] = 0                       # open underneath (his shoulders are inside it)
    return F

def p_hood(face, w, h):
    V = field(w, h, face, folds=4, seed=4, grad=0.25, base=0.52, top=0.7)
    F = paint(V, CRIMSON)
    if face == 'front':                                                # open where his face is, the rim in shadow
        F[2:h, 1:w - 1, 3] = 0
        F[1, 1:w - 1] = tone(0.22, CRIMSON)
        for y in range(2, h): F[y, 0] = tone(0.3, CRIMSON); F[y, w - 1] = tone(0.3, CRIMSON)
    if face == 'bottom': F[:, :, 3] = 0
    return F

def p_crown(face, w, h):
    return paint(field(w, h, face, folds=4, seed=5, grad=0.2, base=0.55, top=0.74), CRIMSON)

def p_tail(face, w, h):
    F = paint(field(w, h, face, folds=3, seed=6, grad=0.35, base=0.48), CRIMSON)
    if face not in ('top', 'bottom'): trim_row(F, h - 1, IVORY, 0.55)
    return F

def p_belt(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=7, grad=0.1, base=0.5), LEATHER)
    if face == 'front':
        cx = w // 2
        F[:, cx - 2:cx + 2] = tone(0.75, IVORY); F[:, cx - 1:cx + 1] = tone(0.35, IVORY)   # a bone buckle
    return F

def p_tabard(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=8, grad=0.25, base=0.6), IVORY)
    if face == 'front':
        F[:, 0] = tone(0.2, IVORY); F[:, w - 1] = tone(0.2, IVORY)
        e = aa.EMBLEM.copy(); e[..., :3] = np.where(e[..., 3:] > 0, (np.array([110, 26, 34]) * (e[..., :3].mean(-1, keepdims=True) / 200 + 0.4)).clip(0, 255), e[..., :3]).astype(np.uint8)
        F[2:2 + e.shape[0], w // 2 - e.shape[1] // 2:w // 2 - e.shape[1] // 2 + e.shape[1]] = e
        for y in range(h - 3, h):                                       # its end cut to a point
            k = y - (h - 3)
            F[y, :k + 1] = 0; F[y, w - 1 - k:] = 0
    return F

def p_sleeve(face, w, h):
    F = paint(field(w, h, face, folds=3, seed=9, grad=0.25, base=0.52), CRIMSON)
    if face not in ('top', 'bottom'):
        for y in (h // 2, h // 2 + 1): F[y, :] = tone(0.3 if y == h // 2 else 0.6, CRIMSON)   # a crease at the elbow
    return F

def p_cuff(face, w, h):
    F = paint(field(w, h, face, folds=2, seed=10, grad=0.2, base=0.5), BLACK)
    if face not in ('top', 'bottom'): trim_row(F, h - 2, IVORY, 0.6); trim_row(F, h - 1, BLACK, 0.2)
    if face == 'bottom': F[1:h - 1, 1:w - 1] = 0
    return F

def p_hand(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=11, grad=0.2, base=0.55, edge=0.15), SKINC)
    if face in ('front', 'back', 'west', 'east') and h >= 4:
        for x in range(0, w, 2): F[h - 1, x] = tone(0.25, SKINC)       # fingers
        F[1, :] = tone(0.4, SKINC)                                      # knuckles
    return F

def p_trouser(face, w, h): return paint(field(w, h, face, folds=3, seed=12, grad=0.2, base=0.45), DARK)
def p_boot(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=13, grad=0.3, base=0.45), LEATHER)
    if face not in ('top', 'bottom'): trim_row(F, h - 1, LEATHER, 0.08)
    return F
def p_shaft(face, w, h):
    F = paint(field(w, h, face, folds=2, seed=14, grad=0.0, base=0.5), WOOD)
    if face not in ('top', 'bottom'):
        for y in range(4, h, 13): F[y:y + 2, :] = tone(0.55, IRONC); F[y, :] = tone(0.75, IRONC)   # iron bands
    return F
def p_arrow(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=16, grad=0.0, base=0.55), WOOD)
    return F
def p_fletch(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=17, grad=0.3, base=0.6), IVORY)
    if w > 1: F[:, 0] = tone(0.35, IVORY)
    return F
def p_bone(face, w, h):
    F = paint(field(w, h, face, folds=0, seed=15, grad=0.25, base=0.6), IVORY)
    return F

PAINT = {'skirt': p_skirt, 'torso': p_torso, 'capelet': p_capelet, 'hood': p_hood, 'crown': p_crown, 'tail': p_tail,
         'belt': p_belt, 'tabard': p_tabard, 'sleeve': p_sleeve, 'cuff': p_cuff, 'hand': p_hand,
         'trouser': p_trouser, 'boot': p_boot, 'shaft': p_shaft, 'bone': p_bone, 'arrow': p_arrow, 'fletch': p_fletch}

# ---------- the model: his shield, body and staff as they were; his outfit new ----------
CUBES = [c[:] for c in aa.CUBES if c[0] in ('staff', 'shield', 'corpse', 'corpseHead', 'ropes')]
for c in CUBES:
    if c[3] == 'rope' and c[0] == 'shield': c[3] = 'belt'               # his grip: leather now
def cube(b, o, s, paint, inflate=0.0): CUBES.append([b, [float(v) for v in o], [float(v) for v in s], paint, inflate, None])
cube('rightLeg', (-7, 0, -3), (6, 24, 6), 'trouser'); cube('rightLeg', (-7.5, 0, -3.5), (7, 5, 7), 'boot')
cube('leftLeg', (1, 0, -3), (6, 24, 6), 'trouser');   cube('leftLeg', (0.5, 0, -3.5), (7, 5, 7), 'boot')
cube('body', (-8, 24, -5), (16, 22, 10), 'torso')
cube('skirt', (-8.5, 6, -5.5), (17, 20, 11), 'skirt')                     # its own bone: it swings as he walks
cube('body', (-8.6, 24, -5.6), (17.2, 2, 11.2), 'belt')
cube('body', (-4, 8, -6.2), (8, 17, 1), 'tabard')
cube('body', (-9.5, 37, -6.5), (19, 10, 13), 'capelet')
cube('head', (-5, 46, -5), (10, 12, 10), 'face')
cube('head', (-1.5, 44, -7.5), (3, 6, 3), 'skin')
cube('head', (-5, 46, -5), (10, 12, 10), 'hood', inflate=1.0)
cube('head', (-4.5, 58.5, -4), (9, 3, 9), 'crown')                         # a low crown to the hood
cube('hoodTail', (-2.5, 47, 5.5), (5, 12, 3), 'tail')                     # the hood's tail, down his back (it sways)
for side, nm, x0 in ((-1, 'rightArm', -13), (1, 'leftArm', 7)):
    cube(nm, (x0, 29, -3), (6, 17, 6), 'sleeve')                           # sleeve, shoulder to wrist
    cube(nm, (x0 - 0.5, 24, -3.5), (7, 6, 7), 'cuff')                      # a wide black cuff
    cube(nm, (x0 + 0.5, 19, -2.5), (5, 6, 5), 'hand')                      # his hand: the grip (y 23) is in it

# arrows that have hit the body on his plank, stuck in it: shown one by one as they land (MobRendererApostle)
ARROWS = [(2, 8), (6, 12), (3, 16), (5, 19), (1.5, 13), (6.5, 6), (4, 27), (2.5, 30)]
ARROW_BONES = []
ar = random.Random(41)
for i, (ax, ay) in enumerate(ARROWS):
    head_ = ay >= 24
    zf = aa.VZ - (1.0 if head_ else 0.0)                               # the face of the body (its head stands a little proud)
    px_, py_ = aa.VX - 4 + ax, aa.VY + ay
    nm = 'arrow%d' % i
    ARROW_BONES.append({'name': nm, 'parent': 'corpseHead' if head_ else 'corpse', 'pivot': [px_, py_, zf],
                        'rotation': [ar.uniform(-14, 14), ar.uniform(-18, 18), 0]})
    cube(nm, (px_ - 0.25, py_ - 0.25, zf - 7), (0.5, 0.5, 8), 'arrow')
    cube(nm, (px_ - 0.75, py_ - 0.25, zf - 7.2), (1.5, 0.5, 2), 'fletch')
    cube(nm, (px_ - 0.25, py_ - 0.75, zf - 7.2), (0.5, 1.5, 2), 'fletch')

# ---------- pack and paint ----------
TW, TH, V = 256, 256, aa.V
sheet = np.zeros((TH, TW, 4), np.uint8)
x = y = row = 0
for c in CUBES:
    b, o, s, p, inf, uv = c
    if uv is not None and p == 'body': continue                            # the villager's own sheet, at (0, V)
    w, h, d = (int(math.ceil(v)) for v in s)
    rw, rh = 2 * (w + d), d + h
    if x + rw > TW: x, y, row = 0, y + row, 0
    u, v = x, y
    rects = {'west': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h),
             'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}
    if p in PAINT:
        for face, (fx, fy, fw, fh) in rects.items():
            if fw > 0 and fh > 0: sheet[fy:fy + fh, fx:fx + fw] = PAINT[p](face, fw, fh)
    elif p == 'face':
        for face, (fx, fy, fw, fh) in rects.items():
            sheet[fy:fy + fh, fx:fx + fw] = paint(field(fw, fh, face, folds=0, seed=20, grad=0.15, base=0.55), SKINC)
        sheet[v + d:v + d + 12, u + d:u + d + 10] = aa.FACE
    elif p == 'skin':
        for face, (fx, fy, fw, fh) in rects.items():
            sheet[fy:fy + fh, fx:fx + fw] = paint(field(fw, fh, face, folds=0, seed=21, grad=0.2, base=0.5), SKINC)
    elif p in ('plank', 'rope'):
        src = aa.PLANK if p == 'plank' else aa.ROPE
        sheet[v:v + rh, u:u + rw] = np.tile(src, (rh // src.shape[0] + 2, rw // src.shape[1] + 2, 1))[:rh, :rw]
    else:
        raise SystemExit('no painter for ' + p)
    c[5] = (u, v)
    x += rw; row = max(row, rh)
assert y + row <= V, 'outfit runs into the villager skin area (%d)' % (y + row)
bones = [dict(b) for b in aa.BONES]
bones.insert(4, {'name': 'skirt', 'parent': 'body', 'pivot': [0, 25, 0]})
bones.insert(6, {'name': 'hoodTail', 'parent': 'head', 'pivot': [0, 58, 6]})
bones += ARROW_BONES
for bn in bones:
    cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})} for (b, o, s, p, inf, uv) in CUBES if b == bn['name']]
    bn.pop('cubes', None)
    if cs: bn['cubes'] = cs
geo = {'format_version': '1.10.0', 'geometry.btavillagers.apostle': {'texturewidth': TW, 'textureheight': TH,
       'visible_bounds_width': 4, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 2.5, 0], 'bones': bones}}
if __name__ == '__main__':
    json.dump(geo, open(os.path.join(RES, 'models/entity/apostle.geo.json'), 'w'), indent=1)
    for i in range(5):
        for s in range(4):
            sh = sheet.copy(); sh[V:V + 64, 0:64] = aa.BODIES[i][s]
            Image.fromarray(sh).save(os.path.join(RES, 'textures/entity/apostle/%d_%d.png' % (i, s)))
    print('apostle outfit: %d cubes, sheet rows used %d' % (len(CUBES), y + row))
