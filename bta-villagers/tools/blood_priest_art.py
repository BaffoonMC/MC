"""The Blood Priest's skin and the two new spawn-egg icons.
The skin is the mod's own Flayer skin (tools/cultist_textures.py -> entity/cultist/1.png) re-dyed:
the coat soaked from black to arterial red, the grey face bled white, the eyes blank, and both
arms wet to the elbow.
    python3 tools/blood_priest_art.py"""
import os, sys, json, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import cultist_textures as ct
ROOT = ct.ROOT

def ramp(cols, t):
    t = max(0.0, min(0.999, t)) * (len(cols) - 1); i = int(t); f = t - i
    return [int(round(cols[i][k] + (cols[i + 1][k] - cols[i][k]) * f)) for k in range(3)]

ROBE = [(26, 2, 6), (70, 6, 12), (122, 12, 18), (168, 26, 26), (206, 60, 48)]
BONE = [(120, 104, 104), (176, 164, 160), (222, 214, 206), (244, 240, 232)]
WET = [(88, 0, 6), (150, 6, 12), (206, 22, 22), (246, 80, 64)]

def skin():
    src = np.array(Image.open(os.path.join(ROOT, 'entity/cultist/1.png')).convert('RGBA'))
    out = src.copy(); r = random.Random(66)
    for y in range(64):
        for x in range(64):
            if not src[y, x, 3]: continue
            c = src[y, x, :3].astype(int); lum = c.mean() / 255.0
            sat = (c.max() - c.min()) / 255.0
            if sat < 0.10 and lum > 0.36:                     # the cult's grey flesh -> bled white
                out[y, x, :3] = ramp(BONE, (lum - 0.3) / 0.5)
            elif c[1] > c[0] + 20 and c[1] > c[2] + 10:       # the green eyes -> blank white
                out[y, x, :3] = (250, 246, 240)
            else:                                             # coat, hood, boots -> soaked red
                out[y, x, :3] = ramp(ROBE, lum * 1.9 + r.uniform(-0.04, 0.04))
    # arms wet to the elbow: the lower half of every arm face
    geo = json.load(open(os.path.join(ROOT, '..', 'models/entity/flayer.geo.json')))['geometry.btavillagers.flayer']
    geo = geo[0] if isinstance(geo, list) else geo
    for b in geo['bones']:
        if b['name'] not in ('rightArm', 'leftArm'): continue
        for cube in b.get('cubes', []):
            (w, h, d), (u, v) = cube['size'], cube['uv']
            w, h, d = int(w), int(h), int(d)
            x0, y0, x1, y1 = u, v + d, u + 2 * (w + d), v + d + h   # the strip of four side faces
            for y in range(y0 + h // 2 - 1, y1):
                for x in range(x0, x1):
                    if 0 <= x < 64 and 0 <= y < 64 and out[y, x, 3]:
                        t = (y - (y0 + h // 2 - 1)) / max(1, h // 2)
                        out[y, x, :3] = ramp(WET, 0.25 + 0.6 * t + r.uniform(-0.12, 0.12))
            for x in range(x0, x1, 3):                         # runs of blood up the sleeve
                for k in range(r.randrange(1, 4)):
                    yy = y0 + h // 2 - 2 - k
                    if 0 <= x < 64 and 0 <= yy < 64 and out[yy, x, 3]: out[yy, x, :3] = WET[1]
    return out

if __name__ == '__main__':
    Image.fromarray(skin()).save(os.path.join(ROOT, 'entity/cultist/blood_priest.png'))
    Image.fromarray(ct.egg((150, 10, 16), (244, 240, 232), 7)).save(os.path.join(ROOT, 'item/egg_blood_priest.png'))
    Image.fromarray(ct.egg((120, 40, 46), (40, 6, 10), 8)).save(os.path.join(ROOT, 'item/egg_filth.png'))
    a = Image.open(os.path.join(ROOT, 'entity/cultist/1.png')).resize((256, 256), Image.NEAREST)
    b = Image.fromarray(skin()).resize((256, 256), Image.NEAREST)
    sheet = Image.new('RGBA', (532, 256), (40, 40, 44, 255)); sheet.paste(a, (0, 0), a); sheet.paste(b, (276, 0), b)
    sheet.save('/tmp/foamtest/priest_skin.png'); print('written')
