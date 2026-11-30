"""
The off-roader's engine sounds (0.48.0), made from nothing: a four-cylinder diesel's firing strokes, each a dull thump
from the exhaust with the clatter of diesel knock on top, at tickover (900 rpm) and revving (2,600 rpm), each a loop
a whole number of strokes long so it repeats without a seam; and the starter cranking it until it catches. The game
plays each loop faster or slower as the engine is, crossfading the two (CarClient.java).

Since 0.55.0 the gasoline engine's too, a V6 since 0.57.0 (a supercharged V8 before it): a 90 degree V6 whose two
banks share three crankpins, so it fires odd, two beats a quarter turn apart and then a longer wait, its banks taking
turns into their own pipes; at a tickover (1,000 rpm) and revving (4,400 rpm); and its starter's quick turn, a catch
and a blip of the throttle.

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


# the V6's six firings in its two turns, in degrees of the crank: two a quarter turn apart, then five twelfths of one
V6_FIRING = (0, 90, 240, 330, 480, 570)


def v6_pulse(left, t, rng):
    """One of the V6's exhaust beats: a ring and its overtone, the left bank's a touch deeper, and a burst of noise."""
    base = 98 if left else 110
    return (np.sin(2 * np.pi * base * t) * np.exp(-t / 0.018)
            + 0.5 * np.sin(2 * np.pi * base * 2.4 * t) * np.exp(-t / 0.009)
            + 0.65 * rng.normal(0, 1, len(t)) * np.exp(-t / 0.008))


def v6_strokes(rpm, seconds, seed, lope):
    """The V6's firing strokes, a whole number of its two-turn cycles, the banks taking turns. Each cylinder burns a
    little stronger or weaker than the next, by `lope`."""
    rng = np.random.default_rng(seed)
    n = int(round(seconds * RATE))
    cycles = int(round(seconds * rpm / 120))
    cycle = n / cycles
    out = np.zeros(n)
    t = np.arange(int(min(cycle / 3, RATE * 0.08))) / RATE
    strength = 1 + lope * rng.normal(0, 1, 6)
    for c in range(cycles):
        for k, deg in enumerate(V6_FIRING):
            start = int(round((c + deg / 720) * cycle + rng.normal(0, cycle * 0.002)))
            gain = strength[k] * (1 + rng.normal(0, 0.05))
            idx = (start + np.arange(len(t))) % n
            np.add.at(out, idx, gain * v6_pulse(k % 2 == 0, t, rng))
    return out


def v6(rpm, seconds, seed, lope):
    raw = v6_strokes(rpm, seconds, seed, lope)
    body = one_pole(raw, 1100)
    crackle = one_pole(one_pole(raw, 1300, high=True), 4500) * 0.4
    rumble = one_pole(raw, 100) * 0.8
    rng = np.random.default_rng(seed + 10)
    hiss = one_pole(one_pole(rng.normal(0, 1, len(raw)), 700, high=True), 3500) * 0.06
    # no knock to peak it, so it is held lower to sound about as loud as the diesel, a little over
    return finish(body + crackle + rumble + hiss, 0.5)


def v6_start(seed):
    """The V6's starter spinning it over quickly, a catch, a blip of the throttle and down to its tickover."""
    rng = np.random.default_rng(seed)
    seconds = 1.5
    n = int(seconds * RATE)
    t = np.arange(n) / RATE
    out = np.zeros(n)
    crank = t < 0.45
    out += 0.08 * np.sin(2 * np.pi * (520 + 160 * np.minimum(t, 0.45)) * t) * crank
    i = 0
    k = 0
    length = int(RATE * 0.06)
    tt = np.arange(length) / RATE
    while i < n:
        time = i / RATE
        if time < 0.45:
            rpm = 260
        elif time < 0.75:
            rpm = 260 + (time - 0.45) / 0.3 * 2400
        else:
            rpm = max(1000, 2660 - (time - 0.75) * 3600)
        # to the next stroke: a quarter turn after a bank's first, five twelfths after its second
        degrees = 90 if k % 2 == 0 else 150
        if time >= 0.45:
            pulse = v6_pulse(k % 2 == 0, tt, rng)
        else:
            pulse = 0.4 * np.sin(2 * np.pi * 140 * tt) * np.exp(-tt / 0.02)
            degrees = 120
        k += 1
        end = min(n, i + length)
        out[i:end] += pulse[:end - i]
        i += int(RATE * degrees / 360 / (rpm / 60))
    out = one_pole(out, 1600, rounds=1) + one_pole(out, 90, rounds=1) * 0.8
    out *= np.clip((seconds - t) / 0.45, 0, 1)
    return finish(out, 0.6)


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
    # whole two-turn cycles of six strokes: 1,000 rpm runs 8 1/3 a second, 17 in 2.04 s; 4,400 rpm 36 2/3, 55 in 1.5 s
    write_ogg(v6(1000, 2.04, 4, lope=0.12), 'gasoline_low')
    write_ogg(v6(4400, 1.5, 5, lope=0.05), 'gasoline_high')
    write_ogg(v6_start(6), 'gasoline_start')
    print('wrote', sorted(os.listdir(OUT)))
