"""The surgery kit and the operating table: item icons, the table's block textures and its four facings' models,
and the bruise a villager wears for a week after the ice pick.

    python3 tools/surgery_art.py -> textures/item/surgery_*.png, textures/block/surgery/*.png,
                                    models/block/surgery/table_{north,south,west,east}.json,
                                    textures/entity/villager_bruise.png
(The operating screen's art - textures/gui/surgery_{pick,stitch,eye}.png - is baked from the concept mock-ups:
tools/surgery/.)
"""
import os, json
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
def icon(rows, pal):
    A = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != '.': A[y, x, :3] = pal[c]; A[y, x, 3] = 255
    return A
P={'k':(30,30,34),'s':(198,204,212),'S':(236,240,246),'d':(110,114,122),'w':(108,74,48),'W':(140,98,62),'b':(70,46,30),
   'r':(170,20,20),'R':(220,40,30),'g':(196,232,214),'G':(150,204,180),'h':(110,170,140),'p':(214,120,150),'P':(240,160,180),
   'y':(230,220,190),'Y':(250,246,230),'o':(200,170,90),'c':(150,200,230),'C':(200,230,250),'m':(70,40,70),'e':(100,170,90)}
SAW=icon(["................","................","..kkkkkkkkkk....",".ksSsSsSsSsSk...",".kdddddddddddk..","..kkkkkkkkkkdk..","...........kdk..","...........kwk..","..........kwWk..",".........kwWk...","........kwWk....","........kbk.....","................","................","................","................"],P)
SPOOL=icon(["................","....kkkkkkkk....","....kwWWWWwk....",".....kkkkkk.....",".....krRRrk.....",".....kRrRRk.....",".....krRRrk.....",".....kRrRRk.....",".....kkkkkk.....","....kwWWWWwk....","....kkkkkkkk.R..","............rR..","..............R.","................","................","................"],P)
SEDATIVE=icon(["................","......kkkk......","......kwWk......","......kkkk......",".....kCCCCk.....","....kCccccCk....","....kceeeecCk...","....kceeeeec k..".replace(' ','k'),"....kceeeeeck...","....kceeeeeck...","....kcCeeeeck...",".....kcccck.....","......kkkk......","................","................","................"],P)
GLOVES=icon(["................","..k.k.k.........",".kgkgkgk........",".kgkgkgk.kk.....",".kgggggkkgk.....",".kggggggggk.....",".kGgggggGk......",".kGgggggk.......","..kGgggGk.......","..khhhhhk.......","..khhhhhk.......","...kkkkk........","................","................","................","................"],P)
def pick_icon():
    A = np.zeros((16, 16, 4), np.uint8)
    for i in range(11): A[13 - i, 2 + i] = (200, 206, 216, 255); A[12 - i, 2 + i] = (236, 240, 246, 255) if i > 2 else (200, 206, 216, 255)
    for (x, y) in ((1, 14), (2, 14), (1, 13), (2, 13), (3, 13), (2, 12), (0, 15), (1, 15)): A[y, x] = (120, 124, 134, 255)
    A[2, 13] = (250, 250, 255, 255); return A
def save(a, p):
    p = os.path.join(RES, p); os.makedirs(os.path.dirname(p), exist_ok=True); Image.fromarray(a).save(p)
for name, a in (('sedative', SEDATIVE), ('gloves', GLOVES), ('bone_saw', SAW), ('suture', SPOOL), ('orbitoclast', pick_icon())):
    save(a, 'textures/item/surgery_' + name + '.png')

# ---------- the table: white quilted pad, steel frame, brown leather straps ----------
r = np.random.default_rng(5)
def tex(base, var, rule=None):
    A = np.zeros((16, 16, 4), np.uint8); A[..., 3] = 255
    A[..., :3] = np.clip(np.array(base) + r.integers(-var, var + 1, (16, 16, 1)), 0, 255)
    if rule:
        for y in range(16):
            for x in range(16):
                c = rule(x, y)
                if c is not None: A[y, x, :3] = c
    return A
PAD = tex((232, 232, 226), 6, lambda x, y: (196, 196, 190) if x % 8 == 0 or y % 8 == 0 else (250, 250, 246) if (x % 8 == 1 and y % 8 == 1) else None)
STEEL = tex((196, 200, 208), 8, lambda x, y: (150, 154, 164) if y in (0, 15) else (226, 230, 236) if y == 1 else None)
STRAP = tex((96, 58, 34), 8, lambda x, y: (66, 38, 22) if y in (0, 15) else (190, 190, 196) if (6 <= x <= 9 and 5 <= y <= 10 and (x in (6, 9) or y in (5, 10))) else None)
for n, a in (('pad', PAD), ('steel', STEEL), ('strap', STRAP)): save(a, 'textures/block/surgery/table_' + n + '.png')

# the table, facing south (its length runs north-south, longer than the block it stands in: a villager lies on it)
EL = []
def box(f, t, tx):
    EL.append((list(map(float, f)), list(map(float, t)), tx))
box((1, 12, -6), (15, 14, 22), 'pad')                     # the pad
box((0, 11, -7), (16, 12, 23), 'steel')                   # the frame under it
box((3, 14, 16), (13, 15.5, 21), 'pad')                   # the headrest
for (x, z) in ((1, -5), (13, -5), (1, 19), (13, 19)):     # legs
    box((x, 0, z), (x + 2, 11, z + 2), 'steel')
for x in (1.5, 13.5): box((x, 3, -4), (x + 1, 4, 20), 'steel')   # rails low down
for z in (0, 8, 16): box((0.5, 14, z), (15.5, 14.6, z + 2), 'strap')   # straps
def rot(p, k):
    x, y, z = p
    for _ in range(k): x, z = 16 - z, x
    return [x, y, z]
FACES = ['north', 'east', 'south', 'west']
def model(k):
    els = []
    for f, t, tx in EL:
        a, b = rot(f, k), rot(t, k)
        lo = [min(a[i], b[i]) for i in range(3)]; hi = [max(a[i], b[i]) for i in range(3)]
        faces = {}
        for fn in ('north', 'south', 'east', 'west', 'up', 'down'):
            if fn in ('up', 'down'): u = [lo[0] % 16, lo[2] % 16, (lo[0] % 16) + min(16, hi[0] - lo[0]), (lo[2] % 16) + min(16, hi[2] - lo[2])]
            elif fn in ('north', 'south'): u = [lo[0] % 16, 16 - hi[1], (lo[0] % 16) + min(16, hi[0] - lo[0]), 16 - lo[1]]
            else: u = [lo[2] % 16, 16 - hi[1], (lo[2] % 16) + min(16, hi[2] - lo[2]), 16 - lo[1]]
            u = [max(0.0, min(16.0, v)) for v in u]
            faces[fn] = {'uv': u, 'texture': '#' + tx}
        els.append({'from': lo, 'to': hi, 'faces': faces})
    return {'ambientocclusion': False, 'textures': {'pad': 'btavillagers:block/surgery/table_pad', 'steel': 'btavillagers:block/surgery/table_steel',
            'strap': 'btavillagers:block/surgery/table_strap', 'particle': 'btavillagers:block/surgery/table_steel'}, 'elements': els}
# south is the base; turning it a quarter at a time: west, north, east (the game's direction ids 2..5 = north, south, west, east)
for k, name in ((0, 'south'), (1, 'west'), (2, 'north'), (3, 'east')):
    p = os.path.join(RES, 'models/block/surgery/table_' + name + '.json'); os.makedirs(os.path.dirname(p), exist_ok=True)
    json.dump(model(k), open(p, 'w'), indent=1)

# ---------- the bruise: purple round both eyes, on the head's front face (u 8..16, v 8..18), the eyes left clear ----------
B = np.zeros((64, 64, 4), np.uint8)
for (x0, x1) in ((8, 11), (12, 16)):
    B[11:14, x0:x1] = (70, 40, 80, 210)
    B[13, x0:x1] = (90, 52, 96, 170)
B[12, 9:11, 3] = 0; B[12, 13:15, 3] = 0                   # the eyes themselves
save(B, 'textures/entity/villager_bruise.png')
print('surgery art written')
