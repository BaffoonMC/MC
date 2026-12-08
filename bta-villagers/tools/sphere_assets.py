"""The Sphere: the cult's god, a smooth ball of flesh drawn by MobRendererSphere from this equirectangular map
(512 wide, 228 rows of ball; u = longitude, v = latitude; the front faces u = 0.5). Painted in the mod's own
flesh-block style: blotched muscle in a tight palette, dark creases, marbled fat - and the face of a villager
god: one great brow over two glaring eyes, the long nose (a box in the mesh, its strip below the map), and a
wide maw. Four skins animate it:

  0  the ritual: every eye swollen shut, the maw sealed
  1  awake: eyes open and glaring, the maw ajar
  2  awake: the maw gaping, crooked teeth bared
  3  awake: mid-blink, the maw ajar

Below the map: the nose's box strip, the orbiting eye-orbs' little map, and the tendrils' map.

python3 tools/sphere_assets.py
"""
import json, math, os, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers')

W, VROWS, H = 512, 228, 256

# the mod's raw-flesh palette, as the flesh block wears it
FLESH = [(96, 18, 24), (122, 26, 32), (146, 36, 41), (168, 46, 50), (188, 56, 60), (204, 70, 72)]
CREASE = (74, 12, 18)
FAT = [(214, 190, 168), (232, 214, 194)]
BROW = [(46, 22, 14), (70, 38, 20), (94, 54, 28)]
OUTLINE = (56, 12, 16)
VEIN = [(228, 96, 62), (198, 62, 46)]
BONE = [(206, 196, 178), (178, 166, 146), (148, 136, 116)]
LIDSKIN = [(178, 76, 76), (196, 96, 90), (152, 52, 54)]
SCLERA, SCLERA_SH = (238, 230, 216), (206, 196, 180)
IRIS, IRIS_D, PUPIL, GLINT = (62, 132, 70), (36, 90, 46), (14, 8, 8), (250, 248, 240)
LIP = [(110, 20, 26), (84, 14, 20), (140, 38, 42)]
MAW = [(30, 6, 10), (52, 10, 14)]
TOOTH = [(232, 222, 198), (202, 188, 160), (168, 152, 124)]

def lat_stretch(y):
    return 1.0 / max(0.10, math.sin(math.pi * min(1.0, max(0.0, y / VROWS))))

def noise_maker(seed, comps=7):
    r = random.Random(seed)
    waves = [(r.randrange(2, 7), r.uniform(0.02, 0.09), r.uniform(0, 6.28), r.uniform(0, 6.28), r.uniform(0.6, 1.0))
             for _ in range(comps)]
    def n(x, y):
        v = 0.0
        for kx, fy, p1, p2, amp in waves:
            v += amp * math.sin(2 * math.pi * kx * x / W + p1 + 2.2 * math.sin(fy * y + p2))
        return v / comps
    return n

def flesh_fill(a, r, x0=0, y0=0, w=W, h=VROWS, seed=11):
    """the flesh-block look, wrapped round the ball: blotches from layered waves, creases where they fold"""
    n1, n2 = noise_maker(seed), noise_maker(seed + 5)
    for y in range(h):
        for x in range(w):
            v = n1(x, y) * 1.7 + r.uniform(-0.28, 0.28)
            i = 1 if v < -0.55 else 2 if v < -0.1 else 3 if v < 0.35 else 4
            c = FLESH[i]
            if abs(n2(x, y)) < 0.055: c = CREASE                      # the folds
            elif abs(n2(x, y)) < 0.1: c = FLESH[max(0, i - 2)]        # their shadow
            if r.random() < 0.05: c = FLESH[min(5, i + 1)]
            a[y0 + y, x0 + x] = list(c) + [255]
    for _ in range(w // 36):                                           # marbled fat, as the flesh block has
        x, y, ang = r.randrange(w), r.randrange(10, h - 10), r.uniform(0, 6.28)
        for _ in range(r.randrange(8, 26)):
            ang += r.uniform(-0.45, 0.45)
            x += math.cos(ang) * 1.4; y += math.sin(ang) * 0.6
            yi = int(y)
            if 2 <= yi < h - 2:
                a[y0 + yi, x0 + int(x) % w, :3] = FAT[r.randrange(2)]

def eye(a, uf, vf, size, mode, r, iris=None, weep=False):
    """a villager-god eye. mode: 'shut' (swollen), 'open' (glaring, glinted), 'blink' (half-lidded).
    iris overrides the green (the wrathful ones burn red); weep streaks the flesh below it dark."""
    ir, ird = iris if iris else (IRIS, IRIS_D)
    cy = int(vf * VROWS); cx = int(uf * W)
    hpx = size // 2
    wpx = min(int(size * 0.62 * lat_stretch(cy)), W // 5)
    for y in range(-hpx - 2, hpx + 3):
        yy = cy + y
        if not (0 <= yy < VROWS): continue
        for x in range(-wpx - 2, wpx + 3):
            dx = x / wpx; dy = y / hpx
            d = dx * dx + dy * dy
            if d > 1.45: continue
            xx = (cx + x) % W
            if d > 1.0:
                if d < 1.2: a[yy, xx, :3] = OUTLINE                   # the rim that vanilla faces wear
                elif dy > 0.4: a[yy, xx, :3] = LIDSKIN[2]             # shadow under the eye
                continue
            if mode == 'shut':
                c = LIDSKIN[0] if d > 0.45 else LIDSKIN[1]
                if abs(dy) < 0.16: c = OUTLINE                        # the swollen crease
            else:
                lid = -0.15 if mode == 'blink' else -0.75             # how far the lid hangs
                if dy < lid:
                    c = LIDSKIN[1] if dy > lid - 0.3 else LIDSKIN[0]
                else:
                    c = SCLERA if dy < 0.45 else SCLERA_SH
                    if abs(dx) < 0.42:
                        c = ir if dy < 0.1 else ird
                        if abs(dx) < 0.17 and lid < dy < 0.5: c = PUPIL
            a[yy, xx, :3] = c
    if mode == 'open':                                                 # the glint that makes it alive
        gx, gy = (cx - int(wpx * 0.26)) % W, cy - hpx // 3
        a[gy, gx, :3] = GLINT; a[gy, (gx + 1) % W, :3] = GLINT
    if mode == 'blink':
        for x in range(-wpx, wpx + 1):
            yy = cy + int(-0.15 * hpx)
            if 0 <= yy < VROWS: a[yy, (cx + x) % W, :3] = OUTLINE
    if weep:                                                           # it weeps something dark
        wr = random.Random(int(uf * 997))
        for k in range(2):
            x = (cx + (-wpx // 3 if k == 0 else wpx // 4)) % W
            for y in range(cy + hpx + 2, min(VROWS - 16, cy + hpx + 2 + wr.randint(10, 22))):
                a[y, x, :3] = CREASE if y % 3 else OUTLINE
                x = (x + wr.choice((-1, 0, 0, 1))) % W

def veins(a, r):
    """lit veins crawling down from the crown and out of the great eyes - the only brightness it owns"""
    rr = random.Random(23)
    starts = [(rr.randint(0, W - 1), 17 + rr.randint(0, 6)) for _ in range(11)]
    starts += [(int(0.5 * W) + rr.randint(-100, 100), int(0.52 * VROWS)) for _ in range(4)]
    for sx, sy in starts:
        x, y = sx, sy
        heading = rr.uniform(-0.7, 0.7)
        for step in range(rr.randint(20, 44)):
            x = int(x + math.sin(heading) * 2.2) % W
            y += rr.choice((1, 1, 2))
            if y >= VROWS - 16: break
            heading += rr.uniform(-0.5, 0.5)
            a[y, x, :3] = VEIN[0] if step % 3 else VEIN[1]
            if rr.random() < 0.5: a[y, (x + 1) % W, :3] = VEIN[1]
            if rr.random() < 0.12:                                     # a branch pulls away
                bx, by, bh = x, y, heading + rr.choice((-1.1, 1.1))
                for _ in range(rr.randint(5, 12)):
                    bx = int(bx + math.sin(bh) * 2.2) % W; by += 1
                    if by >= VROWS - 16: break
                    a[by, bx, :3] = VEIN[1]

def corona(a, r):
    """nine dark petals scorched into the flesh around the crown eye - the god wears its own halo"""
    for x in range(W):
        reach = 20 + int(9 * math.sin(x * 2 * math.pi * 9 / W))
        for y in range(15, 15 + reach):
            f = (y - 15) / reach
            if f < 0.72 and (x + y) % 3 != 0:
                a[y, x, :3] = OUTLINE if f < 0.3 else CREASE

def unibrow(a, r):
    """one great brow, low over both front eyes"""
    for x in range(int(0.33 * W), int(0.67 * W)):
        mid = int(0.345 * VROWS + 3.0 * math.sin((x - 0.33 * W) * 0.045))
        th = 7 + (1 if (x // 9) % 2 else 0)
        for y in range(mid - th // 2, mid + th // 2 + 1):
            k = y - (mid - th // 2)
            c = BROW[2] if k == 0 else BROW[1] if k <= 2 or r.random() < 0.2 else BROW[0]
            a[y, x % W, :3] = c
        a[mid + th // 2 + 1, x % W, :3] = CREASE                       # its shadow on the flesh

def maw(a, mode, r):
    """the mouth: a long sealed seam, ajar, or gaping with crooked teeth"""
    cy, cx = int(0.655 * VROWS), W // 2
    wpx = 78
    gape = {'shut': 0, 'ajar': 7, 'wide': 17}[mode]
    for x in range(-wpx, wpx + 1):
        edge = math.sqrt(max(0.0, 1 - (x / wpx) ** 2))
        open_h = int(gape * edge)
        xx = (cx + x) % W
        top, bot = cy - open_h, cy + open_h
        # lips, drawn round whatever the mouth is doing
        for y, c in ((top - 3, LIP[2]), (top - 2, LIP[0]), (top - 1, LIP[1]), (bot + 1, LIP[1]), (bot + 2, LIP[0]), (bot + 3, LIP[1])):
            if edge > 0.08 and 0 <= y < VROWS: a[y, xx, :3] = c
        if open_h <= 0:
            if edge > 0.08: a[cy, xx, :3] = OUTLINE                    # the sealed seam
            continue
        for y in range(top, bot + 1):
            a[y, xx, :3] = MAW[0] if abs(y - cy) > open_h * 0.4 else MAW[1]
        tooth = (x + wpx) % 11
        tl = {0: 5, 1: 7, 2: 4}.get(tooth, 0)                          # crooked fangs from the top
        bl = {5: 4, 6: 6, 7: 3}.get(tooth, 0)
        for k in range(min(tl, 2 * open_h)):
            a[top + k, xx, :3] = TOOTH[0 if k < 2 else 1 if k < 4 else 2]
        for k in range(min(bl, 2 * open_h)):
            a[bot - k, xx, :3] = TOOTH[0 if k < 2 else 1]

def pole_eye(a, mode, r):
    for y in range(0, 15):
        for x in range(W):
            if mode == 'shut' or mode == 'blink':
                c = OUTLINE if y < 3 else LIDSKIN[1] if y < 9 else LIDSKIN[0] if y < 13 else OUTLINE
            else:
                c = PUPIL if y < 4 else IRIS if y < 7 else IRIS_D if y < 9 else SCLERA if y < 13 else OUTLINE
            a[y, x, :3] = c
    if mode == 'open':
        for x in range(0, W, 2): a[4, x, :3] = GLINT                   # the crown's ring of light

def south_knot(a, r):
    for y in range(VROWS - 14, VROWS):
        k = VROWS - y
        for x in range(W):
            if (x + k * 3) % max(2, k + 1) == 0: a[y, x, :3] = CREASE
    a[VROWS - 2:VROWS, :, 0:3] = (64, 10, 16)

def nose_strip(a, r):
    """the nose's box UV at (0, 230), 10x14x8: flesh, nostrils under the tip"""
    for yy in range(230, 252):
        for xx in range(0, 36):
            n = r.random()
            c = FLESH[2] if n < .45 else FLESH[3] if n < .85 else FLESH[1]
            a[yy, xx] = list(c) + [255]
    for xx in (11, 15):                                                # nostrils on the underside face
        a[233, 18 + xx - 10, :3] = MAW[0]; a[234, 18 + xx - 10, :3] = MAW[0]
    for xx in range(8, 18): a[230 + 8, xx, :3] = FLESH[4]              # lit bridge down the front
    for yy in range(238, 252): a[yy, 8, :3] = FLESH[4]

def orb_strip(a, mode, r):
    """the eye-orbs' little map (128x24 at (64, 230)): flesh with one staring eye"""
    sub = np.zeros((24, 128, 4), np.uint8)
    rr = random.Random(21)
    flesh_fill(sub, rr, 0, 0, 128, 24, seed=31)
    m = 'open' if mode == 'open' else ('blink' if mode == 'blink' else 'shut')
    for y in range(24):
        for x in range(128):
            dx = (x - 64) / 15.0; dy = (y - 12) / 8.0
            d = dx * dx + dy * dy
            if d > 1.45: continue
            if d > 1.0:
                if d < 1.25: sub[y, x, :3] = OUTLINE
                continue
            if m == 'shut':
                c = LIDSKIN[0] if d > 0.45 else LIDSKIN[1]
                if abs(dy) < 0.2: c = OUTLINE
            else:
                lid = -0.1 if m == 'blink' else -0.7
                if dy < lid: c = LIDSKIN[1]
                else:
                    c = SCLERA
                    if d < 0.5: c = IRIS if dy < 0.1 else IRIS_D
                    if d < 0.16: c = PUPIL
            sub[y, x, :3] = c
    if m == 'open': sub[8, 59, :3] = GLINT
    a[230:254, 64:192] = sub

def tendril_strip(a, r):
    """the tendrils' map (64x16 at (200, 230)): ringed muscle, like a gut"""
    sub = np.zeros((16, 64, 4), np.uint8)
    rr = random.Random(33)
    for y in range(16):
        for x in range(64):
            band = (y + int(2 * math.sin(x * 2 * math.pi / 64 * 2))) % 5
            c = FLESH[1] if band == 0 else FLESH[3] if band < 3 else FLESH[2]
            if rr.random() < 0.08: c = FLESH[4]
            sub[y, x] = list(c) + [255]
    for x in range(0, 64, 9): sub[(x // 9) % 3 + 6, x, :3] = FAT[0]
    a[230:246, 200:264] = sub

def ring_strip(a, r):
    """the halo rings' map at (272,230)-(336,246): knuckles of old bone strung on sinew"""
    x0, y0, x1, y1 = 272, 230, 336, 246
    OLD = [(138, 126, 104), (120, 108, 88), (100, 88, 72)]              # bone gone the colour of earth
    rr = random.Random(41)
    for x in range(x0, x1):
        k = (x - x0) % 32
        sinew = 24 <= k < 32                                            # a knot of sinew every 24px of bone
        for y in range(y0, y1):
            f = (y - y0) / 15.0
            edge = f < 0.14 or f > 0.86
            if not sinew:
                c = OLD[2] if edge else OLD[1] if rr.random() < 0.3 else OLD[0]
                if rr.random() < 0.05: c = OUTLINE                       # cracks
            else:
                c = CREASE if edge else FLESH[1] if (x + y) % 3 else FLESH[0]
            a[y, x] = (*c, 255)
        if k in (0, 23):                                                 # the joint's shadow
            for y in range(y0, y1): a[y, x] = (*OUTLINE, 255)

def veil_strip(a, r):
    """the veil's map at (344,230)-(472,254): a translucent shroud of void, pinprick stars,
    and here and there a pair of red eyes that belong to nothing"""
    rr = random.Random(5)
    x0, y0, x1, y1 = 344, 230, 472, 254
    for y in range(y0, y1):
        for x in range(x0, x1):
            px_, py_ = (x - x0) * 2 * math.pi / 128, (y - y0) * 2 * math.pi / 24
            v = math.sin(px_ * 5) + math.sin(px_ * 2 + py_) + math.sin(px_ * 9 + py_ * 2) * 0.6
            if v > 1.55: a[y, x] = (18, 6, 28, 110)
            elif v > 1.1: a[y, x] = (34, 10, 40, 55)
            else: a[y, x] = (0, 0, 0, 0)
    for _ in range(26):
        x, y = rr.randint(x0, x1 - 2), rr.randint(y0, y1 - 1)
        a[y, x] = (252, 246, 236, 255)
        if rr.random() < 0.4: a[y, x + 1] = (208, 198, 200, 170)
    for _ in range(5):
        x, y = rr.randint(x0 + 2, x1 - 4), rr.randint(y0 + 2, y1 - 3)
        a[y, x] = (235, 60, 50, 255); a[y, x + 2] = (235, 60, 50, 255)

def star_strip(a, r):
    """the falling stars' streak at (480,230)-(496,254): a white-gold head, a dying amber tail"""
    x0, y0, x1, y1 = 480, 230, 496, 254
    cxs = (x0 + x1) // 2
    for y in range(y0, y1):
        f = (y - y0) / 23.0                                             # 0 tail (top) -> 1 head (bottom)
        for x in range(x0, x1):
            d = abs(x - cxs + 0.5) / 8.0
            core = f ** 2.2 * max(0.0, 1 - d * (3.5 - 2.2 * f))
            if core <= 0.02:
                a[y, x] = (0, 0, 0, 0); continue
            al = int(255 * min(1.0, core * 1.6))
            a[y, x] = (255, int(246 - 60 * (1 - f)), int(228 - 150 * (1 - f)), al)
    for dx in range(-4, 5):                                             # the head's cross-flare
        a[y1 - 3, cxs + dx] = (255, 252, 240, max(0, 255 - abs(dx) * 52))

MODES = {0: ('shut', 'shut'), 1: ('open', 'ajar'), 2: ('open', 'wide'), 3: ('blink', 'ajar')}

def build(skin):
    eyes_m, maw_m = MODES[skin]
    r = random.Random(7)
    a = np.zeros((H, W, 4), np.uint8)
    flesh_fill(a, r)
    veins(a, r)
    corona(a, r)
    unibrow(a, r)
    # the two god-eyes under the brow, then the host of lesser eyes clustered over the whole body:
    # most green, the wrathful ones red, some weeping something dark into the flesh
    eye(a, 0.415, 0.455, 34, eyes_m, r)
    eye(a, 0.585, 0.455, 34, eyes_m, r)
    RED_I = ((198, 44, 30), (142, 26, 20))
    scatter = (
        (0.16, 0.38, 22, None, False), (0.84, 0.54, 22, None, True),  (0.28, 0.68, 18, None, False),
        (0.72, 0.30, 18, RED_I, False), (0.04, 0.50, 24, None, False), (0.55, 0.82, 16, None, False),
        (0.93, 0.72, 16, RED_I, False), (0.115, 0.44, 12, None, False), (0.21, 0.33, 10, None, False),
        (0.80, 0.47, 11, RED_I, False), (0.88, 0.60, 10, None, False), (0.335, 0.74, 10, None, True),
        (0.645, 0.76, 13, None, False), (0.07, 0.65, 14, None, True),  (0.955, 0.40, 12, None, False),
        (0.48, 0.25, 9, None, False),  (0.52, 0.86, 10, RED_I, False))
    for i, (uf, vf, size, iris, weep) in enumerate(scatter):
        m = eyes_m
        if eyes_m == 'blink' and i % 2 == 0: m = 'shut'                # mid-blink, half the host is already closed
        if eyes_m == 'open' and i % 5 == 4: m = 'blink'                # and awake, a few always droop
        eye(a, uf, vf, size, m, r, iris=iris, weep=weep)
    maw(a, maw_m, r)
    pole_eye(a, eyes_m, r)
    south_knot(a, r)
    nose_strip(a, r)
    orb_strip(a, eyes_m, r)
    tendril_strip(a, r)
    ring_strip(a, r)
    veil_strip(a, r)
    star_strip(a, r)
    return a

def model():
    return {'format_version': '1.10.0', 'geometry.btavillagers.sphere': {
        'texturewidth': W, 'textureheight': H,
        'visible_bounds_width': 6, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1.5, 0],
        'bones': [{'name': 'core', 'pivot': [0, 24, 0], 'cubes': [{'origin': [-0.5, 23.5, -0.5], 'size': [1, 1, 1], 'uv': [40, 60]}]}]}}

if __name__ == '__main__':
    out = os.path.join(ROOT, 'textures/entity/sphere')
    os.makedirs(out, exist_ok=True)
    for k in range(4):
        Image.fromarray(build(k)).save(os.path.join(out, '%d.png' % k))
    with open(os.path.join(out, 'variants.json'), 'w') as f: json.dump({'skins': 4}, f)
    with open(os.path.join(ROOT, 'models/entity/sphere.geo.json'), 'w') as f: json.dump(model(), f, indent=1)
    print('written')
