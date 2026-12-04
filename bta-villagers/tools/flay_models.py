"""Rebuilds the cow and pig parts of the meat-hook and carcass block models from the game's own models.

Each cow part is the vanilla ModelCow box (same size, same box-UV layout on the 64x32 texture),
placed into the block by a proper rotation, so every face shows its texture at 1:1 with no stretching.
Run from the repo root:  python3 bta-villagers/tools/flay_models.py
Cow files: only the named cow elements are rewritten; the hook ironwork and the cow skeleton (stage 5) are left alone.
Pig files are written whole (hook ironwork copied from the cow's), and the pig skeleton is fitted from the cow's.
Everything written goes through fix_zfighting, so no two faces fight.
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

COW = {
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
PIG = {
    'head':   ((0, 0),   (-4, -4, -8), (8, 8, 8),   part((0, 12, -6))),
    'snout':  ((16, 16), (-2, 0, -9),  (4, 3, 1),   part((0, 12, -6))),
    'body':   ((28, 8),  (-5, -10, -7), (10, 16, 8), part((0, 11, 2), True)),
    'leg_br': ((0, 16),  (-2, 0, -2),  (4, 6, 4),   part((-3, 18, 7))),
    'leg_bl': ((0, 16),  (-2, 0, -2),  (4, 6, 4),   part((3, 18, 7))),
    'leg_fr': ((0, 16),  (-2, 0, -2),  (4, 6, 4),   part((-3, 18, -5))),
    'leg_fl': ((0, 16),  (-2, 0, -2),  (4, 6, 4),   part((3, 18, -5))),
}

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

def build(name, to_block, parts):
    """to_block(part name, model point) -> block point. Returns the element dict."""
    tex, org, size, local = parts[name]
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
def hung(parts, hind_hip, front_hip, leg_z, dy, dz):
    """Hung by the hind legs from the hook's bar, which runs through both legs just under the hooves
    (hooves at the top of the block). Head down, belly to -Z; the front legs hang straight down in front of the face."""
    def pose(name, p):
        x, y, z = p
        if name.startswith('leg_'):
            px, py, pz = parts[name][3]((0, 0, 0))
            a, bb, c = x - px, y - py, z - pz
            if name.startswith('leg_b'): return (px + 8 + a, hind_hip + bb, leg_z + c)
            return (px + 8 + a, front_hip - bb, leg_z - c)
        return (x + 8, z + dy, -y + dz)
    return pose

cow_hook_pose = hung(COW, 4, -9, 7, -3, 17)
pig_hook_pose = hung(PIG, 10, -2, 7, 3, 23)

def cow_carcass_pose(name, p):
    """Lying on its right side, legs out to +X, head to +Z."""
    x, y, z = p
    return (y - 3, x + 6, -z + 6)

def pig_carcass_pose(name, p):
    x, y, z = p
    return (y - 10, x + 5, -z + 4)

import fix_zfighting

def save(name, d):
    fix_zfighting.fix(d['elements'])  # no two faces may share a plane and overlap
    json.dump(d, open(os.path.join(FLAY, name), 'w'), separators=(', ', ': '))

def rewrite(pattern, pose, facing_of):
    """Cow files: rebuild the named cow elements in place."""
    n = 0
    for f in sorted(glob.glob(os.path.join(FLAY, pattern))):
        t = turn(facing_of(os.path.basename(f)))
        d = json.load(open(f))
        d['elements'] = [build(e['name'], lambda nm, p: t(pose(nm, p)), COW) if e.get('name') in COW else e for e in d['elements']]
        save(os.path.basename(f), d)
        n += 1
    return n

FLAY_REL = 'btavillagers:block/'
PIG_ORDER = ['head', 'snout', 'body', 'leg_br', 'leg_bl', 'leg_fr', 'leg_fl']

def hook_ironwork(k):  # the hook as it is drawn with a body on it
    return [e for e in json.load(open(os.path.join(FLAY, 'cowhook_1_0_%d.json' % k)))['elements'] if 'name' not in e]

def write_pig():
    n = 0
    for st in range(1, 5):
        for rot in range(4):
            for k in range(4):
                t = turn(k)
                els = [build(nm, lambda a, p: t(pig_hook_pose(a, p)), PIG) for nm in PIG_ORDER] + hook_ironwork(k)
                for ne in ('', '_ne'):
                    tex = FLAY_REL + 'flay_pighook%d_r%d%s' % (st, rot, ne)
                    save('pighook_%d_%d_%d%s.json' % (st, rot, k, ne), {'ambientocclusion': False,
                        'textures': {'tex': tex, 'particle': tex, 'hook': FLAY_REL + 'meat_hook'}, 'elements': els})
                    n += 1
    for rot in range(4):
        for k in range(4):
            tex = FLAY_REL + 'flay_pigcarcass_r%d' % rot
            t = turn(k)
            els = [build(nm, lambda a, p: t(pig_carcass_pose(a, p)), PIG) for nm in PIG_ORDER]
            save('pigcarcass_%d_%d.json' % (rot, k), {'ambientocclusion': False, 'textures': {'tex': tex, 'particle': tex}, 'elements': els})
            n += 1
    return n

def unturn(k):
    def f(p):
        x, y, z = p
        for _ in range(k): x, z = z, 16 - x
        return (x, y, z)
    return f

def axis_map(src, dst):  # per axis (lo, hi) -> (lo, hi)
    return lambda p: tuple(d[0] + (c - s[0]) * (d[1] - d[0]) / (s[1] - s[0]) for c, s, d in zip(p, src, dst))

# the cow skeleton's parts, refitted to the pig's body (in the facing-0 frame): (name prefixes, cow box, pig box)
SKELETON_FIT = [
    (('skull', 'jaw'), ((4, 12), (-17, -11), (9, 17)), ((4, 12), (-11, -3), (7, 15))),
    (('legbone_br',),  ((2, 6), (4, 16), (5, 9)),      ((3, 7), (10, 16), (5, 9))),
    (('legbone_bl',),  ((10, 14), (4, 16), (5, 9)),    ((9, 13), (10, 16), (5, 9))),
    (('legbone_fr',),  ((2, 6), (-21, -9), (5, 9)),    ((3, 7), (-8, -2), (5, 9))),
    (('legbone_fl',),  ((10, 14), (-21, -9), (5, 9)),  ((9, 13), (-8, -2), (5, 9))),
    (('',),            ((2, 14), (-11, 7), (5, 15)),   ((3, 13), (-5, 11), (5, 13))),  # spine, ribs, pelvis, shoulders
]

def write_pig_skeleton():
    for k in range(4):
        d = json.load(open(os.path.join(FLAY, 'cowhook_5_%d.json' % k)))
        els = []
        for e in d['elements']:
            nm = e.get('name')
            if not nm: continue
            src, dst = next((s_, d_) for keys, s_, d_ in SKELETON_FIT if any(nm.startswith(x) for x in keys))
            m = axis_map(src, dst)
            a, b = turn(k)(m(unturn(k)(e['from']))), turn(k)(m(unturn(k)(e['to'])))
            e = dict(e); e['from'] = [r(min(u, v)) for u, v in zip(a, b)]; e['to'] = [r(max(u, v)) for u, v in zip(a, b)]
            els.append(e)
        d['elements'] = els + hook_ironwork(k)
        save('pighook_5_%d.json' % k, d)
    return 4

if __name__ == '__main__':
    a = rewrite('cowhook_[1-4]_*.json', cow_hook_pose, lambda b: int(b.replace('_ne', '').split('.')[0].split('_')[3]))
    c = rewrite('cowcarcass_*.json', cow_carcass_pose, lambda b: int(b.split('.')[0].split('_')[2]))
    p = write_pig() + write_pig_skeleton()
    print(a, 'cow hook models,', c, 'cow carcass models,', p, 'pig models')
