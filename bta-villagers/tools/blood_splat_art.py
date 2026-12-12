"""Four blood stains for the floor where a body fell: hard-edged (cut-out) 16x16 decals and their flat models.
  python3 bta-villagers/tools/blood_splat_art.py"""
import os, json, math, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers')
DARK, MID, WET, SHINE = (88, 8, 10), (122, 14, 16), (150, 22, 22), (186, 52, 46)

def stain(seed):
    r = random.Random(seed)
    field = np.zeros((16, 16))
    cx, cy = 7.5 + r.uniform(-1.5, 1.5), 7.5 + r.uniform(-1.5, 1.5)
    for _ in range(5):                                            # the pool: a few overlapping lobes
        bx, by, br = cx + r.uniform(-2.5, 2.5), cy + r.uniform(-2.5, 2.5), r.uniform(2.0, 3.6)
        for y in range(16):
            for x in range(16):
                field[y, x] = max(field[y, x], br - math.hypot(x - bx, y - by))
    a = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = field[y, x]
            if v <= 0: continue
            c = DARK if v < 0.8 else MID if v < 1.8 else WET
            a[y, x] = (*c, 255)
    for _ in range(r.randint(5, 8)):                               # flung droplets
        ang, dist = r.uniform(0, 2 * math.pi), r.uniform(4.5, 7.2)
        x, y = int(cx + math.cos(ang) * dist), int(cy + math.sin(ang) * dist)
        if 0 <= x < 16 and 0 <= y < 16:
            a[y, x] = (*MID, 255)
            if r.random() < 0.4 and 0 <= x + 1 < 16: a[y, x + 1] = (*DARK, 255)
    for _ in range(2):                                             # a wet glint on the pool
        x, y = int(cx + r.uniform(-1.5, 1.5)), int(cy + r.uniform(-1.5, 1.5))
        if a[y, x, 3]: a[y, x] = (*SHINE, 255)
    return a

for i in range(4):
    Image.fromarray(stain(40 + i)).save(os.path.join(ROOT, 'textures/block/flay_blood_splat_%d.png' % i))
    tex = 'btavillagers:block/flay_blood_splat_%d' % i
    model = {'ambientocclusion': False, 'textures': {'splat': tex, 'particle': tex},
             'elements': [{'from': [0, 0.05, 0], 'to': [16, 0.3, 16],
                           'faces': {'up': {'uv': [0, 0, 16, 16], 'texture': '#splat'},
                                     'down': {'uv': [0, 0, 16, 16], 'texture': '#splat'}}}]}
    json.dump(model, open(os.path.join(ROOT, 'models/block/flay/blood_splat_%d.json' % i), 'w'))
sheet = Image.new('RGBA', (16 * 4 * 8 + 30, 16 * 8), (96, 92, 84, 255))
for i in range(4):
    im = Image.open(os.path.join(ROOT, 'textures/block/flay_blood_splat_%d.png' % i)).resize((128, 128), Image.NEAREST)
    sheet.alpha_composite(im, (i * 138, 0))
sheet.save('/home/claude/out/blood_splats.png')
print('4 stains + models')
