"""The box portal: an open cardboard box, its flaps folded out, a purple swirl turning where its bottom should be.
Its card is the Cardboard's own (cardboard_art.py's tan), the swirl is an animated strip (16 frames), and the model
is plain JSON elements: a floor, four low walls, the swirl just under their rim, and four flaps."""
import os, json, math
import numpy as np
from PIL import Image
RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'btavillagers')
TX = os.path.join(RES, 'textures', 'block')
def load(n): return np.array(Image.open(os.path.join(TX, n + '.png')).convert('RGBA'))
def save(a, n): Image.fromarray(a.astype(np.uint8), 'RGBA').save(os.path.join(TX, n + '.png'))
side = load('cardboard_tan_side'); top = load('cardboard_tan_top')
def shade(a, k):
    b = a.copy(); b[..., :3] = np.clip(b[..., :3] * k, 0, 255); return b
# the outside of the walls: the tan box side, a band of brown tape along its top edge
outer = side.copy(); outer[0:2, :, :3] = (176, 150, 104); outer[2, :, :3] = (140, 112, 72)
inner = shade(side, 0.62)                                                # inside: in its own shadow
flap = top.copy(); flap[:, 0, :3] = np.clip(flap[:, 0, :3] * 0.8, 0, 255)
# the swirl: an Archimedean spiral of three purples turning inward, a few sparks winking
F = 16; strip = np.zeros((16 * F, 16, 4), np.uint8)
DK, MD, LT, GL = np.array([78, 16, 140]), np.array([150, 48, 214]), np.array([206, 112, 250]), np.array([250, 236, 255])
for f in range(F):
    t = f / F
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5; r = math.hypot(dx, dy) / 7.5; a = math.atan2(dy, dx) / (2 * math.pi)
            v = (r * 2.6 - a + t) % 1.0
            c = DK if v < 0.38 else MD if v < 0.72 else LT
            c = c * (0.62 + 0.38 * min(1.0, r * 1.25)) if r < 0.3 else c          # dark at its heart
            strip[f * 16 + y, x, :3] = np.clip(c, 0, 255); strip[f * 16 + y, x, 3] = 255
    for k, (sx, sy, ph) in enumerate(((4, 4, 0), (11, 6, 5), (6, 11, 10), (12, 12, 3))):
        if (f + ph) % 16 < 4:                                             # a spark, for four frames in sixteen
            strip[f * 16 + sy, sx, :3] = GL
            if (f + ph) % 16 in (1, 2):
                for ddx, ddy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    strip[f * 16 + sy + ddy, sx + ddx, :3] = (226, 196, 255)
save(outer, 'box_portal_side'); save(inner, 'box_portal_inner'); save(flap, 'box_portal_flap'); save(strip, 'box_portal_swirl')
with open(os.path.join(TX, 'box_portal_swirl.png.mcmeta'), 'w') as fh: fh.write('{\n  "animation": {\n    "frametime": 2\n  }\n}\n')
# ---- the model
def box(frm, to, faces, rot=None):
    e = {'from': list(frm), 'to': list(to), 'faces': faces}
    if rot: e['rotation'] = rot
    return e
def all6(tex, uvs=None):
    return {d: {'texture': tex, **({'uv': uvs[d]} if uvs and d in uvs else {})} for d in ('north', 'south', 'east', 'west', 'up', 'down')}
H = 10                                                                     # its walls' height (pixels)
E = []
E.append(box((1, 0, 1), (15, 1, 15), all6('#inner')))                     # the floor (under the swirl)
def wall(frm, to, out):
    f = {d: {'texture': '#inner', 'uv': [0, 16 - H, 16, 16]} for d in ('north', 'south', 'east', 'west')}
    f[out] = {'texture': '#side', 'uv': [0, 0, 16, H]}
    f['up'] = {'texture': '#flap', 'uv': [0, 0, 16, 1]}; f['down'] = {'texture': '#inner'}
    return box(frm, to, f)
E.append(wall((1, 0, 1), (15, H, 2), 'north')); E.append(wall((1, 0, 14), (15, H, 15), 'south'))
E.append(wall((1, 0, 2), (2, H, 14), 'west')); E.append(wall((14, 0, 2), (15, H, 14), 'east'))
E.append(box((2, 8.5, 2), (14, 8.75, 14), {'up': {'texture': '#swirl', 'uv': [2, 2, 14, 14]}}))       # the swirl
# the flaps, folded out and drooping a little: back and left long, front and right shorter
FL = lambda d: {k: {'texture': '#flap'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}
E.append(box((1, H - 0.5, -6), (15, H, 1), FL('n'), {'origin': [8, H, 1], 'axis': 'x', 'angle': 22.5}))
E.append(box((1, H - 0.5, 15), (15, H, 20), FL('s'), {'origin': [8, H, 15], 'axis': 'x', 'angle': -22.5}))
E.append(box((-6, H - 0.5, 1), (1, H, 15), FL('w'), {'origin': [1, H, 8], 'axis': 'z', 'angle': -22.5}))
E.append(box((15, H - 0.5, 1), (20, H, 15), FL('e'), {'origin': [15, H, 8], 'axis': 'z', 'angle': 22.5}))
model = {'ambientocclusion': False,
         'textures': {'side': 'btavillagers:block/box_portal_side', 'inner': 'btavillagers:block/box_portal_inner',
                      'flap': 'btavillagers:block/box_portal_flap', 'swirl': 'btavillagers:block/box_portal_swirl',
                      'particle': 'btavillagers:block/box_portal_side'},
         'elements': E}
with open(os.path.join(RES, 'models', 'block', 'cardboard', 'box_portal.json'), 'w') as fh: json.dump(model, fh, indent=1)
print('box portal art written')
