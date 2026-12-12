"""The sheep on the hook: flay textures for stages 1-4 at four rot levels (with/without eyes), and the
sheep's organ icons. Mirrors pig_textures.py.

  python3 bta-villagers/tools/sheep_hook_art.py   (run sheep_art.py first: it makes the hides)

- Stage 1 (hide) is the shorn sheep's own skin at each rot level (flay_sheepcarcass_r*).
- Stages 2-4 (skinned, cut, gutted) take the cow's meat for the same stage and rot, cut to the sheep's
  64x64 box-UV layout face by face; the sheep's legs share the cow's leg UV exactly, so they copy straight.
- _ne = eyes taken: empty sockets.
- Organ icons are the cow's, a shade paler, with the sheep's amber eye.
"""
import os
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')
BLOCK, ITEM = os.path.join(ROOT, 'block'), os.path.join(ROOT, 'item')
ld = lambda p: Image.open(p).convert('RGBA')

def box(u, v, w, h, d):
    return {'-x': (u, v+d, u+d, v+d+h), 'front': (u+d, v+d, u+d+w, v+d+h), '+x': (u+d+w, v+d, u+2*d+w, v+d+h),
            'back': (u+2*d+w, v+d, u+2*d+2*w, v+d+h), 'top': (u+d, v, u+d+w, v+d), 'bottom': (u+d+w, v, u+d+2*w, v+d)}

SHEEP_HEAD, SHEEP_BODY = box(0, 0, 6, 6, 8), box(28, 8, 8, 16, 6)
COW_HEAD, COW_BODY = box(0, 0, 8, 8, 6), box(18, 4, 12, 18, 10)
EYES = [(8, 10), (9, 10), (12, 10), (13, 10)]
SOCKET, BLOOD = (14, 8, 6, 255), (104, 14, 14, 255)

def crop_center(img, rect, w, h):
    x0, y0, x1, y1 = rect
    ox, oy = x0 + (x1 - x0 - w) // 2, y0 + (y1 - y0 - h) // 2
    return img.crop((ox, oy, ox + w, oy + h))

def tile(img, rect, w, h, dx=0, dy=0, flip=False):
    src = img.crop(rect)
    if flip: src = src.transpose(Image.FLIP_LEFT_RIGHT)
    sw, sh = src.size
    out = Image.new('RGBA', (w, h))
    for y in range(h):
        for x in range(w):
            out.putpixel((x, y), src.getpixel(((x + dx) % sw, (y + dy) % sh)))
    return out

def meat(cow):
    out = Image.new('RGBA', (64, 64))
    for f in ('top', 'bottom', '-x', 'front', '+x', 'back'):
        x0, y0, x1, y1 = SHEEP_BODY[f]
        out.paste(crop_center(cow, COW_BODY[f], x1 - x0, y1 - y0), (x0, y0))
    meatsrc = COW_HEAD['back']
    for i, f in enumerate(('top', 'bottom', '-x', 'front', '+x', 'back')):
        x0, y0, x1, y1 = SHEEP_HEAD[f]
        out.paste(tile(cow, meatsrc, x1 - x0, y1 - y0, dx=i * 3, dy=i * 5, flip=i % 2 == 1), (x0, y0))
    out.paste(cow.crop((0, 16, 16, 32)), (0, 16))                  # legs: same box UV as the cow's
    return out

def eyes(img, hide, taken):
    for (x, y) in EYES:
        img.putpixel((x, y), SOCKET if taken else hide.getpixel((x, y)))
        if taken: img.putpixel((x, y + 1), BLOOD)
    return img

def icons():
    for o in ('heart', 'brain', 'lungs', 'liver', 'stomach', 'eye'):
        for pre in ('flay_', 'flay_cooked_', 'flay_rotten_'):
            a = np.array(ld(os.path.join(ITEM, '%scow_%s.png' % (pre, o)))).astype(float)
            m = a[..., 3] > 0
            a[..., :3][m] = a[..., :3][m] * 0.9 + 20                     # a shade paler than the cow's
            if o == 'eye':                                               # the sheep's amber eye
                g = (a[..., 1] > a[..., 0] + 15) & (a[..., 1] > a[..., 2]) & m
                lum = a[..., :3].mean(2)
                a[g, 0] = lum[g] * 0.95 + 60; a[g, 1] = lum[g] * 0.7 + 30; a[g, 2] = lum[g] * 0.25 + 8
            Image.fromarray(np.clip(a, 0, 255).round().astype(np.uint8)).save(os.path.join(ITEM, '%ssheep_%s.png' % (pre, o)))

def main():
    n = 0
    for k in range(4):
        hide = ld(os.path.join(BLOCK, 'flay_sheepcarcass_r%d.png' % k))
        for ne in (False, True):
            suf = '_ne' if ne else ''
            eyes(hide.copy(), hide, ne).save(os.path.join(BLOCK, 'flay_sheephook1_r%d%s.png' % (k, suf))); n += 1
            for st in (2, 3, 4):
                cow = ld(os.path.join(BLOCK, 'flay_cowhook%d_r%d.png' % (st, k)))
                eyes(meat(cow), hide, ne).save(os.path.join(BLOCK, 'flay_sheephook%d_r%d%s.png' % (st, k, suf))); n += 1
    icons()
    print(n, 'sheep hook textures, 18 organ icons')

if __name__ == '__main__':
    main()
