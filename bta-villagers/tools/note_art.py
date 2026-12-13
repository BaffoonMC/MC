"""The Spherists' notes: the parchment the note screen draws on, and the note's item icon. All painted here.

    python3 tools/note_art.py -> textures/gui/spherist_note.png (256x256, the sheet at 0,0, NOTE_W x NOTE_H),
                                 textures/item/spherist_note.png
"""
import os, math, random
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
NOTE_W, NOTE_H = 236, 172          # keep in step with ScreenSpheristNote

def parchment(w, h, seed, torn=True):
    r = random.Random(seed); rng = np.random.default_rng(seed)
    base = np.array([226, 206, 152], float)
    img = np.zeros((h, w, 4), np.uint8)
    noise = rng.normal(0, 7, (h, w))
    # big soft blotches, darker toward the edges
    yy, xx = np.mgrid[0:h, 0:w]
    edge = np.minimum.reduce([xx, yy, w - 1 - xx, h - 1 - yy]).astype(float)
    shade = np.clip(edge / 14.0, 0, 1) ** 0.6
    blot = np.zeros((h, w))
    for _ in range(9):
        cx, cy, rad = r.uniform(0, w), r.uniform(0, h), r.uniform(10, 40)
        blot += np.exp(-((xx - cx) ** 2 + (yy - cy) ** 2) / (2 * rad * rad)) * r.uniform(8, 20)
    lum = (0.72 + 0.28 * shade)[..., None] * base[None, None, :] - blot[..., None] * np.array([0.8, 1.0, 1.3]) + noise[..., None]
    img[..., :3] = np.clip(lum, 0, 255).astype(np.uint8)
    img[..., 3] = 255
    if torn:                                                      # ragged edges, a bite out of one corner
        def rag(n, amp):
            v, out = 0.0, []
            for _ in range(n): v = max(0, min(amp, v + r.uniform(-1.4, 1.4))); out.append(int(v))
            return out
        top, bot, lef, rig = rag(w, 5), rag(w, 5), rag(h, 5), rag(h, 5)
        for x in range(w):
            img[:top[x], x, 3] = 0; img[h - bot[x]:, x, 3] = 0
        for y in range(h):
            img[y, :lef[y], 3] = 0; img[y, w - rig[y]:, 3] = 0
        for y in range(h):
            for x in range(w):
                if (x - (w - 6)) ** 2 + (y - 8) ** 2 < 150: img[y, x, 3] = 0     # torn off at the top right
        # a darker rim where it is torn
        a = img[..., 3] > 0
        rim = a & ~(np.roll(a, 1, 0) & np.roll(a, -1, 0) & np.roll(a, 1, 1) & np.roll(a, -1, 1))
        img[rim, :3] = (img[rim, :3] * 0.62).astype(np.uint8)
    return img

def stain(img, cx, cy, rad, col, seed):
    r = random.Random(seed)
    h, w = img.shape[:2]
    for y in range(max(0, cy - rad - 2), min(h, cy + rad + 3)):
        for x in range(max(0, cx - rad - 2), min(w, cx + rad + 3)):
            d = math.hypot(x - cx, y - cy) + r.uniform(-1.6, 1.6)
            if img[y, x, 3] and d < rad:
                k = 0.55 if d > rad - 1.5 else 0.25                  # a darker ring where it dried
                img[y, x, :3] = (img[y, x, :3] * (1 - k) + np.array(col) * k).astype(np.uint8)

def sphere_mark(img, cx, cy, rad):
    """the cult's mark, daubed in blood: a ring with a dot in it"""
    for y in range(cy - rad - 1, cy + rad + 2):
        for x in range(cx - rad - 1, cx + rad + 2):
            d = math.hypot(x - cx, y - cy)
            if abs(d - rad) < 1.1 or d < rad * 0.28: img[y, x, :3] = (124, 16, 20) if (x + y) % 5 else (96, 10, 14)

if __name__ == '__main__':
    os.makedirs(os.path.join(RES, 'textures/gui'), exist_ok=True)
    sheet = np.zeros((256, 256, 4), np.uint8)
    p = parchment(NOTE_W, NOTE_H, 7)
    stain(p, 40, 140, 14, (150, 110, 60), 1)                         # a mug ring, or worse
    stain(p, 112, 156, 5, (120, 20, 24), 2)                          # a drop of blood
    stain(p, 119, 162, 3, (120, 20, 24), 3)
    sphere_mark(p, 24, 150, 9)
    sheet[:NOTE_H, :NOTE_W] = p
    Image.fromarray(sheet).save(os.path.join(RES, 'textures/gui/spherist_note.png'))
    # the item: a folded scrap with scrawl and the mark
    icon = np.zeros((16, 16, 4), np.uint8)
    q = parchment(12, 14, 11, torn=False)
    q[0, :, :3] = (q[0, :, :3] * 0.7).astype(np.uint8); q[-1, :, :3] = (q[-1, :, :3] * 0.7).astype(np.uint8)
    q[:, 0, :3] = (q[:, 0, :3] * 0.7).astype(np.uint8); q[:, -1, :3] = (q[:, -1, :3] * 0.7).astype(np.uint8)
    for y, (x0, x1) in zip((3, 5, 7), ((2, 9), (2, 8), (2, 10))): q[y, x0:x1, :3] = (54, 36, 24)
    q[9:12, 7:10, :3] = (124, 16, 20); q[10, 8, :3] = q[0, 0, :3]
    icon[1:15, 2:14] = q
    icon[1, 11:14, 3] = 0; icon[2, 12:14, 3] = 0                     # a dog-ear
    Image.fromarray(icon).save(os.path.join(RES, 'textures/item/spherist_note.png'))
    print('note art written')
