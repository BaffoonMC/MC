"""Turns the two renders into the still, its _over and its .quads (as ScreenDeathScene draws them)."""
import pickle, math, sys
import numpy as np
from PIL import Image, ImageFilter
W, H = 640, 400
OUT = sys.argv[1]; name = sys.argv[2]
a = np.fromfile('/tmp/peel/out.rgb', np.uint8).reshape(-1, H, W, 3)
base, idr = a[0].astype(float), a[1]
d = pickle.load(open('/tmp/peel/yours.pkl', 'rb')); CAM = d['cam']; yours = d['quads']

# the grade: drained of colour, dark, gone red
M = np.array([0.66, 0.44, 0.39])
def grade(img):
    lum = img @ np.array([0.3, 0.55, 0.15])
    grassy = (img[..., 1] > img[..., 0] * 1.05)[..., None]
    g = np.where(grassy, lum[..., None] * 0.9 + img * 0.1, lum[..., None] * 0.25 + img * 0.75)
    out = g * M * np.where(grassy, 0.72, 1.0)
    yy, xx = np.mgrid[0:H, 0:W]
    vig = 1 - 0.45 * (((xx - W / 2) / (W / 2)) ** 2 + ((yy - H * 0.48) / (H / 2)) ** 2) ** 1.2
    out *= np.clip(vig, 0.25, 1)[..., None]
    out += np.random.default_rng(1).normal(0, 2.2, out.shape)
    return np.clip(out, 0, 255)
graded = grade(base)

# which pixels are you, and which of your faces show
isyou = (idr[..., 0] == 255) & (idr[..., 2] == 254)
shown = set(np.unique(idr[..., 1][isyou]).tolist())

# the camera, as ./render sets it up
cam = np.array(CAM[:3]); f = np.array(CAM[3:6]) - cam; f /= np.linalg.norm(f)
r = np.array([f[2], 0, -f[0]]); r /= np.linalg.norm(r); r = -r
u = np.cross(r, f); u = u if u[1] >= 0 else -u
focal = H * 0.5 / math.tan(math.radians(CAM[6]) / 2)
def proj(p):
    dd = p - cam; x, y, z = dd @ r, dd @ u, dd @ f
    return W / 2 + x / z * focal, H / 2 - y / z * focal, z

rows = []
for i, (Q, UV, sh, n) in enumerate(yours):
    if i not in shown: continue
    pts = [proj(q) for q in Q]
    depth = np.mean([p[2] for p in pts])
    layer = 1 if n in ('hat', 'jacket', 'rightSleeve', 'leftSleeve', 'rightPants', 'leftPants') else 0
    vals = [layer, round(sh, 3)]
    for (sx, sy, _), (uu, vv) in zip(pts, UV): vals += [float(uu), float(vv), round(sx, 2), round(sy, 2)]
    rows.append((depth, layer, vals))
rows.sort(key=lambda t: (-t[0], t[1]))
with open(OUT + name + '.quads', 'w') as fh:
    fh.write('tint %.3f %.3f %.3f\n' % tuple(M))
    for _, _, v in rows:
        fh.write(' '.join(('%d' % x if k == 0 else ('%.3f' % x if k == 1 else '%.2f' % x)) for k, x in enumerate(v)) + '\n')

# the still (with the stand-in, for when your skin can't be drawn)
still = np.zeros((512, 1024, 4), np.uint8); still[:H, :W, :3] = graded.astype(np.uint8); still[:H, :W, 3] = 255
# the over: the picture with you cut out of it, and the blood on you put back
over = np.zeros((512, 1024, 4), np.uint8); over[:H, :W, :3] = graded.astype(np.uint8); over[:H, :W, 3] = np.where(isyou, 0, 255)
blood = Image.new('RGBA', (W, H), (0, 0, 0, 0))
from PIL import ImageDraw
dr = ImageDraw.Draw(blood)
rng = np.random.default_rng(9)
top = [proj(q)[:2] for Q, UV, sh, n in yours if n == 'head' and UV[:, 0].min() == 8 and UV[:, 1].min() == 8 for q, uv in zip(Q, UV) if uv[1] == 8]
bot = [proj(q)[:2] for Q, UV, sh, n in yours if n == 'head' and UV[:, 0].min() == 8 and UV[:, 1].min() == 8 for q, uv in zip(Q, UV) if uv[1] == 16]
(x0, y0), (x1, y1) = sorted(top)
for k in range(7):                                                         # running down from the torn top edge
    t = rng.uniform(0.04, 0.96); sx, sy = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
    ln = rng.uniform(4, 20) * (1.5 if k < 2 else 1); wd = rng.integers(1, 3)
    col = (int(rng.integers(110, 150)), 8, 10, int(rng.integers(170, 215)))
    dr.line([(sx, sy - 1), (sx + rng.normal(0, 1.2), sy + ln)], fill=col, width=int(wd))
    dr.ellipse([sx - wd, sy + ln - wd * 0.6, sx + wd, sy + ln + wd * 1.2], fill=col)
dr.line([(x0, y0), (x1, y1)], fill=(110, 8, 10, 230), width=2)                # the raw edge
(bx0, by0), (bx1, by1) = sorted(bot)
for k in range(6):                                                         # and where it's still joined at the chin
    t = rng.uniform(0.05, 0.95); sx, sy = bx0 + (bx1 - bx0) * t, by0 + (by1 - by0) * t
    rr_ = rng.uniform(1.5, 4); dr.ellipse([sx - rr_, sy - rr_ * 0.6, sx + rr_, sy + rr_ * 0.8], fill=(105, 6, 8, 220))
blood = blood.filter(ImageFilter.GaussianBlur(0.6))
B = np.array(blood).astype(float)
Bg = B.copy(); Bg[..., :3] = np.clip(B[..., :3] * np.array([1.0, 0.8, 0.8]) * 0.9, 0, 255)
al = Bg[..., 3:4] / 255.0
for arr in (still, over):
    reg = arr[:H, :W].astype(float)
    reg[..., :3] = reg[..., :3] * (1 - al) + Bg[..., :3] * al
    if arr is over: reg[..., 3:4] = np.maximum(reg[..., 3:4], Bg[..., 3:4])
    arr[:H, :W] = np.clip(reg, 0, 255).astype(np.uint8)
Image.fromarray(still).save(OUT + name + '.png')
Image.fromarray(over).save(OUT + name + '_over.png')
print('faces of you shown:', len(rows))
