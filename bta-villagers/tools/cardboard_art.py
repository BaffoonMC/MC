"""The Cardboard: textures and block models for its boxes, and the Packing Slip that posts you there.

    python3 tools/cardboard_art.py -> textures/block/cardboard_*.png, models/block/cardboard/*.json,
                                      textures/item/packing_slip.png

All hand-drawn here at 16x16, the game's own size: corrugated board in three shades, a strip of brown tape over
each box's top, the flaps' seam round its sides, and on one kind a shipping label.
"""
import os, sys, json
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')

SHADES = {'tan': (206, 168, 120), 'light': (224, 198, 156), 'pink': (210, 170, 158)}
TAPE = (168, 120, 70)

def board(base, seed):
    """corrugated card: a little grain, and the faint lines of the fluting inside it"""
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    c = np.array(base) + r.integers(-5, 6, (16, 16, 1))
    c[:, ::4] = c[:, ::4] - 7                                                     # the flutes, showing through
    T[..., :3] = np.clip(c, 0, 255)
    return T

def edge(T, k=0.82):
    """a box's edges, a shade darker, so stacked boxes read as boxes"""
    T[0, :, :3] = (T[0, :, :3] * k).astype(np.uint8); T[15, :, :3] = (T[15, :, :3] * k).astype(np.uint8)
    T[:, 0, :3] = (T[:, 0, :3] * k).astype(np.uint8); T[:, 15, :3] = (T[:, 15, :3] * k).astype(np.uint8)
    return T

def box_top(base, seed):
    T = edge(board(base, seed))
    T[7:9, :, :3] = (T[7:9, :, :3] * 0.7).astype(np.uint8)                         # the flaps meet down the middle
    T[6:10, 1:15, :3] = TAPE; T[6, 1:15, :3] = (190, 140, 86); T[9, 1:15, :3] = (140, 98, 56)   # taped shut
    T[6:10, 1:15:5, :3] = (150, 106, 62)
    return T

def box_side(base, seed):
    T = edge(board(base, seed))
    T[3, 1:15, :3] = (T[3, 1:15, :3] * 0.78).astype(np.uint8)                       # where the top flaps fold down
    T[1:4, 7:9, :3] = TAPE                                                         # the tape's end, over the edge
    return T

def box_label(base, seed):
    T = box_side(base, seed)
    T[7:13, 3:11, :3] = (236, 232, 220); T[7, 3:11, :3] = (210, 204, 190)          # a shipping label
    for y in (8, 10): T[y, 4:10:2, :3] = (90, 86, 96); T[y, 5:10:2, :3] = (140, 136, 146)   # scrawled address
    T[12, 4:8, :3] = (120, 116, 126)
    T[8:12, 12, :3] = (60, 110, 70); T[8, 11:14, :3] = (60, 110, 70)              # an arrow, this way up
    return T

def plain(base, seed):
    T = board(base, seed)
    T[::8, :, :3] = (T[::8, :, :3] * 0.85).astype(np.uint8)                        # sheets of card, laid flat
    return T

def bottom(base, seed):
    T = edge(board(base, seed))
    T[7:9, :, :3] = (T[7:9, :, :3] * 0.7).astype(np.uint8)
    return T

def slip():
    """the Packing Slip: a paper label with a box drawn on it, a few lines of writing, and postage"""
    T = np.zeros((16, 16, 4), np.uint8)
    T[2:14, 1:15] = (238, 234, 222, 255)
    T[2, 1:15, :3] = (210, 204, 190); T[13, 1:15, :3] = (196, 188, 172); T[2:14, 14, :3] = (200, 194, 180)
    T[4:9, 3:8, :3] = (206, 168, 120); T[4, 3:8, :3] = (168, 120, 70); T[4:9, 5, :3] = (168, 120, 70)   # a box
    T[4:9, 3, :3] = (150, 116, 80); T[8, 3:8, :3] = (150, 116, 80)
    T[4:7, 10:13, :3] = (150, 50, 160); T[5, 11, :3] = (240, 220, 250)            # a purple stamp
    for y in (10, 12): T[y, 3:13:2, :3] = (90, 86, 96)
    T[1:3, 6:10] = (168, 120, 70, 255)                                            # taped on
    return T

def main():
    tex = os.path.join(RES, 'textures/block'); mdl = os.path.join(RES, 'models/block/cardboard'); os.makedirs(mdl, exist_ok=True)
    seed = 1
    for name, base in SHADES.items():
        for part, fn in (('top', box_top), ('side', box_side), ('bottom', bottom)):
            Image.fromarray(fn(base, seed)).save(os.path.join(tex, 'cardboard_%s_%s.png' % (name, part))); seed += 1
        json.dump({'parent': 'minecraft:block/cube_bottom_top', 'textures': {
            'top': 'btavillagers:block/cardboard_%s_top' % name, 'bottom': 'btavillagers:block/cardboard_%s_bottom' % name,
            'side': 'btavillagers:block/cardboard_%s_side' % name, 'particle': 'btavillagers:block/cardboard_%s_side' % name}},
            open(os.path.join(mdl, 'box_%s.json' % name), 'w'), indent=1)
    Image.fromarray(box_label(SHADES['tan'], 40)).save(os.path.join(tex, 'cardboard_label_side.png'))
    json.dump({'parent': 'minecraft:block/cube_bottom_top', 'textures': {
        'top': 'btavillagers:block/cardboard_tan_top', 'bottom': 'btavillagers:block/cardboard_tan_bottom',
        'side': 'btavillagers:block/cardboard_label_side', 'particle': 'btavillagers:block/cardboard_label_side'}},
        open(os.path.join(mdl, 'box_label.json'), 'w'), indent=1)
    Image.fromarray(plain(SHADES['light'], 50)).save(os.path.join(tex, 'cardboard_plain.png'))
    json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'btavillagers:block/cardboard_plain', 'particle': 'btavillagers:block/cardboard_plain'}},
              open(os.path.join(mdl, 'plain.json'), 'w'), indent=1)
    Image.fromarray(slip()).save(os.path.join(RES, 'textures/item/packing_slip.png'))
    print('cardboard art written')

# ---------- the big boxes: walls of card in three kinds, packing tape, printed marks, packing peanuts ----------
CARDS = {'tan': (204, 166, 118), 'kraft': (170, 124, 78), 'white': (228, 224, 214)}

def wall(base, seed):
    """a stretch of a big box's side: no edges, so a wall of them reads as one sheet; the flutes faint and upright"""
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    c = np.array(base) + r.integers(-4, 5, (16, 16, 1))
    c[:, 1::4] = c[:, 1::4] - 5
    for _ in range(3):                                                           # a scuff or two
        y, x = r.integers(0, 16, 2); c[y, x:x + 2] -= 9
    T[..., :3] = np.clip(c, 0, 255)
    return T

def tape(seed):
    """brown packing tape: glossy, a little wrinkled, a light catching it"""
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    c = np.array((170, 120, 66)) + r.integers(-3, 4, (16, 16, 1))
    for i in range(16):                                                          # the sheen, slanting across
        for j in range(16):
            k = (i + j) % 16
            if k in (3, 4): c[i, j] += 22
            elif k == 5: c[i, j] += 10
    for y in (6, 11): c[y, :] -= 12                                              # wrinkles
    c[:, ::7] -= 4
    T[..., :3] = np.clip(c, 0, 255)
    return T

def print_up(seed):
    """'this way up': two arrows over a bar, printed in black"""
    T = wall(CARDS['tan'], seed); ink = (48, 42, 40)
    for ax in (3, 9):
        T[4:11, ax + 1:ax + 3, :3] = ink                                         # shafts
        for k in range(3): T[4 + k, ax + 1 - k:ax + 3 + k, :3] = ink             # heads
    T[12:14, 2:14, :3] = ink
    return T

def print_fragile(seed):
    """'fragile': a red glass with a crack through it"""
    T = wall(CARDS['tan'], seed); ink = (168, 40, 36)
    T[2, 4:12, :3] = ink; T[3:7, 4, :3] = ink; T[3:7, 11, :3] = ink             # the bowl
    T[7, 5:11, :3] = ink; T[8, 6:10, :3] = ink
    T[9:12, 7:9, :3] = ink                                                       # the stem
    T[12, 5:11, :3] = ink; T[13, 4:12, :3] = ink                                 # the foot
    for y, x in ((3, 8), (4, 7), (5, 8), (6, 7), (7, 8)): T[y, x, :3] = ink      # the crack
    return T

def peanuts(seed):
    """packing peanuts: little cream curls heaped in the shadow of each other"""
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    T[..., :3] = (168, 158, 132)
    curls = [((0, 0), (1, 0), (2, 1), (2, 2)), ((0, 2), (0, 1), (1, 0), (2, 0), (3, 1)), ((0, 0), (0, 1), (1, 2), (2, 2), (2, 1))]
    for _ in range(26):
        y, x = r.integers(-1, 16, 2); sh = curls[r.integers(0, 3)]
        for dy, dx in sh:
            yy, xx = (y + dy) % 16, (x + dx) % 16
            T[yy, xx, :3] = (240, 234, 214) if dy == 0 else (222, 214, 192)
            T[(yy + 1) % 16, xx, :3] = np.minimum(T[(yy + 1) % 16, xx, :3], (196, 186, 160))
    return T

def more():
    tex = os.path.join(RES, 'textures/block'); mdl = os.path.join(RES, 'models/block/cardboard')
    out = {}
    for k, (name, base) in enumerate(CARDS.items()): out['cardboard_card_' + name] = (wall(base, 70 + k), 'card_' + name)
    out['packing_tape'] = (tape(80), 'packing_tape')
    out['cardboard_print_up'] = (print_up(81), 'print_up')
    out['cardboard_print_fragile'] = (print_fragile(82), 'print_fragile')
    out['packing_peanuts'] = (peanuts(83), 'packing_peanuts')
    for texname, (img, model) in out.items():
        Image.fromarray(img).save(os.path.join(tex, texname + '.png'))
        json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'btavillagers:block/' + texname, 'particle': 'btavillagers:block/' + texname}},
                  open(os.path.join(mdl, model + '.json'), 'w'), indent=1)
    print('big-box art written')

# ---------- the plazas: pale cards (each with a darker edge shade), steps, labels, a green UP, purple haze ----------
PALE = {'cream': (236, 222, 190), 'sand': (222, 200, 160), 'blush': (232, 206, 196), 'grey': (214, 206, 192)}

def pale_face(base, seed, k=1.0):
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    b = np.array(base, float) * k
    if k < 1.0: b = b * 0.85 + np.array((120, 88, 66)) * 0.15                    # the edge shade leans brown, like an inked line
    c = b + r.integers(-3, 4, (16, 16, 1))
    c[:, 2::4] -= 3
    T[..., :3] = np.clip(c, 0, 255)
    return T

def step_tex(seed):
    T = pale_face(PALE['cream'], seed)
    e = pale_face(PALE['cream'], seed + 1, 0.72)
    T[12:16] = e[12:16]                                                          # the lip of each step
    T[11, :, :3] = (T[11, :, :3] * 0.93).astype(np.uint8)
    return T

def label_tex(seed):
    T = pale_face(PALE['cream'], seed)
    T[4:12, 3:13, :3] = (246, 244, 238); T[11, 3:13, :3] = (214, 210, 200); T[4:12, 12, :3] = (222, 218, 208)
    for x in range(4, 12): T[5:8, x, :3] = (40, 38, 40) if x % 2 == 0 or x in (5, 9) else (246, 244, 238)   # a barcode
    T[9, 4:11, :3] = (150, 146, 150)                                             # a line of writing
    return T

FONT = {'U': ['101', '101', '101', '101', '111'], 'P': ['111', '101', '111', '100', '100']}
def up_tex(seed):
    T = pale_face(PALE['cream'], seed); g = (62, 140, 72)
    T[2:7, 7:9, :3] = g                                                          # an arrow
    for k in range(3): T[2 + k, 7 - k:9 + k, :3] = g
    for i, ch in enumerate('UP'):
        for y, row in enumerate(FONT[ch]):
            for x, v in enumerate(row):
                if v == '1': T[9 + y, 4 + i * 5 + x, :3] = g
    return T

def haze_tex(seed):
    r = np.random.default_rng(seed)
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    c = np.array((118, 62, 158)) + r.integers(-6, 7, (16, 16, 1))
    m = r.random((16, 16)); c[m > 0.9] += 26; c[m < 0.08] -= 20
    T[..., :3] = np.clip(c, 0, 255)
    return T

def pale():
    tex = os.path.join(RES, 'textures/block'); mdl = os.path.join(RES, 'models/block/cardboard')
    out = {}
    for k, (name, base) in enumerate(PALE.items()):
        out['card_' + name] = pale_face(base, 90 + k)
        out['card_' + name + '_edge'] = pale_face(base, 95 + k, 0.8)
    out['card_step'] = step_tex(100); out['card_label'] = label_tex(101); out['card_print_up_green'] = up_tex(102); out['purple_haze'] = haze_tex(103)
    for name, img in out.items():
        Image.fromarray(img).save(os.path.join(tex, 'cardboard_' + name + '.png'))
        json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'btavillagers:block/cardboard_' + name, 'particle': 'btavillagers:block/cardboard_' + name}},
                  open(os.path.join(mdl, name + '.json'), 'w'), indent=1)
    print('plaza art written')

if __name__ == '__main__':
    if '--pale' in sys.argv: pale(); sys.exit()
    main() if '--more' not in sys.argv else None
    more()
    pale()
