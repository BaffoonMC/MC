"""Stops z-fighting in block models.

Two boxes whose faces lie in the same plane, face the same way and overlap make the GPU flip between them
as the camera moves (the faces "fight"). For every such pair the smaller box's face is pulled EPS pixels
inward, so the bigger box's face is always clearly in front. EPS is far too small to see.

  python3 bta-villagers/tools/fix_zfighting.py      # fixes every block model in the mod in place
flay_models.py runs this on everything it writes.
"""
import glob, json, os

EPS = 0.05  # pixels (1/16 block each)
MODELS = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/models/block')
AX = {'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1)}

def _faces(e):
    f, t = e['from'], e['to']
    for name, (ax, hi) in AX.items():
        if name in e.get('faces', {}):
            o = [i for i in range(3) if i != ax]
            yield name, ax, hi, (t[ax] if hi else f[ax]), (f[o[0]], t[o[0]], f[o[1]], t[o[1]])

def conflicts(els):
    fl = [(i, *fc) for i, e in enumerate(els) if 'rotation' not in e for fc in _faces(e)]
    out = []
    for a in range(len(fl)):
        i, n1, ax, hi, p1, r1 = fl[a]
        for b in range(a + 1, len(fl)):
            j, n2, _, _, p2, r2 = fl[b]
            if i == j or n1 != n2 or abs(p1 - p2) > 1e-6: continue
            if min(r1[1], r2[1]) - max(r1[0], r2[0]) > 1e-6 and min(r1[3], r2[3]) - max(r1[2], r2[2]) > 1e-6:
                out.append((i, j, ax, hi))
    return out

def _vol(e):
    return (e['to'][0] - e['from'][0]) * (e['to'][1] - e['from'][1]) * (e['to'][2] - e['from'][2])

def fix(els):
    """Returns how many faces were pulled in. Edits els in place."""
    n = 0
    for _ in range(50):
        c = conflicts(els)
        if not c: return n
        done = set()
        for i, j, ax, hi in c:
            v = j if _vol(els[j]) <= _vol(els[i]) else i  # the smaller box gives way
            if (v, ax, hi) in done: continue
            e = els[v]
            if hi: e['to'][ax] = round(e['to'][ax] - EPS, 4)
            else: e['from'][ax] = round(e['from'][ax] + EPS, 4)
            done.add((v, ax, hi)); n += 1
    raise RuntimeError('could not separate faces')

def fix_file(path):
    d = json.load(open(path))
    n = fix(d['elements'])
    if n: json.dump(d, open(path, 'w'), separators=(', ', ': '))
    return n

if __name__ == '__main__':
    files = sorted(glob.glob(os.path.join(MODELS, '**', '*.json'), recursive=True))
    changed = sum(1 for f in files if fix_file(f))
    left = sum(1 for f in files if conflicts(json.load(open(f))['elements']))
    print(changed, 'of', len(files), 'models fixed;', left, 'still fighting')
