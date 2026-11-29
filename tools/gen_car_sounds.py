"""
The off-roader's engine sounds (0.48.0), made from nothing: a four-cylinder diesel's firing strokes, each a dull thump
from the exhaust with the clatter of diesel knock on top, at tickover (900 rpm) and revving (2,600 rpm), each a loop
a whole number of strokes long so it repeats without a seam; and the starter cranking it until it catches. The game
plays each loop faster or slower as the engine is, crossfading the two (CarClient.java).

Run by hand when the sounds change (it needs numpy and ffmpeg with libvorbis); it writes tools/sounds/offroader/,
which gen_car.py copies into the mod's assets.
"""
import os
import subprocess
import tempfile
import wave

import numpy as np

RATE = 44100
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'offroader')


def one_pole(x, cutoff, high=False, rounds=2):
    """A simple filter, run round the loop twice so it starts as it ends."""
    a = np.exp(-2 * np.pi * cutoff / RATE)
    y = np.zeros_like(x)
    prev = 0.0
    for _ in range(rounds):
        for i in range(len(x)):
            prev = (1 - a) * x[i] + a * prev
            y[i] = prev
    return x - y if high else y


def strokes(rpm, seconds, seed, knock=0.6, roughness=0.08):
    """One firing stroke after another, as a four-cylinder four-stroke fires: two a turn. Each is a dull ring of the
    exhaust, a burst of muffled noise, and the sharp rattle of diesel knock as the fuel lights."""
    rng = np.random.default_rng(seed)
    n = int(round(seconds * RATE))
    rate = rpm / 60 * 2
    count = int(round(seconds * rate))
    period = n / count
    out = np.zeros(n)
    t = np.arange(int(min(period * 3, RATE * 0.08))) / RATE
    for k in range(count):
        start = int(round(k * period + rng.normal(0, period * 0.01)))
        cyl = k % 4
        gain = 1 + rng.normal(0, roughness) + (0.06 if cyl == 0 else 0)
        ring = np.sin(2 * np.pi * (120 + 14 * cyl) * t) * np.exp(-t / 0.014)
        ring2 = 0.5 * np.sin(2 * np.pi * (260 + 20 * cyl) * t) * np.exp(-t / 0.008)
        burst = rng.normal(0, 1, len(t)) * np.exp(-t / 0.008)
        rattle = rng.normal(0, 1, len(t)) * np.exp(-t / 0.003) * knock
        pulse = gain * (ring + ring2 + 0.7 * burst) + rattle
        idx = (start + np.arange(len(t))) % n
        np.add.at(out, idx, pulse)
    return out


def finish(x, gain=0.8):
    x = x - x.mean()
    peak = np.max(np.abs(x))
    return x / peak * gain if peak > 0 else x


def engine(rpm, seconds, seed):
    raw = strokes(rpm, seconds, seed)
    body = one_pole(raw, 1400)
    clatter = one_pole(one_pole(raw, 1500, high=True), 5000) * 0.9
    rumble = one_pole(raw, 120) * 0.5
    # the turning engine's whine, and a steady mechanical hiss under it
    t = np.arange(len(raw)) / RATE
    rng = np.random.default_rng(seed + 10)
    whine = 0.04 * np.sin(2 * np.pi * rpm / 60 * 6 * t)
    hiss = one_pole(one_pole(rng.normal(0, 1, len(raw)), 600, high=True), 3000) * 0.08
    return finish(body + clatter + rumble + whine + hiss)


def start(seed):
    """The starter grinding the engine round, faster as it goes, until it fires and settles to a tickover."""
    rng = np.random.default_rng(seed)
    seconds = 1.6
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    out = np.zeros(n)
    # the starter: a whine and the compression strokes it heaves over, at about 200 rpm
    crank = t < 0.7
    whine = 0.10 * np.sin(2 * np.pi * (380 + 120 * np.minimum(t, 0.7)) * t) * crank
    out += whine
    phase = 0.0
    k = 0
    i = 0
    while i < n:
        time = i / RATE
        rpm = 200 if time < 0.7 else min(1300, 200 + (time - 0.7) * 4000)
        if time > 1.05:
            rpm = max(900, 1300 - (time - 1.05) * 1500)
        period = RATE / (rpm / 60 * 2)
        firing = time >= 0.7
        length = int(RATE * 0.05)
        tt = np.arange(length) / RATE
        if firing:
            pulse = (np.sin(2 * np.pi * 124 * tt) * np.exp(-tt / 0.014)
                     + 0.5 * np.sin(2 * np.pi * 270 * tt) * np.exp(-tt / 0.008)
                     + 0.7 * rng.normal(0, 1, length) * np.exp(-tt / 0.008)
                     + 0.6 * rng.normal(0, 1, length) * np.exp(-tt / 0.003))
        else:
            # the starter heaving a piston over compression: a groan
            pulse = 0.5 * np.sin(2 * np.pi * 150 * tt) * np.exp(-tt / 0.03)
        end = min(n, i + length)
        out[i:end] += pulse[:end - i]
        i += int(period)
        k += 1
    out = one_pole(out, 2500, rounds=1)
    # it fades as the running loop takes over
    out *= np.clip((seconds - t) / 0.5, 0, 1)
    return finish(out, 0.75)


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
        subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', path, '-c:a', 'libvorbis', '-q:a', '4',
                        '-ac', '1', '-map_metadata', '-1', '-fflags', '+bitexact', '-flags:a', '+bitexact',
                        os.path.join(OUT, name + '.ogg')], check=True)


if __name__ == '__main__':
    # whole numbers of strokes: 900 rpm fires 30 times a second, 2,600 rpm 86 2/3
    write_ogg(engine(900, 2.0, 1), 'engine_low')
    write_ogg(engine(2600, 1.5, 2), 'engine_high')
    write_ogg(start(3), 'engine_start')
    print('wrote', sorted(os.listdir(OUT)))
