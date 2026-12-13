"""The Bearer: model (geo json), skin, and spawn-egg icon.

Built from the mod's own textures only: its body is the stitched-skin block texture, greyed like a corpse;
its face is two of the mod's villager skins sewn together; the head on its stake is a third, with the dead
eyes. Leather, iron and wood are painted here.

Scale: model pixels, 16 to a block, the same as the villagers - so a normal-sized cultist rides it and
it stands about three and a half blocks at the shoulder.

    python3 tools/bearer_art.py
"""
import os, sys, json, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import cultist_textures as ct
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def load(p): return np.array(Image.open(os.path.join(RES, p)).convert('RGBA'))

# ---------- the rest pose (also used by the Java side: keep these numbers in step with MobBearer) ----------
TORSO_LEAN = 24.0          # degrees, top forward
ARM_R = -48.0              # right arm, relative to the torso: forward, gripping the stake (set by the renderer each frame)
ARM_L = -30.0              # left arm: hanging a little forward, knuckles near the dirt
STAKE_TOP = 84.0           # the stake stands this tall, in pixels, from the ground

def Rx(deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def bone(rx, piv):           # geo convention: rotation rx about pivot = Rx(-rx)
    M = Rx(-rx); piv = np.array(piv, float)
    return lambda P: (np.asarray(P, float) - piv) @ M.T + piv
torso = bone(TORSO_LEAN, (0, 28, 0))
arm_r = lambda P: torso(bone(ARM_R, (-18, 48, 0))(P))
HAND = arm_r((-20, 17, 0))                    # where the fist ends up
SEAT = torso((0, 55, 4.5))                    # top of the saddle
STAKE_LO = HAND[1]                            # stake length below the fist (to the ground) ...
STAKE_HI = STAKE_TOP - HAND[1]                # ... and above it

# the rider: an ordinary acolyte (the cultist model, drawn at 0.9375) sitting upright with his hips on the saddle,
# both arms forward holding the reins (keep in step with MobBearer.SEAT_* and MobRendererBearerRider)
RIDER_SCALE = 0.9375
RIDER_ARM = 55.0                                          # degrees forward
RIDER_SIT = 12.0 - 2.7 / 0.9375                           # his hips 2.7px above the seat: his thighs clear its top, his robe's hem sinks into the cushion
RIDER_FEET = SEAT - np.array([0, RIDER_SIT * RIDER_SCALE, 0])   # where the rider's feet (his entity position) go
RIDER_ARM_IN = 0.0                                       # degrees, fists drawn inward (rotY: right -, left +)
def rider_hand(side):
    """his fist: the cultist arm (pivot x 5, y 22) turned forward RIDER_ARM then inward, exactly as Dragonfly does it"""
    a = math.radians(RIDER_ARM); b = math.radians(side * RIDER_ARM_IN)
    ly = -11.0; y1 = math.cos(a) * ly; z1 = math.sin(a) * ly; x1 = float(side)
    x2 = math.cos(b) * x1 + math.sin(b) * z1; z2 = -math.sin(b) * x1 + math.cos(b) * z1
    return RIDER_FEET + np.array([5 * side + x2, 22 + y1, z2]) * RIDER_SCALE
def collar(side): return torso((5 * side, 45.5, -13.2))

# ---------- textures ----------
def proc(cols, n=32, seed=0, rule=None):
    r = random.Random(seed); im = np.zeros((n, n, 4), np.uint8)
    for y in range(n):
        for x in range(n):
            c = r.choice(cols); c = (rule(x, y, c) if rule else None) or c
            im[y, x] = tuple(c) + (255,)
    return im
SKIN = load('textures/block/flesh_stitched_skin.png'); SKIN[..., :3] = (SKIN[..., :3] * np.array([0.86, 0.8, 0.78])).clip(0, 255)
LEATHER = proc([(70, 44, 28), (62, 38, 24), (78, 50, 32)], seed=2, rule=lambda x, y, c: (48, 30, 18) if y % 8 == 0 else None)
IRON = proc([(110, 112, 118), (96, 98, 104), (124, 126, 132)], seed=3)
WOOD = proc([(150, 112, 68), (138, 102, 60), (160, 122, 76)], seed=5, rule=lambda x, y, c: (98, 70, 40) if y % 4 == 3 else None)
STAKEW = proc([(116, 88, 54), (104, 78, 48), (126, 96, 60), (96, 72, 44)], seed=6, rule=lambda x, y, c: (84, 62, 38) if (x + y // 3) % 5 == 0 else None)

WHITE = (240, 240, 236); GREEN = (46, 120, 60); THREAD = (40, 22, 18)
def villager(i): return load('textures/entity/villager/%d.png' % i).copy()
def eyes(T):
    return [(y, x, 'white' if tuple(T[y, x, :3]) == WHITE else 'iris') for y in range(8, 18) for x in range(8, 16)
            if tuple(T[y, x, :3]) in (WHITE, GREEN)]
def dead(T, style):
    T = T.copy(); ey = eyes(T)
    for y, x, k in ey:
        T[y, x, :3] = {'glazed': ((200, 196, 178), (128, 138, 146)), 'blown': ((196, 150, 140), (10, 10, 12)),
                       'hollow': ((26, 12, 14), (16, 6, 8))}[style][0 if k == 'white' else 1]
    if style == 'hollow':
        for y, x, k in ey:
            if k == 'iris':
                for dy in (1, 2, 3):
                    if y + dy < 18: T[y + dy, x, :3] = (120, 14, 18) if dy < 3 else (92, 10, 14)
    return T
def corpse(T):
    T = T.copy(); T[0:18, 0:32, :3] = (T[0:18, 0:32, :3] * np.array([0.84, 0.82, 0.8])).clip(0, 255); return T
def seam(T, pts):
    for i, (x, y) in enumerate(pts):
        T[y, x, :3] = THREAD
        if i % 2 == 0 and x + 1 < 64: T[y, x + 1, :3] = (96, 58, 46)
def patchwork():
    """the Bearer's face: the left half one man, the right half another, sewn down the middle"""
    a = corpse(dead(villager(0), 'glazed')); b = corpse(dead(villager(3), 'blown'))
    a[0:18, 12:16] = b[0:18, 12:16]; a[8:18, 16:24] = b[8:18, 16:24]
    a[14:17, 9:12, :3] = (a[14:17, 9:12, :3] * np.array([1.12, 0.98, 0.9])).clip(0, 255)
    seam(a, [(12, y) for y in range(0, 18)])
    seam(a, [(9, 14), (10, 14), (11, 14), (11, 15), (11, 16), (10, 17), (9, 17)])
    return a
def scalp(T):
    """villager 2 wears a purple cap; on the stake the cap is gone and the crown is plain skin, like the back of his head"""
    T = T.copy()
    T[0:8, 8:16] = T[8:16, 24:32]
    return T
FACE = patchwork(); TROPHY = corpse(scalp(dead(villager(2), 'hollow')))

# ---------- the other heads a Bearer may be made with (one is picked for each Bearer: textures 0-3) ----------
BLOODC = [(120, 14, 18), (96, 10, 14), (140, 20, 24)]
def vline(x, y0, y1): return [(x, y) for y in range(y0, y1)]
def hline(y, x0, x1): return [(x, y) for x in range(x0, x1)]
def drip(T, x, y, n):
    for k in range(n):
        if y + k < 18: T[y + k, x, :3] = BLOODC[(k + x) % 3]
def stitched():
    """one man's face, cut and sewn back on crooked"""
    T = corpse(dead(villager(0), 'glazed'))
    seam(T, [(14, 9), (14, 10), (13, 11), (13, 12), (12, 13), (12, 14), (11, 15), (11, 16), (10, 17)])
    for x, y in hline(10, 8, 12): T[y, x, :3] = THREAD
    seam(T, vline(4, 9, 18)); seam(T, vline(20, 10, 18))
    return T
WEAVE = proc([(150, 122, 82), (136, 108, 70), (160, 132, 90), (124, 98, 62)], seed=9, rule=lambda x, y, c: (112, 88, 56) if (x + y) % 3 == 0 else None)
def nailed_sack():
    """a sack hood nailed through into the skull, one eye hole cut"""
    T = villager(2)
    for y in range(18):
        for x in range(32): T[y, x] = WEAVE[y % 32, x % 32]
    for y in range(6):
        for x in range(24, 32): T[y, x] = WEAVE[y, x - 24]
    for (x, y) in ((9, 9), (14, 9), (8, 13), (15, 13), (11, 8), (2, 10), (6, 15), (18, 10), (22, 15), (26, 10), (30, 15)):
        T[y, x, :3] = (80, 82, 90); drip(T, x, y + 1, 3)
    T[11, 13, :3] = (18, 10, 10); T[11, 14, :3] = (18, 10, 10)
    seam(T, hline(16, 9, 15))
    return T
HOOD = proc([(40, 30, 26), (34, 26, 22), (48, 36, 30)], seed=11)
def executioner():
    """a black leather hood, the eye holes laced round"""
    T = villager(1)
    for y in range(18):
        for x in range(32): T[y, x] = HOOD[y % 32, x % 32]
    for y in range(6):
        for x in range(24, 32): T[y, x] = HOOD[y, x - 24]
    for x0 in (9, 13):
        T[11:13, x0:x0 + 2, :3] = (14, 10, 10)
        T[10, x0 - 1:x0 + 3, :3] = (150, 140, 120); T[13, x0 - 1:x0 + 3, :3] = (150, 140, 120)
    return T
HEADS = [FACE, stitched(), nailed_sack(), executioner()]     # 0 patchwork of two men, 1 stitched, 2 nailed sack, 3 executioner

# ---------- what it carries on its stake (one is picked for each Bearer too) ----------
def neck(T):
    """the cut underneath, where the stake went in"""
    for x in range(16, 24):
        for y in range(0, 8): T[y, x, :3] = BLOODC[(x + y) % 3] if (x * 3 + y) % 4 else (60, 8, 10)
    for x in range(0, 32):
        if (x * 5) % 3 == 0: T[17, x, :3] = BLOODC[x % 3]
    return T
CARCASS = [load('textures/block/flay_carcass_r%d.png' % i) for i in (0, 2)]
def carcass_head(rot):
    T = villager(2)
    T[0:18, 0:32] = CARCASS[rot][0:18, 0:32]; T[0:6, 24:32] = CARCASS[rot][0:6, 24:32]
    if rot:
        for (x, y) in ((10, 11), (13, 12), (12, 15), (9, 16), (11, 9)): T[y, x, :3] = (236, 230, 200)   # maggots
    return neck(T)
def bagged():
    T = villager(2)
    for y in range(18):
        for x in range(32): T[y, x] = WEAVE[y % 32, x % 32]
    for x in range(32): T[16, x, :3] = (150, 130, 90) if x % 2 else (120, 100, 66)    # the rope round its neck
    r = random.Random(3)
    for _ in range(40): T[r.randrange(9, 18), r.randrange(0, 32), :3] = r.choice(BLOODC)   # soaking up from below
    for y in range(6):
        for x in range(24, 32): T[y, x] = WEAVE[y, x - 24]
    return T
def plain_crown(T): T[0:8, 8:16] = T[8:16, 24:32]; return T
def gouged():
    T = plain_crown(corpse(villager(3)))
    for x0 in (9, 13):
        T[11:13, x0:x0 + 2, :3] = (26, 8, 10)
        for k in range(1, 6): T[12 + k, x0 + (k % 2), :3] = BLOODC[k % 3]
    return neck(T)
def sewn_shut():
    T = plain_crown(corpse(villager(1)))
    for x0 in (9, 13):
        T[12, x0:x0 + 2, :3] = (150, 104, 82)
        T[11, x0, :3] = THREAD; T[13, x0 + 1, :3] = THREAD; T[11, x0 + 1, :3] = THREAD; T[13, x0, :3] = THREAD
    seam(T, hline(16, 9, 15))
    return neck(T)
TROPHIES = [TROPHY, carcass_head(0), bagged(), carcass_head(1), gouged()]   # 0 hollow-eyed, 1 carcass, 2 bagged, 3 rotting, 4 two heads (top)
TROPHY2 = sewn_shut()                                                         # ...and the one skewered under it

# ---------- the model ----------
CUBES = []   # (bone, origin, size, paint, inflate)
def cube(b, o, s, paint, inflate=0.0): CUBES.append((b, [float(v) for v in o], [float(v) for v in s], paint, inflate))
cube('rightLeg', (-11, 0, -4), (8, 20, 8), 'skin'); cube('rightLeg', (-12, 0, -6), (10, 4, 11), 'leather')
cube('leftLeg', (3, 0, -4), (8, 20, 8), 'skin');    cube('leftLeg', (2, 0, -6), (10, 4, 11), 'leather')
cube('hips', (-13, 18, -7), (26, 12, 14), 'skin');  cube('hips', (-13.5, 22, -7.5), (27, 3, 15), 'leather')
cube('torso', (-16, 28, -9), (32, 24, 18), 'skin')
cube('torso', (-16.5, 36, -9.5), (33, 2.5, 19), 'leather'); cube('torso', (-16.5, 46, -9.5), (33, 2.5, 19), 'leather')
cube('torso', (-4, 30, -9.5), (3, 22, 19), 'leather'); cube('torso', (1, 30, -9.5), (3, 22, 19), 'leather')
cube('torso', (-7, 42, -13), (14, 4, 8), 'iron')                                   # the collar
# the saddle stays level while the back beneath it leans: its bone undoes the torso's tilt, so these cubes are
# simply where they appear in the world, shifted by where the seat point ends up (see SADDLE_SHIFT)
SEAT_REST = np.array([0, 55, 4.5])
SADDLE_SHIFT = SEAT - SEAT_REST
def saddle(o, sz, paint):
    cube('saddle', tuple(np.array(o, float) - SADDLE_SHIFT), sz, paint)
SZ = SEAT[2]                                                   # the rider sits centred on this
SW = 8.0                                                       # the seat's half-width
SF = 5.0                                                       # how far the seat reaches in front of him: his legs leave it before they droop
saddle((-SW, SEAT[1] - 3, SZ - SF), (2 * SW, 3, SF + 6), 'wood')   # the seat
saddle((-SW + 1, SEAT[1] - 9, SZ - SF), (2 * SW - 2, 6, SF + 5), 'leather')   # a pad wedging it onto the sloped back
saddle((-8, SEAT[1], SZ + 4.4), (16, 12, 2), 'wood')            # the backrest, upright, clear of his back and head
saddle((-8.5, SEAT[1] + 7, SZ + 4.0), (17, 2, 2.8), 'leather')
saddle((-SW - 0.5, SEAT[1] - 2, SZ - SF - 0.4), (2 * SW + 1, 1.5, SF + 6.8), 'leather')   # girth strap round the seat
# head: a villager's head and nose, swollen a third larger (inflate keeps the face pixels whole)
cube('head', (-4, 42.75, -16), (8, 10, 8), 'face', inflate=1.35)
cube('head', (-1, 40.35, -19.75), (2, 4, 2), 'facenose', inflate=0.35)
cube('rightArm', (-24, 20, -4), (8, 30, 8), 'skin'); cube('rightArm', (-25, 13, -5), (10, 8, 10), 'skin')
cube('leftArm', (16, 14, -4), (8, 36, 8), 'skin');  cube('leftArm', (15, 5, -5), (10, 10, 10), 'skin')
lo, hi = STAKE_LO, STAKE_HI
cube('stake', (-21.5, 17 - lo, -1.5), (3, lo + hi, 3), 'stake')
top = 17 + hi
cube('trophy', (-24, top - 7, -4), (8, 10, 8), 'trophy')
cube('trophy', (-21, top - 8, -6), (2, 4, 2), 'trophynose')
cube('trophy2', (-24, top - 21, -4), (8, 10, 8), 'trophy2')                # a second head, run onto the stake below the first
cube('trophy2', (-21, top - 22, -6), (2, 4, 2), 'trophy2nose')
REINS = []
for side, nm in ((-1, 'reinR'), (1, 'reinL')):
    H = rider_hand(side); Cc = collar(side); Cc[0] = H[0]
    D = Cc - H; L = float(np.linalg.norm(D)); D = D / L
    phi = math.atan2(D[1], -D[2])                          # pitch that turns -z onto the rein's line
    REINS.append((nm, H, L, -math.degrees(phi)))
    cube(nm, (H[0] - 0.4, H[1] - 0.4, H[2] - L), (0.8, 0.8, L), 'iron')
BONES = [
    {'name': 'waist', 'pivot': [0, 20, 0]},
    {'name': 'rightLeg', 'parent': 'waist', 'pivot': [-7, 20, 0]},
    {'name': 'leftLeg', 'parent': 'waist', 'pivot': [7, 20, 0]},
    {'name': 'hips', 'parent': 'waist', 'pivot': [0, 24, 0]},
    {'name': 'torso', 'parent': 'waist', 'pivot': [0, 28, 0], 'rotation': [TORSO_LEAN, 0, 0]},
    {'name': 'saddle', 'parent': 'torso', 'pivot': [0, 55, 4.5], 'rotation': [-TORSO_LEAN, 0, 0]},
    {'name': 'head', 'parent': 'torso', 'pivot': [0, 44, -10]},
    {'name': 'rightArm', 'parent': 'torso', 'pivot': [-18, 48, 0]},
    {'name': 'stake', 'parent': 'rightArm', 'pivot': [-20, 17, 0], 'rotation': [-(TORSO_LEAN + ARM_R), 0, 0]},
    {'name': 'trophy', 'parent': 'stake', 'pivot': [-20, top - 3, 0], 'rotation': [10, 0, 6]},
    {'name': 'trophy2', 'parent': 'stake', 'pivot': [-20, top - 17, 0], 'rotation': [-8, 0, 10]},
    {'name': 'leftArm', 'parent': 'torso', 'pivot': [18, 48, 0]},
] + [{'name': nm, 'parent': 'waist', 'pivot': [float(H[0]), float(H[1]), float(H[2])], 'rotation': [rx, 0, 0]} for nm, H, L, rx in REINS]
# ---------- pack the cubes onto one sheet and paint them ----------
TW, TH = 256, 512
sheet = np.zeros((TH, TW, 4), np.uint8)
def tiled(tex, w, h):
    th, tw = tex.shape[:2]; return np.tile(tex, (h // th + 2, w // tw + 2, 1))[:h, :w]
x = y = row = 0
for i, (b, o, s, paint, inf) in enumerate(CUBES):
    w, h, d = (int(math.ceil(v)) for v in s)
    rw, rh = 2 * (w + d), d + h
    if paint in ('face', 'trophy', 'trophy2'): rw, rh = 32, 18
    if paint in ('facenose', 'trophynose', 'trophy2nose'): rw, rh = 8, 6
    if x + rw > TW: x, y, row = 0, y + row, 0
    u, v = x, y
    if paint == 'skin': sheet[v:v + rh, u:u + rw] = tiled(SKIN, rw, rh)
    elif paint == 'leather': sheet[v:v + rh, u:u + rw] = tiled(LEATHER, rw, rh)
    elif paint == 'iron': sheet[v:v + rh, u:u + rw] = tiled(IRON, rw, rh)
    elif paint == 'wood': sheet[v:v + rh, u:u + rw] = tiled(WOOD, rw, rh)
    elif paint == 'stake':
        sheet[v:v + rh, u:u + rw] = tiled(STAKEW, rw, rh)
        r = random.Random(9)
        for yy in range(v + d, v + d + 12):                                    # blood down from the tip
            for xx in range(u, u + rw):
                if r.random() < 0.9 - 0.6 * (yy - v - d) / 12: sheet[yy, xx, :3] = r.choice([(130, 10, 16), (104, 6, 12), (150, 20, 24)])
    elif paint == 'face': sheet[v:v + 18, u:u + 32] = FACE[0:18, 0:32]; FACE_UV = (u, v)
    elif paint == 'trophy': sheet[v:v + 18, u:u + 32] = TROPHY[0:18, 0:32]; TROPHY_UV = (u, v)
    elif paint == 'facenose': sheet[v:v + 6, u:u + 8] = FACE[0:6, 24:32]; NOSE_UV = (u, v)
    elif paint == 'trophynose': sheet[v:v + 6, u:u + 8] = TROPHY[0:6, 24:32]; TNOSE_UV = (u, v)
    elif paint == 'trophy2': sheet[v:v + 18, u:u + 32] = TROPHY2[0:18, 0:32]
    elif paint == 'trophy2nose': sheet[v:v + 6, u:u + 8] = TROPHY2[0:6, 24:32]
    CUBES[i] = (b, o, s, (u, v), inf)
    x += rw; row = max(row, rh)
assert y + row <= TH, 'sheet too small'
for bn in BONES:
    cs = [{'origin': o, 'size': s, 'uv': list(uv), **({'inflate': inf} if inf else {})} for (b, o, s, uv, inf) in CUBES if b == bn['name']]
    if cs: bn['cubes'] = cs
geo = {'format_version': '1.10.0', 'geometry.btavillagers.bearer': {'texturewidth': TW, 'textureheight': TH,
       'visible_bounds_width': 5, 'visible_bounds_height': 7, 'visible_bounds_offset': [0, 3, 0], 'bones': BONES}}
if __name__ == '__main__':
    os.makedirs(os.path.join(RES, 'textures/entity/bearer'), exist_ok=True)
    json.dump(geo, open(os.path.join(RES, 'models/entity/bearer.geo.json'), 'w'), indent=1)
    import glob
    for f in glob.glob(os.path.join(RES, 'textures/entity/bearer/*.png')): os.remove(f)
    for i, H in enumerate(HEADS):                                # the same body: each head, with each thing on its stake
        for j, Tr in enumerate(TROPHIES):
            sh = sheet.copy()
            (fu, fv), (nu, nv), (tu, tv), (su, sv) = FACE_UV, NOSE_UV, TROPHY_UV, TNOSE_UV
            sh[fv:fv + 18, fu:fu + 32] = H[0:18, 0:32]; sh[nv:nv + 6, nu:nu + 8] = H[0:6, 24:32]
            sh[tv:tv + 18, tu:tu + 32] = Tr[0:18, 0:32]; sh[sv:sv + 6, su:su + 8] = Tr[0:6, 24:32]
            Image.fromarray(sh).save(os.path.join(RES, 'textures/entity/bearer/%d_%d.png' % (i, j)))
    Image.fromarray(ct.egg((172, 120, 108), (70, 44, 28), 9)).save(os.path.join(RES, 'textures/item/egg_bearer.png'))
    print('hand at', HAND.round(2), 'seat at', SEAT.round(2), 'rider feet', RIDER_FEET.round(3), 'stake', round(lo, 2), round(hi, 2), 'reins', [(n, round(L, 2), round(r, 1)) for n, _, L, r in REINS])
