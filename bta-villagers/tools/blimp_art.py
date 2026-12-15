"""The cult's blimp: model (geo json), skin, spawn-egg icon; and the bungee acolyte's rope and ground sigil.

A balloon of hides of every shade sewn edge to edge under a rope net, swept red cloth fins at the tail with a rudder
and elevators that turn, and slung under
it a dark wooden gondola - an open boat with a deck, a bench and a ship's wheel - with a pointed bow, an iron keel,
two lanterns at the front, a propeller at the stern, a trapdoor in its floor for the bungee acolyte
and the cult's banner hanging off its side. An acolyte in a leather flying cap and goggles sits at the wheel; another, the jumper, sits on a bench at the
back with a coil of rope, waiting his turn at the trapdoor (MobBungee). Front is -z.

Built from the mod's own textures: the hides from the stitched-skin block, wood and rope from the Apostle's
plank and rope, the pilot from the acolyte skin (his robe dyed brown leather, a flying cap and harness), the banner's mark off an acolyte's robe.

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
import snatcher_art as sn
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def load(p): return np.array(Image.open(os.path.join(RES, p)).convert('RGBA'))

CULT = load('textures/entity/cultist/0.png')
def tiled(tex, w, h):
    th, tw = tex.shape[:2]; return np.tile(tex, (h // th + 2, w // tw + 2, 1))[:h, :w].copy()

# the stitched-skin block, its own seams taken out: each square of the balloon gets cuts of its own
_SK = ba.SKIN[..., :3].astype(float); _ok = _SK.sum(-1) > 290
_CLEAN = _SK.copy(); _pores = _SK[_ok]; _r0 = np.random.default_rng(3)
for _y, _x in zip(*np.where(~_ok)): _CLEAN[_y, _x] = _pores[_r0.integers(len(_pores))]
_LINE, _DARK, _MID = np.array((122, 71, 56.)), np.array((44, 28, 26.)), np.array((88, 50, 40.))

def seam(T, pts, r):
    """a cut along a polyline of straight steps, in the block's colours: the cut, and a stitch across it every 3px"""
    cells = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(n + 1): cells.append((x0 + (x1 - x0) * k // max(n, 1), y0 + (y1 - y0) * k // max(n, 1), y0 == y1))
    seen = set(); cells = [c for c in cells if not ((c[0], c[1]) in seen or seen.add((c[0], c[1])))]
    for (x, y, h) in cells:
        if 0 <= x < 16 and 0 <= y < 16: T[y, x] = _LINE
    ph = r.integers(0, 3); side = 1
    for i, (x, y, h) in enumerate(cells):
        if (i + ph) % 3: continue
        side = -side
        for j, (px, py) in enumerate(((x, y - side), (x, y), (x, y + side)) if h else ((x - side, y), (x, y), (x + side, y))):
            if 0 <= px < 16 and 0 <= py < 16: T[py, px] = _MID if j == 0 else _DARK

def hide_square(r):
    """one square of hide: the block's skin turned and flipped, cut one of several ways, a shade apart either side"""
    T = np.rot90(_CLEAN, r.integers(4)).copy()
    if r.random() < 0.5: T = T[:, ::-1].copy()
    yy, xx = np.mgrid[:16, :16]
    a, b, c = r.integers(3, 13, 3); k = r.uniform(0.86, 0.95)
    def shade(m): T[m] *= k
    kind = r.choice(['block', 'line', 'corner', 'cross', 'inset', 'stairs', 'tee', 'block', 'line', 'corner', 'block'])
    if kind == 'block':                                                     # like the block: down, across, down again
        shade((yy > b) & (xx < c)); seam(T, [(a, 0), (a, b)], r); seam(T, [(0, b), (15, b)], r); seam(T, [(c, b), (c, 15)], r)
    elif kind == 'line': shade(yy > b); seam(T, [(0, b), (15, b)], r)
    elif kind == 'corner': shade((xx < a) & (yy < b)); seam(T, [(a, 0), (a, b), (0, b)], r)
    elif kind == 'cross': shade((xx < a) ^ (yy < b)); seam(T, [(a, 0), (a, 15)], r); seam(T, [(0, b), (15, b)], r)
    elif kind == 'inset':                                                   # a little patch sewn in
        x0, y0 = r.integers(2, 7, 2); w, h = r.integers(5, 9, 2); x1, y1 = min(14, x0 + w), min(14, y0 + h)
        shade((xx > x0) & (xx < x1) & (yy > y0) & (yy < y1)); seam(T, [(x0, y0), (x1, y0), (x1, y1), (x0, y1), (x0, y0)], r)
    elif kind == 'stairs':
        d = 1 if a < 8 else -1; pts = [(0, a)]; x, y = 0, a
        while x < 15 and 0 < y < 15:
            x = min(15, x + 3); pts.append((x, y)); y = max(0, min(15, y + 3 * d)); pts.append((x, y))
        shade(yy > a + xx * d); seam(T, pts, r)
    else: shade((yy > b) & (xx > a)); seam(T, [(0, b), (15, b)], r); seam(T, [(a, b), (a, 15)], r)
    return T

def patchwork(n=128, seed=21):
    """hides of different shades sewn edge to edge in squares, dark stitches along each seam with pale thread across
    them; inside each square the hide's own cuts, no two alike"""
    r = np.random.default_rng(seed); T = np.zeros((n, n, 3))
    for y in range(0, n, 16):
        for x in range(0, n, 16):
            k = r.choice([0.78, 0.9, 1.0, 1.08, 0.84]); tint = np.array([1.0, 0.96 + r.random() * 0.06, 0.94 + r.random() * 0.08])
            T[y:y + 16, x:x + 16] = hide_square(r) * k * tint
            T[y, x:x + 16] = (74, 44, 42); T[y:y + 16, x] = (74, 44, 42)
            T[y, x + 1:x + 16:3] = (176, 146, 124); T[y + 1:y + 16:3, x] = (176, 146, 124)
    return np.dstack([np.clip(T, 0, 255), np.full((n, n), 255)]).astype(np.uint8)
HIDE = patchwork()
def proc(cols, seed, rule=None, n=32): return ba.proc(cols, n=n, seed=seed, rule=rule)
CLOTH = proc([(128, 24, 30), (116, 20, 26), (140, 30, 34)], 31, lambda x, y, c: (92, 14, 20) if x % 5 == 4 else None)
HULL = proc([(70, 48, 30), (62, 42, 26), (78, 54, 34), (56, 38, 22)], 32, lambda x, y, c: (40, 26, 16) if y % 4 == 3 else None)
PLANK = aa.PLANK; ROPE = aa.ROPE
IRON = proc([(98, 100, 108), (88, 90, 98), (110, 112, 120)], 33, lambda x, y, c: (60, 62, 70) if (x % 8 == 0 and y % 8 == 0) else None)
GLOW = proc([(255, 206, 110), (250, 190, 90), (255, 224, 140)], 34)
SAIL = CLOTH.copy(); SAIL[:, ::6, :3] = (96, 16, 22); SAIL[::8, :, :3] = (150, 36, 40)     # red cloth stretched on ribs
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
# the tail: three swept fins of red cloth on a frame - a wooden spar along the front edge, an iron hinge, and behind
# it a flap with a rope hem that turns: the rudder on top with the steering, the elevators either side as it climbs
RUD_Z, RUD_Y = 50, 76
for i in range(9):                                                           # the top fin, in 3px steps
    t = i / 8.0; y = RUD_Y + 3 * i; zs = 30 + 16 * t
    cube('balloon', (-0.5, y, zs), (1, 3, RUD_Z - zs), 'sail'); cube('balloon', (-0.75, y, zs - 1.2), (1.5, 3, 1.2), 'plank')
    cube('rudder', (-0.5, y, RUD_Z), (1, 3, 10), 'sail'); cube('rudder', (-0.6, y, RUD_Z + 10), (1.2, 3, 0.8), 'rope')
cube('balloon', (-0.7, RUD_Y, RUD_Z - 0.4), (1.4, 27, 0.8), 'iron')
ELV_Z, ELV_Y = 48, 57
for sgn in (1, -1):                                                          # the side fins
    for i in range(7):
        t = i / 6.0; x0 = 19 + 3 * i if sgn > 0 else -22 - 3 * i; zs = 32 + 14 * t; b = 'elevatorR' if sgn > 0 else 'elevatorL'
        cube('balloon', (x0, ELV_Y - 0.5, zs), (3, 1, ELV_Z - zs), 'sail'); cube('balloon', (x0, ELV_Y - 0.75, zs - 1.2), (3, 1.5, 1.2), 'plank')
        cube(b, (x0, ELV_Y - 0.5, ELV_Z), (3, 1, 10), 'sail'); cube(b, (x0, ELV_Y - 0.6, ELV_Z + 10), (3, 1.2, 0.8), 'rope')
    cube('balloon', (19 if sgn > 0 else -40, ELV_Y - 0.7, ELV_Z - 0.4), (21, 1.4, 0.8), 'iron')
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
cube('gondola', (-1, 3, -25), (2, 16, 2), 'hull')                            # the helm's post, just in front of the wheel
cube('gondola', (-0.5, 17.5, -23.2), (1, 1, 0.6), 'iron')                    # its axle, through to the hub
cube('bench', (-9, 3, 11), (18, 5, 4), 'hull'); cube('bench', (-9.5, 8, 10.5), (19, 1, 5), 'plank')   # a bench at the back, for the jumper
# yours: a chest in place of the bench (hidden until you put one in): the game's own chest, a full block of it, the
# lid its top seven rows (the seam and the whole latch drawn on its front lift with it), hinged along the back. Its faces
# sit at fixed places on the sheet (CHEST_UV) laid out like any box: MobRendererBlimp paints the game's own chest
# textures (block/chest/planks: top, side, front) over them at run time, so it's the chest you have, texture
# pack and all; what's drawn here is only a stand-in, in our own pixels, if those can't be read.
CH_X, CH_Y0, CH_Y1, CH_Y2, CH_Z0, CH_Z1 = 8, 3, 12, 19, 8, 24
CHEST_UV = {'body': (0, 512), 'lid': (0, 544)}
cube('chest', (-CH_X, CH_Y0, CH_Z0), (2 * CH_X, CH_Y1 - CH_Y0, CH_Z1 - CH_Z0), 'chestuv', uv=CHEST_UV['body'])
cube('chestLid', (-CH_X, CH_Y1, CH_Z0), (2 * CH_X, CH_Y2 - CH_Y1, CH_Z1 - CH_Z0), 'chestuv', uv=CHEST_UV['lid'])
cube('helm', (-5, 22.4, -22.4), (10, 1.2, 1.2), 'plank'); cube('helm', (-5, 12.4, -22.4), (10, 1.2, 1.2), 'plank')   # the wheel's rim...
cube('helm', (-5.6, 12.4, -22.4), (1.2, 11.2, 1.2), 'plank'); cube('helm', (4.4, 12.4, -22.4), (1.2, 11.2, 1.2), 'plank')
cube('helm', (-5, 17.4, -22.2), (10, 1.2, 0.8), 'hull'); cube('helm', (-0.6, 12.4, -22.2), (1.2, 11, 0.8), 'hull')   # ...its spokes
cube('helm', (-1, 17, -22.8), (2, 2, 1.6), 'iron')                         # the hub, on the axle (the wheel turns about it)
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
PU = 64                                                                      # his skin: the acolyte's, robe dyed brown leather, at (64, V)
def pcube(b, o, s, uv, inflate=0.0): cube(b, (PX + o[0], PY + o[1], PZ + o[2]), s, 'pilot', inflate, (PU + uv[0], V + uv[1]))
def gear(b, o, s, paint): cube(b, (PX + o[0], PY + o[1], PZ + o[2]), s, paint)
pcube('pilot', (-4, 12, -3), (8, 12, 6), (16, 20)); pcube('pilot', (-4, 6, -3), (8, 18, 6), (0, 38), 0.5)
pcube('pilotHead', (-4, 24, -4), (8, 10, 8), (0, 0)); pcube('pilotHead', (-1, 23, -6), (2, 4, 2), (24, 0))
pcube('pilotHead', (-4, 24, -4), (8, 10, 8), (32, 0), 0.55)
pcube('pilotRArm', (-8, 10, -2), (4, 12, 4), (44, 46)); pcube('pilotLArm', (4, 10, -2), (4, 12, 4), (44, 46))
pcube('pilotRLeg', (-4, 0, -2), (4, 12, 4), (0, 22)); pcube('pilotLLeg', (0, 0, -2), (4, 12, 4), (0, 22))
# his flying kit: a leather cap with fleece trim, ear flaps and the cult's red band, goggles pushed up,
# a harness over the robe, and gloves on the wheel
gear('pilotHead', (-4.9, 29, -4.9), (9.8, 5.9, 9.8), 'leather'); gear('pilotHead', (-5, 28.6, -5), (10, 0.9, 10), 'fleece')
gear('pilotHead', (-4.9, 24, 3.4), (9.8, 5, 0.6), 'leather')                  # the cap's back, down over the hood
for x in (-5.4, 4.8): gear('pilotHead', (x, 24.5, -3), (0.6, 5, 5), 'leather')   # ear flaps
gear('pilotHead', (-5, 30.2, -5), (10, 1, 10), 'redband')
gear('pilotHead', (-5.05, 32.2, -5.05), (10.1, 1.4, 10.1), 'strap')
for x in (-3.6, 0.6):
    gear('pilotHead', (x, 31.6, -5.9), (3, 2.6, 1), 'brass'); gear('pilotHead', (x + 0.5, 32.1, -6.05), (2, 1.6, 0.3), 'lens')
for x in (-3.2, 2.0): gear('pilot', (x, 13, -3.9), (1.2, 11.9, 7.8), 'strap')   # shoulder straps, front and back
gear('pilot', (-4.9, 17, -4.0), (9.8, 1, 8), 'strap'); gear('pilot', (-4.9, 13, -3.9), (9.8, 1.2, 7.8), 'strap')
gear('pilot', (-1, 16.7, -4.4), (2, 2, 0.5), 'brass')
for b, x in (('pilotRArm', -8), ('pilotLArm', 4)):
    gear(b, (x - 0.35, 9.65, -2.35), (4.7, 4.6, 4.7), 'strap'); gear(b, (x - 0.6, 14.2, -2.6), (5.2, 1.6, 5.2), 'strap')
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
for o, sz, paint in (((-4, 10, 3.6), (8, 13, 5), 'sack'), ((-3, 23, 4.6), (6, 2, 3), 'sack'), ((-3.5, 22.5, 4.1), (7, 1, 4), 'rope'), ((-4.8, 10, -4.4), (3, 3, 1), 'rope')):
    cube('jumper', (JX + o[0], JY + o[1], JZ + o[2]), sz, paint)              # the snatcher's sack on his back, a net at his belt
BONES = [
    {'name': 'root', 'pivot': [0, 0, 0]},
    {'name': 'balloon', 'parent': 'root', 'pivot': [0, 40, 0]},
    {'name': 'rudder', 'parent': 'balloon', 'pivot': [0, RUD_Y, RUD_Z]},
    {'name': 'elevatorR', 'parent': 'balloon', 'pivot': [19, ELV_Y, ELV_Z]},
    {'name': 'elevatorL', 'parent': 'balloon', 'pivot': [-19, ELV_Y, ELV_Z]},
    {'name': 'gondola', 'parent': 'balloon', 'pivot': [0, 40, 0]},   # hung from the balloon by its ropes, swinging from where they meet it
    {'name': 'propeller', 'parent': 'gondola', 'pivot': [0, 8, 40]},
    {'name': 'helm', 'parent': 'gondola', 'pivot': [0, 18, -22]},
    {'name': 'hatch', 'parent': 'gondola', 'pivot': [-5, 0, 2]},
    {'name': 'bench', 'parent': 'gondola', 'pivot': [0, 3, 13]},
    {'name': 'chest', 'parent': 'gondola', 'pivot': [0, CH_Y0, 15]},
    {'name': 'chestLid', 'parent': 'chest', 'pivot': [0, CH_Y1, CH_Z1]},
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
def _brown(t):
    t = t.copy(); r, g, b = (t[..., i].astype(int) for i in range(3))
    red = (t[..., 3] > 0) & (r > 60) & (r > g * 1.5) & (r > b * 1.5)
    l = (np.maximum(np.maximum(r, g), b) + np.minimum(np.minimum(r, g), b)) / 510.0 * 1.05
    l = np.clip(l, 0, 1); c = (1 - np.abs(2 * l - 1)) * 0.42                     # hue 27 deg, saturation 0.42, same lightness
    base = np.stack([l + c / 2, l + c / 2 - c * 0.55, l - c / 2], -1)
    t[red, :3] = np.clip(base[red] * 255, 0, 255).astype(np.uint8); return t
PILOT = _brown(CULT)
LEATHER = proc([(112, 74, 46), (102, 66, 40), (122, 82, 52)], 41, lambda x, y, c: (84, 54, 34) if y % 7 == 0 else None)
FLEECE = proc([(214, 206, 188), (200, 192, 174), (226, 218, 200)], 42)
REDBAND = proc([(140, 30, 28), (126, 24, 24), (152, 36, 32)], 43)
STRAP = proc([(66, 42, 28), (58, 36, 24), (74, 48, 32)], 44, lambda x, y, c: (46, 28, 18) if x % 6 == 0 else None)
BRASS = proc([(186, 140, 52), (170, 126, 44), (204, 158, 64)], 45)
LENS = proc([(96, 150, 140), (86, 138, 130), (110, 164, 152)], 46)
SACKT = proc([(150, 122, 84), (138, 110, 74), (160, 132, 92)], 47, lambda x, y, c: (118, 94, 62) if x % 3 == 0 or y % 3 == 0 else None)
CHESTWOOD = proc([(176, 128, 56), (166, 120, 50), (186, 138, 64), (158, 112, 46)], 48, lambda x, y, c: (136, 94, 38) if (y + (x // 7) * 2) % 6 == 5 else None)
CH_EDGE = (46, 32, 18)
def chest_faces():
    """the stand-in chest, our own pixels: golden boards in a dark frame; the sides with the lid's seam six rows
    down, the front with a latch across it, the inside dark"""
    def face():
        f = CHESTWOOD[:16, :16].copy(); f[[0, -1], :, :3] = CH_EDGE; f[:, [0, -1], :3] = CH_EDGE; return f
    top, side = face(), face(); side[5, :, :3] = CH_EDGE
    front = side.copy(); front[2:6, 7:9, :3] = (206, 208, 212); front[2, 7:9, :3] = (70, 72, 78); front[5, 7:9, :3] = (150, 152, 158)
    inside = face(); inside[1:15, 1:15, :3] = (22, 15, 9)
    return {'top': top, 'side': side, 'front': front, 'inside': inside}

def paint_chest(sheet, F):
    """the chest's faces onto its places on the sheet, as box UV lays them out: the body (16 x 9 x 16) the inside on
    top and the sides' lower nine rows; the lid (16 x 7 x 16) the top and the sides' upper seven. The same layout the
    renderer paints the game's textures into."""
    for part, (u, v) in CHEST_UV.items():
        h = 9 if part == 'body' else 7; rows = slice(7, 16) if part == 'body' else slice(0, 7)
        sheet[v:v + 16, u + 16:u + 32] = F['inside'] if part == 'body' else F['top']        # top
        sheet[v:v + 16, u + 32:u + 48] = F['top']                                          # bottom
        for k, name in enumerate(('side', 'front', 'side', 'side')):                       # east, north (the front: -z), west, south
            sheet[v + 16:v + 16 + h, u + 16 * k:u + 16 * k + 16] = F[name][rows]
PAINT = {'sack': SACKT, 'leather': LEATHER, 'fleece': FLEECE, 'redband': REDBAND, 'strap': STRAP, 'brass': BRASS, 'lens': LENS, 'sail': SAIL, 'trap': TRAP, 'hide': HIDE, 'cloth': CLOTH, 'rope': ROPE, 'hull': HULL, 'plank': PLANK, 'iron': IRON, 'glow': GLOW}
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
assert y + row <= CHEST_UV['body'][1], 'blimp parts run into the chest (%d)' % (y + row)
paint_chest(sheet, chest_faces())
sheet[V:V + 64, 0:64] = sn.skin64()                                          # the jumper, in the snatcher's burlap
sheet[V:V + 64, PU:PU + 64] = PILOT
for bn in BONES:
    cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})} for (b, o, s, p, inf, uv) in CUBES if b == bn['name']]
    if cs: bn['cubes'] = cs
geo = {'format_version': '1.10.0', 'geometry.btavillagers.blimp': {'texturewidth': TW, 'textureheight': TH,
       'visible_bounds_width': 8, 'visible_bounds_height': 7, 'visible_bounds_offset': [0, 3, 0], 'bones': BONES}}

def wool_sheet():
    """the same blimp, yours: its balloon knitted from wool in long gores (cream, a darker seam between each), its fins
    in plain canvas, no banner, for the one you hatch and fly yourself (blimp_wool.png; the cult's crew and banner aren't drawn)"""
    rng = np.random.default_rng(71); n = 64
    W = np.zeros((n, n, 4), np.uint8); W[..., 3] = 255
    base = np.array((232, 226, 212)) + rng.integers(-6, 7, (n, n, 1))
    yy, xx = np.mgrid[0:n, 0:n]
    knit = ((xx % 4 == 0) & (yy % 2 == 0)) | ((xx % 4 == 2) & (yy % 2 == 1))       # the little Vs of a knit
    base[knit] -= 18
    base[(xx % 16) == 15] = (176, 160, 136); base[((xx % 16) == 0) & (yy % 3 == 0)] = (204, 190, 166)   # the gores' seams
    W[..., :3] = np.clip(base, 0, 255)
    C = proc([(196, 184, 156), (186, 174, 146), (206, 194, 166)], 72, lambda x, y, c: (160, 146, 118) if x % 6 == 0 else None)
    out = sheet.copy()
    for (b, o, sz, paint, inf, uv) in CUBES:
        if paint not in ('hide', 'sail', 'banner'): continue
        w, h, d = (int(math.ceil(v)) for v in sz); u, v = uv; rw, rh = 2 * (w + d), d + h
        out[v:v + rh, u:u + rw] = tiled(W if paint == 'hide' else C, rw, rh)
        if paint == 'banner': out[v:v + rh, u:u + rw, 3] = 0              # no banner on yours (it'd hang through the ground)
    return out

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
    Image.fromarray(wool_sheet()).save(os.path.join(RES, 'textures/entity/blimp_wool.png'))
    Image.fromarray(ct.egg((230, 224, 208), (120, 92, 60), 18)).save(os.path.join(RES, 'textures/item/egg_blimp_wool.png'))
    mj = os.path.join(RES, 'models/entity/models.json'); m = json.load(open(mj))
    if 'blimp.geo.json' not in json.dumps(m):
        key = 'model_paths'; paths = m[key]
        sample = next(p for p in paths if 'apostle' in p)
        paths.append(sample.replace('apostle.geo.json', 'blimp.geo.json'))
        json.dump(m, open(mj, 'w'), indent=2)
    print('blimp: %d cubes, sheet rows used %d' % (len(CUBES), y + row))
