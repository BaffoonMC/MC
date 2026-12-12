"""Hand-drawn art for the Foam dimension: three blocks and the transporter item.
Everything is painted from scratch here - no vanilla pixels. Palette is sampled from the mod's own
flesh block so the new blocks sit beside it.
    python3 tools/foam_art.py"""
import math, random, os
from PIL import Image
T = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')

def ramp(cols, t):
    t = max(0.0, min(0.999, t)) * (len(cols) - 1)
    i = int(t); f = t - i
    a, b = cols[i], cols[i + 1]
    return tuple(int(round(a[k] + (b[k] - a[k]) * f)) for k in range(3))

def tile_noise(rnd, n=16, cells=4):
    """Tileable value noise 0..1."""
    g = [[rnd.random() for _ in range(cells)] for _ in range(cells)]
    out = [[0.0] * n for _ in range(n)]
    for y in range(n):
        for x in range(n):
            fx, fy = x * cells / n, y * cells / n
            x0, y0 = int(fx), int(fy); tx, ty = fx - x0, fy - y0
            tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
            v = 0
            for dy in (0, 1):
                for dx in (0, 1):
                    w = (tx if dx else 1 - tx) * (ty if dy else 1 - ty)
                    v += w * g[(y0 + dy) % cells][(x0 + dx) % cells]
            out[y][x] = v
    return out

def quant(c, step=6):
    return tuple(min(255, (v // step) * step) for v in c)

def flesh():
    rnd = random.Random(41)
    a, b = tile_noise(rnd, cells=4), tile_noise(rnd, cells=8)
    cols = [(74, 18, 26), (112, 30, 38), (146, 46, 52), (172, 66, 68), (196, 96, 92)]
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = a[y][x] * 0.7 + b[y][x] * 0.3
            im.putpixel((x, y), quant(ramp(cols, v)) + (255,))
    # dark sinew lines that wrap at the edges
    for (sx, sy, dx, dy, n) in [(1, 3, 1, 0, 7), (9, 11, 1, 1, 5), (12, 5, 0, 1, 6), (4, 13, 1, 0, 6)]:
        x, y = sx, sy
        for i in range(n):
            im.putpixel((x % 16, y % 16), (58, 12, 20, 255))
            x += dx; y += dy + (1 if (i == n // 2 and dx) else 0)
    for (x, y) in [(3, 7), (13, 2), (7, 14), (10, 8)]:          # wet highlights
        im.putpixel((x, y), (222, 132, 124, 255))
    return im

def bone():
    rnd = random.Random(77)
    a, b = tile_noise(rnd, cells=4), tile_noise(rnd, cells=8)
    cols = [(150, 136, 110), (184, 172, 144), (208, 198, 172), (226, 218, 196), (240, 234, 216)]
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            v = a[y][x] * 0.6 + b[y][x] * 0.4
            im.putpixel((x, y), quant(ramp(cols, v), 5) + (255,))
    for (x, y) in [(2, 2), (3, 2), (11, 4), (6, 9), (7, 9), (13, 12), (4, 13), (9, 14)]:   # marrow pores
        im.putpixel((x, y), (118, 60, 58, 255))
    for (x, y) in [(2, 3), (11, 5), (6, 10), (13, 13)]:
        im.putpixel((x, y), (132, 112, 92, 255))
    for i in range(6):                                           # one hairline crack
        im.putpixel(((5 + i) % 16, (5 + (i // 2)) % 16), (128, 112, 90, 255))
    return im

def lumen():
    base = flesh()
    im = base.copy()
    cols = [(120, 34, 30), (190, 70, 36), (240, 130, 50), (255, 196, 96), (255, 240, 190)]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 6.4:
                t = 1 - d / 6.4
                im.putpixel((x, y), quant(ramp(cols, t ** 0.8), 5) + (255,))
            elif d < 7.3:
                im.putpixel((x, y), (70, 14, 22, 255))           # the rim of skin around the cyst
    for (x, y) in [(5, 5), (6, 4)]:
        im.putpixel((x, y), (255, 250, 228, 255))
    return im

def transporter():
    """A palm-sized orb of dark glass with a red sun inside, held in a ring of bone."""
    im = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    glass = [(14, 6, 16), (40, 10, 30), (86, 16, 34), (160, 34, 40), (236, 96, 56), (255, 206, 120)]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d < 5.3:
                core = 1 - math.hypot(x - 8.2, y - 8.2) / 5.6
                im.putpixel((x, y), quant(ramp(glass, max(0, core) ** 1.3), 4) + (255,))
            elif d < 6.5:
                a = math.atan2(y - 7.5, x - 7.5)
                shade = 0.5 + 0.5 * math.cos(a + 2.4)
                c = ramp([(126, 112, 90), (196, 186, 160), (238, 232, 214)], shade)
                im.putpixel((x, y), quant(c, 5) + (255,))
            elif d < 7.3:
                im.putpixel((x, y), (48, 36, 34, 255))
    for (x, y) in [(5, 4), (4, 5), (5, 5)]:                      # glint on the glass
        im.putpixel((x, y), (250, 226, 232, 255))
    for (x, y) in [(7, 0), (8, 0), (7, 15), (8, 15), (0, 7), (0, 8), (15, 7), (15, 8)]:   # four bone studs
        im.putpixel((x, y), (214, 204, 180, 255))
    return im

def night():
    """The skin of a star cell: near-black indigo, faintly mottled, with a few dim motes."""
    rnd = random.Random(19)
    a, b = tile_noise(rnd, cells=4), tile_noise(rnd, cells=8)
    cols = [(14, 10, 26), (22, 16, 40), (32, 24, 56), (44, 34, 74)]
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            im.putpixel((x, y), quant(ramp(cols, a[y][x] * 0.7 + b[y][x] * 0.3), 3) + (255,))
    for (x, y, c) in [(3, 4, (96, 84, 130)), (11, 2, (70, 60, 104)), (7, 10, (120, 108, 150)), (13, 13, (70, 60, 104)), (1, 12, (84, 72, 118))]:
        im.putpixel((x, y), c + (255,))
    return im

def star():
    """A star: pale gold, hot white at the heart. Drawn on a ball, so it only needs to tile."""
    rnd = random.Random(5)
    a = tile_noise(rnd, cells=4)
    cols = [(214, 150, 60), (244, 196, 96), (255, 228, 150), (255, 248, 214)]
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            band = 1 - abs(y - 7.5) / 9.0
            im.putpixel((x, y), quant(ramp(cols, 0.25 + 0.5 * band + 0.3 * (a[y][x] - 0.5)), 4) + (255,))
    for (x, y) in [(2, 6), (9, 8), (13, 7), (6, 9)]:
        im.putpixel((x, y), (255, 255, 240, 255))
    return im

if __name__ == '__main__':
    flesh().save(os.path.join(T, 'block/foam_flesh.png'))
    bone().save(os.path.join(T, 'block/foam_bone.png'))
    lumen().save(os.path.join(T, 'block/foam_lumen.png'))
    transporter().save(os.path.join(T, 'item/sphere_transporter.png'))
    night().save(os.path.join(T, 'block/foam_night.png'))
    star().save(os.path.join(T, 'block/foam_star.png'))
    sheet = Image.new('RGBA', (5 * 136 + 8, 144), (36, 36, 40, 255))
    old = Image.open(os.path.join(T, 'block/flesh_block.png')).convert('RGBA')
    for i, im in enumerate([old, flesh(), bone(), lumen(), transporter()]):
        sheet.paste(im.resize((128, 128), Image.NEAREST), (8 + i * 136, 8), im.resize((128, 128), Image.NEAREST))
    sheet.save('/tmp/foamtest/art.png')
