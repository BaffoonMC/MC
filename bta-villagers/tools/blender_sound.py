"""A blender running with meat in it: a motor whine that rises and settles, the blades chopping, wet churning."""
import numpy as np, wave
SR = 22050
def make(seconds, seed, start=False):
    r = np.random.default_rng(seed); n = int(SR * seconds); t = np.arange(n) / SR
    f0 = 118 + 6 * np.sin(2 * np.pi * 0.7 * t)                        # the motor, wavering as it labours
    if start: f0 = f0 * (0.55 + 0.45 * (1 - np.exp(-t * 5)))           # spin-up on the first one
    ph = 2 * np.pi * np.cumsum(f0) / SR
    motor = sum(a * np.sin(k * ph) for k, a in ((1, .5), (2, .35), (3, .22), (5, .12), (7, .06)))
    chop = 0.55 + 0.45 * np.sign(np.sin(ph / 4))                       # blades slicing through, four to a turn
    noise = r.standard_normal(n); noise = np.convolve(noise, np.ones(6) / 6, 'same')
    grind = noise * chop * 0.5
    wet = np.zeros(n)                                                  # gurgles and squelches of meat hitting the blades
    for _ in range(int(seconds * 7)):
        c = r.integers(0, n - 2000); L = r.integers(600, 1800); f = r.uniform(70, 220)
        env = np.sin(np.linspace(0, np.pi, L)) ** 2
        tt = np.arange(L) / SR
        wet[c:c + L] += env * np.sin(2 * np.pi * (f + 400 * tt) * tt) * r.uniform(.4, .9)
    x = motor * 0.55 + grind * 0.6 + wet * 0.55
    x *= 1 + 0.25 * np.sin(2 * np.pi * 3.1 * t)                        # a slight lurching rhythm
    fade = int(0.06 * SR); x[:fade] *= np.linspace(0, 1, fade); x[-fade:] *= np.linspace(1, 0, fade)
    x = np.tanh(x * 1.4); x = x / np.max(np.abs(x)) * 0.85
    return (x * 32767).astype(np.int16)
for name, sec, seed in (('blender1', 1.6, 1), ('blender2', 1.6, 2), ('blender3', 1.6, 3)):
    w = wave.open(name + '.wav', 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(make(sec, seed).tobytes()); w.close()
print('ok')
