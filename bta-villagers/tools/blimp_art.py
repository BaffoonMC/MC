"""The cult's blimp: model (geo json), skin, spawn-egg icon; and the bungee acolyte's rope and ground sigil.

A balloon of hides of every shade sewn edge to edge under a rope net, red cloth fins at the tail, and slung under
it a dark wooden gondola - an open boat with a deck, a bench and a ship's wheel - with a pointed bow, an iron keel,
two lanterns at the front, a propeller at the stern, a trapdoor in its floor for the bungee acolyte
and the cult's banner hanging off its side. An acolyte sits at the wheel; another, the jumper, sits on a bench at the
back with a coil of rope, waiting his turn at the trapdoor (MobBungee). Front is -z.

Built from the mod's own textures: the hides from the stitched-skin block, wood and rope from the Apostle's
plank and rope, the pilot from the acolyte skin, the banner's mark off an acolyte's robe.

    python3 tools/blimp_art.py -> models/entity/blimp.geo.json, textures/entity/blimp.png,
                                  textures/entity/bungee.png, textures/item/egg_blimp.png
"""
import os, sys, json, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__)); sys.path.insert(0, HERE)
import cultist_textures as ct
import bearer_art as ba
import apostle_art as aa
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def load(p): return np.array(Image.open(os.path.join(RES, p)).convert('RGBA'))

CULT = load('textures/entity/cultist/0.png')
def tiled(tex, w, h):
    th, tw = tex.shape[:2]; return np.tile(tex, (h // th + 2, w // tw + 2, 1))[:h, :w].copy()

def patchwork(n=64, seed=21):
    """hides of different shades, sewn edge to edge: dark stitches along each seam, pale thread across them"""
    r = np.random.default_rng(seed); T = tiled(ba.SKIN, n, n).astype(float)
    for y in range(0, n, 16):
        for x in range(0, n, 16):
            k = r.choice([0.78, 0.9, 1.0, 1.08, 0.84]); tint = np.array([1.0, 0.96 + r.random() * 0.06, 0.94 + r.random() * 0.08])
            T[y:y + 16, x:x + 16, :3] *= k * tint
            T[y, x:x + 16, :3] = (74, 44, 42); T[y:y + 16, x, :3] = (74, 44, 42)
            T[y, x + 1:x + 16:3, :3] = (176, 146, 124); T[y + 1:y + 16:3, x, :3] = (176, 146, 124)
    return np.clip(T, 0, 255).astype(np.uint8)
HIDE = patchwork()
def proc(cols, seed, rule=None, n=32): return ba.proc(cols, n=n, seed=seed, rule=rule)
CLOTH = proc([(128, 24, 30), (116, 20, 26), (140, 30, 34)], 31, lambda x, y, c: (92, 14, 20) if x % 5 == 4 else None)
HULL = proc([(70, 48, 30), (62, 42, 26), (78, 54, 34), (56, 38, 22)], 32, lambda x, y, c: (40, 26, 16) if y % 4 == 3 else None)
PLANK = aa.PLANK; ROPE = aa.ROPE
IRON = proc([(98, 100, 108), (88, 90, 98), (110, 112, 120)], 33, lambda x, y, c: (60, 62, 70) if (x % 8 == 0 and y % 8 == 0) else None)
GLOW = proc([(255, 206, 110), (250, 190, 90), (255, 224, 140)], 34)
def trap_tex():
    T = HULL.copy()
    for y in range(T.shape[0]):
        if y % 8 in (2, 3): T[y, :, :3] = (88, 90, 98)                       # iron straps
    T[13:16, 13:19, :3] = (60, 62, 70); T[14, 14:18, :3] = (130, 132, 140)    # a ring to pull it by
    return T
TRAP = trap_tex()
EMBLEM = aa.EMBLEM

# ---------- the model ----------
CUBES = []
def cube(b, o, s, paint, inflate=0.0, uv=None): CUBES.append([b, [float(v) for v in o], [float(v) for v in s], paint, inflate, uv])
# the balloon, stacked round
cube('balloon', (-19, 40, -48), (38, 36, 48), 'hide'); cube('balloon', (-19, 40, 0), (38, 36, 48), 'hide')
cube('balloon', (-14, 76, -42), (28, 6, 84), 'hide'); cube('balloon', (-14, 34, -42), (28, 6, 84), 'hide')
cube('balloon', (-14, 45, -55), (28, 26, 7), 'hide'); cube('balloon', (-14, 45, 48), (28, 26, 7), 'hide')
cube('balloon', (-8, 51, -58), (16, 14, 3), 'hide'); cube('balloon', (-8, 51, 55), (16, 14, 3), 'hide')
cube('balloon', (-1, 74, 50), (2, 18, 18), 'cloth'); cube('balloon', (-17, 57, 52), (34, 2, 16), 'cloth')   # tail fins
for z in (-34, -10, 14, 38):                                                 # the net: hoops round it...
    cube('balloon', (-20.2, 39, z), (1.2, 38, 1.5), 'rope'); cube('balloon', (19, 39, z), (1.2, 38, 1.5), 'rope')
    cube('balloon', (-15, 82, z), (30, 1.2, 1.5), 'rope'); cube('balloon', (-15, 32.8, z), (30, 1.2, 1.5), 'rope')
for x in (-20.4, 19.2): cube('balloon', (x, 57, -48), (1.2, 1.2, 96), 'rope')  # ...and along each side
# the gondola: an open boat - a deck inside low walls with a rim along their tops, a pointed bow, a stern, an iron keel
# the bottom and the deck, with a square hole through both in the middle (x -5..5, z -3..7): the hatch
for (x0, x1, z0, z1) in ((-11, 11, -30, -3), (-11, 11, 7, 30), (-11, -5, -3, 7), (5, 11, -3, 7)):
    cube('gondola', (x0, 0, z0), (x1 - x0, 2, z1 - z0), 'hull')
for (x0, x1, z0, z1) in ((-10, 10, -30, -3), (-10, 10, 7, 30), (-10, -5, -3, 7), (5, 10, -3, 7)):
    cube('gondola', (x0, 2, z0), (x1 - x0, 1, z1 - z0), 'plank')
cube('gondola', (-6, -0.5, -4), (12, 0.5, 1), 'iron'); cube('gondola', (-6, -0.5, 7), (12, 0.5, 1), 'iron')   # an iron frame round it
cube('hatch', (-5, 0, -3), (10, 2.6, 10), 'trap')                             # the trapdoor, hinged along its left edge
cube('gondola', (-11, 2, -30), (1, 11, 60), 'hull'); cube('gondola', (10, 2, -30), (1, 11, 60), 'hull')
cube('gondola', (-10, 2, -31), (20, 11, 1), 'hull'); cube('gondola', (-10, 2, 30), (20, 11, 1), 'hull')
cube('gondola', (-12, 13, -32), (3, 1.5, 64), 'plank'); cube('gondola', (9, 13, -32), (3, 1.5, 64), 'plank')   # the rim
cube('gondola', (-9, 13, -32), (18, 1.5, 3), 'plank'); cube('gondola', (-9, 13, 29), (18, 1.5, 3), 'plank')
cube('gondola', (-8, 4, -38), (16, 8, 7), 'hull'); cube('gondola', (-5, 6, -43), (10, 6, 5), 'hull')
cube('gondola', (-9, 4, 31), (18, 8, 5), 'hull')
for (x0, x1, z0, z1) in ((-8, 8, -30, -4), (-8, 8, 8, 30), (-8, -6, -4, 8), (6, 8, -4, 8)):   # the keel, round the hatch
    cube('gondola', (x0, -2, z0), (x1 - x0, 2, z1 - z0), 'iron')
# a bench across the middle for the pilot, and the helm in front of him
cube('gondola', (-9, 3, -10), (18, 5, 4), 'hull'); cube('gondola', (-9.5, 8, -10.5), (19, 1, 5), 'plank')
cube('gondola', (-1, 3, -23), (2, 14, 2), 'hull')                            # the helm's post
cube('gondola', (-9, 3, 11), (18, 5, 4), 'hull'); cube('gondola', (-9.5, 8, 10.5), (19, 1, 5), 'plank')   # a bench at the back, for the jumper
cube('helm', (-5, 22.4, -22.4), (10, 1.2, 1.2), 'plank'); cube('helm', (-5, 12.4, -22.4), (10, 1.2, 1.2), 'plank')   # the wheel's rim...
cube('helm', (-5.6, 12.4, -22.4), (1.2, 11.2, 1.2), 'plank'); cube('helm', (4.4, 12.4, -22.4), (1.2, 11.2, 1.2), 'plank')
cube('helm', (-5, 17.4, -22.2), (10, 1.2, 0.8), 'hull'); cube('helm', (-0.6, 12.4, -22.2), (1.2, 11, 0.8), 'hull')   # ...its spokes
cube('helm', (-1, 16.4, -22.8), (2, 2, 1.6), 'iron')
for (x, z) in ((-10.5, -24), (9.5, -24), (-10.5, 23), (9.5, 23)):            # hangers up to the net
    cube('gondola', (x, 14, z), (1, 42, 1), 'rope')   # up into the balloon, so they stay in it as it swings
for x in (-8, 8):                                                            # lanterns at the bow
    cube('gondola', (x - 0.6, 12, -37), (1.2, 11, 1.2), 'iron')
    cube('gondola', (x - 2, 22, -39), (4, 5, 4), 'glow')
    cube('gondola', (x - 2.5, 27, -39.5), (5, 1.2, 5), 'iron')
cube('gondola', (11.1, -12, -7), (0.2, 24, 14), 'banner')                     # the banner, off the side
cube('propeller', (-1, 6, 36), (2, 4, 4), 'iron')
cube('propeller', (-0.6, -4, 39), (1.2, 24, 1.2), 'plank'); cube('propeller', (-12, 7.4, 39), (24, 1.2, 1.2), 'plank')
# the pilot: an acolyte sat on the bench, legs out, hands on the wheel (the acolyte skin sits at (0, V) on the sheet)
V = 960
PX, PY, PZ = 0, -3, -8                                                       # his hips on the bench, at y 9
def pcube(b, o, s, uv, inflate=0.0): cube(b, (PX + o[0], PY + o[1], PZ + o[2]), s, 'pilot', inflate, (uv[0], V + uv[1]))
pcube('pilot', (-4, 12, -3), (8, 12, 6), (16, 20)); pcube('pilot', (-4, 6, -3), (8, 18, 6), (0, 38), 0.5)
pcube('pilotHead', (-4, 24, -4), (8, 10, 8), (0, 0)); pcube('pilotHead', (-1, 23, -6), (2, 4, 2), (24, 0))
pcube('pilotHead', (-4, 24, -4), (8, 10, 8), (32, 0), 0.55)
pcube('pilotRArm', (-8, 10, -2), (4, 12, 4), (44, 46)); pcube('pilotLArm', (4, 10, -2), (4, 12, 4), (44, 46))
pcube('pilotRLeg', (-4, 0, -2), (4, 12, 4), (0, 22)); pcube('pilotLLeg', (0, 0, -2), (4, 12, 4), (0, 22))
for c in CUBES:                                                              # the balloon rides a little higher, clear of the pilot's hood
    if c[0] == 'balloon': c[1][1] += 6
# the jumper: a second acolyte, built standing on the trapdoor's back edge facing the bow; the game sits him on the
# back bench (legs out over the closed hatch) until it's his turn, then stands him up over the hatch to go
JX, JY, JZ = 0, 3, 2
def jcube(b, o, s, uv, inflate=0.0): cube(b, (JX + o[0], JY + o[1], JZ + o[2]), s, 'pilot', inflate, (uv[0], V + uv[1]))
jcube('jumper', (-4, 12, -3), (8, 12, 6), (16, 20)); jcube('jumper', (-4, 6, -3), (8, 18, 6), (0, 38), 0.5)
jcube('jumperHead', (-4, 24, -4), (8, 10, 8), (0, 0)); jcube('jumperHead', (-1, 23, -6), (2, 4, 2), (24, 0))
jcube('jumperHead', (-4, 24, -4), (8, 10, 8), (32, 0), 0.55)
jcube('jumperRArm', (-8, 10, -2), (4, 12, 4), (44, 46)); jcube('jumperLArm', (4, 10, -2), (4, 12, 4), (44, 46))
jcube('jumperRLeg', (-4, 0, -2), (4, 12, 4), (0, 22)); jcube('jumperLLeg', (0, 0, -2), (4, 12, 4), (0, 22))
cube('jumper', (JX - 3.5, JY + 13, JZ + 3.6), (7, 7, 2.4), 'rope')                # a coil of rope over his back
BONES = [
    {'name': 'root', 'pivot': [0, 0, 0]},
    {'name': 'balloon', 'parent': 'root', 'pivot': [0, 40, 0]},
    {'name': 'gondola', 'parent': 'balloon', 'pivot': [0, 40, 0]},   # hung from the balloon by its ropes, swinging from where they meet it
    {'name': 'propeller', 'parent': 'gondola', 'pivot': [0, 8, 40]},
    {'name': 'helm', 'parent': 'gondola', 'pivot': [0, 18, -22]},
    {'name': 'hatch', 'parent': 'gondola', 'pivot': [-5, 0, 2]},
    {'name': 'pilot', 'parent': 'gondola', 'pivot': [PX, PY + 12, PZ]},
    {'name': 'pilotHead', 'parent': 'pilot', 'pivot': [PX, PY + 24, PZ]},
    {'name': 'pilotRArm', 'parent': 'pilot', 'pivot': [PX - 5, PY + 22, PZ], 'rotation': [-80, 8, 0]},
    {'name': 'pilotLArm', 'parent': 'pilot', 'pivot': [PX + 5, PY + 22, PZ], 'rotation': [-80, -8, 0]},
    {'name': 'jumper', 'parent': 'gondola', 'pivot': [JX, JY, JZ]},
    {'name': 'jumperHead', 'parent': 'jumper', 'pivot': [JX, JY + 24, JZ]},
    {'name': 'jumperRArm', 'parent': 'jumper', 'pivot': [JX - 5, JY + 22, JZ]},
    {'name': 'jumperLArm', 'parent': 'jumper', 'pivot': [JX + 5, JY + 22, JZ]},
    {'name': 'jumperRLeg', 'parent': 'jumper', 'pivot': [JX - 2, JY + 12, JZ]},
    {'name': 'jumperLLeg', 'parent': 'jumper', 'pivot': [JX + 2, JY + 12, JZ]},
    {'name': 'pilotRLeg', 'parent': 'pilot', 'pivot': [PX - 2, PY + 12, PZ], 'rotation': [-88, 4, 0]},     # sat: legs out in front
    {'name': 'pilotLLeg', 'parent': 'pilot', 'pivot': [PX + 2, PY + 12, PZ], 'rotation': [-88, -4, 0]},
]
# ---------- pack and paint ----------
TW, TH = 512, 1024
sheet = np.zeros((TH, TW, 4), np.uint8)
PAINT = {'trap': TRAP, 'hide': HIDE, 'cloth': CLOTH, 'rope': ROPE, 'hull': HULL, 'plank': PLANK, 'iron': IRON, 'glow': GLOW}
x = y = row = 0
order = sorted(range(len(CUBES)), key=lambda i: -(math.ceil(CUBES[i][2][2]) + math.ceil(CUBES[i][2][1])))   # tallest first: shelves pack tight
for i in order:
    b, o, s, paint, inf, uv = CUBES[i]
    if uv is not None: continue
    w, h, d = (int(math.ceil(v)) for v in s)
    rw, rh = 2 * (w + d), d + h
    if x + rw > TW: x, y, row = 0, y + row, 0
    u, v = x, y
    if paint in PAINT:
        sheet[v:v + rh, u:u + rw] = tiled(PAINT[paint], rw, rh)
        if paint == 'glow':                                                # an iron frame round the light
            sheet[v + d:v + d + h, u:u + rw][[0, -1], :, :3] = (60, 62, 70)
            for k in range(0, rw, d or 1): sheet[v + d:v + d + h, u + k, :3] = (60, 62, 70)
    elif paint == 'banner':
        sheet[v:v + rh, u:u + rw] = tiled(CLOTH, rw, rh)
        for fu in (u, u + d + w):                                          # the mark on both broad faces
            eh, ew = EMBLEM.shape[:2]; ox, oy = fu + (d - ew) // 2, v + d + 6
            m = EMBLEM[..., 3] > 0; sheet[oy:oy + eh, ox:ox + ew][m] = EMBLEM[m]
            sheet[v + d + h - 1, fu:fu + d:3, 3] = 0                       # a ragged hem
    CUBES[i][5] = (u, v)
    x += rw; row = max(row, rh)
assert y + row <= V, 'blimp parts run into the pilot skin area (%d)' % (y + row)
sheet[V:V + 64, 0:64] = CULT
for bn in BONES:
    cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})} for (b, o, s, p, inf, uv) in CUBES if b == bn['name']]
    if cs: bn['cubes'] = cs
geo = {'format_version': '1.10.0', 'geometry.btavillagers.blimp': {'texturewidth': TW, 'textureheight': TH,
       'visible_bounds_width': 8, 'visible_bounds_height': 7, 'visible_bounds_offset': [0, 3, 0], 'bones': BONES}}

def bungee_tex():
    """the bungee's extras: its rope (a strip at the left) and the sigil it marks on the ground (48x48 at x 16)"""
    T = np.zeros((64, 64, 4), np.uint8)
    T[:, 0:4] = tiled(ROPE, 4, 64)
    n = 48; yy, xx = np.mgrid[0:n, 0:n]; dd = np.sqrt((xx - n / 2 + 0.5) ** 2 + (yy - n / 2 + 0.5) ** 2)
    S = np.zeros((n, n, 4), np.uint8)
    ring = (dd > n * 0.39) & (dd < n * 0.47); S[ring] = (176, 22, 26, 235)
    S[ring & ((xx + yy) % 5 == 0)] = (120, 12, 16, 235)
    em = np.array(Image.fromarray(EMBLEM).resize((EMBLEM.shape[1] * 3, EMBLEM.shape[0] * 3), Image.NEAREST))
    eh, ew = em.shape[:2]; m = em[..., 3] > 0
    sub = S[(n - eh) // 2:(n - eh) // 2 + eh, (n - ew) // 2:(n - ew) // 2 + ew]; sub[m] = (176, 22, 26, 235)
    for k in range(8):                                                       # tick marks round it, like a dial
        a = k * math.pi / 4; cx, cy = int(n / 2 + math.cos(a) * n * 0.36), int(n / 2 + math.sin(a) * n * 0.36)
        S[cy - 1:cy + 1, cx - 1:cx + 1] = (176, 22, 26, 235)
    T[0:48, 16:64] = S
    return T

if __name__ == '__main__':
    json.dump(geo, open(os.path.join(RES, 'models/entity/blimp.geo.json'), 'w'), indent=1)
    Image.fromarray(sheet).save(os.path.join(RES, 'textures/entity/blimp.png'))
    Image.fromarray(bungee_tex()).save(os.path.join(RES, 'textures/entity/bungee.png'))
    Image.fromarray(ct.egg((150, 104, 90), (128, 24, 30), 17)).save(os.path.join(RES, 'textures/item/egg_blimp.png'))
    mj = os.path.join(RES, 'models/entity/models.json'); m = json.load(open(mj))
    if 'blimp.geo.json' not in json.dumps(m):
        key = 'model_paths'; paths = m[key]
        sample = next(p for p in paths if 'apostle' in p)
        paths.append(sample.replace('apostle.geo.json', 'blimp.geo.json'))
        json.dump(m, open(mj, 'w'), indent=2)
    print('blimp: %d cubes, sheet rows used %d' % (len(CUBES), y + row))
