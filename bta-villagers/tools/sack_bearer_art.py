"""Sack Bearers: more of the cult's stitched giants, made the same way as the Bearer (tools/bearer_art.py) - its
stitched skin, leather straps, iron collar, a villager's head swollen on its shoulders and a head on a stake - but
each built to a different shape, and each with a great sack on its back where the Bearer has its saddle:

  0 the Hunchback - bent nearly double under the sack on its hump, long arms hanging to its knuckles, head thrust out
  1 the Stout     - short and enormously broad, a barrel of a body on stumpy legs, its head sunk into its shoulders
  2 the Lanky     - tall and thin, long-legged and long-armed, its small head craned forward, the sack hanging off it

The Stout and the Lanky carry a stake with a head on it, as the Bearer does; the Hunchback drags its fists, and pulls
dead villagers' heads out of its sack to throw (the one in its hand is the 'held' bone; the flying one is
MobThrownHead, drawn from thrown_head/N.png, the same four heads).
Skins: one per head (the Bearer's four) and per head on the stake or in the hand (four of those).

    python3 tools/sack_bearer_art.py
"""
import os, sys, json, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import bearer_art as ba                      # its textures (building its own sheet on the way; nothing is written)
import cultist_textures as ct
RES = ba.RES

def Rx(deg):
    a = math.radians(-deg); c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])

# ---------- the sack's cloth ----------
def sack_face(face, w, h, rng):
    F = ba.tiled(ba.WEAVE, w + 8, h + 8)[rng.randrange(8):, rng.randrange(8):][:h, :w].copy()
    if face in ('west', 'east', 'front', 'back') and h > 3:
        F[h - 1, :, :3] = (F[h - 1, :, :3] * 0.7).astype(np.uint8)
        F[0, :, :3] = np.minimum(255, F[0, :, :3].astype(int) + 14).astype(np.uint8)
    if face in ('west', 'east', 'front', 'back') and w >= 10 and h >= 8:      # a patch, sewn on
        x0, y0 = rng.randrange(1, w - 7), rng.randrange(1, h - 5)
        P = ba.tiled(ba.LEATHER, 6, 4).copy(); F[y0:y0 + 4, x0:x0 + 6] = P
        for x in range(x0, x0 + 6, 2): F[y0, x, :3] = F[y0 + 3, x, :3] = ba.THREAD
        for y in range(y0, y0 + 4, 2): F[y, x0, :3] = F[y, x0 + 5, :3] = ba.THREAD
    if face == 'top' and h >= 4:
        for y in range(1, h - 1, 2): F[y, w // 2, :3] = ba.THREAD
    return F

# ---------- the forms: bones and boxes ----------
# A box: (bone, origin, size, paint, inflate). Rest rotations go on the bones; the renderer adds the walk on top.
class Form:
    def __init__(self, name, lean, arm_r, arm_l, head_turn, stake=True):
        self.name, self.lean, self.arm_r, self.arm_l, self.head_turn, self.has_stake = name, lean, arm_r, arm_l, head_turn, stake
        self.cubes, self.bones = [], []
    def cube(self, b, o, s, paint, inflate=0.0): self.cubes.append((b, [float(v) for v in o], [float(v) for v in s], paint, inflate))
    def bone(self, name, parent, pivot, rot=None):
        d = {'name': name, 'pivot': [float(v) for v in pivot]}
        if parent: d['parent'] = parent
        if rot: d['rotation'] = [float(v) for v in rot]
        self.bones.append(d)
    def world(self, name, P):
        """a point in this bone's model space, where the rest pose puts it"""
        b = {x['name']: x for x in self.bones}[name]; piv = np.array(b['pivot'])
        M = Rx(b.get('rotation', [0])[0]); Q = (np.asarray(P, float) - piv) @ M.T + piv
        return self.world(b['parent'], Q) if b.get('parent') else Q

def biped(F, leg_h, leg_w, leg_x, hips, torso, torso_pivot, head_pivot, head_box, head_inflate, shoulder, arm, fist, sack, knot, bands):
    """the parts every one of them has, at its own sizes"""
    F.shoulder, F.arm, F.fist = shoulder, arm, fist
    F.bone('waist', None, [0, leg_h, 0])
    for side, nm in ((-1, 'rightLeg'), (1, 'leftLeg')):
        F.bone(nm, 'waist', [side * leg_x, leg_h, 0])
        x0 = side * leg_x - leg_w / 2
        F.cube(nm, (x0, 0, -leg_w / 2), (leg_w, leg_h, leg_w), 'skin')
        F.cube(nm, (x0 - 1, 0, -leg_w / 2 - 2), (leg_w + 2, 4, leg_w + 3), 'leather')        # foot wrappings
    F.bone('hips', 'waist', [0, hips[0][1] + hips[1][1] / 2, 0])
    F.cube('hips', *hips, 'skin')
    F.cube('hips', (hips[0][0] - 0.5, hips[0][1] + hips[1][1] / 2 - 1.5, hips[0][2] - 0.5), (hips[1][0] + 1, 3, hips[1][2] + 1), 'leather')
    F.bone('torso', 'waist', torso_pivot, [F.lean, 0, 0])
    (tx, ty, tz), (tw, th, td) = torso
    F.cube('torso', torso[0], torso[1], 'skin')
    for by in bands:                                                    # leather bands round its chest
        F.cube('torso', (tx - 0.5, by, tz - 0.5), (tw + 1, 2.5, td + 1), 'leather')
    F.cube('torso', (-6, ty + th - 6, tz - 3.5), (12, 4, 7), 'iron')     # the collar, at its throat
    F.bone('head', 'torso', head_pivot, [F.head_turn, 0, 0])
    F.cube('head', head_box, (8, 10, 8), 'face', inflate=head_inflate)
    hx, hy, hz = head_box
    F.cube('head', (hx + 3, hy - 2.4, hz - 3.75), (2, 4, 2), 'facenose', inflate=0.35 * head_inflate / 1.35 + 0.1)
    # the sack, on its back (the torso's +z side), roped on: a band round the sack under each chest band
    (sx, sy, sz), (sw, sh, sd) = sack
    F.bone('sack', 'torso', [0, sy, sz])
    F.cube('sack', sack[0], sack[1], 'sack')
    F.cube('sack', knot[0], knot[1], 'sack')
    for by in bands:
        if sy < by + 1 and by + 1.5 < sy + sh:
            F.cube('sack', (sx - 0.5, by, sz - 1), (sw + 1, 2.5, sd + 1.5), 'leather')
    for side, nm, rest in ((-1, 'rightArm', F.arm_r), (1, 'leftArm', F.arm_l)):
        F.bone(nm, 'torso', [side * shoulder[0], shoulder[1], 0], [rest, 0, 0])
        aw, al = arm
        F.cube(nm, (side * shoulder[0] - aw / 2, shoulder[1] + 2 - al, -aw / 2), (aw, al, aw), 'skin')
        fw, fh = fist
        F.cube(nm, (side * shoulder[0] - fw / 2, shoulder[1] + 2 - al - fh + 2, -fw / 2), (fw, fh, fw), 'skin')

def stake(F, hi):
    """its stake, held upright in the right fist, a head run onto the top of it"""
    shoulder, (aw, al), (fw, fh) = F.shoulder, F.arm, F.fist
    hand = np.array([-shoulder[0], shoulder[1] + 2 - al - fh / 2 + 2, 0.0])     # the fist's middle, in the arm's space
    H = F.world('rightArm', hand); lo = H[1]                                    # how high the fist is held
    F.bone('stake', 'rightArm', hand, [-(F.lean + F.arm_r), 0, 0])              # undoing the lean and the arm: upright
    x, y, z = hand
    F.cube('stake', (x - 1.5, y - lo, z - 1.5), (3, lo + hi, 3), 'stake')
    F.cube('stake', (x - 4, y + hi - 7, z - 4), (8, 10, 8), 'trophy')
    F.cube('stake', (x - 1, y + hi - 8, z - 6), (2, 4, 2), 'trophynose')
    return H

FORMS = []
# 0 the Hunchback: bent over under its sack, arms hanging to the ground
F = Form('hunchback', lean=55, arm_r=-62, arm_l=-60, head_turn=-48, stake=False)
biped(F, leg_h=18, leg_w=8, leg_x=6.5, hips=((-12, 16, -7), (24, 11, 14)), torso=((-15, 26, -9), (30, 22, 18)),
      torso_pivot=[0, 26, 0], head_pivot=[0, 44, -9], head_box=(-4, 42, -17), head_inflate=1.35,
      shoulder=(18, 44), arm=(8, 30), fist=(10, 8), sack=((-12, 28, 9), (24, 19, 13)), knot=((-3, 46, 12), (6, 5, 6)),
      bands=(33, 41))
FORMS.append(F)
# 1 the Stout: broad as a barrel, stumpy legs, short thick arms, the stake held out before it
F = Form('stout', lean=14, arm_r=-44, arm_l=-10, head_turn=-14)
biped(F, leg_h=14, leg_w=10, leg_x=8, hips=((-15, 12, -8), (30, 12, 16)), torso=((-18, 22, -11), (36, 24, 22)),
      torso_pivot=[0, 22, 0], head_pivot=[0, 44, -8], head_box=(-4, 45, -13), head_inflate=1.35,
      shoulder=(22, 42), arm=(10, 24), fist=(12, 8), sack=((-14, 26, 11), (28, 19, 11)), knot=((-3, 44, 14), (6, 5, 6)),
      bands=(30, 39))
F.cube('torso', (-14, 24, -14), (28, 16, 3), 'skin')                       # its belly, swelling out in front
FORMS.append(F)
# 2 the Lanky: tall and thin, long legs, long arms, the stake held well out
F = Form('lanky', lean=26, arm_r=-44, arm_l=-22, head_turn=-22)
biped(F, leg_h=34, leg_w=5, leg_x=4, hips=((-7, 32, -4), (14, 9, 8)), torso=((-9, 40, -5), (18, 26, 10)),
      torso_pivot=[0, 40, 0], head_pivot=[0, 64, -4], head_box=(-4, 65, -9), head_inflate=0.4,
      shoulder=(11.5, 64), arm=(5, 38), fist=(7, 6), sack=((-8, 44, 5), (16, 20, 9)), knot=((-3, 63, 7), (6, 5, 6)),
      bands=(48, 57))
FORMS.append(F)
# the Hunchback's throwing hand: a head pulled out of the sack, gripped by the hair (shown only while it throws)
F = FORMS[0]
F.bone('held', 'rightArm', [-18, 13, 0])
F.cube('held', (-22, 1, -4), (8, 10, 8), 'trophy')
F.cube('held', (-19, 0, -6), (2, 4, 2), 'trophynose')
for F in FORMS:
    if F.has_stake:
        F.hand = stake(F, hi=30 if F.name == 'stout' else 34)

# ---------- pack and paint ----------
TW, TH = 256, 256
def sheet_for(F):
    S = np.zeros((TH, TW, 4), np.uint8); uvs = []; x = y = row = 0; spots = {}
    rng = random.Random(5)
    for b, o, s, paint, inf in F.cubes:
        w, h, d = (int(math.ceil(v)) for v in s)
        rw, rh = 2 * (w + d), d + h
        if paint in ('face', 'trophy'): rw, rh = 32, 18
        if paint in ('facenose', 'trophynose'): rw, rh = 8, 6
        if x + rw > TW: x, y, row = 0, y + row, 0
        u, v = x, y
        if paint == 'skin': S[v:v + rh, u:u + rw] = ba.tiled(ba.SKIN, rw, rh)
        elif paint == 'leather': S[v:v + rh, u:u + rw] = ba.tiled(ba.LEATHER, rw, rh)
        elif paint == 'iron': S[v:v + rh, u:u + rw] = ba.tiled(ba.IRON, rw, rh)
        elif paint == 'stake':
            S[v:v + rh, u:u + rw] = ba.tiled(ba.STAKEW, rw, rh)
            r = random.Random(9)
            for yy in range(v + d, v + d + 12):                               # blood down from the tip
                for xx in range(u, u + rw):
                    if r.random() < 0.9 - 0.6 * (yy - v - d) / 12: S[yy, xx, :3] = r.choice(ba.BLOODC)
        elif paint == 'sack':
            rects = {'west': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h),
                     'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}
            for face, (fx, fy, fw, fh) in rects.items():
                if fw > 0 and fh > 0: S[fy:fy + fh, fx:fx + fw] = sack_face(face, fw, fh, rng)
        else: spots[paint] = (u, v)
        uvs.append((u, v))
        x += rw; row = max(row, rh)
    assert y + row <= TH, 'sheet too small'
    return S, uvs, spots

def geo(F, uvs):
    bones = [dict(b) for b in F.bones]
    for bn in bones:
        cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})}
              for (b, o, s, p, inf), uv in zip(F.cubes, uvs) if b == bn['name']]
        if cs: bn['cubes'] = cs
    return {'format_version': '1.10.0', 'geometry.btavillagers.sack_bearer_' + F.name: {'texturewidth': TW, 'textureheight': TH,
            'visible_bounds_width': 5, 'visible_bounds_height': 7, 'visible_bounds_offset': [0, 3, 0], 'bones': bones}}

TROPHIES = ba.TROPHIES[:4]
if __name__ == '__main__':
    out = os.path.join(RES, 'textures/entity/sack_bearer'); os.makedirs(out, exist_ok=True)
    for f in os.listdir(out): os.remove(os.path.join(out, f))
    for fi, F in enumerate(FORMS):
        S, uvs, spots = sheet_for(F)
        json.dump(geo(F, uvs), open(os.path.join(RES, 'models/entity/sack_bearer_%s.geo.json' % F.name), 'w'), indent=1)
        for hi_, Hd in enumerate(ba.HEADS):
            for ti, Tr in enumerate(TROPHIES):
                sh = S.copy()
                (fu, fv), (nu, nv) = spots['face'], spots['facenose']
                sh[fv:fv + 18, fu:fu + 32] = Hd[0:18, 0:32]; sh[nv:nv + 6, nu:nu + 8] = Hd[0:6, 24:32]
                if Tr is not None:
                    (tu, tv), (su, sv) = spots['trophy'], spots['trophynose']
                    sh[tv:tv + 18, tu:tu + 32] = Tr[0:18, 0:32]; sh[sv:sv + 6, su:su + 8] = Tr[0:6, 24:32]
                Image.fromarray(sh).save(os.path.join(out, '%d_%d_%d.png' % (fi, hi_, ti)))
        print(F.name, 'hand', None if not F.has_stake else F.hand.round(2))
    Image.fromarray(ct.egg((172, 120, 108), (150, 128, 90), 13)).save(os.path.join(RES, 'textures/item/egg_sack_bearer.png'))
    # the thrown heads: a villager's head and nose on a villager's sheet layout, nothing else
    hd = os.path.join(RES, 'textures/entity/thrown_head'); os.makedirs(hd, exist_ok=True)
    for i, Tr in enumerate(TROPHIES):
        T = np.zeros((32, 64, 4), np.uint8); T[0:18, 0:32] = Tr[0:18, 0:32]; T[0:6, 24:32] = Tr[0:6, 24:32]
        Image.fromarray(T).save(os.path.join(hd, '%d.png' % i))
    geo_h = {'format_version': '1.10.0', 'geometry.btavillagers.thrown_head': {'texturewidth': 64, 'textureheight': 32,
             'visible_bounds_width': 1, 'visible_bounds_height': 1, 'visible_bounds_offset': [0, 0.3, 0],
             'bones': [{'name': 'head', 'pivot': [0, 5, 0], 'cubes': [
                 {'origin': [-4, 0, -4], 'size': [8, 10, 8], 'uv': [0, 0]},
                 {'origin': [-1, -1, -6], 'size': [2, 4, 2], 'uv': [24, 0]}]}]}}
    json.dump(geo_h, open(os.path.join(RES, 'models/entity/thrown_head.geo.json'), 'w'), indent=1)
