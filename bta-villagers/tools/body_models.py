"""Block models for carried and set-down bodies that know who they were (TileEntityBody): the villager carcass model,
wearing that body's own skin instead of the rot texture - a villager's trade, a cultist's rank, the Blood Priest, or
the staked skin of one taken down off a stake. The carcass model is laid out on the villager texture layout, so the
mod's own entity textures fit it as they are; they are copied in as block textures (the block atlas needs them there).

    python3 tools/body_models.py -> textures/block/flay_body_<key>.png, models/block/flay/carcass_body_<key>_<facing>.json
"""
import os, json, shutil
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
SRC = {}
for i in range(5): SRC['v%d' % i] = 'textures/entity/villager/%d.png' % i
for r in range(3): SRC['c%d' % r] = 'textures/entity/cultist/%d.png' % r
SRC['bp'] = 'textures/entity/cultist/blood_priest.png'
for f in range(5):
    for p in ('back', 'mouth'): SRC['d%d%s' % (f, p[0])] = 'textures/entity/impaled/dead_%d_%s.png' % (f, p)
for key, src in SRC.items():
    shutil.copyfile(os.path.join(RES, src), os.path.join(RES, 'textures/block/flay_body_%s.png' % key))
    for facing in range(4):
        m = json.load(open(os.path.join(RES, 'models/block/flay/carcass_0_%d.json' % facing)))
        tex = 'btavillagers:block/flay_body_%s' % key
        m['textures'] = {k: tex for k in m['textures']}
        json.dump(m, open(os.path.join(RES, 'models/block/flay/carcass_body_%s_%d.json' % (key, facing)), 'w'))
print(len(SRC), 'bodies x 4 facings')
