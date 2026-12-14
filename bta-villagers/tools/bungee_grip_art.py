"""The bungee acolyte's arms as you see them when he has hold of you, first person: one arm, burlap sleeve to leather glove,
drawn twice by the HUD (BungeeGrip), locked across your chest from behind. From the acolyte's own skin.

    python3 tools/bungee_grip_art.py -> textures/gui/bungee_grip.png (16x16; the arm in x 0..6, y 0..14)
"""
import os
import numpy as np
from PIL import Image
HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, '..', 'src/main/resources/assets/btavillagers')
C = np.array(Image.open(os.path.join(RES, 'textures/entity/snatcher.png')).convert('RGBA'))   # the snatcher's skin: run snatcher_art.py first
L = 13
A = np.zeros((16, 16, 4), np.uint8)
sl = C[50:59, 48:52]                                              # the sleeve, off the arm's front face
for y in range(L - 3): A[y, 1:5] = sl[y % sl.shape[0]]
A[:L - 3, 1, :3] = (A[:L - 3, 1, :3] * 0.7).astype(np.uint8)      # shadowed down one side
A[L - 4, 1:5, :3] = (A[L - 4, 1:5, :3] * 0.75).astype(np.uint8)   # the cuff
g = C[46:50, 52:56][..., :3].reshape(-1, 3).mean(0)               # his gloved hand, off the end of the arm
for y in range(L - 3, L + 1):
    A[y, 1:5, :3] = np.clip(g * (1.0 - 0.06 * (y - L + 3)), 0, 255); A[y, 1:5, 3] = 255
A[L - 2:L, 0, :3] = (g * 0.85).astype(np.uint8); A[L - 2:L, 0, 3] = 255     # the thumb
A[L, 4, 3] = 0
for x in (2, 3): A[L - 1:L + 1, x, :3] = (g * 0.72).astype(np.uint8)     # between the fingers
Image.fromarray(A).save(os.path.join(RES, 'textures/gui/bungee_grip.png'))
print('bungee grip written')
