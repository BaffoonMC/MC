"""Cut a sound compilation you supply into the mod's sound events - for your own build only.

The compilation this was made for is a third-party recording (not ours to redistribute), so nothing it
produces is kept in this repository: point it at your file and at an unpacked mod jar, and it writes the
cut .ogg files and a sounds.json override there. The repo itself keeps the synthesised set
(tools/bearer_sound.py), which is what a shared build uses.

    python3 tools/splice_user_sounds.py ravager  <compilation.mp3> <unpacked-jar>/assets/btavillagers   (the Bearer)
    python3 tools/splice_user_sounds.py pillager <compilation.mp3> <unpacked-jar>/assets/btavillagers   (the cult)

The cut points are for the compilations they were made with (each piece found by its loudness envelope,
then padded so no tail is lost and faded so no edge clicks).
"""
import os, sys, json, subprocess

PIECES = [  # (start, end) in seconds, in the compilation's order
    (0.52, 1.92), (2.40, 3.88), (4.35, 5.53), (6.11, 7.31), (7.58, 8.38), (8.56, 9.13), (9.84, 11.45), (12.21, 13.63), (14.17, 15.06),  # 0-8 idle grunts
    (15.24, 15.84), (16.19, 17.00), (17.37, 17.87),                                         # 9-11 snapping attack grunts
    (18.50, 20.08), (20.52, 22.69),                                                         # 12-13 long pulsing calls
    (23.21, 24.71), (26.43, 27.85), (29.59, 30.96),                                         # 14-16 death groans
    (32.81, 33.61), (34.21, 34.95), (35.38, 36.19), (36.80, 37.47),                         # 17-20 hurt grunts
    (38.24, 39.57), (41.04, 42.45), (44.77, 46.43), (48.84, 50.26),                         # 21-24 building roars
    (52.53, 52.83), (53.46, 53.89), (55.60, 56.05), (56.94, 57.33), (58.50, 58.85),         # 25-29 footsteps
    (60.45, 61.92), (62.59, 64.01), (64.87, 66.11),                                         # 30-32 dazed grunts
]
EVENTS = {   # the Bearer's sound events -> which pieces
    'bearer_idle': range(0, 9),
    'bearer_slam_raise': range(9, 12),
    'bearer_berserk': range(12, 14),
    'bearer_death': range(14, 17),
    'bearer_hurt': range(17, 21),
    'bearer_lunge_aim': (21, 22, 24),
    'bearer_bellow': (21, 22, 24),
    'bearer_step': range(25, 30),
    'bearer_lowhp': range(30, 33),
}
RIDER_LOST = 23            # the longest roar, laid over the synthesised chain falling slack

# the cult: a 29.3 s, 14-sound compilation
PILLAGER = [
    (0.86, 1.53), (2.69, 3.31), (4.47, 5.27), (6.80, 7.19), (8.56, 9.72), (10.73, 11.57), (12.39, 13.23), (14.24, 15.27),   # 0-7 grumbles (0-3, 6) and laughing shouts (4, 5, 7)
    (16.10, 18.75),                                                                        # 8 the long call
    (20.73, 21.40), (22.53, 23.12),                                                        # 9-10 death cries
    (24.35, 24.90), (25.75, 26.24), (27.57, 28.04),                                        # 11-13 hurt grunts
]
PILLAGER_EVENTS = {
    'cultist_idle': (0, 1, 2, 3, 6),
    'cultist_hurt': (11, 12, 13),
    'cultist_death': (9, 10),
    'rider_death': (9, 10),
    'rider_bark': (4, 5, 7),
    'rider_cheer': (8,),
}

def check_ogg(path):
    """refuse anything the game can't play: exactly one logical Ogg stream, and it must be Vorbis"""
    data = open(path, 'rb').read(); serials = set(); i = 0; first = None
    while True:
        i = data.find(b'OggS', i)
        if i < 0: break
        serial = int.from_bytes(data[i + 14:i + 18], 'little'); serials.add(serial)
        if first is None:
            nseg = data[i + 26]; first = data[i + 27 + nseg:i + 27 + nseg + 7]
        i += 4
    if len(serials) != 1 or first != b'\x01vorbis':
        raise SystemExit('%s: %d streams, first packet %r - the game cannot play this' % (path, len(serials), first))

def cut(src, pieces, out):
    os.makedirs(out, exist_ok=True)
    for i, (a, b) in enumerate(pieces):
        nxt = pieces[i + 1][0] if i + 1 < len(pieces) else b + 1.0
        a0 = max(0.0, a - 0.04); b0 = min(nxt - 0.02, b + 0.18)          # keep the breath in and the tail out
        d = b0 - a0
        # -map 0:a:0 / -vn: audio only - an mp3's cover art would otherwise ride along as a video stream, and the
        # game's Ogg decoder only understands a file holding a single Vorbis stream (it crashes on anything else)
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-ss', '%.3f' % a0, '-t', '%.3f' % d, '-i', src, '-map', '0:a:0', '-vn', '-ac', '1', '-ar', '44100',
                        '-af', 'afade=t=in:d=0.02,afade=t=out:st=%.3f:d=0.12' % max(0.0, d - 0.12),
                        '-c:a', 'libvorbis', '-q:a', '5', os.path.join(out, 'p%02d.ogg' % i)], check=True)

def ravager(src, assets):
    out = os.path.join(assets, 'sounds', 'entity', 'bearer', 'spliced')
    cut(src, PIECES, out)
    # the rider-lost howl: the chain going slack, then the roar
    chain = os.path.join(assets, 'sounds', 'entity', 'bearer', 'rider_lost.ogg')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', chain, '-i', os.path.join(out, 'p%02d.ogg' % RIDER_LOST),
                    '-filter_complex', '[0:a]atrim=0:0.6,afade=t=out:st=0.45:d=0.15,aresample=44100[c];[1:a]adelay=350[r];[c][r]amix=inputs=2:duration=longest:normalize=0',
                    '-vn', '-ac', '1', '-c:a', 'libvorbis', '-q:a', '5', os.path.join(out, 'rider_lost.ogg')], check=True)
    for f in os.listdir(out): check_ogg(os.path.join(out, f))
    sj = os.path.join(assets, 'sounds', 'sounds.json')
    d = json.load(open(sj))
    for ev, idx in EVENTS.items():
        d[ev] = {'sounds': ['entity/bearer/spliced/p%02d.ogg' % i for i in idx]}
    d['bearer_rider_lost'] = {'sounds': ['entity/bearer/spliced/rider_lost.ogg']}
    json.dump(d, open(sj, 'w'), indent=2)
    print('%d pieces cut; %d events pointed at them' % (len(PIECES), len(EVENTS) + 1))

def pillager(src, assets):
    out = os.path.join(assets, 'sounds', 'entity', 'cultist', 'spliced')
    cut(src, PILLAGER, out)
    for f in os.listdir(out): check_ogg(os.path.join(out, f))
    sj = os.path.join(assets, 'sounds', 'sounds.json')
    d = json.load(open(sj))
    for ev, idx in PILLAGER_EVENTS.items():
        d[ev] = {'sounds': ['entity/cultist/spliced/p%02d.ogg' % i for i in idx]}
    json.dump(d, open(sj, 'w'), indent=2)
    print('%d pieces cut; %d events pointed at them' % (len(PILLAGER), len(PILLAGER_EVENTS)))

if __name__ == '__main__':
    {'ravager': ravager, 'pillager': pillager}[sys.argv[1]](sys.argv[2], sys.argv[3])
