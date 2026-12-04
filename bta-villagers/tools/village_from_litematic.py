"""Turns a Litematica schematic of the vanilla plains village pieces into the mod's village piece file
(src/main/resources/assets/btavillagers/village/pieces.txt), which VillagePieces reads at runtime.

  pip install nbtlib
  python3 bta-villagers/tools/village_from_litematic.py plains-village-all-structures.litematic

Each separate structure in the schematic becomes a piece. Modern blocks are mapped to their BTA counterparts;
facing blocks (stairs, doors, wall torches, ladders, beds, chests, furnaces, gates, trapdoors, logs) keep their
direction relative to the piece, and every piece is turned so its front (its outer door) faces north - the
generator turns it again to face the village well. Villagers live where the beds are; a building with a job block
gets a worker of that trade.
"""
import math, os, sys
from collections import Counter, deque
import nbtlib

OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/village/pieces.txt')
N, E, S, W = 0, 1, 2, 3
DIR = {'north': N, 'east': E, 'south': S, 'west': W}
MAX_SIDE = 14            # must fit inside one chunk with room for the street

# modern block -> (BTA Blocks field, meta, mode). mode: '' none, stairs, door, wtorch, ladder, bed, chest, furnace, gate, trap, log, slab
MAP = {
    'cobblestone': ('COBBLE_STONE', 0, ''), 'mossy_cobblestone': ('COBBLE_STONE_MOSSY', 0, ''),
    'oak_planks': ('PLANKS_OAK', 0, ''), 'oak_log': ('LOG_OAK', 0, 'log'), 'stripped_oak_log': ('LOG_OAK', 0, 'log'),
    'stripped_oak_wood': ('LOG_OAK', 0, 'log'), 'oak_stairs': ('STAIRS_PLANKS_OAK', 0, 'stairs'),
    'cobblestone_stairs': ('STAIRS_COBBLE_STONE', 0, 'stairs'), 'oak_slab': ('SLAB_PLANKS_OAK', 0, 'slab'),
    'smooth_stone_slab': ('SLAB_STONE_POLISHED', 0, 'slab'), 'cobblestone_slab': ('SLAB_COBBLE_STONE', 0, 'slab'),
    'smooth_stone': ('STONE_POLISHED', 0, ''), 'oak_fence': ('FENCE_PLANKS_OAK', 0, ''),
    'oak_fence_gate': ('FENCE_GATE_PLANKS_OAK', 0, 'gate'), 'white_terracotta': ('MARBLE', 0, ''),
    'terracotta': ('BRICK_CLAY', 0, ''), 'bricks': ('BRICK_CLAY', 0, ''), 'clay': ('BLOCK_CLAY', 0, ''),
    'glass_pane': ('GLASS', 0, ''), 'white_stained_glass_pane': ('GLASS', 0, ''), 'yellow_stained_glass_pane': ('GLASS', 0, ''),
    'iron_bars': ('FENCE_CHAINLINK', 0, ''), 'oak_door': ('DOOR_PLANKS_OAK', 0, 'door'),
    'wall_torch': ('TORCH_COAL', 0, 'wtorch'), 'torch': ('TORCH_COAL', 5, ''), 'oak_trapdoor': ('TRAPDOOR_PLANKS_OAK', 0, 'trap'),
    'ladder': ('LADDER_OAK', 0, 'ladder'), 'white_bed': ('BED', 0, 'bed'), 'yellow_bed': ('BED', 0, 'bed'),
    'bookshelf': ('BOOKSHELF_PLANKS_OAK', 0, ''), 'lectern': ('BOOKSHELF_PLANKS_OAK', 0, ''),
    'chest': ('CHEST_PLANKS_OAK', 0, 'chest'), 'furnace': ('FURNACE_STONE_IDLE', 0, 'furnace'),
    'smoker': ('FURNACE_STONE_IDLE', 0, 'furnace'), 'blast_furnace': ('FURNACE_BLAST_IDLE', 0, 'furnace'),
    'crafting_table': ('WORKBENCH', 0, ''), 'fletching_table': ('WORKBENCH', 0, ''), 'cartography_table': ('WORKBENCH', 0, ''),
    'smithing_table': ('WORKBENCH', 0, ''), 'loom': ('WORKBENCH', 0, ''), 'stonecutter': ('SLAB_STONE_POLISHED', 0, ''),
    'grindstone': ('SLAB_COBBLE_STONE', 0, ''), 'composter': ('PLANKS_OAK', 0, ''), 'brewing_stand': ('AIR', 0, ''),
    'hay_block': ('WOOL', 4, ''), 'yellow_wool': ('WOOL', 4, ''), 'white_wool': ('WOOL', 0, ''),
    'yellow_carpet': ('AIR', 0, ''), 'white_carpet': ('AIR', 0, ''), 'green_carpet': ('AIR', 0, ''), 'potted_dandelion': ('AIR', 0, ''),
    'farmland': ('FARMLAND_DIRT', 7, ''), 'wheat': ('CROPS_WHEAT', 0, 'age'), 'carrots': ('CROPS_WHEAT', 0, 'age'),
    'water': ('FLUID_WATER_STILL', 0, ''), 'lava': ('FLUID_LAVA_STILL', 0, ''),
    'grass_block': ('GRASS', 0, ''), 'dirt': ('DIRT', 0, ''), 'tall_grass': ('TALLGRASS', 0, 'tall'),
    'dandelion': ('FLOWER_YELLOW', 0, ''), 'poppy': ('FLOWER_RED', 0, ''), 'oxeye_daisy': ('FLOWER_PINK', 0, ''),
    'oak_pressure_plate': ('PRESSURE_PLATE_PLANKS_OAK', 0, ''),
}
JOBS = {'lectern': 1, 'brewing_stand': 2, 'blast_furnace': 3, 'smithing_table': 3, 'grindstone': 3, 'stonecutter': 3,
        'smoker': 4, 'composter': 0, 'fletching_table': 0, 'cartography_table': 0, 'loom': 0}  # Villagers.PROFESSIONS

def load(path):
    root = nbtlib.load(path)
    reg = list(root['Regions'].values())[0]
    sx, sy, sz = (abs(int(reg['Size'][k])) for k in 'xyz')
    pal = [(str(e['Name']).split(':')[1], {str(k): str(v) for k, v in e.get('Properties', {}).items()}) for e in reg['BlockStatePalette']]
    bits = max(2, math.ceil(math.log2(len(pal))))
    longs = [int(v) & 0xFFFFFFFFFFFFFFFF for v in reg['BlockStates']]
    mask, blocks = (1 << bits) - 1, {}
    for i in range(sx * sy * sz):
        st = i * bits; li, off = st >> 6, st & 63
        v = longs[li] >> off
        if off + bits > 64: v |= longs[li + 1] << (64 - off)
        p = v & mask
        if pal[p][0] != 'air':
            x = i % sx; z = (i // sx) % sz; y = i // (sx * sz)
            blocks[(x, y, z)] = pal[p]
    return blocks

def split(blocks, reach=2):
    cols = {}
    for (x, y, z), b in blocks.items(): cols.setdefault((x, z), []).append((y, b))
    seen, parts = set(), []
    for c in sorted(cols):
        if c in seen: continue
        q, cells = deque([c]), []
        seen.add(c)
        while q:
            x, z = q.popleft(); cells.append((x, z))
            for dx in range(-reach, reach + 1):
                for dz in range(-reach, reach + 1):
                    n = (x + dx, z + dz)
                    if n in cols and n not in seen: seen.add(n); q.append(n)
        parts.append({(x, y, z): b for (x, z) in cells for (y, b) in cols[(x, z)]})
    return parts

def rot_xz(x, z, w, d, k):
    """Turn (x, z) in a w x d box k quarter turns clockwise (seen from above); returns new (x, z) and new (w, d)."""
    for _ in range(k):
        x, z, w, d = d - 1 - z, x, d, w
    return x, z, w, d

def front_of(part, x0, z0, x1, z1):
    best = None
    for (x, y, z), (n, pr) in part.items():
        if n == 'oak_door' and pr.get('half') == 'lower':
            for side, dist in ((N, z - z0), (S, z1 - z), (W, x - x0), (E, x1 - x)):
                if best is None or dist < best[0]: best = (dist, side)
    return best[1] if best else N

def convert(part, name_hint):
    xs = [k[0] for k in part]; zs = [k[2] for k in part]; ys = [k[1] for k in part]
    x0, x1, z0, z1, y0, y1 = min(xs), max(xs), min(zs), max(zs), min(ys), max(ys)
    w, d, h = x1 - x0 + 1, z1 - z0 + 1, y1 - y0 + 1
    front = front_of(part, x0, z0, x1, z1)
    k = (N - front) % 4                     # quarter turns clockwise that bring the front to north
    names = Counter(n for (n, _) in part.values())
    out, specs = {}, {}
    for (x, y, z), (n, pr) in part.items():
        if n not in MAP: raise SystemExit('unmapped block ' + n)
        field, meta, mode = MAP[n]
        dirv, flags = -1, 0
        if mode in ('stairs', 'door', 'wtorch', 'ladder', 'bed', 'chest', 'furnace', 'gate', 'trap'):
            f = DIR[pr['facing']]
            if mode in ('stairs', 'door', 'wtorch'): f = (f + 2) % 4         # low step / door panel / wall it hangs on
            dirv = (f + k) % 4
            if mode == 'stairs' and pr.get('half') == 'top': flags |= 8
            if mode == 'door':
                field = 'DOOR_PLANKS_OAK_TOP' if pr.get('half') == 'upper' else 'DOOR_PLANKS_OAK_BOTTOM'
                if pr.get('open') == 'true': flags |= 4
                if pr.get('hinge') == 'right': flags |= 8
            if mode == 'bed' and pr.get('part') == 'head': flags |= 8
            if mode in ('gate', 'trap') and pr.get('open') == 'true': flags |= 4
            if mode == 'trap' and pr.get('half') == 'top': flags |= 8
        elif mode == 'log':
            ax = pr.get('axis', 'y')
            if ax != 'y' and k % 2 == 1: ax = 'x' if ax == 'z' else 'z'
            meta = {'y': 0, 'x': 2, 'z': 1}[ax]                 # mode stays 'log': turned buildings swap x and z
        elif mode == 'slab':
            meta = {'bottom': 0, 'double': 1, 'top': 2}[pr.get('type', 'bottom')]; mode = ''
        elif mode == 'age':
            meta = 7 if n == 'carrots' else int(pr.get('age', 7)); mode = ''
        elif mode == 'tall':
            if pr.get('half') == 'upper': field = 'AIR'
            mode = ''
        key = (field, meta, mode, dirv, flags)
        lx, lz, nw, nd = rot_xz(x - x0, z - z0, w, d, k)
        out[(lx, y - y0, lz)] = key
        specs[key] = None
    nw, nd = (d, w) if k % 2 else (w, d)
    # who lives here: one villager per bed (by the bed), or a worker by the job block
    jobs = [JOBS[n] for n in names if n in JOBS]
    prof = jobs[0] if jobs else -2                        # -2: any trade, picked at random
    spawns = []
    for (lx, ly, lz), key in out.items():
        if key[0] == 'BED' and key[4] & 8:
            spawns.append((lx, ly, lz, prof))
    if not spawns and jobs and names.get('oak_door'):
        cand = [(lx, ly, lz) for (lx, ly, lz), key in out.items() if key[0] == 'WORKBENCH' or key[0].startswith('FURNACE') or key[0] == 'BOOKSHELF_PLANKS_OAK']
        if cand: spawns.append(cand[0] + (prof,))
    # the door the street path leads to: the outer door nearest the front (north) edge
    doors = [(lz, lx) for (lx, ly, lz), key in out.items() if key[0] == 'DOOR_PLANKS_OAK_BOTTOM']
    door = min(doors) if doors else None
    no_door = not names.get('oak_door')
    kind = ('centre' if no_door and not names.get('farmland') and nw == nd and names.get('cobblestone', 0) >= 10
            else 'home' if not no_door else 'farm' if names.get('farmland') else 'lamp' if nw <= 3 and nd <= 3 else 'decor')
    if kind == 'home' and not spawns:                     # nobody's bed in here: one villager in the middle of the room
        spawns.append((nw // 2, 1, nd // 2, prof))
    return dict(kind=kind, w=nw, d=nd, h=h, blocks=out, prof=prof, spawns=spawns, door=door, jobs=jobs, names=names, front=front)

def main(path):
    parts = split(load(path))
    pieces = []
    for i, part in enumerate(parts):
        p = convert(part, i)
        p['name'] = '%s_%d' % (p['kind'], i)
        too_big = max(p['w'], p['d']) > MAX_SIDE
        tiny = len(p['blocks']) < 5
        print('%-10s %2dx%2dx%2d  beds/spawns=%d prof=%2d door=%s %s' % (p['name'], p['w'], p['d'], p['h'], len(p['spawns']), p['prof'], p['door'],
              'SKIPPED (too big for a chunk plot)' if too_big else 'SKIPPED (fragment)' if tiny else ''))
        if not too_big and not tiny: pieces.append(p)
    alphabet = [chr(c) for c in range(33, 127) if chr(c) not in ' #.']
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    with open(OUT, 'w') as f:
        f.write('# Village pieces for BTA Villagers, made by tools/village_from_litematic.py from the vanilla plains village set.\n')
        f.write('# PIECE name kind width depth height doorX doorZ | PAL char field meta mode dir flags | SPAWN x y z profession | layers bottom up, rows front (north) first\n')
        for p in pieces:
            keys = sorted(set(p['blocks'].values()))
            if len(keys) > len(alphabet): raise SystemExit('too many block kinds in ' + p['name'])
            ch = {key: alphabet[i] for i, key in enumerate(keys)}
            dx, dz = (p['door'][1], p['door'][0]) if p['door'] else (-1, -1)
            f.write('PIECE %s %s %d %d %d %d %d\n' % (p['name'], p['kind'], p['w'], p['d'], p['h'], dx, dz))
            for key in keys: f.write('PAL %s %s %d %s %d %d\n' % (ch[key], key[0], key[1], key[2] or '-', key[3], key[4]))
            for s in p['spawns']: f.write('SPAWN %d %d %d %d\n' % s)
            for y in range(p['h']):
                f.write('LAYER\n')
                for z in range(p['d']):
                    f.write(''.join(ch.get(p['blocks'].get((x, y, z)), ' ') if (x, y, z) in p['blocks'] else ' ' for x in range(p['w'])).replace(' ', '.') + '\n')
            f.write('END\n')
    print(len(pieces), 'pieces written to', os.path.normpath(OUT))

if __name__ == '__main__':
    main(sys.argv[1])
