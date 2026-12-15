"""The Cardboard: textures and block models for its boxes, and the Packing Slip that posts you there.

    python3 tools/cardboard_art.py -> textures/block/cardboard_*.png, models/block/cardboard/*.json,
                                      textures/item/packing_slip.png

All hand-drawn here at 16x16, the game's own size: corrugated board in three shades, a strip of brown tape over
each box's top, the flaps' seam round its sides, and on one kind a shipping label.
"""
import os, json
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

if __name__ == '__main__':
    main()
