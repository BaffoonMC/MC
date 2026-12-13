"""The Apostle: model (geo json), skins, and spawn-egg icon.

A gaunt, stooped cult elder half again an acolyte's height, in a tall peaked hood and a darker robe, a hooked
staff in his right hand - and in his left, a door-sized plank with a dead villager roped to it, held up as a
shield. The body is whoever he last took: each villager trade has its own skin, and each skin comes in four
states as the body is beaten to pieces in front of him (0 fresh, 1 bloodied, 2 torn, 3 in shreds). When it is
torn off, the plank is empty until he finds another.

Built from the mod's own textures only: the cult's robe, skin and emblem from the cultist skins, the bodies
from the villager skins and the flayed carcass, wood and rope painted here.

    python3 tools/apostle_art.py -> models/entity/apostle.geo.json, textures/entity/apostle/<trade>_<state>.png,
                                    textures/item/egg_apostle.png
"""
import os, sys, json, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import cultist_textures as ct
import bearer_art as ba
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def load(p): return np.array(Image.open(os.path.join(RES, p)).convert('RGBA'))

# ---------- the rest pose (keep in step with MobRendererApostle) ----------
ARM_R = -20.0              # right arm forward a little, the staff upright in his fist
ARM_L = -45.0              # left arm forward, holding the shield out in front of him
R_FIST = (-10.0, 23.0, 0.0)  # fists, before the arms are turned (arm pivots at shoulder height, 44)
L_FIST = (10.0, 23.0, 0.0)

# ---------- textures ----------
CULT = load('textures/entity/cultist/0.png'); FLAYER = load('textures/entity/cultist/1.png')
def tile_of(T, x0, y0, w, h, n=32):
    return np.tile(T[y0:y0 + h, x0:x0 + w], (n // h + 1, n // w + 1, 1))[:n, :n].copy()
ROBE = tile_of(CULT, 22, 27, 8, 10); ROBE[..., :3] = (ROBE[..., :3] * np.array([0.62, 0.5, 0.52])).clip(0, 255)   # darker than an acolyte's
MANTLE = tile_of(FLAYER, 22, 27, 8, 10); MANTLE[..., :3] = (MANTLE[..., :3] * 0.55).clip(0, 255)
SKIN = tile_of(CULT, 1, 9, 6, 6); SKIN[..., :3] = (SKIN[..., :3] * np.array([0.92, 0.94, 0.9])).clip(0, 255)
HOODC = tile_of(CULT, 33, 9, 6, 6); HOODC[..., :3] = (HOODC[..., :3] * np.array([0.7, 0.58, 0.6])).clip(0, 255)
TROUSER = ba.proc([(44, 40, 42), (38, 34, 36), (50, 46, 48)], seed=21)
BOOT = ba.proc([(28, 22, 20), (22, 18, 16), (34, 26, 24)], seed=22)
BONE = ba.proc([(214, 204, 178), (200, 190, 162), (226, 216, 190)], seed=23)
SHAFT = ba.proc([(70, 50, 34), (62, 44, 30), (78, 56, 38)], seed=24, rule=lambda x, y, c: (50, 34, 22) if (x + y // 2) % 4 == 0 else None)
PLANK = ba.proc([(122, 96, 64), (110, 86, 56), (132, 104, 70), (98, 76, 50)], seed=25,
                rule=lambda x, y, c: (70, 52, 34) if x % 6 == 5 else (86, 66, 44) if (y * 7 + x) % 23 == 0 else None)
ROPE = ba.proc([(156, 132, 92), (140, 116, 78), (170, 146, 104)], seed=26, rule=lambda x, y, c: (110, 90, 60) if (x + y) % 3 == 0 else None)
BLOODC = ba.BLOODC; THREAD = ba.THREAD

def face():
    """10 wide, 12 tall: a long grey cult face, eyes sunk to black pits with a red glint, the mouth sewn"""
    F = np.zeros((12, 10, 4), np.uint8); F[:] = SKIN[0:12, 0:10]
    F[3, 1:9, :3] = (F[3, 1:9, :3] * 0.7).astype(np.uint8)                 # heavy brow
    for x0 in (2, 6):
        F[4:6, x0:x0 + 2, :3] = (14, 8, 10); F[5, x0 + (1 if x0 == 2 else 0), :3] = (200, 24, 28)   # pits, a glint in each
        F[6, x0:x0 + 2, :3] = (F[6, x0:x0 + 2, :3] * 0.72).astype(np.uint8)      # hollows under them
    F[7:10, 0, :3] = (F[7:10, 0, :3] * 0.78).astype(np.uint8); F[7:10, 9, :3] = (F[7:10, 9, :3] * 0.78).astype(np.uint8)   # sunken cheeks
    for x in range(2, 8): F[9, x, :3] = (70, 44, 46)                       # lips...
    for x in (2, 4, 6): F[8, x, :3] = THREAD; F[10, x + 1, :3] = THREAD   # ...sewn shut
    F[11, 3:7, :3] = (F[11, 3:7, :3] * 0.85).astype(np.uint8)
    return F
FACE = face()
EMBLEM = CULT[53:61, 5:12].copy()                                          # the cult's mark, off an acolyte's robe

# ---------- the bodies on his shield (villager texture layout, so they fit the villager parts below) ----------
CARC = [load('textures/block/flay_carcass_r%d.png' % i) for i in (0, 1)]
def body_state(i, state):
    r = random.Random(100 * i + state)
    T = ba.corpse(ba.dead(ba.villager(i), 'glazed'))
    T[0:18, 0:32, :3] = (T[0:18, 0:32, :3] * np.array([0.92, 0.9, 0.9])).clip(0, 255)
    def splash(n, region=(0, 64, 0, 64)):
        y0, y1, x0, x1 = region
        for _ in range(n):
            y, x = r.randrange(y0, y1), r.randrange(x0, x1)
            if T[y, x, 3] > 0: T[y, x, :3] = r.choice(BLOODC)
    for x in (11, 12): ba.drip(T, x, 15, 3)                                 # from the mouth, in every state
    if state >= 1:
        splash(260)
        for x in range(8, 16):
            if r.random() < 0.6: ba.drip(T, x, 13 + r.randrange(0, 3), 2 + r.randrange(0, 4))
    if state >= 2:                                                           # torn open: the carcass under the skin and cloth
        src = CARC[0] if state == 2 else CARC[1]
        k = 0.34 if state == 2 else 0.8
        for y in range(64):
            for x in range(64):
                if T[y, x, 3] and src[y, x, 3] and (r.random() < k or (state == 3 and (y // 3 + x // 4) % 3 == 0)):
                    T[y, x] = src[y, x]
        splash(300)
    if state == 3:
        for _ in range(14):                                                  # maggots
            y, x = r.randrange(0, 64), r.randrange(0, 64)
            if T[y, x, 3]: T[y, x, :3] = (236, 230, 200)
    return T
BODIES = [[body_state(i, s) for s in range(4)] for i in range(5)]

# ---------- the model ----------
CUBES = []   # (bone, origin, size, paint, inflate, uv override)
def cube(b, o, s, paint, inflate=0.0, uv=None): CUBES.append([b, [float(v) for v in o], [float(v) for v in s], paint, inflate, uv])
# legs under the robe, the robe skirt hanging off the body over them
cube('rightLeg', (-7, 0, -3), (6, 24, 6), 'trouser'); cube('rightLeg', (-7.5, 0, -3.5), (7, 4, 7), 'boot')
cube('leftLeg', (1, 0, -3), (6, 24, 6), 'trouser');   cube('leftLeg', (0.5, 0, -3.5), (7, 4, 7), 'boot')
cube('body', (-8, 24, -5), (16, 22, 10), 'robefront')
cube('body', (-8.5, 7, -5.5), (17, 19, 11), 'skirt')
cube('body', (-9, 38, -6), (18, 8, 12), 'mantle')                           # black mantle over the shoulders
cube('body', (-1, 7, -5.8), (2, 27, 0.6), 'bone')                           # bone-white trim down the front, under the mark
cube('body', (-8.6, 24, -5.6), (17.2, 2, 11.2), 'rope')                     # rope belt
cube('head', (-5, 46, -5), (10, 12, 10), 'face')
cube('head', (-1.5, 44, -7.5), (3, 6, 3), 'skin')                           # a long nose
cube('head', (-5, 46, -5), (10, 12, 10), 'hood', inflate=1.0)                # the hood, open at the face
cube('head', (-4.5, 59, -3.5), (9, 6, 8), 'hoodc')                          # rising to a tall peak, bent back
cube('head', (-3, 64.5, -1.5), (6, 6, 6), 'hoodc')
cube('head', (-1.5, 70, 0.5), (3, 5, 3), 'hoodc')
cube('rightArm', (-13, 22, -3), (6, 24, 6), 'sleeve')
cube('leftArm', (7, 22, -3), (6, 24, 6), 'sleeve')
# the hooked staff, upright in his right fist, a bone crook at the top hooking forward
fx, fy, fz = R_FIST
cube('staff', (fx - 1, fy - 23, fz - 1), (2, 67, 2), 'shaft')
cube('staff', (fx - 1.25, fy + 43, fz - 8), (2.5, 2.5, 9), 'bone')
cube('staff', (fx - 1.25, fy + 36, fz - 8.5), (2.5, 8, 2.5), 'bone')
cube('staff', (fx - 1.5, fy + 33.5, fz - 9), (3, 3, 3), 'bone')               # the barb
# the shield: a plank wall in front of his left fist (before the arm turns), the body roped to its front
lx, ly, lz = L_FIST
BX = 4.0 - lx                                                                # the board centres on x 4, across his front
cube('shield', (lx + BX - 10, ly - 24, lz - 3), (20, 36, 2), 'plank')
cube('shield', (lx + BX - 10.5, ly - 20, lz - 3.3), (21, 2, 2.6), 'shaft')   # cross-battens
cube('shield', (lx + BX - 10.5, ly + 6, lz - 3.3), (21, 2, 2.6), 'shaft')
cube('shield', (lx - 2, ly - 2, lz - 1), (4, 4, 1), 'rope')                  # his grip
# the body: villager parts at villager scale, its back against the board, facing whoever he faces
VX, VY, VZ = lx + BX, ly - 23, lz - 9                                        # its feet, centre-front
V = 192                                                                      # the villager skin sits at (0, V) on the sheet
def vcube(b, o, s, uv, inflate=0.0): cube(b, (VX + o[0], VY + o[1], VZ + 3 + o[2]), s, 'body', inflate, (uv[0], V + uv[1]))
vcube('corpse', (-4, 0, -2), (4, 12, 4), (0, 22)); vcube('corpse', (0, 0, -2), (4, 12, 4), (0, 22))
vcube('corpse', (-4, 12, -3), (8, 12, 6), (16, 20))
vcube('corpse', (-4, 3, -3), (8, 18, 6), (0, 38), 0.25)
vcube('corpse', (-8, 14, -2), (4, 8, 4), (44, 22)); vcube('corpse', (4, 14, -2), (4, 8, 4), (44, 22))
vcube('corpseHead', (-4, 24, -4), (8, 10, 8), (0, 0))
vcube('corpseHead', (-1, 23, -6), (2, 4, 2), (24, 0))
for y in (6, 17, 21):                                                        # ropes across it, front and sides
    cube('ropes', (VX - 5, VY + y, VZ - 0.6), (10, 1.2, 0.8), 'rope')
    cube('ropes', (VX - 5, VY + y, VZ - 0.6), (0.8, 1.2, 6.6), 'rope'); cube('ropes', (VX + 4.2, VY + y, VZ - 0.6), (0.8, 1.2, 6.6), 'rope')
cube('ropes', (VX - 8.6, VY + 15, VZ + 0.6), (17.2, 1.2, 0.8), 'rope')       # through the wrists
NECK = (VX, VY + 24, VZ + 3)
BONES = [
    {'name': 'waist', 'pivot': [0, 24, 0]},
    {'name': 'rightLeg', 'parent': 'waist', 'pivot': [-4, 24, 0]},
    {'name': 'leftLeg', 'parent': 'waist', 'pivot': [4, 24, 0]},
    {'name': 'body', 'parent': 'waist', 'pivot': [0, 24, 0]},
    {'name': 'head', 'parent': 'body', 'pivot': [0, 46, 0]},
    {'name': 'rightArm', 'parent': 'body', 'pivot': [-10, 44, 0]},
    {'name': 'staff', 'parent': 'rightArm', 'pivot': list(R_FIST), 'rotation': [-ARM_R, 0, 0]},
    {'name': 'leftArm', 'parent': 'body', 'pivot': [10, 44, 0]},
    {'name': 'shield', 'parent': 'leftArm', 'pivot': list(L_FIST), 'rotation': [-ARM_L, 0, 0]},
    {'name': 'corpse', 'parent': 'shield', 'pivot': [VX, VY, VZ]},
    {'name': 'corpseHead', 'parent': 'corpse', 'pivot': list(NECK), 'rotation': [18, 0, 14]},   # lolling
    {'name': 'ropes', 'parent': 'shield', 'pivot': [VX, VY, VZ]},
]
# ---------- pack the cubes onto one sheet and paint them ----------
TW, TH = 256, 256
sheet = np.zeros((TH, TW, 4), np.uint8)
def tiled(tex, w, h):
    th, tw = tex.shape[:2]; return np.tile(tex, (h // th + 2, w // tw + 2, 1))[:h, :w]
PAINT = {'trouser': TROUSER, 'boot': BOOT, 'skirt': ROBE, 'mantle': MANTLE, 'bone': BONE, 'rope': ROPE,
         'skin': SKIN, 'hoodc': HOODC, 'sleeve': ROBE, 'shaft': SHAFT, 'plank': PLANK}
x = y = row = 0
for i, (b, o, s, paint, inf, uv) in enumerate(CUBES):
    if uv is not None: continue
    w, h, d = (int(math.ceil(v)) for v in s)
    rw, rh = 2 * (w + d), d + h
    if x + rw > TW: x, y, row = 0, y + row, 0
    u, v = x, y
    if paint in PAINT: sheet[v:v + rh, u:u + rw] = tiled(PAINT[paint], rw, rh)
    elif paint == 'robefront':
        sheet[v:v + rh, u:u + rw] = tiled(ROBE, rw, rh)
        fu, fv = u + d, v + d                                                # the front face: the cult's mark on his chest
        sheet[fv + 3:fv + 11, fu + 4:fu + 11] = EMBLEM
    elif paint == 'face':
        sheet[v:v + rh, u:u + rw] = tiled(SKIN, rw, rh)
        sheet[v + d:v + d + 12, u + d:u + d + 10] = FACE
    elif paint == 'hood':
        sheet[v:v + rh, u:u + rw] = tiled(HOODC, rw, rh)
        fu, fv = u + d, v + d
        sheet[fv + 2:fv + 12, fu + 1:fu + 9, 3] = 0                         # open where his face is
        sheet[fv + 1, fu + 1:fu + 9, :3] = (sheet[fv + 1, fu + 1:fu + 9, :3] * 0.6).astype(np.uint8)   # its shadowed rim
        sheet[v:v + d, u + d + w:u + d + 2 * w, 3] = 0                      # and underneath
    CUBES[i][5] = (u, v)
    x += rw; row = max(row, rh)
assert y + row <= V, 'apostle parts run into the villager skin area'
for bn in BONES:
    cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})} for (b, o, s, p, inf, uv) in CUBES if b == bn['name']]
    if cs: bn['cubes'] = cs
geo = {'format_version': '1.10.0', 'geometry.btavillagers.apostle': {'texturewidth': TW, 'textureheight': TH,
       'visible_bounds_width': 4, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 2.5, 0], 'bones': BONES}}
if __name__ == '__main__':
    os.makedirs(os.path.join(RES, 'textures/entity/apostle'), exist_ok=True)
    json.dump(geo, open(os.path.join(RES, 'models/entity/apostle.geo.json'), 'w'), indent=1)
    for i in range(5):
        for s in range(4):
            sh = sheet.copy(); sh[V:V + 64, 0:64] = BODIES[i][s]
            Image.fromarray(sh).save(os.path.join(RES, 'textures/entity/apostle/%d_%d.png' % (i, s)))
    Image.fromarray(ct.egg((96, 24, 30), (214, 204, 178), 13)).save(os.path.join(RES, 'textures/item/egg_apostle.png'))
    print('apostle: %d cubes, sheet rows used %d' % (len(CUBES), y + row))
