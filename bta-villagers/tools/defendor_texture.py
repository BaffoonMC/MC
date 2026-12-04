"""Builds the Defendor's texture (textures/entity/defendor/0.png) for models/entity/defendor.geo.json.

  python3 bta-villagers/tools/defendor_texture.py path/to/bta/textures/armor

His head and face are exactly the villager's (skin 0); his tunic, robe and trousers are in the Defendor's blue-grey;
everything metal is cut from BTA's own iron armour (iron_1.png, iron_2.png), toned down to steel, so it reads
as iron gear: an iron cap where a villager wears his hat (the face stays open), a breastplate over the robe with his blue
tabard and a gold sword on the chest, shoulder guards, vambraces and greaves. Iron gauntlets, leather belt and boots.

Layout (64x64, box UV):
  head      (0,0)   8x10x8      nose (24,0) 2x4x2      cap (32,0) 8x2x8
  body      (16,20) 8x12x6      legs (0,22) 4x12x4      arms (44,22) 4x12x4
  robe      (0,38)  8x18x6      breastplate (28,38) 8x11x6      pauldron (48,56) 4x4x4
"""
import os, sys
from PIL import Image

ENT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/entity')

def box(u, v, w, h, d):
    return {'-x': (u, v+d, u+d, v+d+h), 'front': (u+d, v+d, u+d+w, v+d+h), '+x': (u+d+w, v+d, u+2*d+w, v+d+h),
            'back': (u+2*d+w, v+d, u+2*d+2*w, v+d+h), 'top': (u+d, v, u+d+w, v+d), 'bottom': (u+d+w, v, u+d+2*w, v+d)}

def fit(src, rect, w, h):
    """Cut rect from src to w x h without smearing: crop the middle, or repeat the middle rows/columns."""
    x0, y0, x1, y1 = rect
    sw, sh = x1 - x0, y1 - y0
    cols = [x0 + (i * sw) // w if w > sw else x0 + (sw - w) // 2 + i for i in range(w)]
    if w > sw:  # stretch by repeating the middle columns, keep the edges
        cols = [x0 + min(i, sw // 2) if i < w // 2 else x1 - (w - i) for i in range(w)]
    rows = [y0 + (sh - h) // 2 + j for j in range(h)] if h <= sh else [y0 + min(j, sh // 2) if j < h // 2 else y1 - (h - j) for j in range(h)]
    out = Image.new('RGBA', (w, h))
    for j, y in enumerate(rows):
        for i, x in enumerate(cols):
            out.putpixel((i, j), src.getpixel((x, y)))
    return out

def put(dst, img, at):
    dst.paste(img, at[:2])

def steel(img):
    """BTA's iron armour is drawn near-white; pull it to a darker, faintly blue steel so it sits with his cloth."""
    out = img.copy()
    for y in range(out.size[1]):
        for x in range(out.size[0]):
            r, g, b, a = out.getpixel((x, y))
            if a: out.putpixel((x, y), (int(r * 0.74 + 6), int(g * 0.75 + 8), int(b * 0.76 + 14), a))
    return out

def main(armor_dir):
    old = Image.open(os.path.join(ENT, 'defendor', '0.png')).convert('RGBA')
    i1 = steel(Image.open(os.path.join(armor_dir, 'iron_1.png')).convert('RGBA'))
    i2 = steel(Image.open(os.path.join(armor_dir, 'iron_2.png')).convert('RGBA'))
    out = Image.new('RGBA', (64, 64))

    # head and nose: exactly the villager's face (skin 0) - same brow, eyes, nose and mouth as every villager
    vil = Image.open(os.path.join(ENT, 'villager', '0.png')).convert('RGBA')
    for r in (box(0, 0, 8, 10, 8), box(24, 0, 2, 4, 2)):
        for f, (x0, y0, x1, y1) in r.items():
            out.paste(vil.crop((x0, y0, x1, y1)), (x0, y0))
    # body (tunic), legs, robe: his own blue-grey cloth
    for r in (box(16, 20, 8, 12, 6), box(0, 22, 4, 12, 4), box(0, 38, 8, 18, 6)):
        for f, (x0, y0, x1, y1) in r.items():
            out.paste(old.crop((x0, y0, x1, y1)), (x0, y0))

    IH, IC, IA = box(0, 0, 8, 8, 8), box(16, 16, 8, 12, 4), box(40, 16, 4, 12, 4)  # iron: helmet, chest, arm
    IL = box(0, 16, 4, 12, 4)                                                      # iron_2: leggings

    # iron cap 8x2x8: sits where a villager wears his hat or hair band, from the brow line up; the face stays open
    H = box(32, 0, 8, 2, 8)
    for f in ('-x', 'front', '+x', 'back'):
        x0, y0, x1, y1 = H[f]; put(out, fit(i1, (IH[f][0], IH[f][1] + 1, IH[f][2], IH[f][1] + 3), x1 - x0, 2), H[f])
        for x in range(x0, x1): out.putpixel((x, y1 - 1), (lambda p: (int(p[0] * 0.8), int(p[1] * 0.8), int(p[2] * 0.82), 255))(out.getpixel((x, y1 - 1))))  # the rim
    fx0, fy0 = H['front'][:2]
    for x in (1, 6): out.putpixel((fx0 + x, fy0), (236, 240, 246, 255))  # rivets
    put(out, fit(i1, IH['top'], 8, 8), H['top'])
    x0, y0, x1, y1 = H['bottom']  # the underside: only the rim shows
    rim = fit(i1, IH['bottom'], 8, 8)
    for y in range(1, 7):
        for x in range(1, 7): rim.putpixel((x, y), (0, 0, 0, 0))
    put(out, rim, H['bottom'])

    # breastplate 8x11x6 over the robe, a leather belt on its bottom row
    B = box(28, 38, 8, 11, 6)
    for f, src in (('front', 'front'), ('back', 'back'), ('-x', '-x'), ('+x', '+x'), ('top', 'top'), ('bottom', 'bottom')):
        x0, y0, x1, y1 = B[f]; put(out, fit(i1, IC[src], x1 - x0, y1 - y0), B[f])
    # his blue tabard down the front and back, with a gold sword on the chest
    robe = box(0, 38, 8, 18, 6)
    for f in ('front', 'back'):
        x0, y0, x1, y1 = B[f]; rx0, ry0, _, _ = robe[f]
        for y in range(y0, y1):
            for x in range(x0 + 2, x0 + 6):
                out.putpixel((x, y), old.getpixel((rx0 + (x - x0), ry0 + 2 + (y - y0))))
            out.putpixel((x0 + 1, y), (54, 58, 74, 255)); out.putpixel((x0 + 6, y), (54, 58, 74, 255))
    gold, gold2 = (214, 178, 76, 255), (164, 128, 50, 255)
    fx0, fy0 = B['front'][:2]
    for (x, y, c) in ((3, 1, gold), (4, 1, gold2), (3, 2, gold), (4, 2, gold2), (3, 3, gold), (4, 3, gold2), (3, 4, gold), (4, 4, gold2),
                      (2, 5, gold2), (3, 5, gold), (4, 5, gold), (5, 5, gold2), (3, 6, (96, 66, 40, 255)), (4, 6, (78, 52, 30, 255))):
        out.putpixel((fx0 + x, fy0 + y), c)
    belt = [(78, 52, 30, 255), (98, 66, 38, 255), (66, 44, 26, 255)]
    for f in ('front', 'back', '-x', '+x'):
        x0, y0, x1, y1 = B[f]
        for x in range(x0, x1): out.putpixel((x, y1 - 1), belt[(x * 7) % 3])
    fx0, fy0, _, fy1 = B['front']
    out.putpixel((fx0 + 3, fy1 - 1), (196, 170, 84, 255)); out.putpixel((fx0 + 4, fy1 - 1), (150, 126, 58, 255))  # buckle

    # arms 4x12x4: sleeve (his cloth), iron vambrace, darker iron gauntlet
    A = box(44, 22, 4, 12, 4)
    glove = [(72, 46, 30, 255), (86, 56, 36, 255), (62, 40, 26, 255)]
    for f in ('-x', 'front', '+x', 'back'):
        x0, y0, x1, y1 = A[f]
        sleeve = old.crop((x0, y0, x1, y0 + 8))
        out.paste(sleeve, (x0, y0))
        put(out, fit(i1, (IA[f][0], IA[f][1] + 1, IA[f][2], IA[f][1] + 4), x1 - x0, 3), (x0, y0 + 7))  # BTA's iron only covers the upper arm: take its steel from there
        for y in range(2):  # iron gauntlet: the vambrace's steel, a shade darker
            for x in range(x0, x1):
                r, g, b, a = out.getpixel((x, y0 + 7 + y))
                out.putpixel((x, y0 + 10 + y), (int(r * 0.74), int(g * 0.74), int(b * 0.76), 255))
        for x in range(x0, x1): out.putpixel((x, y0 + 9), (70, 74, 86, 255))  # cuff line
    out.paste(old.crop(A['top']), A['top'][:2])
    x0, y0, x1, y1 = A['bottom']
    for y in range(y0, y1):  # the fist
        for x in range(x0, x1):
            r, g, b, a = out.getpixel((A['front'][0] + (x - x0), A['front'][1] + 10))
            out.putpixel((x, y), (int(r * 0.9), int(g * 0.9), int(b * 0.9), 255))

    # shoulder guards 4x4x4
    P = box(48, 56, 4, 4, 4)
    for f in P:
        x0, y0, x1, y1 = P[f]
        src = IA[f] if f in ('top', 'bottom') else (IA[f][0], IA[f][1], IA[f][2], IA[f][1] + 4)
        put(out, fit(i1, src, x1 - x0, y1 - y0), P[f])

    # legs: trousers above, iron greaves on the shins, leather boot soles
    L = box(0, 22, 4, 12, 4)
    for f in ('-x', 'front', '+x', 'back'):
        x0, y0, x1, y1 = L[f]
        put(out, fit(i2, (IL[f][0], IL[f][1] + 5, IL[f][2], IL[f][1] + 11), x1 - x0, 5), (x0, y0 + 6))
        for x in range(x0, x1): out.putpixel((x, y1 - 1), glove[(x + 1) % 3])
    x0, y0, x1, y1 = L['bottom']
    for y in range(y0, y1):
        for x in range(x0, x1): out.putpixel((x, y), glove[(x + y * 2) % 3])

    out.save(os.path.join(ENT, 'defendor', '0.png'))
    print('defendor/0.png written')

if __name__ == '__main__':
    main(sys.argv[1])
