"""The Sphere's spawn egg icon: the villager egg's shading, tinted raw flesh, with a few of the god's
green eyes staring out of it.  python3 bta-villagers/tools/sphere_egg.py"""
import os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from cultist_textures import ROOT

src = np.array(Image.open(os.path.join(ROOT, 'item/egg_villager.png')).convert('RGBA'))
out = src.copy()
FLESH = np.array((176, 48, 52))
for y in range(16):
    for x in range(16):
        if not src[y, x, 3]: continue
        l = src[y, x, :3].mean() / 255
        out[y, x, :3] = np.clip(FLESH * (0.5 + 0.75 * l), 0, 255)
# eyes: white with a green iris pixel, a dark lid line above - placed only where the egg is solid
for (ex, ey) in ((6, 6), (9, 9), (5, 11), (10, 5)):
    if all(src[ey + dy, ex + dx, 3] for dx in (-1, 0, 1) for dy in (-1, 0)):
        out[ey, ex - 1, :3] = (238, 232, 220)
        out[ey, ex, :3] = (62, 132, 70)
        out[ey, ex + 1, :3] = (238, 232, 220)
        for dx in (-1, 0, 1): out[ey - 1, ex + dx, :3] = (74, 12, 18)
Image.fromarray(out).save(os.path.join(ROOT, 'item/egg_sphere.png'))
Image.fromarray(out).resize((128, 128), Image.NEAREST).save('/home/claude/out/egg_sphere_preview.png')
print('egg_sphere.png written')
