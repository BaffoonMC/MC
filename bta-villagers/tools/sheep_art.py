"""The sheep line's art: flay body textures (4 rot levels), the fleece in all sixteen wool colours,
and the item icons (mutton raw/cooked, the sheep carcass).

  python3 bta-villagers/tools/sheep_art.py   (reads the sheep skins out of /home/claude/bta/bta.jar)
"""
import os, io, zipfile
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')
BLOCK, ITEM = os.path.join(ROOT, 'block'), os.path.join(ROOT, 'item')
JAR = '/home/claude/bta/bta.jar'

z = zipfile.ZipFile(JAR)
body = np.array(Image.open(io.BytesIO(z.read('assets/minecraft/textures/entity/sheep/0.png'))).convert('RGBA'))
wool = np.array(Image.open(io.BytesIO(z.read('assets/minecraft/textures/entity/sheep/wool_overlay.png'))).convert('RGBA'))

# the game's sheet is stubble - full of alpha holes that read as see-through on a solid block.
# flood the holes from their neighbours inside each box region, then make those regions opaque.
BOXES = [(0, 0, 6, 6, 8), (28, 8, 8, 16, 6), (0, 16, 4, 12, 4)]
def solidify(a):
    mask = np.zeros(a.shape[:2], bool)
    for (u, v, w, h, d) in BOXES:
        mask[v:v + d + h, u:u + 2 * (d + w)] = True
    for _ in range(30):
        holes = (a[..., 3] == 0) & mask
        if not holes.any(): break
        for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            src = np.roll(a, (dy, dx), (0, 1))
            take = holes & (src[..., 3] > 0)
            a[take] = src[take]
            holes = holes & ~take
    out = a.copy(); out[..., 3][mask] = 255
    return out
body = solidify(body)
wool = solidify(wool)

# rot: the skin goes grey-green and blotched, the same drift the cow's hide takes
def rotted(a, lvl):
    out = a.copy().astype(np.float32)
    if lvl == 0: return out.astype(np.uint8)
    t = (0.18, 0.38, 0.62)[lvl - 1]
    target = np.array([96, 108, 82], np.float32)
    m = out[..., 3] > 0
    out[..., :3][m] = out[..., :3][m] * (1 - t) + target * t
    rng = np.random.default_rng(31 + lvl)
    ys, xs = np.where(m)
    for _ in range(26 * lvl):
        i = rng.integers(0, len(ys))
        y, x = ys[i], xs[i]
        for dy in range(-1, 2):
            for dx in range(-1, 2):
                yy, xx = y + dy, x + dx
                if 0 <= yy < out.shape[0] and 0 <= xx < out.shape[1] and out[yy, xx, 3] > 0 and rng.random() < 0.7:
                    out[yy, xx, :3] = out[yy, xx, :3] * 0.55 + np.array([58, 64, 40]) * 0.45
    return out.astype(np.uint8)

for rot in range(4):
    Image.fromarray(rotted(body, rot)).save(os.path.join(BLOCK, 'flay_sheepcarcass_r%d.png' % rot))

# the fleece, tinted the sixteen wool colours (keyed by wool block meta, white first)
WOOL_RGB = [(233,236,236),(240,118,19),(189,68,179),(58,175,217),(248,198,39),(112,185,25),(237,141,172),(62,68,71),
            (142,142,134),(21,137,145),(121,42,172),(53,57,157),(114,71,40),(84,109,27),(161,39,34),(20,21,25)]
lum = wool[..., :3].astype(np.float32).mean(axis=2, keepdims=True) / 200.0
for i, c in enumerate(WOOL_RGB):
    t = np.zeros_like(wool)
    t[..., 3] = wool[..., 3]
    t[..., :3] = np.clip(lum * np.array(c, np.float32), 0, 255).astype(np.uint8)
    Image.fromarray(t).save(os.path.join(BLOCK, 'flay_sheepwool_%d.png' % i))

# icons
def icon(px_map, pal):
    a = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(px_map):
        for x, ch in enumerate(row):
            if ch != '.': a[y, x] = (*pal[ch], 255)
    return a

RAW = {'m': (214, 96, 92), 'd': (178, 62, 60), 'f': (238, 180, 160), 'b': (226, 219, 203), 'o': (120, 34, 32)}
CKD = {'m': (158, 102, 62), 'd': (124, 74, 42), 'f': (205, 160, 110), 'b': (226, 219, 203), 'o': (84, 48, 26)}
mutton = [
 '................',
 '......oooo......',
 '....oommmmo.....',
 '...ommmmmmmo....',
 '..ommmffmmmmo...',
 '..omdmffmmmmo...',
 '..ommmmmmmdmo...',
 '..ommdmmmmmmo...',
 '...ommmmmdmo....',
 '....ommmmmo.....',
 '.....oommo......',
 '......obbo......',
 '......bbbb......',
 '.....bbbb.......',
 '....bb..........',
 '................']
Image.fromarray(icon(mutton, RAW)).save(os.path.join(ITEM, 'flay_raw_mutton.png'))
Image.fromarray(icon(mutton, CKD)).save(os.path.join(ITEM, 'flay_cooked_mutton.png'))
carc = [
 '................',
 '................',
 '................',
 '....wwwwwwww....',
 '...wwwwwwwwww...',
 '..hwwwwwwwwwww..',
 '.hhhwwwwwwwwww..',
 '.hehwwwwwwwwww..',
 '.hhhwwwwwwwwww..',
 '..h.wwwwwwwww...',
 '....ll.ll.ll....',
 '....ll.ll.ll....',
 '................',
 '................',
 '................',
 '................']
Image.fromarray(icon(carc, {'w': (228, 228, 222), 'h': (198, 178, 160), 'e': (30, 30, 34), 'l': (186, 166, 148)})).save(os.path.join(ITEM, 'flay_sheep_carcass.png'))
print('sheep art done')
