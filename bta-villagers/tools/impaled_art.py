"""Villagers impaled on stakes, for the abandoned villages: two poses, five faces each.

  back  - run up through the body from below, the stake's bloody end standing out of the upper back;
          slumped forward over it, head hanging, arms and legs limp.
  mouth - run up through the body and out of the mouth: head forced back, face to the sky.

Built from the mod's own villager model (the same bones, the same UVs; arms come free of the folded-arm block and
hang), wearing the face of the mod's villager carcass and each trade's clothes graded to match it; blood runs from
the wound and down the stake. The stake is painted here.

    python3 tools/impaled_art.py -> models/entity/impaled_back.geo.json, impaled_mouth.geo.json,
                                    textures/entity/impaled/<skin>_<pose>.png
"""
import os, json, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(HERE, 'bearer_art.py')).read()
exec(src[:src.index('# ---------- the model ----------')])       # load, villager(), dead(), corpse(), proc(), STAKEW ...
MODELS = os.path.join(RES, 'models/entity'); TEX = os.path.join(RES, 'textures/entity/impaled')
os.makedirs(TEX, exist_ok=True)

LIFT = 14.0                      # the body hangs this high on the stake: feet clear of the ground
POSES = {
    #        body z, tilt (top forward), head (x, y, z), right arm, left arm, right leg, left leg, stake z, stake top
    'back':  dict(z=0.0, tilt=10, head=(50, 6, 8), arm_r=(-4, 0, 6), arm_l=(-15, 0, -5), leg_r=(-6, 0, 3), leg_l=(-16, 0, -4), sz=1.5, top=52),
    'mouth': dict(z=0.7, tilt=0, head=(-60, 0, 0), arm_r=(-3, 0, 9), arm_l=(4, 0, -7), leg_r=(3, 0, 2), leg_l=(-4, 0, -3), sz=0.0, top=49),
}
LOW = 22.0                        # the stake's lower cube height (the upper one takes the rest)

def geo(name, p):
    Y, Z = LIFT, p['z']
    def c(o, s, uv, inflate=None):
        d = {'origin': [o[0], o[1] + Y, o[2] + Z], 'size': list(s), 'uv': list(uv)}
        if inflate: d['inflate'] = inflate
        return d
    sz, top = p['sz'], p['top']
    bones = [
        {'name': 'waist', 'pivot': [0, 12 + Y, Z], 'rotation': [p['tilt'], 0, 0]},
        {'name': 'body', 'parent': 'waist', 'pivot': [0, 24 + Y, Z],
         'cubes': [c((-4, 12, -3), (8, 12, 6), (16, 20)), c((-4, 6, -3), (8, 18, 6), (0, 38), 0.5)]},
        {'name': 'rightArm', 'parent': 'body', 'pivot': [-6, 22 + Y, Z], 'rotation': list(p['arm_r']),
         'cubes': [c((-8, 14, -2), (4, 8, 4), (44, 22))]},
        {'name': 'leftArm', 'parent': 'body', 'pivot': [6, 22 + Y, Z], 'rotation': list(p['arm_l']),
         'cubes': [c((4, 14, -2), (4, 8, 4), (44, 22))]},
        {'name': 'head', 'parent': 'waist', 'pivot': [0, 24 + Y, Z], 'rotation': list(p['head']),
         'cubes': [c((-4, 24, -4), (8, 10, 8), (0, 0)), c((-1, 23, -6), (2, 4, 2), (24, 0))]},
        {'name': 'rightLeg', 'parent': 'waist', 'pivot': [-2, 12 + Y, Z], 'rotation': [p['leg_r'][0] - p['tilt'], p['leg_r'][1], p['leg_r'][2]],
         'cubes': [c((-4, 0, -2), (4, 12, 4), (0, 22))]},
        {'name': 'leftLeg', 'parent': 'waist', 'pivot': [2, 12 + Y, Z], 'rotation': [p['leg_l'][0] - p['tilt'], p['leg_l'][1], p['leg_l'][2]],
         'cubes': [c((0, 0, -2), (4, 12, 4), (0, 22))]},
        {'name': 'stake', 'pivot': [0, 0, 0], 'cubes': [
            {'origin': [-1.5, 0, sz - 1.5], 'size': [3, LOW, 3], 'uv': [0, 64]},
            {'origin': [-1.5, LOW, sz - 1.5], 'size': [3, top - LOW, 3], 'uv': [16, 64]},
            {'origin': [-1, top, sz - 1], 'size': [2, 3, 2], 'uv': [32, 64]}]},
    ]
    d = {'format_version': '1.10.0', 'geometry.btavillagers.' + name: {
        'texturewidth': 64, 'textureheight': 112, 'visible_bounds_width': 2, 'visible_bounds_height': 4,
        'visible_bounds_offset': [0, 2, 0], 'bones': bones}}
    json.dump(d, open(os.path.join(MODELS, name + '.geo.json'), 'w'), indent=1)

BLOOD = [(120, 14, 18), (96, 10, 14), (140, 20, 24), (78, 8, 12)]
def blood(T, x0, y0, w, h, density, r, drip=0):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            if r.random() < density: T[y, x, :3] = r.choice(BLOOD); T[y, x, 3] = 255
    for _ in range(drip):                                     # runs, straight down
        x = r.randrange(x0, x0 + w); y = r.randrange(y0, y0 + h)
        for k in range(r.randint(3, 9)):
            if y + k < T.shape[0] and T[y + k, x, 3] > 0: T[y + k, x, :3] = BLOOD[k % 2]

def stake_box(T, u, v, w, h, d, r, bloody):
    """a box-UV region painted as the stake: weathered wood, blood down it"""
    W, H = 2 * (w + d), d + h
    for y in range(H):
        for x in range(W):
            T[v + y, u + x] = STAKEW[(y * 3 + x) % 32, (x * 5 + y) % 32]
    if bloody:
        for _ in range(int(W * H * bloody)):
            x = r.randrange(W); y = r.randrange(H)
            for k in range(r.randint(1, 6)):
                if y + k < H: T[v + y + k, u + x, :3] = BLOOD[(k + x) % len(BLOOD)]

# the mod's villager carcass (textures/block/flay_carcass_r*.png) is drawn on the villager's own layout: its face is
# the face a dead villager has in this mod - bald, bloodless, eyes shut to a dark lid line, a mauve mouth - so the
# impaled wear it: the carcass head and nose as they are, their own trade's clothes graded the way the carcass's are,
# and their bare skin (hands, neck) in the carcass's skin
CARCASS = [load('textures/block/flay_carcass_r%d.png' % i) for i in range(4)]
CSKIN = np.array([200, 171, 158], float)                    # the carcass's skin, at the villager skin's brightness
VSKIN = np.array([190, 140, 115], float)
def lum(c): return c[..., 0] * 0.3 + c[..., 1] * 0.59 + c[..., 2] * 0.11
def carcassify(skin, rot):
    T = villager(skin).astype(float)
    C = CARCASS[rot].astype(float)
    T[0:18, 0:32] = C[0:18, 0:32]                            # the head, all round
    T[0:6, 24:32] = C[0:6, 24:32]                            # the nose
    body = T[18:64]; rgb = body[..., :3]; op = body[..., 3] > 0
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    bare = op & (r > 140) & (r > g + 25) & (g > b + 10) & (r - b > 50) & (r - b < 110)   # a villager's skin showing
    L = (lum(rgb) / lum(VSKIN))[..., None]
    skin_px = np.clip(CSKIN * L, 0, 255)
    grey = lum(rgb)[..., None]
    cloth = np.clip((grey * 0.45 + rgb * 0.55) * np.array([0.8, 0.74, 0.76]), 0, 255)   # the carcass's drab, a little mauve
    rgb[:] = np.where(bare[..., None], skin_px, np.where(op[..., None], cloth, rgb))
    if rot:                                                   # a rotting one: the carcass's veins and spots carry on down
        for y in range(18, 64):
            for x in range(64):
                if T[y, x, 3] > 0 and tuple(C[y, x, :3].astype(int)) in VEINS and (x * 7 + y * 3) % 3 == 0:
                    T[y, x, :3] = C[y, x, :3]
    return T.astype(np.uint8)
VEINS = set()
for _y in range(64):                                          # the purple vein colours the rot textures paint with
    for _x in range(64):
        _c = tuple(int(v) for v in CARCASS[1][_y, _x, :3])
        if _c[2] > _c[1] + 10 and _c[0] > _c[1]: VEINS.add(_c)
ROT_FOR = [0, 1, 0, 1, 0]                                     # which carcass each face takes: fresh, or veined
for skin in range(5):
    for pose in POSES:
        r = random.Random(skin * 31 + len(pose))
        base = carcassify(skin, ROT_FOR[skin] if pose == 'back' else ROT_FOR[(skin + 1) % 5])
        T = np.zeros((112, 64, 4), np.uint8); T[:64] = base
        if pose == 'back':
            blood(T, 36, 26, 8, 6, 0.5, r, drip=6)              # the body's back, where it came out
            blood(T, 20, 44, 8, 8, 0.3, r, drip=5)              # down the robe's back
            blood(T, 9, 15, 6, 3, 0.25, r, drip=3)              # from the mouth, the head hanging
            blood(T, 22, 32, 8, 4, 0.15, r, drip=3)             # the front of the shirt, soaked from inside
        else:
            blood(T, 9, 14, 6, 4, 0.7, r, drip=5)               # the mouth, torn open around the stake
            blood(T, 8, 17, 8, 1, 0.6, r)                        # down the chin
            blood(T, 22, 26, 8, 4, 0.3, r, drip=4)              # the shirt front
            blood(T, 6, 44, 8, 6, 0.2, r, drip=4)               # the robe front
        stake_box(T, 0, 64, 3, int(LOW), 3, r, 0.05)
        stake_box(T, 16, 64, 3, int(POSES[pose]['top'] - LOW), 3, r, 0.22)
        stake_box(T, 32, 64, 2, 3, 2, r, 0.6)
        Image.fromarray(T).save(os.path.join(TEX, '%d_%s.png' % (skin, pose)))
        Image.fromarray(T[:64]).save(os.path.join(TEX, 'dead_%d_%s.png' % (skin, pose)))   # the same body, off the stake, on the villager's 64x64 sheet
for name, p in POSES.items(): geo('impaled_' + name, p)
print('impaled: 2 poses x 5 faces')
