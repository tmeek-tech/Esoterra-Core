"""
The Radiation Counter's click (0.131.0), made from nothing: what its little speaker gives for each pulse the
photomultiplier sends it, as a counter's ticks have sounded since the 1930s. A pulse is too short to hear as a tone, so
the click is the speaker's own ring: a sharp crack of noise a fraction of a millisecond long, the cone ringing a few
thousandths of a second at its high note, and the case answering lower and softer. Three clicks, each a little
different, so a fast count does not buzz on one sample; the game plays them a little higher or lower at random
(uranium/CounterClicks.java).

Run by hand when the sound changes (it needs numpy and ffmpeg with libvorbis); it writes tools/sounds/radiation_counter/,
which gen_uranium.py copies into the mod's assets.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

RATE = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'radiation_counter')


def click(seed, cone=2600.0, case=650.0, length=0.05):
    """One click: a crack of high noise, the cone's ring at `cone` Hz and the case's at `case` Hz, all dying fast."""
    rng = np.random.default_rng(seed)
    t = np.arange(int(RATE * length)) / RATE
    crack = rng.standard_normal(len(t)) * np.exp(-t / 0.0004)
    crack = np.diff(crack, prepend=0.0)  # only its highs: a tick, not a thud
    ring = np.sin(2 * np.pi * cone * t + rng.uniform(0, 2 * np.pi)) * np.exp(-t / 0.0028)
    body = np.sin(2 * np.pi * case * t) * np.exp(-t / 0.0045)
    x = 0.9 * crack + 0.55 * ring + 0.3 * body
    # a softened start, so it never pops harder than it clicks
    attack = np.minimum(1.0, t / 0.00008)
    x = x * attack
    x = x - x.mean()
    return x / np.max(np.abs(x)) * 0.8


def write_ogg(samples, name):
    os.makedirs(OUT, exist_ok=True)
    pcm = (np.clip(samples, -1, 1) * 32767).astype('<i2').tobytes()
    with tempfile.TemporaryDirectory() as tmp:
        path = os.path.join(tmp, name + '.wav')
        with wave.open(path, 'wb') as w:
            w.setnchannels(1)
            w.setsampwidth(2)
            w.setframerate(RATE)
            w.writeframes(pcm)
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '5',
                        '-ac', '1', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                        os.path.join(OUT, name + '.ogg')], check=True)


if __name__ == '__main__':
    for i, (cone, case) in enumerate(((2600, 650), (2350, 700), (2850, 600)), start=1):
        write_ogg(click(i, cone, case), f'click_{i}')
    print('wrote', sorted(os.listdir(OUT)))
