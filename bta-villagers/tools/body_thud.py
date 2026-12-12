"""The sound of a body coming to rest: a heavy low thump with a short wet slap over it.
  python3 bta-villagers/tools/body_thud.py"""
import os, subprocess, wave
import numpy as np
SR = 22050
rng = np.random.default_rng(5)
OUT = os.path.join(os.path.dirname(__file__), '..', 'src/main/resources/assets/btavillagers/sounds/entity')
os.makedirs(OUT, exist_ok=True)
for i in range(2):
    n = int(0.55 * SR); t = np.arange(n) / SR
    f = (70 - 12 * i) - 34 * np.clip(t / 0.18, 0, 1)                  # the weight landing: a falling thump
    thump = np.sin(2 * np.pi * np.cumsum(f) / SR) * np.exp(-t * (9 + 2 * i))
    thump += 0.35 * np.sin(2 * np.pi * np.cumsum(f * 2.02) / SR) * np.exp(-t * 16)
    slap = rng.normal(0, 1, n)                                         # the wet slap: a short band of noise
    slap = np.convolve(slap, np.ones(6) / 6, 'same') - np.convolve(slap, np.ones(40) / 40, 'same')
    slap *= np.exp(-t * 38) * 0.55
    v = np.tanh((thump + slap) * 1.6)
    v[:int(0.004 * SR)] *= np.linspace(0, 1, int(0.004 * SR))
    v = v / np.max(np.abs(v)) * 0.9
    wav = '/tmp/body_thud%d.wav' % (i + 1)
    with wave.open(wav, 'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((v * 32767).astype(np.int16).tobytes())
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-c:a', 'libvorbis', '-q:a', '4',
                    os.path.join(OUT, 'body_thud%d.ogg' % (i + 1))], check=True)
print('2 thuds')
