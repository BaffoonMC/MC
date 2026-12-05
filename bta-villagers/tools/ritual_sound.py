"""The ritual's sounds: the acolytes' low chant (two variants) and the Sphere's awakening boom."""
import numpy as np, wave
SR = 22050
def save(name, x):
    x = np.tanh(x * 1.3); x = x / np.max(np.abs(x)) * 0.82
    w = wave.open(name + '.wav', 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR)
    w.writeframes((x * 32767).astype(np.int16).tobytes()); w.close()

def voice(f0, t, vib=4.8, depth=0.012):
    """one droning throat: a low fundamental with vowel-ish overtones, swelling and fading"""
    f = f0 * (1 + depth * np.sin(2 * np.pi * vib * t + np.random.uniform(0, 6)))
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(ph) * .55 + np.sin(2 * ph) * .3 + np.sin(3 * ph) * .22 + np.sin(4 * ph) * .1
    # a slow "oh-ah" vowel shift: swell the 3rd harmonic
    x += np.sin(3 * ph) * 0.18 * np.sin(2 * np.pi * 0.4 * t) ** 2
    return x

def chant(seed, seconds=3.2):
    rng = np.random.default_rng(seed); n = int(SR * seconds); t = np.arange(n) / SR
    np.random.seed(seed)
    base = 82.4 * (0.995 + 0.01 * rng.random())                       # low E-ish
    x = np.zeros(n)
    for k, mul in ((0, 1.0), (1, 1.0), (2, 1.5), (3, 2.0)):           # a root, a fifth and an octave above
        x += voice(base * mul * (1 + 0.004 * (k - 1.5)), t) * (0.9 if mul == 1 else 0.45 / mul)
    breath = np.convolve(rng.standard_normal(n), np.ones(40) / 40, 'same') * 0.05
    x = (x + breath) * (0.25 + 0.75 * np.sin(np.pi * t / seconds) ** 0.7)   # swell in, fade out
    return x

def awaken(seconds=2.6):
    rng = np.random.default_rng(9); n = int(SR * seconds); t = np.arange(n) / SR
    f = 160 * np.exp(-t * 2.2) + 36                                    # a falling boom
    ph = 2 * np.pi * np.cumsum(f) / SR
    x = np.sin(ph) * np.exp(-t * 1.1) * 1.4
    x += np.sin(ph * 0.5) * np.exp(-t * 0.8) * 0.8                      # the sub under it
    crack = rng.standard_normal(n) * np.exp(-t * 14) * 0.7              # the shell cracking
    th = (np.sin(2 * np.pi * 2.4 * t) > 0.97) * np.exp(-t * 0.5)        # a heart starting: two quick thumps
    thump = np.convolve(th * rng.standard_normal(n).clip(-1, 1), np.hanning(900), 'same') * 0.5
    return x + crack + thump

save('chant1', chant(1)); save('chant2', chant(2)); save('awaken', awaken())
print('ok')
