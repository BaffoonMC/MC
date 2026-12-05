"""The Sphere: the cult's god, a three-block ball of stitched villager flesh. Its body is three crossed boxes
(radius 24 units) whose union reads as a sphere, textured as sewn-together skin with villager eyes scattered over
it and the great nose on the front. Two skins: 0 the eyes shut tight (the ritual), 1 every eye open (awake).

Writes textures/entity/sphere/{0,1}.png (256x256), their variants.json, and models/entity/sphere.geo.json.

python3 tools/sphere_assets.py
"""
import json, math, os, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers')

SKIN = [(150, 104, 82), (166, 118, 93), (186, 136, 111), (196, 147, 121), (208, 160, 133)]
SEAM = (128, 82, 66)
THREAD, THREAD_HI = (52, 36, 34), (92, 70, 62)
LID = [(160, 112, 88), (178, 128, 102), (198, 150, 124)]
LASH = (44, 28, 24)
WHITE, IRIS, PUPIL = (240, 238, 232), (46, 118, 60), (18, 42, 22)

# the three crossed boxes: name, size (w, h, d), uv corner; and the nose
BOXES = [('px', (48, 32, 32), (0, 0)),      # long along x
         ('py', (32, 48, 32), (0, 66)),     # long along y
         ('pz', (32, 32, 48), (0, 148)),    # long along z
         ('nose', (10, 18, 8), (164, 148))]

def faces(u, v, w, h, d):
    return {'e': (u + d + w, v + d, d, h), 'w': (u, v + d, d, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
            'n': (u + d, v + d, w, h), 's': (u + 2 * d + w, v + d, w, h)}

def skin_fill(a, x0, y0, w, h, r):
    for y in range(h):
        for x in range(w):
            n = r.random()
            c = SKIN[2] if n < .5 else SKIN[3] if n < .8 else SKIN[1] if n < .94 else SKIN[4]
            a[y0 + y, x0 + x] = list(c) + [255]
    # patchwork: seams roughly every 11 pixels, wandering a little, sewn with thread
    def sew(line, horiz):
        for i, (x, y) in enumerate(line):
            if not (0 <= x < w and 0 <= y < h): continue
            a[y0 + y, x0 + x, :3] = SEAM
            if i % 5 == 2:
                a[y0 + y, x0 + x, :3] = THREAD
                for s in (-1, 1):
                    px_, py_ = (x, y + s) if horiz else (x + s, y)
                    if 0 <= px_ < w and 0 <= py_ < h and r.random() < .8:
                        a[y0 + py_, x0 + px_, :3] = THREAD_HI if s < 0 else THREAD
    for yy in range(15, h, 16):
        yy += r.randint(-1, 1)
        sew([(x, yy + (1 if (x // 9 + yy) % 2 else 0)) for x in range(w)], True)
    for xx in range(14, w, 17):
        xx += r.randint(-1, 1)
        sew([(xx + (1 if (y // 10 + xx) % 2 else 0), y) for y in range(h)], False)

def eye(a, cx, cy, open_, r, big=False):
    """a villager eye sunk in the flesh: shut as a stitched lid, or open and staring"""
    w, h = (13, 9) if big else (9, 7)
    x0, y0 = cx - w // 2, cy - h // 2
    for y in range(h):
        for x in range(w):
            dx = (x - w / 2 + .5) / (w / 2); dy = (y - h / 2 + .5) / (h / 2)
            d = dx * dx + dy * dy
            if d > 1.15: continue
            if d > 0.74: c = (104, 62, 48)
            elif open_:
                c = WHITE
                if abs(dx) < .45: c = IRIS
                if abs(dx) < .2 and abs(dy) < .45: c = PUPIL
            else:
                c = LID[1] if (x + y) % 2 else LID[2]
                if abs(dy) < .3: c = LASH                       # the shut lash line
            a[y0 + y, x0 + x, :3] = c
    if not open_:
        for x in range(x0 + 1, x0 + w - 1, 2): a[y0 + h - 1, x, :3] = THREAD   # stitched down

def build(open_):
    r = random.Random(7)
    a = np.zeros((256, 256, 4), np.uint8)
    eyes = {('px', 'n'): [(12, 16), (34, 10)], ('px', 's'): [(14, 10), (36, 18)], ('px', 'up'): [(24, 16)],
            ('py', 'n'): [(10, 12), (22, 30)], ('py', 's'): [(16, 20)], ('py', 'up'): [(16, 10), (8, 22)],
            ('pz', 'n'): [(9, 10), (23, 10)],                   # the face: two eyes above the nose
            ('pz', 's'): [(10, 14), (22, 22)], ('pz', 'e'): [(12, 10), (30, 20)], ('pz', 'w'): [(16, 12), (34, 8)]}
    for name, (w, h, d), (u, v) in BOXES:
        for f, (x, y, fw, fh) in faces(u, v, w, h, d).items():
            if fw <= 0 or fh <= 0: continue
            skin_fill(a, x, y, fw, fh, r)
            if name == 'nose':
                for yy in range(fh):                             # the nose a touch darker, lit on its left
                    for xx in range(fw):
                        p = a[y + yy, x + xx]
                        k = 0.92 if f != 'n' else 1.0
                        a[y + yy, x + xx, :3] = (p[:3] * k).astype(np.uint8)
            for (ex, ey) in eyes.get((name, f), []):
                big = name == 'pz' and f == 'n'
                eye(a, x + ex, y + ey, open_, r, big)
    return a

def model():
    bones = [{'name': 'core', 'pivot': [0, 24, 0], 'cubes': []}]
    cubes = bones[0]['cubes']
    for name, (w, h, d), (u, v) in BOXES:
        if name == 'nose':
            cubes.append({'origin': [-5, 16, -32], 'size': [10, 18, 8], 'uv': [u, v]})
        else:
            cubes.append({'origin': [-w / 2, 24 - h / 2 + (0 if name != 'py' else 0), -d / 2], 'size': [w, h, d], 'uv': [u, v]})
    for c in cubes:
        if c['size'][1] in (32, 48) :
            c['origin'][1] = 24 - c['size'][1] / 2
    return {'format_version': '1.10.0', 'geometry.btavillagers.sphere': {
        'texturewidth': 256, 'textureheight': 256,
        'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0],
        'bones': bones}}

if __name__ == '__main__':
    out = os.path.join(ROOT, 'textures/entity/sphere')
    os.makedirs(out, exist_ok=True)
    Image.fromarray(build(False)).save(os.path.join(out, '0.png'))
    Image.fromarray(build(True)).save(os.path.join(out, '1.png'))
    with open(os.path.join(out, 'variants.json'), 'w') as f: json.dump({'skins': 2}, f)
    with open(os.path.join(ROOT, 'models/entity/sphere.geo.json'), 'w') as f: json.dump(model(), f, indent=1)
    print('written')
