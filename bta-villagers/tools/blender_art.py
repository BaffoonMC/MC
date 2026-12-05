"""Art for the Flesh Blender: block textures, the Flesh Paste item, the screen, and its block models.

python3 tools/blender_art.py
  textures/block/blender_*.png, textures/item/flay_flesh_paste.png, textures/gui/blender.png,
  models/block/blender/{idle,active}_{north,south,east,west}.json
"""
import json, math, os, random
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers')
def save(a, path):
    p = os.path.join(ROOT, path); os.makedirs(os.path.dirname(p), exist_ok=True)
    Image.fromarray(np.asarray(a, np.uint8)).save(p)

def shaded(w, h, base, hi, lo):
    a = np.zeros((h, w, 4), np.uint8); a[...] = list(base) + [255]
    a[0, :, :3] = hi; a[:, 0, :3] = hi; a[-1, :, :3] = lo; a[:, -1, :3] = lo
    return a

PASTE = [(150, 58, 64), (184, 88, 94), (208, 116, 118), (230, 150, 148)]

def paste():
    r = random.Random(11); a = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            n = math.sin(x * 0.9 + y * 0.4) + math.cos(y * 0.8 - x * 0.5) + r.uniform(-0.7, 0.7)
            a[y, x] = list(PASTE[0] if n < -1.2 else PASTE[1] if n < -0.1 else PASTE[2] if n < 1.0 else PASTE[3]) + [255]
    for x, y in ((3, 4), (11, 2), (7, 12), (13, 10)): a[y, x] = [238, 222, 200, 255]
    for x, y in ((5, 8), (12, 6), (2, 13), (9, 3)): a[y, x] = [128, 40, 48, 255]
    return a

def glass():
    """vanilla-style glass: pale frame, two glints, clear in the middle"""
    a = np.zeros((16, 16, 4), np.uint8); edge = [216, 238, 244, 255]; glint = [236, 248, 252, 255]
    a[0, :] = a[15, :] = a[:, 0] = a[:, 15] = edge
    for k in range(5): a[2 + k, 12 - k] = glint
    for k in range(2): a[11 + k, 4 - k] = glint
    return a

def steel():
    """the base: brushed steel with a bevel, a bit like the game's iron and steel blocks"""
    r = random.Random(5); a = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = 168 + (6 if y % 4 == 1 else 0) - (8 if y % 4 == 3 else 0) + r.randint(-5, 5)
            a[y, x] = [v, v, v + 4, 255]
    a[0, :, :3] = 214; a[:, 0, :3] = 208; a[15, :, :3] = 104; a[:, 15, :3] = 112
    return a

def lid():
    r = random.Random(6); a = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            v = 76 + r.randint(-7, 7); a[y, x] = [v, v, v + 3, 255]
    a[0, :, :3] = 110; a[:, 0, :3] = 104; a[15, :, :3] = 44; a[:, 15, :3] = 48
    return a

def blade(): return shaded(16, 16, (214, 220, 228), (244, 246, 250), (146, 152, 162))
def button(): return shaded(16, 16, (178, 36, 36), (224, 86, 74), (112, 20, 22))
def button_lit():
    a = shaded(16, 16, (236, 64, 52), (255, 150, 120), (150, 30, 26)); return a
def button_dark(): return shaded(16, 16, (70, 70, 74), (110, 110, 114), (40, 40, 44))
def eye():
    a = shaded(16, 16, (234, 230, 224), (248, 246, 242), (190, 186, 180)); a[5:11, 5:11, :3] = (46, 120, 60); a[7:9, 7:9, :3] = (16, 40, 20)
    return a

def paste_item():
    a = np.zeros((16, 16, 4), np.uint8)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) / 5.5) ** 2 + ((y - 9) / 4.2) ** 2 + 0.15 * math.sin(x * 1.7 + y)
            if d < 1:
                c = PASTE[3] if (x < 7 and y < 8) else PASTE[2] if d < .55 else PASTE[1] if d < .85 else PASTE[0]
                a[y, x] = list(c) + [255]
    for (x, y), c in (((9, 9), (236, 220, 200)), ((10, 9), (236, 220, 200)), ((5, 11), PASTE[0]), ((8, 12), PASTE[0]), ((7, 14), PASTE[0]), ((7, 15), PASTE[0])):
        a[y, x] = list(c) + [255]
    return a

# ---------- animation strips (16 x 16*N, with a .mcmeta) for the running blender ----------
FRAMES = 16

def paste_churn():
    """the paste on the jar walls, swirling round: scrolls sideways a pixel a frame and heaves up and down"""
    base = paste(); out = np.zeros((16 * FRAMES, 16, 4), np.uint8)
    for f in range(FRAMES):
        dy = int(round(math.sin(2 * math.pi * f / FRAMES * 2)))
        out[f * 16:(f + 1) * 16] = np.roll(np.roll(base, f, axis=1), dy, axis=0)
    return out

def vortex():
    """the paste's surface seen from above: a spiral of paste turning, the blades whirling and bits orbiting"""
    out = np.zeros((16 * FRAMES, 16, 4), np.uint8)
    r = random.Random(3)
    for f in range(FRAMES):
        t = f / FRAMES; a = np.zeros((16, 16, 4), np.uint8)
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 7.5; rad = math.hypot(dx, dy); ang = math.atan2(dy, dx)
                arm = math.sin(2 * ang + rad * 0.9 - 2 * math.pi * t * 2)       # two spiral arms, wound in
                c = PASTE[3] if arm > 0.6 else PASTE[2] if arm > -0.2 else PASTE[1] if arm > -0.8 else PASTE[0]
                if rad < 1.6: c = (110, 34, 40)                                  # the dip in the middle
                a[y, x] = list(c) + [255]
        for k in range(4):                                                       # blades: a turn a loop, with a smear behind
            ang = 2 * math.pi * (t + k / 4)
            for trail, col in ((0.0, (230, 234, 240)), (-0.35, (196, 150, 150))):
                for rr in np.linspace(1.2, 5.2, 9):
                    x = int(round(7.5 + rr * math.cos(ang + trail))); y = int(round(7.5 + rr * math.sin(ang + trail)))
                    if 0 <= x < 16 and 0 <= y < 16 and (trail == 0 or tuple(a[y, x, :3]) != (230, 234, 240)): a[y, x] = list(col) + [255]
        a[7:9, 7:9] = [150, 156, 166, 255]                                          # the hub
        for k, (col, rr, size) in enumerate((((236, 232, 224), 5.6, 2), ((46, 120, 60), 5.6, 1), ((198, 140, 112), 4.2, 1), ((238, 222, 200), 3.2, 1))):
            ang = 2 * math.pi * (t + (0.0 if k < 2 else 0.4 + 0.3 * k))             # the eye (with its iris), a finger, a fleck
            x = int(round(7.5 + rr * math.cos(ang))); y = int(round(7.5 + rr * math.sin(ang)))
            for yy in range(y, y + size):
                for xx in range(x, x + size):
                    if 0 <= xx < 16 and 0 <= yy < 16: a[yy, xx] = list(col) + [255]
        out[f * 16:(f + 1) * 16] = a
    return out

def save_anim(a, path, frametime=1):
    save(a, path)
    with open(os.path.join(ROOT, path + '.mcmeta'), 'w') as fh:
        json.dump({'animation': {'frametime': frametime}}, fh, indent=1)

# ---------- the screen: the furnace's layout, drawn fresh in the game's GUI style ----------
BG, HI, LO, OUT = (198, 198, 198), (255, 255, 255), (85, 85, 85), (0, 0, 0)
SLOT_IN, SLOT_HI, SLOT_LO = (139, 139, 139), (55, 55, 55), (255, 255, 255)

def gui():
    a = np.zeros((256, 256, 4), np.uint8)
    W, H = 176, 166
    a[0:H, 0:W] = list(BG) + [255]
    a[0, 2:W - 2] = a[H - 1, 2:W - 2] = list(OUT) + [255]; a[2:H - 2, 0] = a[2:H - 2, W - 1] = list(OUT) + [255]
    a[1, 1] = a[1, W - 2] = a[H - 2, 1] = a[H - 2, W - 2] = list(OUT) + [255]
    a[1, 2:W - 3] = a[2, 2:W - 3] = list(HI) + [255]; a[2:H - 3, 1] = a[2:H - 3, 2] = list(HI) + [255]
    a[H - 2, 3:W - 2] = a[H - 3, 3:W - 2] = list(LO) + [255]; a[3:H - 2, W - 2] = a[3:H - 2, W - 3] = list(LO) + [255]
    a[0:2, 0:2, 3] = 0; a[0, 0:3, 3] = 0; a[0:3, 0, 3] = 0                       # the rounded corners
    a[0, W - 3:W, 3] = 0; a[0:3, W - 1, 3] = 0; a[1, W - 1, 3] = 0
    a[H - 1, 0:3, 3] = 0; a[H - 3:H, 0, 3] = 0; a[H - 1, W - 3:W, 3] = 0; a[H - 3:H, W - 1, 3] = 0
    def slot(x, y, s=18):
        a[y:y + s, x:x + s] = list(SLOT_IN) + [255]
        a[y, x:x + s - 1] = list(SLOT_HI) + [255]; a[y:y + s - 1, x] = list(SLOT_HI) + [255]
        a[y + s - 1, x + 1:x + s] = list(SLOT_LO) + [255]; a[y + 1:y + s, x + s - 1] = list(SLOT_LO) + [255]
    for row in range(3):
        for col in range(9): slot(7 + col * 18, 83 + row * 18)
    for col in range(9): slot(7 + col * 18, 141)
    slot(55, 16); slot(55, 52); slot(111, 30, 26)                                 # carcass, redstone, paste
    # a faint ghost of what goes in each slot
    for (x, y) in ((58, 19),):                                                     # a little carcass shape
        for yy in range(12):
            for xx in range(12):
                if (xx - 6) ** 2 / 25 + (yy - 6) ** 2 / 30 < 1 and (xx + yy) % 2 == 0: a[y + yy, x + xx, :3] = (150, 130, 130)
    for (x, y) in ((59, 56),):                                                     # a redstone pinch
        for yy, xx in ((4, 5), (5, 4), (5, 6), (6, 5), (7, 7), (8, 6), (6, 8), (9, 4)): a[y + yy, x + xx, :3] = (150, 120, 120)
    # the empty arrow (79,34) and empty power spark (56,36), with the full versions at u=176
    arrow = ['000000000000000011100000', '000000000000000011110000', '000000000000000011111000', '111111111111111111111100',
             '111111111111111111111110', '111111111111111111111111', '111111111111111111111110', '111111111111111111111100',
             '000000000000000011111000', '000000000000000011110000', '000000000000000011100000']
    for yy, row in enumerate(arrow):
        for xx, ch in enumerate(row):
            if ch == '1':
                a[34 + 3 + yy, 79 + xx] = [139, 139, 139, 255]
                a[14 + 3 + yy, 176 + xx] = list((214, 70, 76) if (yy in (0, 3, 8) or xx >= 16 and yy < 3) else (184, 40, 48)) + [255]
                if yy == 4: a[14 + 3 + yy, 176 + xx] = [240, 140, 140, 255]
    spark = ['00000110000000', '00001110000000', '00011100000000', '00111111110000', '01111111100000', '00000111000000',
             '00001110000000', '00011100000000', '00111111100000', '00011111000000', '00000111000000', '00000110000000',
             '00000100000000', '00000000000000']
    for yy, row in enumerate(spark):
        for xx, ch in enumerate(row):
            if ch == '1':
                a[36 + yy, 56 + xx] = [139, 139, 139, 255]
                a[0 + yy, 176 + xx] = list((255, 70, 60) if (xx + yy) % 3 else (255, 170, 140)) + [255]
    return a

# ---------- block models (dragonfly JSON): steel base, glass jar, lid; paste and bits when running ----------
def el(frm, to, tex, faces=None, uvfull=False, skip=(), fullfaces=()):
    sides = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}
    out = {}
    for s, (i, j) in sides.items():
        if s in skip: continue
        if uvfull or s in fullfaces: uv = [0, 0, 16, 16]
        else:
            w, h = to[i] - frm[i], to[j] - frm[j]
            u0 = (16 - w) / 2; v0 = (16 - h) / 2
            uv = [u0, v0, u0 + w, v0 + h]
        out[s] = {'uv': uv, 'texture': '#' + ((faces or {}).get(s, tex))}
    return {'from': frm, 'to': to, 'faces': out}

def rot_el(e, facing):
    """turn an element about the block's middle so the buttons face `facing` (the design faces north)"""
    k = {'north': 0, 'east': 1, 'south': 2, 'west': 3}[facing]
    f, t = list(e['from']), list(e['to'])
    for _ in range(k):                                   # quarter turn clockwise seen from above: (x, z) -> (16 - z, x)
        f, t = [16 - t[2], f[1], f[0]], [16 - f[2], t[1], t[0]]
    turn = ['north', 'east', 'south', 'west']
    faces = {}
    for s, v in e['faces'].items():
        faces[turn[(turn.index(s) + k) % 4] if s in turn else s] = v
    return {'from': f, 'to': t, 'faces': faces}

def model(active, facing):
    E = [
        el([2, 0, 2], [14, 5, 14], 'steel'),
        el([5, 2, 1.5], [7, 4, 2], 'button_lit' if active else 'button'),
        el([9, 2, 1.5], [11, 4, 2], 'button_dark'),
        el([3, 15, 3], [13, 16, 13], 'lid'), el([7, 16, 7], [9, 17, 9], 'lid'),
        el([7.5, 5, 7.5], [8.5, 6.5, 8.5], 'blade'),
    ]
    if active:
        E += [el([3.5, 5, 3.5], [12.5, 9.5, 12.5], 'paste_churn', faces={'up': 'vortex', 'down': 'paste'}, fullfaces=('up',))]
    else:
        E += [el([3.5, 5, 3.5], [12.5, 6.5, 12.5], 'paste'),
              el([4.5, 6.5, 7.5], [11.5, 7, 8.5], 'blade'), el([7.5, 6.5, 4.5], [8.5, 7, 11.5], 'blade')]
    E.append(el([3, 5, 3], [13, 15, 13], 'glass', uvfull=True))
    tex = {n: 'btavillagers:block/blender_' + n for n in ('steel', 'lid', 'glass', 'paste', 'blade', 'button', 'button_lit', 'button_dark', 'eye', 'paste_churn', 'vortex')}
    tex['particle'] = tex['steel']
    return {'ambientocclusion': False, 'textures': tex, 'elements': [rot_el(e, facing) for e in E]}

if __name__ == '__main__':
    for n, f in (('steel', steel), ('lid', lid), ('glass', glass), ('paste', paste), ('blade', blade), ('button', button),
                 ('button_lit', button_lit), ('button_dark', button_dark), ('eye', eye)):
        save(f(), 'textures/block/blender_%s.png' % n)
    save(paste_item(), 'textures/item/flay_flesh_paste.png')
    save_anim(paste_churn(), 'textures/block/blender_paste_churn.png')
    save_anim(vortex(), 'textures/block/blender_vortex.png')
    save(gui(), 'textures/gui/blender.png')
    for active in (False, True):
        for facing in ('north', 'south', 'east', 'west'):
            p = os.path.join(ROOT, 'models/block/blender/%s_%s.json' % ('active' if active else 'idle', facing))
            os.makedirs(os.path.dirname(p), exist_ok=True)
            with open(p, 'w') as fh: json.dump(model(active, facing), fh, indent=1)
    print('written')
