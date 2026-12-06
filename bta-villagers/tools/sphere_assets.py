"""The Sphere: the cult's god, drawn by MobRendererSphere as a smooth ball wrapped in this equirectangular
map (512 wide, 228 rows, u = longitude, v = latitude, the front at u = 0.5): raw living flesh - muscle winding
round it in bands, branching veins, streaks of fat, swollen eyes (bruised shut in skin 0; open, bloodshot and
staring in skin 1), a lipped maw under the nose that gapes toothy when it wakes, one great eye about the crown
and a knot of veins converging below. Under the map sit the box-UV strips for the nose and the small
equirectangular maps for its orbiting eye-orbs and the tendrils it trails once awake.

python3 tools/sphere_assets.py
"""
import json, math, os, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers')

W, VROWS, H = 512, 228, 256
FLESH = [(84, 12, 18), (118, 22, 26), (152, 34, 36), (184, 50, 48), (212, 74, 64), (232, 110, 92)]
VEIN = [(60, 10, 32), (104, 20, 44), (150, 38, 58)]
FAT = [(216, 190, 164), (236, 216, 190)]
LID = [(150, 44, 56), (178, 64, 70), (196, 84, 84)]
SLIT = (36, 10, 14)
SCLERA, BLOOD, IRIS, PUPIL = (228, 216, 208), (196, 64, 58), (52, 122, 64), (14, 6, 8)
TOOTH = [(230, 220, 196), (198, 184, 156)]
MAW, LIP = (24, 6, 10), [(112, 18, 26), (148, 34, 40)]

def lat_stretch(y):
    return 1.0 / max(0.08, math.sin(math.pi * min(1.0, y / VROWS)))

def flesh_fill(a, x0, y0, w, h, r, wrapx=False, seed_phase=0.0):
    """muscle: bands winding round (periodic in x where it wraps), marbled and jittered"""
    for y in range(h):
        for x in range(w):
            gx = x / w * 2 * math.pi if wrapx else x * 0.049
            v = math.sin(y * 0.33 + 4.0 * math.sin(gx * 6 + y * 0.012 + seed_phase)) \
                + 0.6 * math.sin(gx * 13 + y * 0.21) + r.uniform(-0.9, 0.9)
            i = 0 if v < -1.6 else 1 if v < -0.7 else 2 if v < 0.4 else 3 if v < 1.3 else 4
            a[y0 + y, x0 + x] = list(FLESH[i]) + [255]
    for _ in range(w * h // 110):                                 # glisten
        x, y = r.randrange(w), r.randrange(h)
        a[y0 + y, x0 + x, :3] = FLESH[5]

def veins(a, r, n, rows=VROWS):
    """branching vessels, dark with a lit edge, wrapping round the ball"""
    walks = [(r.randrange(W), r.randrange(10, rows - 10), r.uniform(0, 6.28)) for _ in range(n)]
    budget = n * 3                                                 # walks drawn in all, branches included
    while walks and budget > 0:
        budget -= 1
        x, y, ang = walks.pop()
        for step in range(r.randrange(40, 110)):
            ang += r.uniform(-0.5, 0.5)
            x += math.cos(ang); y += math.sin(ang) * 0.7
            xi, yi = int(x) % W, int(y)
            if not (2 <= yi < rows - 2): break
            a[yi, xi, :3] = VEIN[1]; a[yi + 1, xi, :3] = VEIN[0]
            if step % 5 < 2: a[yi - 1, xi, :3] = VEIN[2]
            if step % 37 == 20: walks.append((x, y, ang + r.choice((-1.1, 1.1))))
    for _ in range(n * 3):                                        # short pale streaks of fat and sinew
        x, y, ang = r.randrange(W), r.randrange(14, rows - 14), r.uniform(0, 6.28)
        for _ in range(r.randrange(6, 16)):
            x += math.cos(ang) * 1.3; y += math.sin(ang) * 0.5
            yi = int(y)
            if 2 <= yi < rows - 2: a[yi, int(x) % W, :3] = FAT[r.randrange(2)]

def eye(a, uf, vf, open_, r, size=24):
    """a swollen eye: bruised rings of lid, shut in a slit - or wide, bloodshot and staring"""
    cy = int(vf * VROWS); cx = int(uf * W)
    wpx = min(int(size * lat_stretch(cy) / 2), W // 5); hpx = size // 2 - 2
    for y in range(-hpx - 3, hpx + 4):
        for x in range(-wpx - int(wpx * 0.3), wpx + int(wpx * 0.3) + 1):
            dx = x / (wpx + 1e-6); dy = y / (hpx + 1e-6)
            d = dx * dx + dy * dy
            yy = cy + y
            if not (0 <= yy < VROWS): continue
            if d > 1.7: continue
            if d > 1.0:                                            # the swollen rim
                c = LID[0] if d > 1.4 else LID[1]
            elif open_:
                c = SCLERA
                if (x * 7 + y * 13) % 11 == 0 and d > 0.35: c = BLOOD
                if d < 0.42: c = IRIS
                if d < 0.14: c = PUPIL
            else:
                c = LID[2] if d < 0.5 else LID[1]
                if abs(dy) < 0.22: c = SLIT
            a[yy, (cx + x) % W, :3] = c

def maw(a, open_, r):
    """the mouth, under the nose: lips pressed in a long line - or gaping, rimmed with crooked teeth"""
    cy, cx = int(0.645 * VROWS), W // 2
    wpx, hpx = 64, 15
    for y in range(-hpx - 4, hpx + 5):
        for x in range(-wpx - 8, wpx + 9):
            dx = x / wpx; dy = y / hpx
            d = dx * dx + dy * dy * (1.6 if not open_ else 1.0)
            yy = cy + y
            if d > 1.65 or not (0 <= yy < VROWS): continue
            if d > 1.0: c = LIP[0] if d > 1.3 else LIP[1]
            elif not open_:
                c = LIP[1] if abs(dy) > 0.5 else (LIP[0] if abs(dy) > 0.2 else MAW)
            else:
                c = MAW
                tooth = (x + wpx) % 14
                depth = 0.55 + 0.35 * math.sin((x + wpx) * 0.9)
                if dy < -1 + depth * (0.9 - 0.2 * (tooth % 3)) and tooth < 6 and dy < 0: c = TOOTH[tooth % 2]
                if dy > 1 - depth * (0.8 - 0.15 * (tooth % 2)) and tooth >= 7 and dy > 0: c = TOOTH[tooth % 2]
            a[yy, (cx + x) % W, :3] = c

def pole_eye(a, open_, r):
    for y in range(0, 16):
        for x in range(W):
            if open_:
                c = PUPIL if y < 4 else IRIS if y < 9 else (BLOOD if x % 17 < 2 and y > 10 else SCLERA) if y < 14 else LID[1]
            else:
                c = SLIT if y < 3 else LID[2] if y < 9 else LID[1] if y < 14 else LID[0]
            a[y, x, :3] = c

def south_knot(a, r):
    """every vein on the god runs down and in, to a dark knot beneath it"""
    for y in range(VROWS - 16, VROWS):
        k = VROWS - y
        for x in range(W):
            if x % max(2, k) == 0: a[y, x, :3] = VEIN[0]
            elif x % max(2, k) == 1: a[y, x, :3] = VEIN[1]
    a[VROWS - 3:VROWS, :, 0:3] = VEIN[0]

def nose_strip(a, r):
    """the nose's box UV at (0, 230), 10x14x8: raw flesh, darker"""
    for yy in range(230, 252):
        for xx in range(0, 36):
            n = r.random()
            c = FLESH[1] if n < .45 else FLESH[2] if n < .9 else FLESH[3]
            a[yy, xx] = list(c) + [255]

def orb_strip(a, open_, r):
    """the orbiting eye-orbs' own little map: 128x24 at (64, 230), one staring eye on its front"""
    sub = np.zeros((24, 128, 4), np.uint8)
    rr = random.Random(21)
    flesh_fill(sub, 0, 0, 128, 24, rr, wrapx=True, seed_phase=2.0)
    for y in range(24):
        for x in range(128):
            dx = (x - 64) / 16.0; dy = (y - 12) / 9.0
            d = dx * dx + dy * dy
            if d > 1.6: continue
            if d > 1.0: c = LID[1]
            elif open_:
                c = SCLERA
                if d < 0.5: c = IRIS
                if d < 0.18: c = PUPIL
            else:
                c = LID[2] if abs(dy) > 0.25 else SLIT
            sub[y, x, :3] = c
    a[230:254, 64:192] = sub

def tendril_strip(a, r):
    """the tendrils' map: 64x16 at (200, 230), veined flesh"""
    sub = np.zeros((16, 64, 4), np.uint8)
    rr = random.Random(33)
    flesh_fill(sub, 0, 0, 64, 16, rr, wrapx=True, seed_phase=4.0)
    for x in range(64):
        y = int(8 + 4 * math.sin(x * 2 * math.pi / 64 * 3))
        sub[y % 16, x, :3] = VEIN[1]; sub[(y + 1) % 16, x, :3] = VEIN[0]
    a[230:246, 200:264] = sub

def build(open_):
    r = random.Random(7)
    a = np.zeros((H, W, 4), np.uint8)
    flesh_fill(a, 0, 0, W, VROWS, r, wrapx=True)
    veins(a, r, 22)
    for (uf, vf, size) in ((0.405, 0.42, 30), (0.595, 0.42, 30),      # the pair glowering over the nose
                           (0.17, 0.38, 26), (0.83, 0.55, 26),
                           (0.29, 0.66, 22), (0.71, 0.28, 22),
                           (0.045, 0.50, 28), (0.55, 0.80, 18), (0.93, 0.74, 18)):
        eye(a, uf, vf, open_, r, size)
    maw(a, open_, r)
    pole_eye(a, open_, r)
    south_knot(a, r)
    nose_strip(a, r)
    orb_strip(a, open_, r)
    tendril_strip(a, r)
    return a

def model():
    """the engine needs a model: one cube hidden inside the mesh (the sphere itself is drawn by the renderer)"""
    return {'format_version': '1.10.0', 'geometry.btavillagers.sphere': {
        'texturewidth': W, 'textureheight': H,
        'visible_bounds_width': 6, 'visible_bounds_height': 6, 'visible_bounds_offset': [0, 1.5, 0],
        'bones': [{'name': 'core', 'pivot': [0, 24, 0], 'cubes': [{'origin': [-0.5, 23.5, -0.5], 'size': [1, 1, 1], 'uv': [40, 60]}]}]}}

if __name__ == '__main__':
    out = os.path.join(ROOT, 'textures/entity/sphere')
    os.makedirs(out, exist_ok=True)
    Image.fromarray(build(False)).save(os.path.join(out, '0.png'))
    Image.fromarray(build(True)).save(os.path.join(out, '1.png'))
    with open(os.path.join(out, 'variants.json'), 'w') as f: json.dump({'skins': 2}, f)
    with open(os.path.join(ROOT, 'models/entity/sphere.geo.json'), 'w') as f: json.dump(model(), f, indent=1)
    print('written')
