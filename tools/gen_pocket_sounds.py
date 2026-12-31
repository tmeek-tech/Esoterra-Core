"""
The crystal pockets' sounds (0.170.0), made from nothing:

  hollow_ring_1 to _3  rock struck near a pocket: the knock of the pick, and under it the room behind the wall answering, a
                       low hum with a little glass in it from the crystals there. The game plays it louder and higher the
                       nearer the room is (pockets/PocketFinds.java)
  found                a pocket's wall broken through: one crystal after another set ringing, up a scale and on up into a
                       shimmer that dies away in the room, as the glint runs along them
  note                 a showpiece struck: a glass bar's note, at C, which the game speeds up for the seven above it
                       (pockets/ShowpieceBlock.java)

A crystal is a stiff bar, so it rings as one: over its note come partials at 2.76, 5.40 and 8.93 times it, which is what
tells a glass bar from a string, the high ones dying first.

Run by hand when a sound changes (it needs numpy and ffmpeg with libvorbis); it writes tools/sounds/crystal_pockets/,
which gen_pockets.py copies into the mod's assets.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

RATE = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'crystal_pockets')
BAR = ((1.0, 1.0, 1.0), (2.756, 0.34, 0.45), (5.404, 0.12, 0.2), (8.933, 0.04, 0.1))  # each partial's note, loudness, length


def bar(t, note, decay, rng, hard=1.0):
    """A glass bar's ring from t 0 on, a hair out of tune with itself, as no crystal is even."""
    x = np.zeros_like(t)
    on = t >= 0
    s = t[on]
    for ratio, loud, last in BAR:
        f = note * ratio
        if f > 15000:
            continue
        loud = loud * (hard if ratio > 1 else 1)
        ring = np.exp(-s / (decay * last))
        x[on] += loud * ring * (0.7 * np.sin(2 * np.pi * f * s + rng.uniform(0, 6.28))
                                + 0.3 * np.sin(2 * np.pi * f * 1.0021 * s + rng.uniform(0, 6.28)))
    x[on] *= np.minimum(1.0, s / 0.0025)
    return x


def room(x, length, rng, wet=0.22, dark=0.5):
    """The same sound in a small room of stone: a few hundred echoes, thinning and darkening."""
    n = int(RATE * length)
    tail = rng.standard_normal(n) * np.exp(-np.arange(n) / (RATE * length / 5))
    for k in range(1, n):  # each echo loses its highs to the rock
        tail[k] = dark * tail[k - 1] + (1 - dark) * tail[k]
    tail /= np.sqrt(np.sum(tail ** 2))
    m = len(x) + n
    size = 1 << int(np.ceil(np.log2(m)))
    y = np.fft.irfft(np.fft.rfft(x, size) * np.fft.rfft(tail, size), size)[:len(x)]
    return x + wet * y


def finish(x, loud):
    x = x - x.mean()
    n = int(RATE * 0.03)
    x[-n:] *= np.linspace(1, 0, n)
    return x / np.max(np.abs(x)) * loud


def hollow_ring(seed, hum=146.0, glass=1318.0):
    rng = np.random.default_rng(seed)
    t = np.arange(int(RATE * 1.1)) / RATE
    knock = rng.standard_normal(len(t)) * np.exp(-t / 0.006)
    for _ in range(2):
        knock = np.convolve(knock, np.ones(5) / 5, 'same')  # stone on stone, not a click
    body = np.sin(2 * np.pi * hum * t * (1 + 0.04 * np.exp(-t / 0.03))) * np.exp(-t / 0.17) * np.minimum(1, t / 0.004)
    over = np.sin(2 * np.pi * hum * 2.32 * t) * np.exp(-t / 0.1) * np.minimum(1, t / 0.004)
    x = 1.1 * knock + 0.8 * body + 0.32 * over
    x += 0.12 * bar(t - 0.012, glass, 0.45, rng, 0.6) + 0.07 * bar(t - 0.03, glass * 1.335, 0.4, rng, 0.6)
    return finish(room(x, 0.7, rng, 0.5, 0.75), 0.75)


# the crystals set ringing as a pocket opens: when, in seconds, and which note, in semitones over C5
FOUND = [(0.00, 0), (0.13, 4), (0.27, 7), (0.42, 11), (0.58, 14), (0.76, 16), (0.96, 19), (1.18, 23), (1.42, 26)]


def found():
    rng = np.random.default_rng(170)
    t = np.arange(int(RATE * 4.6)) / RATE
    x = np.zeros_like(t)
    for n, (at, semis) in enumerate(FOUND):
        note = 523.25 * 2 ** (semis / 12)
        x += (0.85 - 0.045 * n) * bar(t - at, note, 1.35 - 0.05 * n, rng, 0.8)
    # under them the room itself, swelling as the air goes out of it
    swell = np.minimum(1, t / 0.5) * np.exp(-t / 1.3)
    x += 0.3 * swell * (np.sin(2 * np.pi * 130.81 * t) + 0.5 * np.sin(2 * np.pi * 196.0 * t))
    # and the small ones at the far end, a shimmer
    for _ in range(46):
        at = 0.5 + 2.4 * rng.beta(2, 2.6)
        semis = rng.choice((24, 28, 31, 35, 36, 38, 40, 43))
        x += rng.uniform(0.03, 0.08) * bar(t - at, 523.25 * 2 ** (semis / 12), 0.42, rng, 0.5)
    return finish(room(x, 1.6, rng, 0.3, 0.55), 0.8)


def note():
    rng = np.random.default_rng(17)
    t = np.arange(int(RATE * 3.0)) / RATE
    x = bar(t, 523.25, 0.95, rng) + 0.25 * bar(t, 1046.5, 0.5, rng, 0.4)
    tap = rng.standard_normal(len(t)) * np.exp(-t / 0.0016)
    x += 0.06 * np.convolve(tap, np.ones(3) / 3, 'same')
    return finish(room(x, 0.9, rng, 0.16, 0.6), 0.8)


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
    for i, (hum, glass) in enumerate(((146, 1318), (155, 1480), (138, 1245)), start=1):
        write_ogg(hollow_ring(i, hum, glass), f'hollow_ring_{i}')
    write_ogg(found(), 'found')
    write_ogg(note(), 'note')
    print('wrote', sorted(os.listdir(OUT)))
