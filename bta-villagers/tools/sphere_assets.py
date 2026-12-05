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

# a rounder god: eight stacked layers (four above the middle, mirrored below), each an octagon of two crossed
# boxes, radius 24 units in all. Mirrored layers share texture regions; every box gets its own inflate so no two
# faces share a plane (no flicker where they meet).
R24 = 24
CENTERS = [3, 9, 15, 21]                        # layer middles above (and below) the sphere's centre
RADII = []
for c in CENTERS:
    r = int(round(math.sqrt(R24 * R24 - c * c)))
    RADII.append((max(8, r), max(6, int(round(r * 0.8)))))

def regions():
    """uv rows: per layer two regions (the x-long box, the z-long box), then the nose"""
    out = {}; v = 0
    for li, (r, s) in enumerate(RADII):
        out[('A', li)] = (0, v); v += 2 * s + 6 + 2
        out[('B', li)] = (0, v); v += 2 * r + 6 + 2
    out['nose'] = (0, v); v += 8 + 14 + 2
    out[('eye', 0)] = (120, 0); out[('eye', 1)] = (120, 14)       # the budding eyes (facing out along z)
    out[('eyeE', 0)] = (160, 0); out[('eyeW', 0)] = (160, 20)     # and the two facing out along x
    return out, v

def faces(u, v, w, h, d):
    return {'e': (u + d + w, v + d, d, h), 'w': (u, v + d, d, h), 'up': (u + d, v, w, d), 'down': (u + d + w, v, w, d),
            'n': (u + d, v + d, w, h), 's': (u + 2 * d + w, v + d, w, h)}

def skin_fill(a, x0, y0, w, h, r):
    for y in range(h):
        for x in range(w):
            n = r.random()
            c = SKIN[2] if n < .5 else SKIN[3] if n < .8 else SKIN[1] if n < .94 else SKIN[4]
            a[y0 + y, x0 + x] = list(c) + [255]
    def sew(line, horiz):
        for i, (x, y) in enumerate(line):
            if not (0 <= x < w and 0 <= y < h): continue
            a[y0 + y, x0 + x, :3] = SEAM
            if i % 5 == 2:
                a[y0 + y, x0 + x, :3] = THREAD
                for sgn in (-1, 1):
                    px_, py_ = (x, y + sgn) if horiz else (x + sgn, y)
                    if 0 <= px_ < w and 0 <= py_ < h and r.random() < .8:
                        a[y0 + py_, x0 + px_, :3] = THREAD_HI if sgn < 0 else THREAD
    for yy in range(15, h, 16):
        sew([(x, yy + (1 if (x // 9 + yy) % 2 else 0)) for x in range(w)], True)
    for xx in range(14, w, 17):
        sew([(xx + (1 if (y // 10 + xx) % 2 else 0), y) for y in range(h)], False)

def eye(a, cx, cy, open_, r, big=False):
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
                if abs(dy) < .3: c = LASH
            a[y0 + y, x0 + x, :3] = c
    if not open_:
        for x in range(x0 + 1, x0 + w - 1, 2): a[y0 + h - 1, x, :3] = THREAD

def build(open_):
    r = random.Random(7)
    uv, vmax = regions()
    a = np.zeros((512, 256, 4), np.uint8)
    dims = {}
    for li, (rr, ss) in enumerate(RADII):
        dims[('A', li)] = (2 * rr, 6, 2 * ss)
        dims[('B', li)] = (2 * ss, 6, 2 * rr)
    dims['nose'] = (10, 14, 8)
    dims[('eye', 0)] = (10, 8, 2); dims[('eye', 1)] = (10, 8, 2)
    dims[('eyeE', 0)] = (2, 8, 10); dims[('eyeW', 0)] = (2, 8, 10)
    for key, (u, v) in uv.items():
        w, h, d = dims[key]
        for f, (x, y, fw, fh) in faces(u, v, w, h, d).items():
            if fw <= 0 or fh <= 0: continue
            skin_fill(a, x, y, fw, fh, r)
            if key == 'nose':
                for yy in range(fh):
                    for xx in range(fw):
                        a[y + yy, x + xx, :3] = (a[y + yy, x + xx, :3] * 0.92).astype(np.uint8)
    # the eyes: lidded plates budding from the flesh, and one staring up from the crown
    def put(key, face, spots, big=False):
        u, v = uv[key]; w, h, d = dims[key]
        x, y, fw, fh = faces(u, v, w, h, d)[face]
        for (ex, ey) in spots: eye(a, x + ex, y + ey, open_, r, big)
    for k in (0, 1):
        put(('eye', k), 'n', [(5, 4)])
    put(('eyeE', 0), 'e', [(5, 4)])
    put(('eyeW', 0), 'w', [(5, 4)])
    put(('A', 3), 'up', [(12, 10)], big=True)
    return a

def model():
    uv, vmax = regions()
    cubes = []
    for sign in (1, -1):
        for li, (rr, ss) in enumerate(RADII):
            yc = 24 + sign * CENTERS[li]
            infA, infB = 0.22 - li * 0.05, 0.11 - li * 0.025
            cubes.append({'origin': [-rr, yc - 3, -ss], 'size': [2 * rr, 6, 2 * ss], 'uv': list(uv[('A', li)]), 'inflate': infA})
            cubes.append({'origin': [-ss, yc - 3, -rr], 'size': [2 * ss, 6, 2 * rr], 'uv': list(uv[('B', li)]), 'inflate': infB})
    cubes.append({'origin': [-5, 17, -31], 'size': [10, 14, 8], 'uv': list(uv['nose'])})
    # the budding eyes, flush to the flesh, staring out four ways
    cubes.append({'origin': [-16, 22, -26], 'size': [10, 8, 2], 'uv': list(uv[('eye', 0)])})    # flanking the nose
    cubes.append({'origin': [6, 22, -26], 'size': [10, 8, 2], 'uv': list(uv[('eye', 1)])})
    cubes.append({'origin': [-5, 20, 24], 'size': [10, 8, 2], 'uv': list(uv[('eye', 0)])})      # one watching behind
    cubes.append({'origin': [24, 21, -9], 'size': [2, 8, 10], 'uv': list(uv[('eyeE', 0)])})
    cubes.append({'origin': [-26, 24, 0], 'size': [2, 8, 10], 'uv': list(uv[('eyeW', 0)])})
    return {'format_version': '1.10.0', 'geometry.btavillagers.sphere': {
        'texturewidth': 256, 'textureheight': 512,
        'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0],
        'bones': [{'name': 'core', 'pivot': [0, 24, 0], 'cubes': cubes}]}}

if __name__ == '__main__':
    out = os.path.join(ROOT, 'textures/entity/sphere')
    os.makedirs(out, exist_ok=True)
    Image.fromarray(build(False)).save(os.path.join(out, '0.png'))
    Image.fromarray(build(True)).save(os.path.join(out, '1.png'))
    with open(os.path.join(out, 'variants.json'), 'w') as f: json.dump({'skins': 2}, f)
    with open(os.path.join(ROOT, 'models/entity/sphere.geo.json'), 'w') as f: json.dump(model(), f, indent=1)
    print('written')
