"""The snatcher: the bungee acolyte's own look. The acolyte's robe dyed burlap-brown, leather straps crossed over the
chest and a belt, leather gloves, a sack on his back for whoever he takes, and a little net at his belt.

    python3 tools/snatcher_art.py -> textures/entity/snatcher.png (128x64: the acolyte's layout in x 0..63, the sack
                                      and net beside it), models/entity/snatcher.geo.json (the cultist's bones and a sack)

skin64() is the dyed 64x64 skin alone, for the jumper sitting in the blimp (blimp_art.py).
"""
import os, json
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
CULT = np.array(Image.open(os.path.join(RES, 'textures/entity/cultist/0.png')).convert('RGBA'))
BURLAP = np.array((140, 108, 70), float)
STRAP = (52, 32, 20); STRAP_D = (36, 22, 14); BRASS = (186, 140, 52); GLOVE = (58, 38, 26)

def faces(u, v, w, h, d):
    return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}

def skin64():
    t = CULT.copy(); a = t[..., :3].astype(float); r, g, b = a[..., 0], a[..., 1], a[..., 2]
    red = (t[..., 3] > 0) & (r > 60) & (r > g * 1.5) & (r > b * 1.5)          # the cult's red, wherever it is
    lum = a.mean(-1); t[red, :3] = np.clip(BURLAP[None, :] * (lum[red] / lum[red].mean())[:, None], 0, 255).astype(np.uint8)
    rng = np.random.default_rng(5)
    t[red, :3] = np.clip(t[red, :3].astype(int) + rng.integers(-6, 7, (red.sum(), 1)), 0, 255).astype(np.uint8)
    # straps crossed over the chest and back of the robe (the robe: 8x18x6 at 0,38), over the shoulders, and a belt
    F = faces(0, 38, 8, 18, 6)
    for k in ('front', 'back'):
        x0, y0, w, h = F[k]
        for r_ in range(11):
            x = round(r_ * 6 / 10)                                                  # 2px wide, corner to corner
            for xx in (x, w - 1 - x):
                t[y0 + r_, x0 + xx, :3] = STRAP; t[y0 + r_ + 1, x0 + xx, :3] = STRAP_D
        t[y0 + 11, x0:x0 + w, :3] = STRAP_D; t[y0 + 12, x0:x0 + w, :3] = STRAP
        if k == 'front': t[y0 + 11:y0 + 13, x0 + 3:x0 + 5, :3] = BRASS; t[y0 + 5, x0 + 3:x0 + 5, :3] = BRASS
    for k in ('right', 'left'):
        x0, y0, w, h = F[k]; t[y0 + 11, x0:x0 + w, :3] = STRAP_D; t[y0 + 12, x0:x0 + w, :3] = STRAP
    x0, y0, w, h = F['top']
    for xx in (1, w - 2): t[y0:y0 + h, x0 + xx, :3] = STRAP
    # gloves: the last four rows of each arm (4x12x4 at 44,46), and its end
    A = faces(44, 46, 4, 12, 4)
    for k in ('right', 'front', 'left', 'back'):
        x0, y0, w, h = A[k]
        t[y0 + h - 4:y0 + h, x0:x0 + w, :3] = GLOVE; t[y0 + h - 4, x0:x0 + w, :3] = STRAP_D
    x0, y0, w, h = A['bottom']; t[y0:y0 + h, x0:x0 + w, :3] = GLOVE
    return t

def burlap(w, h, seed):
    rng = np.random.default_rng(seed)
    T = np.zeros((h, w, 4), np.uint8); T[..., 3] = 255
    T[..., :3] = np.clip(np.array((150, 122, 84)) + rng.integers(-8, 9, (h, w, 1)), 0, 255)
    T[::3, :, :3] = (T[::3, :, :3] * 0.8).astype(np.uint8); T[:, ::3, :3] = (T[:, ::3, :3] * 0.8).astype(np.uint8)   # the weave
    return T
def rope(w, h, seed):
    rng = np.random.default_rng(seed)
    T = np.zeros((h, w, 4), np.uint8); T[..., 3] = 255
    T[..., :3] = np.clip(np.array((176, 146, 100)) + rng.integers(-8, 9, (h, w, 1)), 0, 255)
    yy, xx = np.mgrid[0:h, 0:w]; T[(xx + yy) % 3 == 0, :3] = (120, 96, 62)
    return T

SACK = [  # bone, origin, size, uv, painter
    ('sack', (-4, 10, 3.6), (8, 13, 5), (64, 0), burlap),        # the sack, on his back
    ('sack', (-3, 23, 4.6), (6, 2, 3), (64, 20), burlap),        # its gathered neck
    ('sack', (-3.5, 22.5, 4.1), (7, 1, 4), (64, 26), rope),      # tied off
    ('sack', (-4.8, 10, -4.4), (3, 3, 1), (64, 32), rope),       # a net, bundled at his belt
]

def main():
    T = np.zeros((64, 128, 4), np.uint8); T[:, :64] = skin64()
    for i, (_, o, s, (u, v), paint) in enumerate(SACK):
        w, h, d = s
        for k, (x, y, ww, hh) in faces(u, v, w, h, d).items():
            T[y:y + hh, x:x + ww] = paint(ww, hh, i * 10 + len(k))
            if k not in ('top', 'bottom') and paint is burlap:
                T[y:y + hh, x:x + ww, :3] = (T[y:y + hh, x:x + ww, :3] * np.linspace(1.05, 0.8, hh)[:, None, None]).astype(np.uint8)
    Image.fromarray(T).save(os.path.join(RES, 'textures/entity/snatcher.png'))
    g = json.load(open(os.path.join(RES, 'models/entity/cultist.geo.json')))
    key = [k for k in g if k.startswith('geometry.')][0]
    geo = g[key]; geo['texturewidth'] = 128; geo['textureheight'] = 64
    geo['bones'].append({'name': 'sack', 'parent': 'body', 'pivot': [0, 24, 0],
                         'cubes': [{'origin': list(o), 'size': list(s), 'uv': list(uv)} for _, o, s, uv, _ in SACK]})
    json.dump({'format_version': g.get('format_version', '1.10.0'), 'geometry.btavillagers.snatcher': geo},
              open(os.path.join(RES, 'models/entity/snatcher.geo.json'), 'w'), indent=1)
    print('snatcher written')

if __name__ == '__main__':
    main()
