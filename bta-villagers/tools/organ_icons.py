"""Draws the cow's and pig's organ icons (raw, cooked, rotten), so each animal's organs look like its own,
in the same pixel-art style as the villager's hand-made icons:
  - every material has its own 6-step colour ramp (outline, deep shadow, shadow, base, light, highlight),
    hue-shifted toward purple in the shadows and warm in the lights
  - light comes from the top left: lit rim top/left, shadow bottom/right, a small highlight near the top left
  - the outline is the darkest shade of whatever it surrounds, never black
Cooked and rotten use the colour change the villager's own cooked/rotten icons have (fitted from them),
plus rot specks for rotten. The villager's icons are left as they are.

  python3 bta-villagers/tools/organ_icons.py
"""
import math, os, random
import numpy as np
from PIL import Image

ITEM = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/textures/item')
ORGANS = ['heart', 'brain', 'lungs', 'liver', 'stomach', 'eye']
OUT, DEEP, SH, MID, LIT, HI = range(6)

# ramps: outline, deep shadow, shadow, base, light, highlight
RAMPS = {
    # cow
    'beef':    [(52, 8, 22), (92, 16, 34), (124, 24, 42), (156, 34, 50), (194, 62, 70), (230, 116, 112)],
    'fat':     [(112, 78, 44), (170, 128, 74), (200, 160, 98), (226, 194, 132), (242, 220, 168), (252, 242, 212)],
    'vessel':  [(84, 60, 72), (140, 112, 122), (176, 150, 156), (208, 188, 190), (230, 216, 214), (248, 240, 236)],
    'cbrain':  [(86, 46, 58), (132, 84, 98), (164, 114, 124), (196, 150, 154), (220, 182, 182), (240, 214, 210)],
    'cbelly':  [(80, 36, 50), (120, 62, 80), (148, 86, 102), (176, 112, 124), (204, 146, 152), (228, 182, 184)],
    'clung':   [(98, 34, 46), (154, 68, 76), (186, 94, 98), (212, 124, 122), (234, 156, 148), (248, 194, 184)],
    'trachea': [(90, 70, 76), (150, 128, 132), (182, 162, 164), (210, 194, 194), (230, 218, 216), (248, 242, 238)],
    'cliver':  [(40, 10, 24), (68, 20, 38), (90, 30, 50), (114, 42, 62), (144, 64, 82), (182, 104, 118)],
    'bile':    [(26, 46, 18), (48, 78, 30), (68, 104, 40), (94, 134, 52), (136, 172, 74), (196, 220, 128)],
    'tripe':   [(92, 78, 66), (146, 132, 114), (176, 164, 144), (204, 194, 174), (226, 218, 200), (244, 238, 224)],
    'sclera':  [(84, 72, 76), (164, 154, 154), (196, 188, 188), (224, 218, 216), (242, 238, 236), (255, 255, 255)],
    'ciris':   [(24, 12, 8), (42, 24, 14), (62, 36, 20), (86, 52, 30), (118, 76, 44), (166, 120, 76)],
    'pupil':   [(8, 6, 6), (12, 8, 8), (16, 10, 10), (20, 14, 14), (40, 30, 30), (220, 220, 220)],
    'lash':    [(30, 20, 18), (30, 20, 18), (40, 28, 26), (52, 38, 34), (70, 52, 46), (90, 70, 64)],
    'nerve':   [(96, 26, 40), (150, 44, 60), (180, 62, 76), (206, 92, 102), (228, 132, 138), (246, 180, 182)],
    # pig
    'pheart':  [(104, 26, 46), (154, 44, 64), (184, 60, 80), (212, 86, 102), (234, 124, 136), (250, 172, 178)],
    'pvessel': [(128, 58, 72), (196, 118, 130), (218, 144, 152), (236, 170, 176), (248, 196, 200), (255, 226, 228)],
    'pbrain':  [(138, 72, 86), (198, 128, 140), (218, 154, 164), (236, 182, 188), (248, 206, 210), (255, 232, 234)],
    'plung':   [(136, 52, 70), (200, 100, 116), (224, 128, 140), (240, 156, 166), (250, 186, 192), (255, 218, 222)],
    'pliver':  [(66, 18, 22), (100, 30, 34), (128, 42, 44), (154, 58, 58), (184, 88, 82), (216, 130, 118)],
    'pstom':   [(124, 58, 66), (190, 108, 114), (212, 134, 138), (232, 160, 160), (244, 186, 184), (252, 214, 212)],
    'ptube':   [(110, 44, 56), (166, 82, 94), (192, 106, 116), (214, 132, 140), (234, 162, 166), (248, 196, 198)],
    'piris':   [(46, 58, 72), (76, 94, 112), (100, 120, 140), (128, 150, 170), (162, 184, 202), (206, 224, 236)],
    'plid':    [(126, 56, 68), (190, 108, 120), (214, 134, 146), (232, 158, 166), (246, 186, 192), (255, 214, 218)],
}

def draw(rows, legend):
    """rows: 16 strings. legend: char -> (ramp, mode); mode 'auto' shades by shape, or a fixed tone index."""
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), [len(r) for r in rows]
    mat = [[legend[c][0] if c in legend else None for c in r] for r in rows]
    mode = [[legend[c][1] if c in legend else None for c in r] for r in rows]
    inside = lambda x, y, m: 0 <= x < 16 and 0 <= y < 16 and mat[y][x] == m
    def run(x, y, dx, dy):
        m, n = mat[y][x], 0
        while inside(x, y, m): n += 1; x += dx; y += dy
        return n
    im = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            m = mat[y][x]
            if m is None:  # outline: darkest shade of the neighbour (below/right first, so shadows read as edges)
                for dx, dy in ((0, -1), (-1, 0), (0, 1), (1, 0)):
                    nx, ny = x + dx, y + dy
                    if 0 <= nx < 16 and 0 <= ny < 16 and mat[ny][nx]:
                        im.putpixel((x, y), RAMPS[mat[ny][nx]][OUT] + (255,)); break
                continue
            md = mode[y][x]
            if md != 'auto': t = md
            else:
                u, l, d, r = run(x, y, 0, -1), run(x, y, -1, 0), run(x, y, 0, 1), run(x, y, 1, 0)
                if d == 1: t = DEEP
                elif r == 1 or d == 2: t = SH
                elif u == 1 or l == 1: t = LIT
                elif u == 2 and l in (2, 3) and d >= 3 and r >= 3: t = HI
                elif r == 2 and d >= 3: t = SH if (x + y) % 2 else MID   # a dithered turn into the shadow side
                else: t = MID
            im.putpixel((x, y), RAMPS[m][t] + (255,))
    return im

A = 'auto'
cow, pig = {}, {}

cow['heart'] = draw([
    "................",
    "......WW..WW....",
    "......WW..WW....",
    "....FFWWFFWWF...",
    "...FFFFFFFFFFF..",
    "..FFFFFFFFFFFFF.",
    ".RRRFFRRRFFRRRR.",
    ".RRRRRRRRRRRRRR.",
    ".RRRRRRRrRRRRRR.",
    ".RRRRRRRrRRRRRR.",
    "..RRRRRRRrRRRR..",
    "..RRRRRRRrRRRR..",
    "...RRRRRRRrRR...",
    "....RRRRRRRR....",
    "......RRRR......",
    "................"],
    {'R': ('beef', A), 'r': ('beef', SH), 'F': ('fat', A), 'W': ('vessel', A)})

cow['brain'] = draw([  # long and low, with winding folds and the cerebellum tucked under the back
    "................",
    "................",
    "................",
    "....GGGGGGGG....",
    "..GGGgggGGGGGG..",
    ".GGggGGGgGGgggG.",
    ".GgGGGgGGggGGGG.",
    ".GGGggGGgGGGggG.",
    ".GgGGGGggGGgGGG.",
    ".GGGgggGGGggGGG.",
    "..GGGGGGgGGGGG..",
    "...GGGGGGGGCCC..",
    "..........CcCC..",
    "...........CC...",
    "................",
    "................"],
    {'G': ('cbrain', A), 'g': ('cbrain', SH), 'C': ('cbelly', A), 'c': ('cbelly', SH)})

cow['lungs'] = draw([
    ".......TT.......",
    ".......tT.......",
    ".......TT.......",
    "..LLL.TttT.LLL..",
    ".LLLLLTLLTLLLLL.",
    ".LLLlLLLLLLlLLL.",
    ".LlLLLlLLlLLLlL.",
    ".LLLLlLLLLlLLLL.",
    ".LLlLLLLLLLLlLL.",
    ".LLLLlLLLLlLLLL.",
    ".LlLLLLLLLLLLlL.",
    ".LLLLlLL.LlLLLL.",
    "..LLLLLL.LLLLL..",
    "..LLLLL...LLLL..",
    "...LLL.....LL...",
    "................"],
    {'L': ('clung', A), 'l': ('clung', SH), 'T': ('trachea', A), 't': ('trachea', SH)})

cow['liver'] = draw([
    "................",
    "................",
    "................",
    "....VVVVVVVV....",
    "..VVVVVVVVVVVV..",
    ".VVVVVVVVVVVVVV.",
    ".VVVVVVVVVVVVVV.",
    ".VVVVVVVVVVVVVV.",
    ".VVVVVVVVVVVVV..",
    "..VVVVVVVVVVV...",
    "...VVVVVVBBV....",
    "......VVBBBB....",
    ".........BB.....",
    "................",
    "................",
    "................"],
    {'V': ('cliver', A), 'B': ('bile', A)})

tripe = [
    "................",
    "................",
    "....HHHHHHHH....",
    "..HHHHHHHHHHHH..",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    ".HHHHHHHHHHHHHH.",
    "..HHHHHHHHHHHH..",
    "....HHHHHHHH....",
    "................",
    "................",
    "................"]
def comb(x, y):  # the honeycomb lining: a diagonal net of small cells
    return (x + y) % 4 == 0 or (x - y) % 4 == 0
cow['stomach'] = draw([''.join(('h' if comb(x, y) else 'H') if c == 'H' else c for x, c in enumerate(r)) for y, r in enumerate(tripe)],
                      {'H': ('tripe', A), 'h': ('tripe', SH)})

def eye(r_ball, r_iris, iris, slit, lashes, lid):
    cx, cy = 7, 7
    rows = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r_ball: rows[y][x] = 'E'
            if d <= r_iris: rows[y][x] = 'I'
            if slit and abs(y - cy) == 0 and abs(x - cx) <= 1: rows[y][x] = 'P'
            if not slit and x == cx and y == cy: rows[y][x] = 'P'
    rows[cy - 1][cx - 1] = '*'
    if lid:
        for x in range(16):
            for y in range(16):
                if rows[y][x] == 'E' and y < cy - r_ball + 2: rows[y][x] = 'Y'
    if lashes:
        top = cy - int(r_ball) - 1
        for x in (cx - 3, cx - 1, cx + 1, cx + 3):
            rows[top][x] = 'K'
    for i in range(4):  # the optic nerve, trailing off down-right
        x, y = cx + int(r_ball * 0.75) + i, cy + int(r_ball * 0.75) + i
        if x < 15 and y < 15: rows[y][x] = 'N'; rows[y][min(x + 1, 14)] = 'N' if i < 3 else rows[y][min(x + 1, 14)]
    legend = {'E': ('sclera', A), 'I': (iris, A), 'P': ('pupil', MID), '*': ('sclera', HI), 'K': ('lash', MID), 'N': ('nerve', A), 'Y': ('plid', A)}
    return draw([''.join(r) for r in rows], legend)

cow['eye'] = eye(5.5, 3.5, 'ciris', True, True, False)

pig['heart'] = draw([
    "................",
    "................",
    "........QQ......",
    ".......QQ.QQ....",
    ".....SSSQQSQ....",
    "....SSSSSSSSS...",
    "...SSSSSSSSSSS..",
    "...SSSSSSsSSSS..",
    "...SSSSSSSsSSS..",
    "...SSSSSSSsSSS..",
    "....SSSSSSSsS...",
    "....SSSSSSSSS...",
    ".....SSSSSSS....",
    "......SSSSS.....",
    "........S.......",
    "................"],
    {'S': ('pheart', A), 's': ('pheart', SH), 'Q': ('pvessel', A)})

pig['brain'] = draw([  # small and round: two smooth halves, a few shallow folds, the cerebellum below
    "................",
    "................",
    "................",
    "................",
    ".....BBBbBBB....",
    "....BBbBbBbBB...",
    "...BBBBBbBBBBB..",
    "...BbBBBbBBbBB..",
    "...BBBbBbBbBBB..",
    "...BBBBBbBBBBB..",
    "....BBbBbBBbB...",
    ".....BBBbBBB....",
    ".......CCC......",
    "........S.......",
    "................",
    "................"],
    {'B': ('pbrain', A), 'b': ('pbrain', SH), 'C': ('pvessel', A), 'S': ('pvessel', SH)})

pig['lungs'] = draw([
    "................",
    "................",
    ".......TT.......",
    ".......tT.......",
    ".......TT.......",
    "...LLL.TT.LLL...",
    "..LLLLLLLLLLLL..",
    "..LLLLLLLLLLLL..",
    "..LLLLL..LLLLL..",
    "..LLLLL..LLLLL..",
    "..LLLLL..LLLLL..",
    "...LLLL..LLLL...",
    "....LL....LL....",
    "................",
    "................",
    "................"],
    {'L': ('plung', A), 'T': ('pvessel', A), 't': ('pvessel', SH)})

pig['liver'] = draw([
    "................",
    "................",
    "................",
    "................",
    "..KKK.KKKK.KK...",
    ".KKKKKKKKKKKKK..",
    ".KkKKKkKKKkKKKK.",
    ".KKKkKKKkKKKkKK.",
    ".KkKKKkKKKkKKKK.",
    ".KKKkKKKkKKKkK..",
    "..KKKK.KKKK.KK..",
    "...KK...KK......",
    "................",
    "................",
    "................",
    "................"],
    {'K': ('pliver', A), 'k': ('pliver', LIT)})

pig['stomach'] = draw([
    "................",
    "......XX........",
    "......XX........",
    ".....UUUU.......",
    "....UUUUUUU.....",
    "...UUUUUUUUU....",
    "..UUUUUUUUUUU...",
    "..UUUuUUUUUUUU..",
    "..UUUUuUUUUUUU..",
    "...UUUUUUUUUUU..",
    "....UUUUUUUUUX..",
    ".....UUUUUUUXX..",
    "...........XX...",
    "..........XX....",
    "................",
    "................"],
    {'U': ('pstom', A), 'u': ('pstom', SH), 'X': ('ptube', A)})

pig['eye'] = eye(4.4, 2.4, 'piris', False, False, True)

# ---------- cooked and rotten: the villager icons' own colour change ----------
def fit(state):
    X, Y = [], []
    for o in ORGANS:
        a = np.array(Image.open(os.path.join(ITEM, 'flay_villager_%s.png' % o)).convert('RGBA')).astype(float)
        b = np.array(Image.open(os.path.join(ITEM, 'flay_%s_villager_%s.png' % (state, o))).convert('RGBA')).astype(float)
        m = (a[..., 3] > 0) & (b[..., 3] > 0)
        X.append(np.c_[a[m][:, :3], np.ones(m.sum())]); Y.append(b[m][:, :3])
    X, Y = np.vstack(X), np.vstack(Y)
    W = np.linalg.lstsq(X, Y, rcond=None)[0]
    res = np.abs(X @ W - Y).max(1)
    return W, [tuple(int(c) for c in Y[i]) for i in np.where(res > 30)[0]], (res > 30).mean()

def apply(im, W, specks=None, rate=0.0, seed=0):
    a = np.array(im).astype(float)
    rgb = np.clip(np.c_[a[..., :3].reshape(-1, 3), np.ones(256)] @ W, 0, 255).reshape(16, 16, 3)
    out = np.dstack([rgb, a[..., 3]]).round().astype(np.uint8)
    if specks:
        rnd = random.Random(seed)
        inner = [(x, y) for y in range(1, 15) for x in range(1, 15) if out[y, x, 3] and all(out[y + dy, x + dx, 3] for dx, dy in ((0, 1), (1, 0), (0, -1), (-1, 0)))]
        for (x, y) in rnd.sample(inner, max(1, int(len(inner) * rate))): out[y, x, :3] = rnd.choice(specks)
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
