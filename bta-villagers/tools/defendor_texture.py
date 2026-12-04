"""Builds the Defendor's textures (textures/entity/defendor/0-4.png, 64x128) for models/entity/defendor.geo.json.

  python3 bta-villagers/tools/defendor_texture.py path/to/bta/textures/armor

A villager in vanilla iron armour: the helmet, chestplate (with its arm guards) and boots are BTA's own iron
armour pixels (iron_1.png), laid out exactly as the game puts armour on a mob, so he wears real iron gear.
Under it, his blue-grey villager tunic and sleeves, the robe's lower half drawn on his legs (so it swings with them,
like a player's or zombie's clothes), trousers (defendor_cloth.png in this folder) and bare villager hands.
Each variant takes its head and face from one villager skin (0-4). In game, when the player's own classic
villager textures were found, MobRendererDefendor swaps in that head instead and tints the hands to match.

Layout (box UV):
  head (0,0) 8x10x8    nose (24,0) 2x4x2      helmet (32,0) 8x8x8          (iron_1 head, as is)
  body (16,20) 8x12x6  legs (0,22) 4x12x4 (robe on the top 6 rows)      arms (44,22) 4x12x4
  arm guards (0,64) 4x12x4 (iron_1 arm, as is)   boots (16,64) 4x12x4 (iron_1 legs/boots, as is)
  chestplate (32,64) 8x12x6 (iron_1 chest, its sides widened from 4 to 6)
"""
import os, sys
from PIL import Image

TOOLS = os.path.dirname(__file__)
ENT = os.path.join(TOOLS, '..', 'src/main/resources/assets/btavillagers/textures/entity')
HANDS = [(44, 35, 60, 38), (52, 22, 56, 26)]  # arm sides' last 3 rows, and the arm's bottom face

def box(u, v, w, h, d):
    return {'-x': (u, v+d, u+d, v+d+h), 'front': (u+d, v+d, u+d+w, v+d+h), '+x': (u+d+w, v+d, u+2*d+w, v+d+h),
            'back': (u+2*d+w, v+d, u+2*d+2*w, v+d+h), 'top': (u+d, v, u+d+w, v+d), 'bottom': (u+d+w, v, u+d+2*w, v+d)}

def fit(src, rect, w, h):
    """Cut rect to w x h without smearing: crop the middle, or widen by repeating the middle column/row."""
    x0, y0, x1, y1 = rect
    sw, sh = x1 - x0, y1 - y0
    cols = [x0 + (sw - w) // 2 + i for i in range(w)] if w <= sw else [x0 + min(i, sw // 2) if i < w // 2 else x1 - (w - i) for i in range(w)]
    rows = [y0 + (sh - h) // 2 + j for j in range(h)] if h <= sh else [y0 + min(j, sh // 2) if j < h // 2 else y1 - (h - j) for j in range(h)]
    out = Image.new('RGBA', (w, h))
    for j, y in enumerate(rows):
        for i, x in enumerate(cols): out.putpixel((i, j), src.getpixel((x, y)))
    return out

def build(cloth, vil, iron):
    out = Image.new('RGBA', (64, 128))
    for r in (box(0, 0, 8, 10, 8), box(24, 0, 2, 4, 2)):           # head and nose: the villager's own
        for f, rect in r.items(): out.paste(vil.crop(rect), rect[:2])
    for r in (box(16, 20, 8, 12, 6), box(0, 22, 4, 12, 4)):         # tunic, trousers
        for f, rect in r.items(): out.paste(cloth.crop(rect), rect[:2])
    # the robe's lower half is drawn on each leg (top six rows), so it swings with the leg like a player's or
    # zombie's clothes instead of hanging over both legs as one stiff box
    R, L = box(0, 38, 8, 18, 6), box(0, 22, 4, 12, 4)
    for f in ('-x', 'front', '+x', 'back'):
        rx0, ry0, rx1, ry1 = R[f]; lx0, ly0, lx1, ly1 = L[f]
        out.paste(fit(cloth, (rx0, ry0 + 12, rx1, ry0 + 18), lx1 - lx0, 6), (lx0, ly0))
    A = box(44, 22, 4, 12, 4)                                        # arms: sleeve, then a bare villager hand
    skin = vil.crop((9, 14, 15, 16))                                 # cheek skin
    for f, (x0, y0, x1, y1) in A.items():
        if f in ('top',):
            out.paste(cloth.crop((x0, y0, x1, y1)), (x0, y0)); continue
        if f == 'bottom':
            out.paste(fit(skin, (0, 0, 6, 2), 4, 4), (x0, y0)); continue
        out.paste(fit(cloth, (x0, y0, x1, y0 + 8), x1 - x0, 9), (x0, y0))
        out.paste(fit(skin, (0, 0, 6, 2), x1 - x0, 3), (x0, y0 + 9))
    out.paste(iron.crop((0, 0, 32, 16)), (32, 0))                    # helmet
    out.paste(iron.crop((40, 16, 56, 32)), (0, 64))                  # arm guards
    out.paste(iron.crop((0, 16, 16, 32)), (16, 64))                  # boots
    IC, C = box(16, 16, 8, 12, 4), box(32, 64, 8, 12, 6)             # chestplate, 6 deep like his body
    for f, (x0, y0, x1, y1) in C.items(): out.paste(fit(iron, IC[f], x1 - x0, y1 - y0), (x0, y0))
    return out

def main(armor_dir):
    iron = Image.open(os.path.join(armor_dir, 'iron_1.png')).convert('RGBA')
    cloth = Image.open(os.path.join(TOOLS, 'defendor_cloth.png')).convert('RGBA')
    for v in range(5):
        vil = Image.open(os.path.join(ENT, 'villager', '%d.png' % v)).convert('RGBA')
        build(cloth, vil, iron).save(os.path.join(ENT, 'defendor', '%d.png' % v))
    open(os.path.join(ENT, 'defendor', 'variants.json'), 'w').write('{"skins":5}\n')
    print('defendor/0-4.png written')

if __name__ == '__main__':
    main(sys.argv[1])
