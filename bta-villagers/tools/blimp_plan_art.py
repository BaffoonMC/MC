"""The stolen blimp plan: its item (old parchment, the blimp in red ink, a wax seal), the three parts it calls for
(envelope, gondola, engine), the wool blimp they make, and the plan's own screen - the parchment with the blimp drawn
across it, leader lines out to where the screen writes what each part takes, and the workbench grid it's made in.
All drawn here, by hand; the screen adds the words (in the game's font) and the items' own icons at run time."""
import os, math, random
import numpy as np
from PIL import Image
RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'btavillagers')
T = (0, 0, 0, 0)
def C(*c): return tuple(c) + (255,)
def blank(n=16): return [[T] * n for _ in range(n)]
def put(im, x, y, c):
    if 0 <= y < len(im) and 0 <= x < len(im[0]): im[y][x] = c
def outline(im, col):
    n = len(im); a = [[im[y][x][3] > 0 for x in range(n)] for y in range(n)]
    for y in range(n):
        for x in range(n):
            if a[y][x] and any(not (0 <= x + dx < n and 0 <= y + dy < n) or not a[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                im[y][x] = col
def save(im, path): Image.fromarray(np.array(im, np.uint8), 'RGBA').save(path)
def from_map(rows, pal):
    im = blank(len(rows))
    for y, r in enumerate(rows):
        for x, ch in enumerate(r):
            if ch in pal: im[y][x] = pal[ch]
    return im
PAPER, PAPER2, PAPERO, INK, INK2 = C(214, 192, 148), C(188, 164, 118), C(92, 70, 40), C(128, 28, 24), C(176, 96, 70)
WAX, WAXH, WAXD = C(170, 34, 30), C(220, 80, 60), C(100, 18, 18)
BL = ["F..LLLLLL...", "FLL......LL.", "FL..M.M.M..L", "FLL......LL.", "F..LLLLLL...", "....r..r....", "....GGGG...."]

def plan_icon():
    im = blank()
    for y in range(1, 15):
        for x in range(1, 15): put(im, x, y, PAPER if (x * 7 + y * 3) % 11 else PAPER2)
    for (x, y) in ((14, 1), (13, 1), (14, 2), (1, 14), (2, 14), (1, 13)): put(im, x, y, T)
    put(im, 12, 1, PAPERO); put(im, 13, 2, PAPERO); put(im, 14, 3, PAPER2)
    for j, row in enumerate(BL):
        for i, ch in enumerate(row):
            if ch in 'LG': put(im, 2 + i, 3 + j, INK)
            elif ch in 'FMr': put(im, 2 + i, 3 + j, INK2)
    for (x, y, c) in ((10, 11, WAX), (11, 11, WAX), (12, 11, WAX), (10, 12, WAX), (11, 12, WAXH), (12, 12, WAX), (10, 13, WAX), (11, 13, WAX), (12, 13, WAX), (9, 12, WAXD), (13, 12, WAXD), (11, 10, WAXD), (11, 14, WAXD)):
        put(im, x, y, c)
    outline(im, PAPERO); return im

def envelope_icon():
    """the balloon, folded down into a fat roll of cream wool, tied round with string"""
    W1, W2, W3, S, S2 = C(232, 226, 208), C(208, 200, 178), C(246, 242, 228), C(150, 120, 80), C(112, 86, 54)
    rows = ["................",
            "................",
            "................",
            "....hhhhhhhh....",
            "..hwwwwwwwwwwh..",
            ".hwwkwwkwwkwwwh.",
            ".wwsswwwwwwsswk.",
            ".wkssbwwwwbsswk.",
            ".wwsswkwwkwssww.",
            ".wwsswwwwwwsswk.",
            ".kwwkwwkwwkwwwk.",
            "..wwwwwwwwwwww..",
            "....kkkkkkkk....",
            "................",
            "................",
            "................"]
    im = from_map(rows, {'w': W1, 'k': W2, 'h': W3, 's': S, 'b': S2})
    outline(im, C(96, 84, 64)); return im

def gondola_icon():
    """a little wooden gondola, its rail and a rope at each end"""
    P1, P2, P3, R, D = C(164, 120, 72), C(132, 94, 54), C(196, 152, 98), C(170, 150, 110), C(86, 56, 32)
    rows = ["................",
            "..r..........r..",
            "..r..........r..",
            "..r..........r..",
            "..r..........r..",
            ".hhhhhhhhhhhhhh.",
            ".pqpppqpppqpppq.",
            ".pppqpppqpppqpp.",
            ".dddddddddddddd.",
            "..pqpppqpppqpp..",
            "..ppppqpppqppp..",
            "...pppppppppp...",
            "....qqqqqqqq....",
            "................",
            "................",
            "................"]
    im = from_map(rows, {'p': P1, 'q': P2, 'h': P3, 'r': R, 'd': D})
    outline(im, C(52, 34, 18)); return im

def engine_icon():
    """the engine: a steel housing, a red-hot vent, a propeller on its shaft"""
    S1, S2, S3, B, Rd, Hub = C(170, 174, 182), C(126, 130, 140), C(206, 210, 218), C(92, 72, 50), C(220, 60, 40), C(84, 86, 94)
    rows = ["................",
            "..........b.....",
            ".........bb.....",
            "........bb......",
            "..hhhhh.b.......",
            ".hsssssxu.......",
            ".sssssssxuuu....",
            ".sttsrtsxuuu....",
            ".sssssssxuuu....",
            ".tssssssxu......",
            "..ttttt.b.......",
            "........bb......",
            ".........bb.....",
            "..........b.....",
            "................",
            "................"]
    im = from_map(rows, {'s': S1, 't': S2, 'h': S3, 'b': B, 'r': Rd, 'x': Hub, 'u': S2})
    outline(im, C(40, 40, 46)); return im

def blimp_icon():
    """the wool blimp itself: a cream balloon, its stitched seam, the fin, the gondola under it"""
    W1, W2, W3, F, G, G2 = C(234, 228, 212), C(206, 198, 176), C(248, 244, 232), C(196, 186, 160), C(150, 108, 62), C(112, 78, 42)
    rows = ["................",
            "................",
            "....hhhhhhh.....",
            "f.hwwwwwwwwww...",
            "ffwwwwwwwwwwww..",
            "fwkwkwkwkwkwkww.",
            "ffwwwwwwwwwwww..",
            "f.kwwwwwwwwwk...",
            "....kkkkkkk.....",
            ".....r...r......",
            ".....r...r......",
            "....ggggggg.....",
            "....qgqgqgq.....",
            ".....qqqqq......",
            "................",
            "................"]
    im = from_map(rows, {'w': W1, 'k': W2, 'h': W3, 'f': F, 'g': G, 'q': G2, 'r': C(170, 150, 110)})
    outline(im, C(70, 58, 44)); return im

# ---------------------------------------------------------------- the screen: 248 x 168 of parchment on a 256 sheet
SW, SH = 248, 168
# where the screen puts things (ScreenBlimpPlan reads the same numbers)
CALLOUTS = {'envelope': (8, 22), 'rigging': (170, 24), 'engine': (8, 94), 'gondola': (170, 94)}
GRID = (97, 108)                                       # the workbench grid, 3 x 3 cells of 18
def plan_screen():
    rng = random.Random(5); img = np.zeros((256, 256, 4), np.uint8)
    P0, P1, EDGE = np.array([214, 192, 148]), np.array([196, 172, 124]), np.array([120, 92, 52])
    for y in range(SH):
        for x in range(SW):
            if (SW - x) + y < 24 + rng.randint(0, 3): continue           # the top right corner, burnt off
            if x + (SH - y) < 14 + rng.randint(0, 2): continue           # the bottom left, torn
            e = min(x, SW - 1 - x, y, SH - 1 - y)
            c = P0 if rng.random() > 0.18 and (x * 7 + y * 13) % 23 else P1
            if e < 4: c = (c * (0.78 + 0.05 * e)).astype(int)
            img[y, x, :3] = c; img[y, x, 3] = 255
    for y in range(SH):                                                  # the scorched rim
        for x in range(SW):
            d = (SW - x) + y
            if img[y, x, 3] and 24 <= d <= 29: img[y, x, :3] = (70 + rng.randint(0, 30), 46, 24) if d < 27 else (150, 110, 62)
    ink, ink2, inkf = (128, 28, 24), (160, 54, 44), (176, 110, 84)
    def dot(x, y, c=ink):
        x, y = int(round(x)), int(round(y))
        if 0 <= x < SW and 0 <= y < SH and img[y, x, 3]: img[y, x, :3] = c if rng.random() > 0.08 else ink2
    def line(x0, y0, x1, y1, c=ink):
        n = int(max(abs(x1 - x0), abs(y1 - y0))) + 1
        for i in range(n + 1): t = i / max(n, 1); dot(x0 + (x1 - x0) * t, y0 + (y1 - y0) * t, c)
    def ell(cx, cy, rx, ry, c=ink, a0=0, a1=2 * math.pi, steps=360):
        for i in range(steps + 1): a = a0 + (a1 - a0) * i / steps; dot(cx + rx * math.cos(a), cy + ry * math.sin(a), c)
    cx, cy, rx, ry = 128, 50, 48, 17                                     # the balloon
    ell(cx, cy, rx, ry); ell(cx, cy, rx - 1, ry - 1, ink2)
    for k in (-30, -15, 0, 15, 30):                                      # its seams, stitched
        h = int(ry * math.sqrt(1 - (k / rx) ** 2))
        for y in range(-h + 1, h):
            if y % 3 != 1: dot(cx + k + round(2 * (1 - (y / h) ** 2) * (1 if k > 0 else -1 if k < 0 else 0)), cy + y, ink2)
            else: dot(cx + k - 1, cy + y); dot(cx + k + 1, cy + y)
    for (a, b) in (((86, 42), (72, 30)), ((72, 30), (96, 36)), ((86, 58), (72, 70)), ((72, 70), (96, 64)), ((81, 50), (70, 50)), ((70, 45), (70, 55))):
        line(*a, *b)                                                     # the fins at its tail
    ell(cx + rx - 3, cy, 3, 6, ink2, -math.pi / 2, math.pi / 2, 50)
    gx0, gx1, gy = 108, 150, 80                                          # the gondola, on its ropes
    for x0 in (110, 122, 136, 148): line(x0, cy + ry - 2 + (0 if abs(x0 - cx) > 18 else 1), x0, gy)
    line(gx0, gy, gx1, gy); line(gx0 - 3, gy + 1, gx1 + 3, gy + 1); line(gx0 - 3, gy + 1, gx0, gy + 8); line(gx1 + 3, gy + 1, gx1, gy + 8); line(gx0, gy + 8, gx1, gy + 8)
    for x in range(gx0 + 3, gx1 - 2, 5): line(x, gy + 3, x, gy + 6, ink2)
    line(gx0 - 5, gy + 4, gx0 - 11, gy + 4); line(gx0 - 11, gy - 2, gx0 - 11, gy + 10)        # the propeller, at its stern
    line(gx0 - 12, gy - 2, gx0 - 10, gy - 2); line(gx0 - 12, gy + 10, gx0 - 10, gy + 10)
    ell(gx1 - 8, gy - 4, 3, 3, ink, 0, 2 * math.pi, 30); line(gx1 - 8, gy - 1, gx1 - 8, gy)   # the wheel
    # leader lines out to the callouts
    line(50, 36, 86, 44, inkf); line(168, 38, 166, 46, inkf); line(56, 104, gx0 - 12, gy + 6, inkf); line(168, 104, gx1 + 3, gy + 6, inkf)
    gx, gy2 = GRID                                                       # the workbench grid, ruled in ink
    for i in range(4):
        line(gx, gy2 + i * 18, gx + 54, gy2 + i * 18, ink2); line(gx + i * 18, gy2, gx + i * 18, gy2 + 54, ink2)
    line(gx + 27, gy2 - 6, gx + 27, gy2 - 2, inkf); line(gx + 25, gy2 - 4, gx + 27, gy2 - 2, inkf); line(gx + 29, gy2 - 4, gx + 27, gy2 - 2, inkf)
    SX, SY = 224, 146                                                    # the seal
    for y in range(-11, 12):
        for x in range(-12, 13):
            d = (x / 12) ** 2 + (y / 11) ** 2 + 0.08 * math.sin(math.atan2(y, x) * 7)
            if d < 1 and img[SY + y, SX + x, 3]: img[SY + y, SX + x, :3] = (170, 34, 30) if d < 0.75 else (132, 22, 20)
    for t in range(-4, 5): img[SY, SX + t, :3] = (100, 14, 14); img[SY + t, SX, :3] = (100, 14, 14)
    for a in range(0, 360, 45):
        r = math.radians(a); img[int(round(SY + 6 * math.sin(r))), int(round(SX + 6 * math.cos(r))), :3] = (220, 80, 60)
    img[SY - 3, SX - 2, :3] = (236, 120, 96); img[SY - 2, SX - 3, :3] = (236, 120, 96)
    return img

if __name__ == '__main__':
    it = os.path.join(RES, 'textures', 'item')
    save(plan_icon(), os.path.join(it, 'blimp_plan.png'))
    save(envelope_icon(), os.path.join(it, 'blimp_envelope.png'))
    save(gondola_icon(), os.path.join(it, 'blimp_gondola.png'))
    save(engine_icon(), os.path.join(it, 'blimp_engine.png'))
    save(blimp_icon(), os.path.join(it, 'wool_blimp.png'))
    Image.fromarray(plan_screen(), 'RGBA').save(os.path.join(RES, 'textures', 'gui', 'blimp_plan.png'))
    print('plan art written')
