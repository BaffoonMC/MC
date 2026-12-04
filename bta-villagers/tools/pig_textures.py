"""Makes the pig's flay textures and item icons.

  python3 bta-villagers/tools/pig_textures.py path/to/bta/textures/entity/pig/0.png

- Stage 1 (hide) is the game's own pig skin; the rot levels apply the same colour shift the cow's hide gets,
  plus the cow's rot blotches.
- Stages 2-4 (skinned, cut, gutted) take the cow's meat for the same stage and rot level, cut to the pig's
  box-UV layout face by face, so the pig flays exactly like the cow does.
- The eyes stay in the skinned face until they're taken (_ne = eyes taken: empty sockets).
- Organ icons are the cow's, shifted a little pinker, with a dark pig's eye; the carcass icon is drawn here.
"""
import os, sys
import numpy as np
from PIL import Image

ROOT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures')
BLOCK, ITEM = os.path.join(ROOT, 'block'), os.path.join(ROOT, 'item')
ld = lambda p: Image.open(p).convert('RGBA')

def box(u, v, w, h, d):  # Beta box-UV faces: name -> (x0, y0, x1, y1)
    return {'-x': (u, v+d, u+d, v+d+h), 'front': (u+d, v+d, u+d+w, v+d+h), '+x': (u+d+w, v+d, u+2*d+w, v+d+h),
            'back': (u+2*d+w, v+d, u+2*d+2*w, v+d+h), 'top': (u+d, v, u+d+w, v+d), 'bottom': (u+d+w, v, u+d+2*w, v+d)}

PIG_HEAD, PIG_SNOUT, PIG_BODY, PIG_LEG = box(0, 0, 8, 8, 8), box(16, 16, 4, 3, 1), box(28, 8, 10, 16, 8), box(0, 16, 4, 6, 4)
COW_HEAD, COW_BODY, COW_LEG = box(0, 0, 8, 8, 6), box(18, 4, 12, 18, 10), box(0, 16, 4, 12, 4)
EYES = [(8, 11), (9, 11), (14, 11), (15, 11)]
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
    """A skinned/cut/gutted pig texture from the cow's texture for the same stage and rot."""
    out = Image.new('RGBA', (64, 32))
    for f in ('top', 'bottom', '-x', 'front', '+x', 'back'):  # body: the cow's faces, centre-cut to pig size
        x0, y0, x1, y1 = PIG_BODY[f]
        out.paste(crop_center(cow, COW_BODY[f], x1 - x0, y1 - y0), (x0, y0))
    meatsrc = COW_HEAD['back']  # plain cut meat, no face features
    for i, f in enumerate(('top', 'bottom', '-x', 'front', '+x', 'back')):
        x0, y0, x1, y1 = PIG_HEAD[f]
        out.paste(tile(cow, meatsrc, x1 - x0, y1 - y0, dx=i * 3, dy=i * 5, flip=i % 2 == 1), (x0, y0))
    for i, f in enumerate(('top', 'bottom', '-x', 'front', '+x', 'back')):
        x0, y0, x1, y1 = PIG_SNOUT[f]
        out.paste(tile(cow, meatsrc, x1 - x0, y1 - y0, dx=i, dy=2 + i), (x0, y0))
    out.paste(cow.crop((4, 16, 12, 20)), (4, 16))  # leg ends: hip and hoof
    for j, row in enumerate((20, 21, 22, 29, 30, 31)):  # leg sides: top of the cow's leg, then its hoof end
        out.paste(cow.crop((0, row, 16, row + 1)), (0, 20 + j))
    return out

def rot_fit(k):
    """The colour shift the cow's hide takes at rot level k (least squares), and its rot blotches."""
    a = np.array(ld(os.path.join(BLOCK, 'flay_cowhook1_r0.png'))).astype(float)
    b = np.array(ld(os.path.join(BLOCK, 'flay_cowhook1_r%d.png' % k))).astype(float)
    m = (a[..., 3] > 0) & (b[..., 3] > 0)
    X = np.c_[a[m][:, :3], np.ones(m.sum())]
    W = np.linalg.lstsq(X, b[m][:, :3], rcond=None)[0]
    full = np.c_[a[..., :3].reshape(-1, 3), np.ones(64 * 32)] @ W
    resid = np.abs(full.reshape(32, 64, 3) - b[..., :3]).max(2)
    blotch = m & (resid > 25)
    return W, blotch, b

def rotted_hide(pig, k):
    if k == 0: return pig.copy()
    W, blotch, cow = rot_fit(k)
    p = np.array(pig).astype(float)
    rgb = np.clip(np.c_[p[..., :3].reshape(-1, 3), np.ones(64 * 32)] @ W, 0, 255).reshape(32, 64, 3)
    out = np.dstack([rgb, p[..., 3]])
    sel = blotch & (p[..., 3] > 0)
    out[sel] = cow[sel]
    return Image.fromarray(out.round().astype(np.uint8))

def eyes(img, hide, taken):
    for (x, y) in EYES:
        img.putpixel((x, y), SOCKET if taken else hide.getpixel((x, y)))
        if taken: img.putpixel((x, y + 1), BLOOD)
    return img

def icons():
    def pinker(im, k=0.12):
        a = np.array(im).astype(float)
        a[..., 0] = np.clip(a[..., 0] * (1 + k * 0.4) + 8, 0, 255); a[..., 2] = np.clip(a[..., 2] * (1 + k) + 10, 0, 255)
        return Image.fromarray(a.round().astype(np.uint8))
    for o in ('heart', 'brain', 'lungs', 'liver', 'stomach', 'eye'):
        for pre in ('flay_', 'flay_cooked_', 'flay_rotten_'):
            im = pinker(ld(os.path.join(ITEM, '%scow_%s.png' % (pre, o))))
            if o == 'eye':  # a pig's eye is dark, not the cow's green
                a = np.array(im).astype(int)
                g = (a[..., 1] > a[..., 0] + 20) & (a[..., 1] > a[..., 2]) & (a[..., 3] > 0)
                lum = a[..., :3].mean(2)
                a[g, 0] = (lum[g] * 0.45 + 18).astype(int); a[g, 1] = (lum[g] * 0.32 + 10).astype(int); a[g, 2] = (lum[g] * 0.28 + 8).astype(int)
                im = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
            im.save(os.path.join(ITEM, '%spig_%s.png' % (pre, o)))
    # the carcass: a dead pig on its side, legs out
    P = {'.': None, 'o': (82, 36, 40), 'p': (236, 150, 150), 'P': (246, 178, 176), 'd': (200, 112, 116), 's': (226, 120, 128),
         'k': (40, 18, 18), 'h': (120, 64, 64)}
    art = ["................",
           "................",
           "................",
           "....oo..oo......",
           "...oPPooPPo.....",
           "..oPPPPPPPPoo...",
           ".ooPPPPPPPPPPoo.",
           "ospPkPPPPPPPPPpo",
           "osspPPPPPPPPPPpo",
           ".ospppppppppppdo",
           "..oodpdddddpddo.",
           "...ohhooohhooo..",
           "...ohho..ohho...",
           "....oo....oo....",
           "................",
           "................"]
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(art):
        for x, c in enumerate(row):
            if P[c]: im.putpixel((x, y), P[c] + (255,))
    im.save(os.path.join(ITEM, 'flay_pig_carcass.png'))

def main(pig_png):
    pig = ld(pig_png)
    n = 0
    for k in range(4):
        hide = rotted_hide(pig, k)
        hide.save(os.path.join(BLOCK, 'flay_pigcarcass_r%d.png' % k))
        for ne in (False, True):
            suf = '_ne' if ne else ''
            eyes(hide.copy(), hide, ne).save(os.path.join(BLOCK, 'flay_pighook1_r%d%s.png' % (k, suf))); n += 1
            for st in (2, 3, 4):
                cow = ld(os.path.join(BLOCK, 'flay_cowhook%d_r%d.png' % (st, k)))
                eyes(meat(cow), hide, ne).save(os.path.join(BLOCK, 'flay_pighook%d_r%d%s.png' % (st, k, suf))); n += 1
    icons()
    print(n, 'hook textures, 4 carcass textures, 19 icons')

if __name__ == '__main__':
    main(sys.argv[1])
