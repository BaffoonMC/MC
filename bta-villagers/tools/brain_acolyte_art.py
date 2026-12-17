"""The Brainswell (an acolyte the Sphere has filled): a cultist in the acolyte's robe, hoodless, its skull split open
around a swollen brain twice the width of its head - two great hemispheres with the fissure between, a lump of
cerebellum behind, and a blister on top that swells, and pops, when it attacks. Its eyes have rolled back white.
Built on the acolyte's own skin (cultist/0.png), on a sheet twice as wide to make room for the brain.

    python3 tools/brain_acolyte_art.py
"""
import os, json, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
r = random.Random(17)

def px(c): return np.array(list(c) + [255], np.uint8)
BLOOD = [(120, 12, 14), (98, 8, 10), (140, 20, 22)]
BONE = [(222, 214, 190), (204, 196, 170)]

def brain(w, h, base=(214, 146, 150), dark=(150, 84, 94), light=(236, 178, 178), seed=0, density=1.0):
    """pink, folded: winding dark grooves between pale ridges"""
    rr = random.Random(seed)
    F = np.zeros((h, w, 4), np.uint8)
    for y in range(h):
        for x in range(w):
            k = rr.uniform(0.92, 1.06); F[y, x] = px(tuple(min(255, int(c * k)) for c in base))
    for _ in range(max(1, int(w * h / 16 * density))):                         # the grooves, wandering
        x, y = rr.randrange(w), rr.randrange(h); d = rr.choice([(1, 0), (0, 1), (1, 1), (1, -1)])
        for _ in range(rr.randrange(5, 12)):
            if 0 <= x < w and 0 <= y < h:
                F[y, x] = px(dark)
                nx, ny = x - d[1], y + d[0]
                if 0 <= nx < w and 0 <= ny < h and F[ny, nx, 0] > dark[0] + 20: F[ny, nx] = px(light)   # the ridge's lit edge
            if rr.random() < 0.4: d = rr.choice([(1, 0), (0, 1), (1, 1), (1, -1), (-1, 1)])
            x += d[0]; y += d[1]
    for _ in range(int(w * h / 40)):                                    # a few veins
        x, y = rr.randrange(w), rr.randrange(h)
        for _ in range(rr.randrange(2, 5)):
            if 0 <= x < w and 0 <= y < h: F[y, x] = px((168, 40, 52))
            x += rr.choice((-1, 0, 1)); y += 1
    return F

def paint_box(T, uv, s, fn):
    u, v = uv; w, h, d = s
    rects = {'west': (u, v + d, d, h), 'front': (u + d, v + d, w, h), 'east': (u + d + w, v + d, d, h),
             'back': (u + 2 * d + w, v + d, w, h), 'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d)}
    for face, (x, y, fw, fh) in rects.items():
        T[y:y + fh, x:x + fw] = fn(face, fw, fh)

def main():
    base = np.array(Image.open(os.path.join(RES, 'textures/entity/cultist/0.png')).convert('RGBA'))
    T = np.zeros((64, 128, 4), np.uint8); T[:, :64] = base
    T[0:18, 32:64] = 0                                                  # no hood
    # the split skull: its crown a bloody rim of bone around the brain (top of the head)
    for y in range(0, 8):
        for x in range(8, 16):
            edge = x in (8, 15) or y in (0, 7)
            T[y, x] = px(r.choice(BONE) if edge and r.random() < 0.7 else r.choice(BLOOD))
    # the cut, all round the head two rows down from the top, ragged, bleeding down the sides and the face
    for x in range(0, 32):
        cut = 8 + (1 if r.random() < 0.35 else 0)
        T[8, x] = px(r.choice(BLOOD)); T[cut + 1, x] = px(r.choice(BONE) if r.random() < 0.5 else r.choice(BLOOD))
        if r.random() < 0.3:                                            # a drip
            for k in range(r.randrange(1, 5)):
                if cut + 2 + k < 18: T[cut + 2 + k, x] = px(r.choice(BLOOD))
    # its eyes rolled back white, bloodshot (the acolyte's eyes are the green pixels on the face)
    face = T[8:18, 8:16]
    for y in range(face.shape[0]):
        for x in range(face.shape[1]):
            c = face[y, x].astype(int)
            if c[1] > c[0] + 20 and c[1] > c[2]:                       # green: an eye
                face[y, x] = px((236, 230, 222) if r.random() < 0.75 else (190, 40, 44))
    # the brain: two hemispheres (one mirrored), the fissure, the cerebellum, the blister
    paint_box(T, (64, 0), (7, 8, 12), lambda f, w, h: brain(w, h, seed=hash(f) % 1000))
    paint_box(T, (64, 20), (5, 2, 10), lambda f, w, h: brain(w, h, seed=hash(f) % 1000 + 1, base=(222, 156, 158)))
    paint_box(T, (102, 0), (6, 7, 2), lambda f, w, h: brain(w, h, seed=hash(f) % 1000 + 2))
    paint_box(T, (64, 32), (1, 8, 12), lambda f, w, h: brain(w, h, base=(110, 40, 50), dark=(70, 16, 24), light=(140, 60, 70), seed=5))
    paint_box(T, (94, 20), (10, 4, 4), lambda f, w, h: brain(w, h, base=(196, 128, 134), seed=9, density=1.6))
    paint_box(T, (102, 9), (5, 4, 5), lambda f, w, h: brain(w, h, base=(236, 184, 180), dark=(214, 140, 140), light=(250, 214, 206), seed=13, density=0.5))
    Image.fromarray(T).save(os.path.join(RES, 'textures/entity/brainswell.png'))

    bones = [
        {'name': 'waist', 'pivot': [0, 12, 0]},
        {'name': 'torso', 'parent': 'waist', 'pivot': [0, 24, 0]},
        {'name': 'body', 'parent': 'torso', 'pivot': [0, 24, 0], 'cubes': [
            {'origin': [-4, 12, -3], 'size': [8, 12, 6], 'uv': [16, 20]},
            {'origin': [-4, 6, -3], 'size': [8, 18, 6], 'uv': [0, 38], 'inflate': 0.5}]},
        {'name': 'rightArm', 'parent': 'torso', 'pivot': [-5, 22, 0], 'cubes': [{'origin': [-8, 10, -2], 'size': [4, 12, 4], 'uv': [44, 46]}]},
        {'name': 'leftArm', 'parent': 'torso', 'pivot': [5, 22, 0], 'cubes': [{'origin': [4, 10, -2], 'size': [4, 12, 4], 'uv': [44, 46]}]},
        {'name': 'head', 'parent': 'waist', 'pivot': [0, 24, 0], 'cubes': [
            {'origin': [-4, 24, -4], 'size': [8, 10, 8], 'uv': [0, 0]},
            {'origin': [-1, 23, -6], 'size': [2, 4, 2], 'uv': [24, 0]}]},
        {'name': 'brain', 'parent': 'head', 'pivot': [0, 33, 0], 'cubes': [
            # each half: its bulk, a rounder top, its front and back lobes; the fissure between; the cerebellum behind
            {'origin': [-7.5, 31, -6], 'size': [7, 8, 12], 'uv': [64, 0]},
            {'origin': [0.5, 31, -6], 'size': [7, 8, 12], 'uv': [64, 0], 'mirror': True},
            {'origin': [-6.5, 39, -5], 'size': [5, 2, 10], 'uv': [64, 20]},
            {'origin': [1.5, 39, -5], 'size': [5, 2, 10], 'uv': [64, 20], 'mirror': True},
            {'origin': [-7, 31.5, -8], 'size': [6, 7, 2], 'uv': [102, 0]},
            {'origin': [1, 31.5, -8], 'size': [6, 7, 2], 'uv': [102, 0], 'mirror': True},
            {'origin': [-7, 31.5, 6], 'size': [6, 7, 2], 'uv': [102, 0]},
            {'origin': [1, 31.5, 6], 'size': [6, 7, 2], 'uv': [102, 0], 'mirror': True},
            {'origin': [-0.5, 31.5, -6], 'size': [1, 8, 12], 'uv': [64, 32]},
            {'origin': [-5, 29, 4.5], 'size': [10, 4, 4], 'uv': [94, 20]}]},
        {'name': 'blister', 'parent': 'brain', 'pivot': [3.5, 40.5, -1.5], 'cubes': [
            {'origin': [1, 40.5, -4], 'size': [5, 4, 5], 'uv': [102, 9]}]},
        {'name': 'rightLeg', 'parent': 'waist', 'pivot': [-2, 12, 0], 'cubes': [{'origin': [-4, 0, -2], 'size': [4, 12, 4], 'uv': [0, 22]}]},
        {'name': 'leftLeg', 'parent': 'waist', 'pivot': [2, 12, 0], 'cubes': [{'origin': [0, 0, -2], 'size': [4, 12, 4], 'uv': [0, 22]}]},
    ]
    geo = {'format_version': '1.10.0', 'geometry.btavillagers.brainswell': {'texturewidth': 128, 'textureheight': 64,
           'visible_bounds_width': 2, 'visible_bounds_height': 3.5, 'visible_bounds_offset': [0, 1.5, 0], 'bones': bones}}
    json.dump(geo, open(os.path.join(RES, 'models/entity/brainswell.geo.json'), 'w'), indent=1)
    # its egg: the acolyte's red, spotted with brain pink
    import sys; sys.path.insert(0, HERE); import cultist_textures as ct
    Image.fromarray(ct.egg((150, 26, 30), (222, 150, 156), 21)).save(os.path.join(RES, 'textures/item/egg_brainswell.png'))

if __name__ == '__main__':
    main()
