"""Textures for the villager flesh blocks, 16x16 in the vanilla style: hand-placed pixel maps over a little noise.

  flesh_block   raw villager flesh, marbled with fat
  flesh_eye     a closed villager eye sunk into the flesh
  stitched_skin villager skin patches sewn together
  stitched_face the same, sewn into a villager's face: brow, eyes stitched shut, the nose, a mouth sewn closed

python3 tools/flesh_blocks.py  ->  src/main/resources/assets/btavillagers/textures/block/flesh_*.png
"""
import os
import random
from PIL import Image

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/block')

FLESH = [(122, 26, 32), (146, 36, 41), (168, 46, 50), (188, 56, 60), (204, 70, 72)]
FAT = [(214, 190, 168), (232, 214, 194), (244, 232, 214)]
SKIN = [(160, 112, 88), (172, 124, 99), (186, 136, 111), (196, 147, 121), (208, 160, 133)]
THREAD = (52, 36, 34)
THREAD_HI = (92, 70, 62)


def jitter(c, r, d=5):
    k = r.randint(-d, d)
    return tuple(max(0, min(255, v + k)) for v in c)


def flesh(seed=1):
    """Marbled raw flesh, tiling: the fat veins are sines with a 16-pixel period."""
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    import math
    for y in range(16):
        for x in range(16):
            n = r.random()
            c = FLESH[2] if n < 0.45 else FLESH[3] if n < 0.75 else FLESH[1] if n < 0.92 else FLESH[4]
            im.putpixel((x, y), jitter(c, r, 4) + (255,))
    for y in range(16):                                          # muscle fibre: darker streaks along x
        if y % 4 == 1:
            for x in range(16):
                if r.random() < 0.55: im.putpixel((x, y), jitter(FLESH[1], r, 3) + (255,))
    for y0, a, ph, gap in ((4, 2.0, 0.0, (6, 8)), (12, 1.5, 2.6, (13, 15))):   # two thin, broken fat veins
        for x in range(16):
            if gap[0] <= x <= gap[1]: continue
            y = int(round(y0 + a * math.sin(2 * math.pi * x / 16 + ph))) % 16
            im.putpixel((x, y), jitter(FAT[1] if x % 3 else FAT[2], r, 3) + (255,))
            im.putpixel((x, (y + 1) % 16), jitter(FLESH[1], r, 3) + (255,))   # shadow under the fat
    for x, y in ((2, 8), (9, 9), (13, 7), (5, 1)):               # flecks of fat
        im.putpixel((x, y), jitter(FAT[0], r, 3) + (255,))
    for _ in range(7):                                            # dark pits
        x, y = r.randrange(16), r.randrange(16)
        if im.getpixel((x, y))[0] < 200 and im.getpixel((x, y))[1] < 100:
            im.putpixel((x, y), jitter(FLESH[0], r, 3) + (255,))
    return im


def skin(seed=2, seams=True):
    """Patchwork villager skin: four patches in slightly different tones, sewn along the seams."""
    r = random.Random(seed)
    im = Image.new('RGBA', (16, 16))
    def patch(x, y):
        if y < 7: return 0 if x < 10 else 1
        return 2 if x < 5 else 3
    tones = [SKIN[2], SKIN[3], SKIN[1], SKIN[2]]
    for y in range(16):
        for x in range(16):
            c = tones[patch(x, y)]
            n = r.random()
            if n < 0.18: c = tuple(v - 8 for v in c)
            elif n < 0.3: c = tuple(v + 7 for v in c)
            im.putpixel((x, y), jitter(c, r, 3) + (255,))
    if seams:
        sew(im, [(x, 7) for x in range(16)], 'h', r)              # across the middle
        sew(im, [(10, y) for y in range(0, 7)], 'v', r)            # upper patches
        sew(im, [(5, y) for y in range(8, 16)], 'v', r)            # lower patches
    return im


def sew(im, line, axis, r):
    """A seam: a dark crease with thread stitches crossing it every other pixel."""
    for i, (x, y) in enumerate(line):
        im.putpixel((x, y), jitter((146, 92, 76), r, 4) + (255,))
        if i % 3 == 1:
            im.putpixel((x, y), THREAD + (255,))
            for s in (-1, 1):
                px, py = (x, y + s) if axis == 'h' else (x + s, y)
                if 0 <= px < 16 and 0 <= py < 16 and r.random() < 0.8:
                    im.putpixel((px, py), (THREAD_HI if s < 0 else THREAD) + (255,))


def draw(im, rows, pal):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal and pal[ch] is not None:
                im.putpixel((x, y), pal[ch] + (255,))


def flesh_eye():
    im = flesh(3)
    rows = [
        '................',
        '................',
        '................',
        '................',
        '....dddddddd....',
        '..ddSSSSSSSSdd..',
        '.dSccccccccccSd.',
        '.dshhhhhhhhhhsd.',
        'dsshhhhhhhhhhssd',
        'dlssshhhhhhsssld',
        '.dllsssssssslld.',
        '..ddllllllllddd.',
        '..dl.l....l.ld..',
        '..l..l....l..l..',
        '................',
        '................',
    ]
    for row in rows: assert len(row) == 16, row
    pal = {'d': (100, 20, 26), 'S': SKIN[1], 'c': (148, 102, 80), 's': SKIN[2], 'h': SKIN[4], 'l': (24, 13, 12), 'b': (128, 16, 22)}
    draw(im, rows, pal)
    return im


def stitched_face():
    im = skin(4, seams=False)
    r = random.Random(5)
    sew(im, [(x, 0) for x in range(16)], 'h', r)                  # the face is sewn on round the edge
    rows = [
        '................',
        '................',
        '................',
        '..bbbbbbbbbbbb..',
        '..cBBBBnNBBBBc..',
        '..cccc.nN.cccc..',
        '..lttl.nN.lttl..',
        '...ll.SnNS.ll...',
        '......SnNS......',
        '......SnNS......',
        '......SnNS......',
        '......ScHS......',
        '......okko......',
        '.....m.m.m.m....',
        '....mmmmmmmm....',
        '.....m.m.m.m....',
    ]
    pal = {'b': (70, 48, 34), 'B': (150, 104, 82), 'c': (164, 114, 90),   # brow, the shadow under it, the sockets
           'l': (44, 28, 24), 't': THREAD_HI,                                 # eyes stitched shut
           'n': SKIN[4], 'N': SKIN[2], 'S': SKIN[0], 'H': SKIN[3], 'c': (164, 114, 90),   # the long nose, lit from the left
           'o': SKIN[1], 'k': (90, 52, 44),                                   # nostrils
           'm': (98, 34, 36)}                                                 # the mouth, sewn closed
    draw(im, rows, pal)
    for x in (5, 7, 9, 11):                                          # thread over the mouth
        im.putpixel((x, 13), THREAD_HI + (255,)); im.putpixel((x, 15), THREAD + (255,))
        im.putpixel((x, 14), THREAD + (255,))
    return im


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, img in (('flesh_block', flesh()), ('flesh_eye', flesh_eye()), ('flesh_stitched_skin', skin()),
                      ('flesh_stitched_face', stitched_face())):
        img.save(os.path.join(OUT, name + '.png'))
    print('written')


if __name__ == '__main__':
    main()


MODELS = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/models/block/flesh')


def cube(textures):
    """A full block: textures maps each side (north, south, east, west, up, down) to a texture name."""
    import json
    faces = {side: {'uv': [0, 0, 16, 16], 'texture': '#' + side, 'cullface': side} for side in textures}
    tex = {side: 'btavillagers:block/' + name for side, name in textures.items()}
    tex['particle'] = tex['north']
    return json.dumps({'ambientocclusion': True, 'textures': tex,
                       'elements': [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': faces}]}, indent=1)


def models():
    os.makedirs(MODELS, exist_ok=True)
    sides = ('north', 'south', 'east', 'west', 'up', 'down')
    def write(name, textures):
        with open(os.path.join(MODELS, name + '.json'), 'w') as f: f.write(cube(textures) + '\n')
    write('block', {s: 'flesh_block' for s in sides})
    write('eye', {s: 'flesh_block' if s in ('up', 'down') else 'flesh_eye' for s in sides})
    write('skin', {s: 'flesh_stitched_skin' for s in sides})
    for facing in ('north', 'south', 'east', 'west'):          # the face looks out one side; raw flesh under the neck
        t = {s: 'flesh_stitched_skin' for s in sides}
        t[facing] = 'flesh_stitched_face'
        t['down'] = 'flesh_block'
        write('face_' + facing, t)


models()
