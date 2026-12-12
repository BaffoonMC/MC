"""The sheep carcass block models: sheared (4 rot x 4 facings, body texture per rot) and woolly
(16 wool colours x 4 facings, body r0 under an inflated fleece - the wool hides the rot).

  python3 bta-villagers/tools/sheep_models.py
"""
import json, os, sys
sys.path.insert(0, os.path.dirname(__file__))
import flay_models as FM
import fix_zfighting

FLAY = FM.FLAY
part = FM.part

SHEEP = {
    'head':   ((0, 0),  (-3, -4, -6), (6, 6, 8),  part((0, 6, -8))),
    'body':   ((28, 8), (-4, -10, -7), (8, 16, 6), part((0, 5, 2), True)),
    'leg_br': ((0, 16), (-2, 0, -2),  (4, 12, 4), part((-3, 12, 7))),
    'leg_bl': ((0, 16), (-2, 0, -2),  (4, 12, 4), part((3, 12, 7))),
    'leg_fr': ((0, 16), (-2, 0, -2),  (4, 12, 4), part((-3, 12, -5))),
    'leg_fl': ((0, 16), (-2, 0, -2),  (4, 12, 4), part((3, 12, -5))),
}
def wool_quads(name, grow, size_ovr=None):
    """UVs from the original box; geometry swollen outward about its centre, the vanilla way."""
    tex, org, size, local = SHEEP[name]
    size = size_ovr or size
    quads = FM.box_quads(tex, org, size)
    cx = [org[i] + size[i] / 2.0 for i in range(3)]
    def swell(p):
        return tuple(cx[i] + (p[i] - cx[i]) * (size[i] + 2.0 * grow) / size[i] for i in range(3))
    return [[(swell(p), uv) for p, uv in q] for q in quads], local

WOOL_SPECS = [('body', 1.75, None), ('head', 0.6, None),
              ('leg_br', 0.5, (4, 6, 4)), ('leg_bl', 0.5, (4, 6, 4)),
              ('leg_fr', 0.5, (4, 6, 4)), ('leg_fl', 0.5, (4, 6, 4))]

def build_el(name, quads, local, to_block, texkey):
    """FM.build's face-matcher, for ready-made quads."""
    quads = [[(to_block(name, local(p)), uv) for p, uv in q] for q in quads]
    pts = [p for q in quads for p, _ in q]
    b = tuple(min(p[i] for p in pts) for i in range(3)) + tuple(max(p[i] for p in pts) for i in range(3))
    key = lambda p: tuple(round(c, 4) for c in p)
    faces = {}
    for q in quads:
        look = {key(p): uv for p, uv in q}
        for face in ('north', 'south', 'west', 'east', 'up', 'down'):
            cs = FM.corners(face, b)
            if all(key(c) in look for c in cs):
                D = [look[key(c)] for c in cs]
                for rot in range(4):
                    c0, c1, c2, c3 = (D[(i + rot) % 4] for i in range(4))
                    if c0[1] == c1[1] and c1[0] == c2[0] and c2[1] == c3[1] and c3[0] == c0[0]:
                        f = {'uv': [FM.r(c0[0] * 16 / FM.TW), FM.r(c0[1] * 16 / FM.TH), FM.r(c2[0] * 16 / FM.TW), FM.r(c2[1] * 16 / FM.TH)], 'texture': texkey}
                        if rot: f['rotation'] = rot * 90
                        faces[face] = f
                        break
                break
    assert len(faces) == 6, (name, faces.keys())
    return {'name': name + '_wool', 'from': [FM.r(c) for c in b[:3]], 'to': [FM.r(c) for c in b[3:]], 'faces': faces}

def pose(name, p):
    x, y, z = p
    return (y - 3, x + 6, -z + 6)          # lying on its right side, legs to +X, head to +Z - the cow's pose

def build_with(texkey, name, to_block, parts):
    e = FM.build(name, to_block, parts)
    for f in e['faces'].values(): f['texture'] = texkey
    return e

ORDER = ['head', 'body', 'leg_br', 'leg_bl', 'leg_fr', 'leg_fl']
FM.TW, FM.TH = 64, 64                       # the sheep's sheets are 64x64

def write(name, textures, elements):
    d = {'ambientocclusion': False, 'textures': textures, 'elements': elements}
    fix_zfighting.fix(d['elements'])
    json.dump(d, open(os.path.join(FLAY, name), 'w'), separators=(', ', ': '))

n = 0
for facing in range(4):
    t = FM.turn(facing)
    tb = lambda nm, p: t(pose(nm, p))
    body = [build_with('#tex', nm, tb, SHEEP) for nm in ORDER]
    for rot in range(4):
        tex = {'tex': 'btavillagers:block/flay_sheepcarcass_r%d' % rot}
        tex['particle'] = tex['tex']
        write('sheepcarcass_%d_%d.json' % (rot, facing), tex, json.loads(json.dumps(body)))
        n += 1
    woolels = []
    for nm, grow, ovr in WOOL_SPECS:
        q, local = wool_quads(nm, grow, ovr)
        woolels.append(build_el(nm, q, local, tb, '#wool'))
    for c in range(16):
        tex = {'tex': 'btavillagers:block/flay_sheepcarcass_r0',
               'wool': 'btavillagers:block/flay_sheepwool_%d' % c,
               'particle': 'btavillagers:block/flay_sheepwool_%d' % c}
        write('sheepcarcassw_%d_%d.json' % (c, facing), tex, json.loads(json.dumps(body + woolels)))
        n += 1
print('wrote', n, 'sheep models')


# ---- on the hook: stages 1-4 (x4 rot, x4 facings, eyes / no eyes) and the bare skeleton ----
sheep_hook_pose = FM.hung(SHEEP, 4, -9, 7, -3, 17)                 # the sheep hangs like the cow does
REL = 'btavillagers:block/'

def bounds(els, name):
    e = next(x for x in els if x.get('name') == name)
    return tuple((e['from'][i], e['to'][i]) for i in range(3))

def write_hook():
    n = 0
    for k in range(4):
        t = FM.turn(k)
        body = [build_with('#tex', nm, lambda a, p: t(sheep_hook_pose(a, p)), SHEEP) for nm in ORDER]
        iron = FM.hook_ironwork(k)
        for st in range(1, 5):
            for rot in range(4):
                for ne in ('', '_ne'):
                    tex = REL + 'flay_sheephook%d_r%d%s' % (st, rot, ne)
                    write('sheephook_%d_%d_%d%s.json' % (st, rot, k, ne),
                          {'tex': tex, 'particle': tex, 'hook': REL + 'meat_hook'},
                          json.loads(json.dumps(body)) + iron)
                    n += 1
    # the skeleton: the cow's bones, each group refitted from the cow's part to the sheep's (facing-0 frame)
    cow = json.load(open(os.path.join(FLAY, 'cowhook_1_0_0.json')))['elements']
    t0 = FM.turn(0)
    sheep0 = [build_with('#tex', nm, lambda a, p: t0(sheep_hook_pose(a, p)), SHEEP) for nm in ORDER]
    fit = [(('skull', 'jaw'), 'head'), (('legbone_br',), 'leg_br'), (('legbone_bl',), 'leg_bl'),
           (('legbone_fr',), 'leg_fr'), (('legbone_fl',), 'leg_fl'), (('',), 'body')]
    for k in range(4):
        d = json.load(open(os.path.join(FLAY, 'cowhook_5_%d.json' % k)))
        els = []
        for e in d['elements']:
            nm = e.get('name')
            if not nm: continue
            part = next(p for keys, p in fit if any(nm.startswith(x) for x in keys))
            m = FM.axis_map(bounds(cow, part), bounds(sheep0, part))
            a, b = FM.turn(k)(m(FM.unturn(k)(e['from']))), FM.turn(k)(m(FM.unturn(k)(e['to'])))
            e = dict(e); e['from'] = [FM.r(min(u, v)) for u, v in zip(a, b)]; e['to'] = [FM.r(max(u, v)) for u, v in zip(a, b)]
            els.append(e)
        d['elements'] = els + FM.hook_ironwork(k)
        fix_zfighting.fix(d['elements'])
        json.dump(d, open(os.path.join(FLAY, 'sheephook_5_%d.json' % k), 'w'), separators=(', ', ': '))
        n += 1
    print('wrote', n, 'sheep hook models')

write_hook()
