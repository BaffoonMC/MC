"""Death scene still: the acolytes take your face. Writes the render stream for ./render (base, then the ID pass)
and remembers your faces for the .quads file."""
import sys, json, math, struct, pickle
import numpy as np
sys.argv = sys.argv[:1]
exec(open('/tmp/film5/common.py').read().split("# ---------- models ----------")[0].replace("W, H, FPS = 2560, 1440, 30", "W, H, FPS = 640, 400, 30"))
exec("def R" + open('/tmp/film5/common.py').read().split("def R", 1)[1].split("class Model")[0])
exec("class Model" + open('/tmp/film5/common.py').read().split("class Model", 1)[1].split("\n# ")[0])
from PIL import Image
REL = '../../../../../../../../../../tmp/peel/'
THETA = math.radians(float(__import__('os').environ.get('THETA', '52')))
CAM = [float(v) for v in __import__('os').environ.get('CAM', '-0.55,1.55,1.05,0.05,0.5,1.78,52').split(',')]

def bone_mat(model, pos, yaw, anim, name, scale=1.0):
    anim = anim or {}
    def M(n):
        b = model.bones[n]; piv = np.array(b.get('pivot', [0, 0, 0]), float)
        rest = b.get('rotation', [0, 0, 0]); a = anim.get(n, (0, 0, 0, 0))
        Rm = R(rest[0] + a[0], rest[1] + a[1], rest[2] + a[2])
        T = np.eye(4); T[:3, :3] = Rm; T[:3, 3] = piv - Rm @ piv + np.array([0, a[3], 0])
        return M(b['parent']) @ T if b.get('parent') else T
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    E = np.array([[cy, 0, sy, 0], [0, 1, 0, 0], [-sy, 0, cy, 0], [0, 0, 0, 1]]) @ np.diag([scale / 16] * 3 + [1]); E[:3, 3] = pos
    return E @ M(name)

# ---------- textures ----------
SKIN_STANDIN = addtex(np.array(Image.open('/tmp/peel/standin.png').convert('RGBA')))
CULT = [loadtex('textures/entity/cultist/%d.png' % i) for i in (0, 2, 4)]
rr = np.random.default_rng(3)
def flesh_tex():
    """what is under a face: wet muscle, the eyes left staring, the teeth"""
    T = np.zeros((16, 16, 4), np.uint8); T[..., 3] = 255
    base = np.array([118, 20, 22]) + rr.integers(-14, 15, (16, 16, 1))
    for x in range(16): base[:, x] -= (abs(x - 7.5) > 5) * 14
    base[::3, :] += 10                                                     # the grain of the muscle
    T[..., :3] = np.clip(base, 0, 255)
    for cx in (3, 11):                                                     # eyes (skin rows 12 = face row 4 -> 8..9 here)
        T[8:10, cx - 1:cx + 2, :3] = (232, 226, 214); T[8:10, cx, :3] = (40, 30, 30)
        T[7, cx - 1:cx + 2, :3] = (70, 10, 12)
    T[12:14, 4:12, :3] = (220, 210, 186); T[12:14, 4:12:2, :3] = (190, 176, 150); T[11, 4:12, :3] = (80, 10, 12)  # teeth
    T[10:12, 7:9, :3] = (50, 6, 8)                                         # where the nose was
    return T
FLESH = addtex(flesh_tex())
UNDER = addtex(np.array([[[96, 12, 14, 255]]], np.uint8))                 # the inside of the peeled face
def decal(seed, n=40):
    r = np.random.default_rng(seed); T = np.zeros((n, n, 4), np.uint8)
    yy, xx = np.mgrid[0:n, 0:n]; m = np.zeros((n, n))
    for _ in range(9):
        cx, cy, rad = r.uniform(n * 0.3, n * 0.7), r.uniform(n * 0.3, n * 0.7), r.uniform(n * 0.1, n * 0.28)
        m = np.maximum(m, (rad - np.hypot(xx - cx, yy - cy)) / rad)
    T[..., 0] = 120 + r.integers(-20, 20, (n, n)); T[..., 1] = 10; T[..., 2] = 12; T[..., 3] = (m > 0.05) * 255
    return T
POOL = addtex(decal(7))

# ---------- the scene ----------
player = Model(REL + 'player.geo.json')
cult = Model('models/entity/cultist.geo.json')
skin_quads = []                                                            # (P world, UV skin px, shade) for you

def lying(P, head):
    """standing (feet at the origin, facing -z) -> lying on your back, head towards +z, face up"""
    Q = np.empty_like(P); Q[:, 0] = -P[:, 0]; Q[:, 1] = -P[:, 2] + (4 if head else 2) / 16.0; Q[:, 2] = P[:, 1]
    return Q

def you(out, tex):
    tmp = []
    player.emit(tmp, np.zeros(3), 0.0, tex)
    heads = {id(q) for q in []}
    names = []
    for n in player.order:
        for P, UV in player.quads[n]: names.append(n)
    for (Q, UV, t, sh, tint), n in zip(tmp, names):
        head = n in ('head', 'hat')
        Q2 = lying(Q, head)[::-1]                                         # mirrored, so the skin reads as the game draws it
        UV2 = UV[::-1]
        u0, v0, u1, v1 = UV[:, 0].min(), UV[:, 1].min(), UV[:, 0].max(), UV[:, 1].max()
        front = (u0, v0, u1, v1) in ((8, 8, 16, 16), (40, 8, 48, 16))
        if front:                                                          # the face: peeled up, hinged at one cheek
            hat = u0 == 40
            hz, hy = 24.0 / 16, 8.0 / 16                                   # hinge line: your chin, on the face plane
            Qf = Q2.copy()
            for i in range(4):
                d = Q2[i, 2] - hz; off = (Q2[i, 1] - hy)
                Qf[i, 2] = hz + d * math.cos(THETA) - off * math.sin(THETA)
                Qf[i, 1] = hy + d * math.sin(THETA) + off * math.cos(THETA)
            Q2 = Qf
            if not hat:                                                    # its underside, raw, a hair behind it
                nrm = np.array([0, -math.cos(THETA), math.sin(THETA)]) * 0.004
                out.append((Q2 + nrm, np.array([[0, 0], [0.9, 0], [0.9, 0.9], [0, 0.9]]), UNDER, 0.7, (1, 1, 1)))
        nrm = np.cross(Q2[1] - Q2[0], Q2[3] - Q2[0]); nrm /= np.linalg.norm(nrm); ax = np.abs(nrm)
        shade = (0.62 * ax[0] + 0.8 * ax[2] + (1.0 if nrm[1] > 0 else 0.5) * ax[1]) / ax.sum()
        out.append((Q2, UV2, tex, shade, (1, 1, 1)))
        skin_quads.append((Q2, UV2, shade, n))
    # under the face: what was under it
    y = 8.0 / 16 + 0.0015
    out.append((np.array([[4 / 16, y, 32 / 16], [-4 / 16, y, 32 / 16], [-4 / 16, y, 24 / 16], [4 / 16, y, 24 / 16]]),
                np.array([[0, 0], [16, 0], [16, 16], [0, 16]], float), FLESH, 1.0, (1, 1, 1)))

def oriented_arm(out, S, Hd, tex, u=44, v=46):
    """a sleeve from shoulder S to hand Hd (blocks), textured like the acolyte's arm"""
    L = np.linalg.norm(Hd - S) * 16
    loc = []
    for q in box_quads(u, v, 4, 12, 4, -2, 0, -2, 2, 12, 2):
        P = np.array([p for p, _ in q], float); UV = np.array([t for _, t in q], float)
        P[:, 1] = -P[:, 1] * (L / 12.0); P[:, 0] *= 0.75; P[:, 2] *= 0.75; loc.append((P / 16.0, UV))
    d = (Hd - S) / np.linalg.norm(Hd - S); a = np.array([0, -1.0, 0])
    vv = np.cross(a, d); c = np.dot(a, d); K = np.array([[0, -vv[2], vv[1]], [vv[2], 0, -vv[0]], [-vv[1], vv[0], 0]])
    Rm = np.eye(3) + K + K @ K / (1 + c)
    for P, UV in loc:
        Q = (Rm @ P.T).T + S
        nrm = np.cross(Q[1] - Q[0], Q[3] - Q[0]); nrm /= np.linalg.norm(nrm); ax = np.abs(nrm)
        out.append((Q, UV, tex, (0.62 * ax[0] + 0.8 * ax[2] + (1.0 if nrm[1] > 0 else 0.5) * ax[1]) / ax.sum(), (1, 1, 1)))

def world(out, skin_tex):
    for gx in range(-5, 6):                                                # the ground
        for gz in range(-4, 8):
            out.append((np.array([[gx, 0, gz], [gx + 1, 0, gz], [gx + 1, 0, gz + 1], [gx, 0, gz + 1]], float),
                        np.array([[0, 0], [16, 0], [16, 16], [0, 16]], float), GRASS, 1.0, (1, 1, 1)))
    for cx, cz, s in ((0.1, 1.8, 1.3), (0.5, 1.2, 0.9), (-0.4, 2.3, 0.7)):
        y = 0.003
        out.append((np.array([[cx - s / 2, y, cz - s / 2], [cx + s / 2, y, cz - s / 2], [cx + s / 2, y, cz + s / 2], [cx - s / 2, y, cz + s / 2]]),
                    np.array([[0, 0], [40, 0], [40, 40], [0, 40]], float), POOL, 1.0, (1, 1, 1)))
    you(out, skin_tex)
    # the one doing it: kneeling past the top of your head, bent over you, lifting your face by its top edge
    kpos = np.array([0.0, -0.66, 2.62]); kyaw = 0.0
    kanim = {'waist': (24, 0, 0, 0), 'head': (-22, 0, 0, 0), 'rightLeg': (-90, 0, 0, 0), 'leftLeg': (-90, 0, 0, 0)}
    cult.emit(out, kpos, kyaw, CULT[0], kanim, hidden=('rightArm', 'leftArm', 'arms', 'orb'))
    free_z = 24.0 / 16 + (8.0 / 16) * math.cos(THETA); free_y = 8.0 / 16 + (8.0 / 16) * math.sin(THETA)
    T = bone_mat(cult, kpos, kyaw, kanim, 'torso')
    for side in (-5, 5):
        S = (T @ np.array([side, 22, 0, 1.0]))[:3]
        Hd = np.array([(4.6 / 16) * np.sign(S[0]), free_y - 0.01, free_z + 0.03])
        oriented_arm(out, S, S + (Hd - S) * 0.86, CULT[0], 44, 22)                     # the sleeve
        hand = Hd
        for q in box_quads(44, 46, 3, 3, 3, -1.5, -1.5, -1.5, 1.5, 1.5, 1.5):      # the grey hand, on the edge of your face
            P = np.array([p for p, _ in q], float) / 16.0 + hand; UV = np.array([t for _, t in q], float)
            out.append((P, UV, CULT[0], 0.85, (1, 1, 1)))
    # the others, standing round, leaning in to see
    for pos, yaw, sk, lean in (((-1.15, 0, 3.4), -30.0, 1, 12), ((1.2, 0, 3.35), 30.0, 2, 12), ((-1.7, 0, 1.9), -80.0, 1, 10)):
        cult.emit(out, np.array(pos), yaw, CULT[sk], {'waist': (lean, 0, 0, 0), 'head': (25, 0, 0, 0)}, hidden=('orb',))

def stream(frames):
    o = sys.stdout.buffer
    o.write(struct.pack('<3i', W, H, len(texs)))
    for T in texs: o.write(struct.pack('<2i', T.shape[1], T.shape[0])); o.write(np.ascontiguousarray(T).tobytes())
    for q in frames:
        o.write(struct.pack('<8f', *CAM, 0.0)); o.write(struct.pack('<i', len(q)))
        buf = bytearray()
        for Q, UV, ti, sh, tint in q:
            for j in range(4): buf += struct.pack('<5f', Q[j][0], Q[j][1], Q[j][2], UV[j][0], UV[j][1])
            buf += struct.pack('<4f', sh, *tint); buf += struct.pack('<i', ti)
        o.write(buf)

base = []; world(base, SKIN_STANDIN)
yours = list(skin_quads)
# the ID pass: each face of you in its own flat colour, everything else as it is
ids = []
id_tex = [addtex(np.array([[[255, i, 254, 255]]], np.uint8)) for i in range(len(yours))]
skin_quads.clear()
k = 0
for Q, UV, ti, sh, tint in base:
    if ti == SKIN_STANDIN:
        ids.append((Q, np.array([[0, 0], [0.9, 0], [0.9, 0.9], [0, 0.9]]), id_tex[k], 1.0, (1, 1, 1))); k += 1
    else: ids.append((Q, UV, ti, sh, tint))
pickle.dump({'quads': yours, 'cam': CAM}, open('/tmp/peel/yours.pkl', 'wb'))
stream([base, ids])
