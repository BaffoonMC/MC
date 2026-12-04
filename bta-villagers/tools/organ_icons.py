"""Draws the cow's and pig's organ icons (raw, cooked, rotten), so each animal's organs look like its own.
The villager's icons are the originals; cooked and rotten here use the same colour change the villager's
cooked/rotten icons have (fitted from them), plus rot specks for rotten.

  python3 bta-villagers/tools/organ_icons.py
"""
import math, os, random
import numpy as np
from PIL import Image

ITEM = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/item')
ORGANS = ['heart', 'brain', 'lungs', 'liver', 'stomach', 'eye']

def art(rows, pal):
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    im = Image.new('RGBA', (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': im.putpixel((x, y), tuple(pal[c]) + (255,))
    return im

def pad(rows):
    rows = list(rows)
    top = (16 - len(rows)) // 2
    return ['.' * 16] * top + rows + ['.' * 16] * (16 - len(rows) - top)

# ---------- cow: big, dark, beefy ----------
COW_O = (58, 20, 22)
cow = {}
cow['heart'] = art(pad([
    "......WW..WW....",
    "......Ww..Ww....",
    "....ooWwooWwoo..",
    "...oFFFFFFFFFFo.",
    "..oFfFFfFFFfFFo.",
    "..oRRRRRRRRRRRo.",
    ".oRRrrRRRRRRRRRo",
    ".oRrRRRRRRRRRRdo",
    ".oRRRRRRRRRRRRdo",
    "..oRRRRRRRRRRdo.",
    "..oRRRRRRRRRRdo.",
    "...oRRRRRRRRdo..",
    "....oRRRRRRdo...",
    ".....ooRRRdo....",
    ".......ooo......"]),
    {'o': COW_O, 'W': (236, 222, 206), 'w': (196, 176, 164), 'F': (240, 222, 160), 'f': (214, 186, 118),
     'R': (150, 22, 34), 'r': (196, 60, 66), 'd': (100, 12, 24)})
cow['brain'] = art(pad([
    "....oooooooo....",
    "..ooGgGGGgGGoo..",
    ".oGgGGgGGgGGgGo.",
    ".oGGgGGGgGGGgGo.",
    ".oGgGGgGGGgGGGo.",
    ".oGGGgGGgGGgGGo.",
    "..oGgGGGGgGGGo..",
    "...ooooooooCCo..",
    "..........oCco..",
    "...........oo..."]),
    {'o': COW_O, 'G': (206, 168, 164), 'g': (150, 104, 108), 'C': (176, 120, 124), 'c': (130, 82, 88)})
cow['lungs'] = art([
    ".......TT.......",
    ".......Tt.......",
    "..ooo..TT..ooo..",
    ".oLLLoTTTToLLLo.",
    "oLlLLLoTToLLLlLo",
    "oLLLlLLooLLlLLLo",
    "oLlLLLlLoLlLLlLo",
    "oLLLlLLLoLLLlLLo",
    "oLlLLLlLoLlLLLLo",
    "oLLLLlLLoLLlLLLo",
    "oLlLLLLLoLLLLlLo",
    ".oLLlLLLoLLLlLo.",
    ".oLLLLLo.oLLLLo.",
    "..oLLLo...oLLo..",
    "...ooo.....oo...",
    "................"],
    {'o': COW_O, 'T': (222, 214, 206), 't': (170, 158, 152), 'L': (222, 134, 124), 'l': (170, 84, 82)})
cow['liver'] = art(pad([
    "...oooooooooo...",
    ".ooVVVVVVVVVVoo.",
    "oVVvVVVVVVVVVVVo",
    "oVvVVVVVVVVVVVVo",
    "oVVVVVVVVVVVVVdo",
    ".oVVVVVVVVVVVddo",
    "..oVVVVVVVVddo..",
    "...ooVVVVGGoo...",
    ".......oGgo.....",
    "........oo......"]),
    {'o': COW_O, 'V': (104, 36, 52), 'v': (150, 70, 86), 'd': (70, 22, 34), 'G': (96, 132, 52), 'g': (62, 92, 34)})
tripe = pad([
    "....oooooooo....",
    "..ooXXXXXXXXoo..",
    ".oXXXXXXXXXXXXo.",
    ".oXXXXXXXXXXXXo.",
    "oXXXXXXXXXXXXXXo",
    "oXXXXXXXXXXXXXXo",
    "oXXXXXXXXXXXXXXo",
    ".oXXXXXXXXXXXXo.",
    ".oXXXXXXXXXXXXo.",
    "..ooXXXXXXXXoo..",
    "....oooooooo...."])
tripe = [''.join(('h' if (y % 3 == 0 or (x + (y // 3) % 2 * 2) % 4 == 0) else 'H') if c == 'X' else c for x, c in enumerate(r)) for y, r in enumerate(tripe)]
cow['stomach'] = art(tripe, {'o': (92, 80, 70), 'H': (226, 218, 196), 'h': (168, 156, 136)})

def eye(r_ball, r_iris, iris, iris2, pupil_w, pupil_h, lashes, lid, outline, nerve):
    rows = [['.'] * 16 for _ in range(16)]
    cx, cy = 7.0, 7.0
    pal = {'o': outline, 'E': (238, 232, 226), 'e': (204, 192, 188), 'I': iris, 'i': iris2, 'p': (16, 10, 10),
           'h': (255, 255, 255), 'k': (44, 30, 28), 'L': lid, 'N': nerve, 'n': tuple(int(c * 0.7) for c in nerve)}
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r_ball - 0.6: rows[y][x] = 'e' if (x - cx) + (y - cy) > r_ball * 0.7 else 'E'
            elif d <= r_ball + 0.4: rows[y][x] = 'o'
            if d <= r_iris: rows[y][x] = 'i' if d > r_iris - 1 else 'I'
            if abs(x - cx) <= pupil_w / 2 and abs(y - cy) <= pupil_h / 2: rows[y][x] = 'p'
    rows[int(cy - r_iris + 1)][int(cx - 1)] = 'h'
    if lid:
        for x in range(16):
            for y in range(16):
                d = math.hypot(x - cx, y - cy)
                if r_ball - 0.6 < d <= r_ball + 0.6 and y < cy - 1: rows[y][x] = 'L'
    if lashes:
        for x in range(int(cx - r_ball + 2), int(cx + r_ball - 1), 2):
            y = int(cy - math.sqrt(max(0, (r_ball + 0.5) ** 2 - (x - cx) ** 2))) - 1
            if y >= 0: rows[y][x] = 'k'
    for t in range(5):  # the optic nerve trails off down-right
        x, y = int(cx + r_ball * 0.7 + t), int(cy + r_ball * 0.7 + t)
        if x < 16 and y < 16: rows[y][x] = 'N' if t % 2 == 0 else 'n'
    return art([''.join(r) for r in rows], pal)

cow['eye'] = eye(5.6, 3.6, (82, 48, 28), (52, 30, 18), 4, 1, True, None, (70, 40, 40), (196, 92, 96))

# ---------- pig: smaller, pinker, softer ----------
PIG_O = (122, 52, 62)
pig = {}
pig['heart'] = art(pad([
    ".......PP.......",
    "......oPpo.pp...",
    ".....ooPPoopo...",
    "....oSSSSSSSo...",
    "...oSssSSSSSSo..",
    "...oSsSSSSSSSo..",
    "...oSSSSSSSSdo..",
    "...oSSSSSSSSdo..",
    "....oSSSSSSdo...",
    "....oSSSSSSdo...",
    ".....oSSSSdo....",
    "......oSSdo.....",
    ".......oo......."]),
    {'o': PIG_O, 'P': (244, 170, 178), 'p': (206, 128, 140), 'S': (214, 72, 88), 's': (244, 130, 140), 'd': (160, 42, 60)})
pig['brain'] = art(pad([
    "......oooo......",
    ".....oBBbBo.....",
    "....oBbBBBBo....",
    "....oBBBbBBo....",
    "....oBBbBBbo....",
    ".....oBBBBo.....",
    "......oooo......",
    ".......oSo......",
    ".......oo......."]),
    {'o': PIG_O, 'B': (246, 196, 200), 'b': (214, 150, 160), 'S': (226, 160, 168)})
pig['lungs'] = art(pad([
    ".......TT.......",
    ".......Tt.......",
    "...ooo.TT.ooo...",
    "..oLLLoTToLLLo..",
    ".oLLLLLooLLLLLo.",
    ".oLsLLLooLLLsLo.",
    ".oLLLLLooLLLLLo.",
    ".oLLLLLooLLLLLo.",
    "..oLLLLooLLLLo..",
    "...oLLo..oLLo...",
    "....oo....oo...."]),
    {'o': PIG_O, 'T': (240, 220, 222), 't': (200, 170, 176), 'L': (244, 156, 168), 's': (252, 204, 210)})
pig['liver'] = art(pad([
    "..ooo..ooo..oo..",
    ".oKKKooKKKooKKo.",
    "oKkKKKoKkKKoKKKo",
    "oKKKkKKKKkKKKkKo",
    "oKkKKKkKKKKkKKKo",
    "oKKKkKKKkKKKkKdo",
    ".oKkKKKkKKKkKdo.",
    "..oKKKoKKKoKdo..",
    "...ooo.ooo.oo..."]),
    {'o': PIG_O, 'K': (156, 58, 56), 'k': (196, 104, 96), 'd': (110, 36, 38)})
pig['stomach'] = art(pad([
    "......oTo.......",
    "......oTo.......",
    "....ooUUoo......",
    "...oUUUUUUoo....",
    "..oUuUUUUUUUo...",
    "..oUUUUUUUUUUo..",
    "..oUUuUUUUUUUo..",
    "...oUUUUUUUUUUo.",
    "....oUUUUUUUUdo.",
    ".....ooUUUUUdTo.",
    ".......oooooTo..",
    "...........oTo..",
    "............o..."]),
    {'o': PIG_O, 'T': (214, 124, 132), 'U': (238, 164, 166), 'u': (252, 206, 206), 'd': (196, 112, 118)})
pig['eye'] = eye(4.2, 2.3, (150, 172, 190), (104, 124, 142), 1, 1, False, (232, 146, 156), (130, 70, 76), (226, 120, 128))

# ---------- cooked and rotten: the villager icons' own colour change ----------
def fit(state):
    X, Y, specks = [], [], []
    for o in ORGANS:
        a = np.array(Image.open(os.path.join(ITEM, 'flay_villager_%s.png' % o)).convert('RGBA')).astype(float)
        b = np.array(Image.open(os.path.join(ITEM, 'flay_%s_villager_%s.png' % (state, o))).convert('RGBA')).astype(float)
        m = (a[..., 3] > 0) & (b[..., 3] > 0)
        X.append(np.c_[a[m][:, :3], np.ones(m.sum())]); Y.append(b[m][:, :3])
    X, Y = np.vstack(X), np.vstack(Y)
    W = np.linalg.lstsq(X, Y, rcond=None)[0]
    res = np.abs(X @ W - Y).max(1)
    specks = [tuple(int(c) for c in Y[i]) for i in np.where(res > 30)[0]]
    return W, specks, (res > 30).mean()

def apply(im, W, specks=None, rate=0.0, seed=0):
    a = np.array(im).astype(float)
    rgb = np.clip(np.c_[a[..., :3].reshape(-1, 3), np.ones(256)] @ W, 0, 255).reshape(16, 16, 3)
    out = np.dstack([rgb, a[..., 3]]).round().astype(np.uint8)
    if specks:
        rnd = random.Random(seed)
        for y in range(16):
            for x in range(16):
                if out[y, x, 3] and rnd.random() < rate: out[y, x, :3] = rnd.choice(specks)
    return Image.fromarray(out)

if __name__ == '__main__':
    Wc, _, _ = fit('cooked')
    Wr, specks, rate = fit('rotten')
    for name, icons in (('cow', cow), ('pig', pig)):
        for i, o in enumerate(ORGANS):
            raw = icons[o]
            raw.save(os.path.join(ITEM, 'flay_%s_%s.png' % (name, o)))
            apply(raw, Wc).save(os.path.join(ITEM, 'flay_cooked_%s_%s.png' % (name, o)))
            apply(raw, Wr, specks, rate, seed=i + (100 if name == 'pig' else 0)).save(os.path.join(ITEM, 'flay_rotten_%s_%s.png' % (name, o)))
    print('36 icons written')
