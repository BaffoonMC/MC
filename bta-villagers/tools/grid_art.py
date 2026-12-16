"""The Grid (a dimension of black void and a glowing green floor, floated with smooth shapes): its floor tiles (one
cell each, a dim green line down two edges so they meet in a grid, brighter every eighth line), the shapes' finishes
(chrome, copper, clay, crimson), their geometry (one 16-cube the renderer rounds into a sphere, cone, cube or
cylinder), and the 3D Glasses that take you there."""
import os, json
import numpy as np
from PIL import Image
RES = os.path.join(os.path.dirname(__file__), '..', 'src', 'main', 'resources', 'assets', 'btavillagers')
rng = np.random.default_rng(31)
def tile(major_x, major_z):
    a = np.zeros((16, 16, 4), np.uint8); a[..., 3] = 255
    a[..., :3] = np.clip(np.array([6, 9, 12]) + rng.integers(-2, 3, (16, 16, 1)), 0, 255)
    dim, bright, halo = (34, 150, 64), (120, 255, 140), (30, 110, 50)
    a[0, :, :3] = bright if major_z else dim; a[:, 0, :3] = bright if major_x else dim
    if major_z: a[1, :, :3] = np.maximum(a[1, :, :3], halo)
    if major_x: a[:, 1, :3] = np.maximum(a[:, 1, :3], halo)
    if major_x and major_z: a[0, 0, :3] = (200, 255, 210)
    return a
TX = os.path.join(RES, 'textures', 'block')
for n, (mx, mz) in {'grid_floor': (0, 0), 'grid_floor_x': (1, 0), 'grid_floor_z': (0, 1), 'grid_floor_xz': (1, 1)}.items():
    Image.fromarray(tile(mx, mz), 'RGBA').save(os.path.join(TX, n + '.png'))
    os.makedirs(os.path.join(RES, 'models', 'block', 'grid'), exist_ok=True)
    with open(os.path.join(RES, 'models', 'block', 'grid', n + '.json'), 'w') as fh:
        json.dump({'parent': 'minecraft:block/cube_all', 'textures': {'all': 'btavillagers:block/' + n, 'particle': 'btavillagers:block/' + n}}, fh, indent=1)
# the shapes' finishes: smooth, a little variation, so the shading does the work
def finish(base, var, streak=None):
    a = np.zeros((32, 64, 4), np.uint8); a[..., 3] = 255
    yy, xx = np.mgrid[0:32, 0:64]
    c = np.array(base, float)[None, None, :] + rng.normal(0, var, (32, 64, 1))
    if streak: c += (np.sin(xx * 0.9 + yy * 0.35) * streak)[..., None]          # crumpled chrome
    a[..., :3] = np.clip(c, 0, 255); return a
TE = os.path.join(RES, 'textures', 'entity')
for n, args in {'chrome': ((176, 186, 200), 6, 26), 'copper': ((170, 96, 52), 4, 0), 'clay': ((112, 104, 118), 3, 0), 'crimson': ((150, 40, 36), 4, 0)}.items():
    Image.fromarray(finish(*args), 'RGBA').save(os.path.join(TE, 'grid_shape_' + n + '.png'))
geo = {'format_version': '1.12.0', 'minecraft:geometry': [{'description': {'identifier': 'geometry.btavillagers.grid_shape', 'texture_width': 64, 'texture_height': 32,
       'visible_bounds_width': 3, 'visible_bounds_height': 3, 'visible_bounds_offset': [0, 1, 0]},
       'bones': [{'name': 'shape', 'pivot': [0, 0, 0], 'cubes': [{'origin': [-8, 0, -8], 'size': [16, 16, 16], 'uv': [0, 0]}]}]}]}
with open(os.path.join(RES, 'models', 'entity', 'grid_shape.geo.json'), 'w') as fh: json.dump(geo, fh, indent=1)
mj = os.path.join(RES, 'models', 'entity', 'models.json'); m = json.load(open(mj))
p = '/assets/btavillagers/models/entity/grid_shape.geo.json'
if p not in m['model_paths']: m['model_paths'].append(p); json.dump(m, open(mj, 'w'), indent=2)
# the 3D glasses: white card frames, a red lens and a cyan one
T = (0, 0, 0, 0); W, Wd, R, Rl, Cy, Cl, K = (236, 232, 222, 255), (180, 176, 166, 255), (214, 40, 40, 255), (240, 110, 100, 255), (40, 200, 220, 255), (130, 236, 244, 255), (40, 38, 44, 255)
rows = ["................",
        "................",
        "................",
        "................",
        "k..............k",
        "wkkkkkkkkkkkkkkw",
        "wkwwwwwkkwwwwwkw",
        "wkrrlrwwwwcclckw",
        "wkrlrrwkkwcllckw",
        "wkrrrrwk.wcccckw",
        ".kwwwwwk.kwwwwk.",
        "..kkkkk...kkkkk.",
        "................",
        "................",
        "................",
        "................"]
pal = {'w': W, 'k': K, 'r': R, 'l': Rl, 'c': Cy}
ic = np.zeros((16, 16, 4), np.uint8)
for y, r in enumerate(rows):
    for x, ch in enumerate(r):
        if ch in pal: ic[y, x] = pal[ch]
ic[7, 11] = Cl; ic[8, 12] = Cl
Image.fromarray(ic, 'RGBA').save(os.path.join(RES, 'textures', 'item', 'glasses_3d.png'))
print('grid art written')
