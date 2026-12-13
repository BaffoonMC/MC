"""Fallback voices for the cult (acolytes, the Bearer's rider, the Blood Priest) - synthesised, for the shared build.
A personal build can replace them from a compilation of your own with tools/splice_user_sounds.py.

    python3 tools/cultist_sound.py -> sounds/entity/cultist/*.ogg
"""
import os
HERE = os.path.dirname(os.path.abspath(__file__))
src = open(os.path.join(HERE, 'bearer_sound.py')).read()
exec(src[:src.index('# ---------------- always going')])        # the same instruments as the Bearer's
OUT = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers/sounds/entity/cultist')
os.makedirs(OUT, exist_ok=True)
for i, f0 in enumerate(((118, 110, 104), (126, 132, 112))):          # idle: a low, disapproving "hmm"
    write('idle%d' % (i + 1), reverb(formant_voice(0.7, list(f0), [MM(0, 0.5), MM(0.35, 0.8)], tremor=5, breath=0.2, sub=0.15)) * 0.8, reel=False)
for i, f0 in enumerate(((150, 128), (162, 136))):                     # hurt: "uh!"
    write('hurt%d' % (i + 1), np.tanh(formant_voice(0.35, list(f0), [UH(0, 1.0), UH(0.2, 0.5)], tremor=3, breath=0.3, sub=0.1) * 1.4), reel=False)
write('death', reverb(formant_voice(0.9, [170, 150, 110, 80], [AH(0, 1.0), OH(0.5, 0.6), MM(0.8, 0.2)], tremor=7, breath=0.35, sub=0.15)), reel=False)
