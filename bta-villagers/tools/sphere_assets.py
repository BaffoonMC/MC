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

# a TRUE sphere: the renderer draws a smooth lat/long mesh (MobRendererSphere.renderAdditional), so the texture
# here is an equirectangular map (512 wide, 228 rows of sphere, u = longitude, v = latitude): stitched villager
# skin whose eyes are painted round the ball, each pre-stretched by 1/sin(latitude) so it comes out round on the
# curve, a great staring eye wrapped about the north pole, and a stitched-shut pucker at the south. The front
# (the nose) faces u = 0.5. Below the map sits the box-UV strip for the nose, the one solid piece of geometry,
# drawn by the same mesh so it can never drift from the skin. The geo model keeps a single 1-unit cube hidden
# inside the mesh, because the engine wants a model.

W, VROWS, H = 512, 228, 256

def skin_fill(a, r):
    for y in range(H):
        for x in range(W):
            n = r.random()
            c = SKIN[2] if n < .5 else SKIN[3] if n < .8 else SKIN[1] if n < .94 else SKIN[4]
            a[y, x] = list(c) + [255]

def lat_stretch(y):
    th = max(0.08, math.sin(math.pi * min(1.0, y / VROWS)))
    return 1.0 / th

def seams(a, r):
    """patch seams: wandering lines of longitude and latitude, sewn with thread"""
    def stitch(x, y, horiz):
        a[y % VROWS, x % W, :3] = THREAD
        for sgn in (-1, 1):
            px_, py_ = (x, y + sgn) if horiz else (x + sgn, y)
            if 0 <= py_ < VROWS and r.random() < .8:
                a[py_, px_ % W, :3] = THREAD_HI if sgn < 0 else THREAD
    for k in range(7):                                        # lines of longitude, pinching at the poles
        x0 = int(W * (k + r.random() * 0.5) / 7)
        for y in range(6, VROWS - 10):
            x = x0 + int(6 * math.sin(y * 0.045 + k))
            a[y, x % W, :3] = SEAM
            if y % 5 == 2: stitch(x, y, False)
    for k in range(5):                                        # rings of latitude
        y0 = 24 + k * 44 + r.randint(-4, 4)
        if y0 >= VROWS - 8: continue
        for x in range(W):
            y = y0 + int(3 * math.sin(x * 0.03 + k * 2))
            if 0 <= y < VROWS:
                a[y, x, :3] = SEAM
                if x % 7 == 3: stitch(x, y, True)

def eye(a, uf, vf, open_, r, size=22):
    """an eye at longitude uf, latitude vf (fractions), painted elliptical so it is round on the sphere"""
    cy = int(vf * VROWS); cx = int(uf * W)
    wpx = int(size * lat_stretch(cy) / 2); hpx = size // 2 - 2
    wpx = min(wpx, W // 5)
    for y in range(-hpx, hpx + 1):
        for x in range(-wpx, wpx + 1):
            dx = x / wpx; dy = y / hpx
            d = dx * dx + dy * dy
            if d > 1.15: continue
            yy = cy + y
            if not (0 <= yy < VROWS): continue
            if d > 0.78: c = (104, 62, 48)
            elif open_:
                c = WHITE
                if abs(dx) < .45: c = IRIS
                if abs(dx) < .2 and abs(dy) < .5: c = PUPIL
            else:
                c = LID[1] if (x + y) % 2 else LID[2]
                if abs(dy) < .3: c = LASH
            a[yy, (cx + x) % W, :3] = c
    if not open_:
        for x in range(-wpx + 1, wpx, 2):
            yy = cy + hpx
            if 0 <= yy < VROWS: a[yy, (cx + x) % W, :3] = THREAD

def pole_eye(a, open_, r):
    """the crown: one great eye wrapped about the north pole - rings in the map become circles on the sphere"""
    for y in range(0, 15):
        for x in range(W):
            if open_:
                c = PUPIL if y < 4 else IRIS if y < 9 else WHITE if y < 13 else (104, 62, 48)
            else:
                c = LASH if y < 3 else LID[1] if y < 8 + (x // 9) % 2 else LID[2] if y < 13 else (104, 62, 48)
            a[y, x, :3] = c

def south_pucker(a, r):
    """the underside, drawn tight and sewn shut"""
    for y in range(VROWS - 11, VROWS):
        for x in range(W):
            k = VROWS - y
            if k < 4: a[y, x, :3] = (96, 56, 44) if x % 3 else (80, 46, 38)
            elif x % 9 < 2 and k < 9: a[y, x, :3] = THREAD if k % 2 else THREAD_HI

def nose_strip(a, r):
    """the nose's box UV, in the strip below the sphere map: a 10x14x8 box laid out at (0, 230)"""
    u, v, w, h, d = 0, 230, 10, 14, 8
    for (x, y, fw, fh) in ((u + d, v, w, d), (u + d + w, v, w, d), (u, v + d, d, h), (u + d + w, v + d, d, h),
                           (u + d, v + d, w, h), (u + 2 * d + w, v + d, w, h)):
        for yy in range(fh):
            for xx in range(fw):
                n = r.random()
                c = SKIN[1] if n < .4 else SKIN[2] if n < .85 else SKIN[3]
                a[y + yy, x + xx] = list((np.array(c) * 0.93).astype(int)) + [255]

def build(open_):
    r = random.Random(7)
    a = np.zeros((H, W, 4), np.uint8)
    skin_fill(a, r)
    seams(a, r)
    # the eyes, scattered about the god; the front (u 0.5) keeps clear for the nose, with two flanking it
    for (uf, vf, size) in ((0.415, 0.47, 24), (0.585, 0.47, 24),      # flanking the nose
                           (0.18, 0.40, 22), (0.82, 0.55, 22),
                           (0.30, 0.68, 20), (0.70, 0.30, 20),
                           (0.05, 0.52, 22), (0.52, 0.76, 18)):
        eye(a, uf, vf, open_, r, size)
    pole_eye(a, open_, r)
    south_pucker(a, r)
    nose_strip(a, r)
    return a

def model():
    """the engine needs a model: one cube hidden inside the mesh (the sphere itself is drawn by the renderer)"""
    return {'format_version': '1.10.0', 'geometry.btavillagers.sphere': {
        'texturewidth': W, 'textureheight': H,
        'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1.5, 0],
        'bones': [{'name': 'core', 'pivot': [0, 24, 0], 'cubes': [{'origin': [-0.5, 23.5, -0.5], 'size': [1, 1, 1], 'uv': [40, 60]}]}]}}

if __name__ == '__main__':
    out = os.path.join(ROOT, 'textures/entity/sphere')
    os.makedirs(out, exist_ok=True)
    Image.fromarray(build(False)).save(os.path.join(out, '0.png'))
    Image.fromarray(build(True)).save(os.path.join(out, '1.png'))
    with open(os.path.join(out, 'variants.json'), 'w') as f: json.dump({'skins': 2}, f)
    with open(os.path.join(ROOT, 'models/entity/sphere.geo.json'), 'w') as f: json.dump(model(), f, indent=1)
    print('written')
