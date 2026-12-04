"""Rebuilds the cow parts of the meat-hook and carcass block models from the vanilla cow.

Each cow part is the vanilla ModelCow box (same size, same box-UV layout on the 64x32 texture),
placed into the block by a proper rotation, so every face shows its texture at 1:1 with no stretching.
Run from the repo root:  python3 bta-villagers/tools/cow_models.py
Only the named cow elements are rewritten; the hook ironwork and the skeleton (stage 5) are left alone.
"""
import glob, json, os

FLAY = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/models/block/flay')
TW, TH = 64, 32  # cow texture size

def rotx90(p):  # glRotatef(+90, 1, 0, 0) on a model point
    x, y, z = p
    return (x, -z, y)

# name: (texOffs, box origin, box size, local->model function)
def part(pivot, rot=None):
    def f(p):
        q = rotx90(p) if rot else p
        return tuple(a + b for a, b in zip(q, pivot))
    return f

PARTS = {
    'head':   ((0, 0),   (-4, -4, -6), (8, 8, 6),   part((0, 4, -8))),
    'horn_r': ((22, 0),  (-5, -5, -4), (1, 3, 1),   part((0, 4, -8))),
    'horn_l': ((22, 0),  (4, -5, -4),  (1, 3, 1),   part((0, 4, -8))),
    'body':   ((18, 4),  (-6, -10, -7), (12, 18, 10), part((0, 5, 2), True)),
    'udder':  ((52, 0),  (-2, -3, 0),  (4, 6, 2),   part((0, 14, 6), True)),
    'leg_br': ((0, 16),  (-2, 0, -2),  (4, 12, 4),  part((-4, 12, 7))),
    'leg_bl': ((0, 16),  (-2, 0, -2),  (4, 12, 4),  part((4, 12, 7))),
    'leg_fr': ((0, 16),  (-2, 0, -2),  (4, 12, 4),  part((-4, 12, -6))),
    'leg_fl': ((0, 16),  (-2, 0, -2),  (4, 12, 4),  part((4, 12, -6))),
}
PIVOT_X = {'leg_br': -4, 'leg_bl': 4, 'leg_fr': -4, 'leg_fl': 4}

def box_quads(tex, org, size):
    """The six quads of a ModelRenderer box: 4 local vertices each, with the texture pixel at each (Beta ModelBox)."""
    u, v = tex; w, h, d = size
    x1, y1, z1 = org; x2, y2, z2 = x1 + w, y1 + h, z1 + d
    V = [(x1,y1,z1),(x2,y1,z1),(x2,y2,z1),(x1,y2,z1),(x1,y1,z2),(x2,y1,z2),(x2,y2,z2),(x1,y2,z2)]
    spec = [((5,1,2,6), (u+d+w, v+d, u+d+w+d, v+d+h)),
            ((0,4,7,3), (u, v+d, u+d, v+d+h)),
            ((5,4,0,1), (u+d, v, u+d+w, v+d)),
            ((2,3,7,6), (u+d+w, v, u+d+w+w, v+d)),
            ((1,0,3,2), (u+d, v+d, u+d+w, v+d+h)),
            ((4,5,6,7), (u+d+w+d, v+d, u+d+w+d+w, v+d+h))]
    out = []
    for idx, (a, b, c, e) in spec:
        uvs = [(c, b), (a, b), (a, e), (c, e)]  # (a,b,c,e) = (u1,v1,u2,v2); TexturedQuad: v0->(u2,v1) v1->(u1,v1) v2->(u1,v2) v3->(u2,v2)
        out.append([(V[i], uv) for i, uv in zip(idx, uvs)])
    return out

def corners(face, b):
    x0, y0, z0, x1, y1, z1 = b
    return {'north': [(x1,y1,z0),(x0,y1,z0),(x0,y0,z0),(x1,y0,z0)],
            'south': [(x0,y1,z1),(x1,y1,z1),(x1,y0,z1),(x0,y0,z1)],
            'west':  [(x0,y1,z0),(x0,y1,z1),(x0,y0,z1),(x0,y0,z0)],
            'east':  [(x1,y1,z1),(x1,y1,z0),(x1,y0,z0),(x1,y0,z1)],
            'up':    [(x0,y1,z0),(x1,y1,z0),(x1,y1,z1),(x0,y1,z1)],
            'down':  [(x0,y0,z1),(x1,y0,z1),(x1,y0,z0),(x0,y0,z0)]}[face]

def r(x):
    x = round(x, 4)
    return int(x) if x == int(x) else x

def build(name, to_block):
    """to_block(part name, model point) -> block point. Returns the element dict."""
    tex, org, size, local = PARTS[name]
    quads = [[(to_block(name, local(p)), uv) for p, uv in q] for q in box_quads(tex, org, size)]
    pts = [p for q in quads for p, _ in q]
    b = tuple(min(p[i] for p in pts) for i in range(3)) + tuple(max(p[i] for p in pts) for i in range(3))
    key = lambda p: tuple(round(c, 4) for c in p)
    faces = {}
    for q in quads:
        look = {key(p): uv for p, uv in q}
        for face in ('north', 'south', 'west', 'east', 'up', 'down'):
            cs = corners(face, b)
            if all(key(c) in look for c in cs):
                D = [look[key(c)] for c in cs]  # wanted texture pixel at face TL, TR, BR, BL
                for rot in range(4):  # texture rotated clockwise by rot*90: uv corner i lands on face corner i+rot
                    c0, c1, c2, c3 = (D[(i + rot) % 4] for i in range(4))
                    if c0[1] == c1[1] and c1[0] == c2[0] and c2[1] == c3[1] and c3[0] == c0[0]:
                        f = {'uv': [r(c0[0] * 16 / TW), r(c0[1] * 16 / TH), r(c2[0] * 16 / TW), r(c2[1] * 16 / TH)], 'texture': '#tex'}
                        if rot: f['rotation'] = rot * 90
                        faces[face] = f
                        break
                break
    assert len(faces) == 6, (name, faces.keys())
    return {'name': name, 'from': [r(c) for c in b[:3]], 'to': [r(c) for c in b[3:]], 'faces': faces}

def turn(k):  # the block's facing: k quarter turns about the block centre, as the existing files are laid out
    def f(p):
        x, y, z = p
        for _ in range(k): x, z = 16 - z, x
        return (x, y, z)
    return f

HIND_HIP_Y, FRONT_HIP_Y, LEG_Z = 4, -9, 7   # hind hooves at the top of the block, front legs hang from the shoulders
def hook_pose(name, p):
    """Hung by the hind legs from the hook's bar, which runs through both legs just under the hooves.
    Head down, belly to -Z; the front legs hang straight down in front of the face."""
    x, y, z = p
    if name.startswith('leg_'):
        _, _, _, local = PARTS[name]
        px, py, pz = local((0, 0, 0))
        a, bb, c = x - px, y - py, z - pz
        if name.startswith('leg_b'): return (px + 8 + a, HIND_HIP_Y + bb, LEG_Z + c)
        return (px + 8 + a, FRONT_HIP_Y - bb, LEG_Z - c)
    return (x + 8, z - 3, -y + 17)

def carcass_pose(name, p):
    """Lying on its right side, legs out to +X, head to +Z."""
    x, y, z = p
    return (y - 3, x + 6, -z + 6)

def rewrite(pattern, pose, facing_of):
    n = 0
    for f in sorted(glob.glob(os.path.join(FLAY, pattern))):
        k = facing_of(os.path.basename(f))
        t = turn(k)
        d = json.load(open(f))
        d['elements'] = [build(e['name'], lambda nm, p: t(pose(nm, p))) if e.get('name') in PARTS else e for e in d['elements']]
        json.dump(d, open(f, 'w'), separators=(', ', ': '))
        n += 1
    return n

if __name__ == '__main__':
    a = rewrite('cowhook_[1-4]_*.json', hook_pose, lambda b: int(b.replace('_ne', '').split('.')[0].split('_')[3]))
    c = rewrite('cowcarcass_*.json', carcass_pose, lambda b: int(b.split('.')[0].split('_')[2]))
    print(a, 'hook models,', c, 'carcass models')
