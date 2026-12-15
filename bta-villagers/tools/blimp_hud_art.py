"""The blimp's health, shown as little wooden boards instead of hearts while you fly one (the game's vehicle health
bar): two nailed planks of the gondola's wood, every state the bar asks for, at the hearts' own 9x9.

    python3 tools/blimp_hud_art.py -> textures/gui/sprites/hud/heart/vehicle/blimp/*.png
"""
import os
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/textures/gui/sprites/hud/heart/vehicle/blimp')
O, D = (40, 26, 16, 255), (52, 40, 34, 210)                          # outline, the empty's dark inside
W, G, H = (164, 120, 72, 255), (132, 94, 54, 255), (196, 152, 98, 255)   # plank, its grain, the lit top edge
S, B, N = (86, 56, 32, 255), (118, 82, 46, 255), (170, 172, 180, 255)    # the gap between the planks, the shadowed edge, nails
# the empty one: a board's outline, dark inside (the full sits in its middle 7x7)
EMPTY = [".#######.",
         "#ddddddd#",
         "#ddddddd#",
         "#ddddddd#",
         "#ddddddd#",
         "#ddddddd#",
         "#ddddddd#",
         "#ddddddd#",
         ".#######."]
# two planks of the gondola's wood, grained, nailed at the ends
FULL = [".........",
        ".hhhhhhh.",
        ".nwgwwnw.",
        ".wwwwgww.",
        ".sssssss.",
        ".wgwwwww.",
        ".nwwgwnw.",
        ".bbbbbbb.",
        "........."]
PAL = {'#': O, 'd': D, 'w': W, 'g': G, 'h': H, 's': S, 'b': B, 'n': N, '.': (0, 0, 0, 0)}
def img(rows): return np.array([[PAL[c] for c in r] for r in rows], np.uint8)
def blink(a, k=0.55):
    b = a.copy(); m = b[..., 3] > 0; b[m, :3] = (b[m, :3] * (1 - k) + 255 * k).astype(np.uint8); return b
def crop(a, cols=None, rows=None):
    b = a.copy(); keep = np.zeros(a.shape[:2], bool)
    keep[(rows[0] if rows else 0):(rows[1] + 1 if rows else 9), (cols[0] if cols else 0):(cols[1] + 1 if cols else 9)] = True
    b[~keep] = 0; return b
def main():
    os.makedirs(OUT, exist_ok=True)
    full, empty = img(FULL), img(EMPTY)
    halves = {'half': dict(cols=(1, 4)), 'half_flipped': dict(cols=(4, 7)), 'half_vertical': dict(rows=(4, 7)), 'half_vertical_flipped': dict(rows=(1, 4))}
    out = {'full': full, 'full_blinking': blink(full), 'container': empty, 'container_blinking': blink(empty, 0.45)}
    for n, kw in halves.items():
        out[n] = crop(full, **kw)
        out[n.replace('half', 'half_blinking')] = crop(blink(full), **kw)
    for n, a in out.items(): Image.fromarray(a).save(os.path.join(OUT, n + '.png'))
    sheet = Image.new('RGBA', (len(out) * 40, 40), (90, 120, 170, 255))
    for i, (n, a) in enumerate(out.items()):
        sheet.alpha_composite(Image.fromarray(empty).resize((36, 36), Image.NEAREST), (i * 40 + 2, 2))
        sheet.alpha_composite(Image.fromarray(a).resize((36, 36), Image.NEAREST), (i * 40 + 2, 2))
    sheet.save('/tmp/death/blimp_hud_icons.png'); print('%d blimp health boards written' % len(out))
if __name__ == '__main__':
    main()
