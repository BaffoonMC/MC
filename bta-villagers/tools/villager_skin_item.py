"""The Villager Skin item: a small scrap of villager hide, shaded like the game's leather.

python3 tools/villager_skin_item.py  ->  src/main/resources/assets/btavillagers/textures/item/flay_villager_skin.png
"""
import os
import random
from PIL import Image
import numpy as np

SCRAP = ['................','................','................','................','......###.......','....#######.....',
         '...#########....','..###########...','...##########...','....########....','.....######.....','......#..##.....',
         '................','................','................','................']

TONE = {'light': [(116, 76, 58), (150, 104, 82), (176, 128, 103), (192, 143, 117), (212, 165, 138)],
        'dark':  [(92, 58, 44), (124, 84, 64), (148, 104, 80), (164, 118, 92), (184, 136, 108)]}
UNDER = [(150, 70, 66), (180, 96, 88), (204, 124, 112)]   # the raw pink underside

def hide(rows, seed, tone='light', freckles=True, raw_edge=True):
    r = random.Random(seed)
    m = np.array([[c != '.' for c in row] for row in rows])
    under = np.array([[c in 'c' for c in row] for row in rows])
    fold = np.array([[c == 'f' for c in row] for row in rows])
    P = TONE[tone]
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    def inside(x, y): return 0 <= x < 16 and 0 <= y < 16 and m[y, x]
    for y in range(16):
        for x in range(16):
            if not m[y, x]: continue
            edge = not all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if under[y, x]:
                c = UNDER[2] if not inside(x + 1, y + 1) is False and inside(x - 1, y - 1) else UNDER[1]
                if edge: c = UNDER[0]
            elif edge:
                c = P[0]
            else:
                lit = not inside(x - 1, y - 1) or not inside(x - 1, y) or not inside(x, y - 1)
                dark = not inside(x + 1, y + 1) or not inside(x + 1, y) or not inside(x, y + 1)
                n = r.random()
                c = P[4] if lit else P[1] if dark else (P[2] if n < .4 else P[3] if n < .85 else P[4])
                if fold[y, x]: c = P[3] if y == min(yy for yy in range(16) if fold[yy, x]) else P[2]
            im.putpixel((x, y), c + (255,))
    # the fold's crease and shadow
    for y in range(16):
        for x in range(16):
            if fold[y, x] and (y + 1 < 16 and not fold[y + 1, x]) and m[y, x]:
                im.putpixel((x, y), P[1] + (255,))
    if freckles:
        for _ in range(4):
            x, y = r.randrange(16), r.randrange(16)
            if m[y, x] and not under[y, x] and im.getpixel((x, y))[:3] in (P[2], P[3]):
                im.putpixel((x, y), P[1] + (255,))
    if raw_edge:
        # a few raw pink pixels where it was cut, along the lowest edge pixels
        bottoms = [(x, max(y for y in range(16) if m[y, x])) for x in range(16) if m[:, x].any()]
        for x, y in r.sample(bottoms, min(3, len(bottoms))):
            if not under[y, x]: im.putpixel((x, y), UNDER[0] + (255,))
    return im


if __name__ == '__main__':
    out = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/item/flay_villager_skin.png')
    hide(SCRAP, 81, 'light').save(out)
    print('written')
