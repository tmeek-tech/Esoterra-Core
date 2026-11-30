"""
The off-roader's engine sounds (0.48.0), made from nothing: a four-cylinder diesel's firing strokes, each a dull thump
from the exhaust with the clatter of diesel knock on top, at tickover (900 rpm) and revving (2,600 rpm), each a loop
a whole number of strokes long so it repeats without a seam; and the starter cranking it until it catches. The game
plays each loop faster or slower as the engine is, crossfading the two (CarClient.java).

Since 0.54.0 the gasoline V8's too: a cross-plane V8's deep exhaust beats, its two banks firing unevenly into their
own pipes so it lopes at a tickover (1,000 rpm), with the whine of its blower over it revving (4,400 rpm); and its
starter's quick turn, a catch and a blip of the throttle.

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


def v8_strokes(rpm, seconds, seed, lope):
    """A cross-plane V8's firing strokes, four a turn: its banks fire left, right, right, left, right, left, left, right
    (firing order 1-8-4-3-6-5-7-2), each bank into its own pipe, the left a touch deeper, so a whole cycle of eight is
    its rhythm. Each cylinder burns a little stronger or weaker than the next, by `lope`: the lumpy cam's beat."""
    rng = np.random.default_rng(seed)
    n = int(round(seconds * RATE))
    rate = rpm / 60 * 4
    count = int(round(seconds * rate))
    count -= count % 8
    period = n / count
    out = np.zeros(n)
    t = np.arange(int(min(period * 4, RATE * 0.09))) / RATE
    strength = 1 + lope * rng.normal(0, 1, 8)
    for k in range(count):
        start = int(round(k * period + rng.normal(0, period * 0.015)))
        left = 'LRRLRLLR'[k % 8] == 'L'
        base = 82 if left else 94
        gain = strength[k % 8] * (1 + rng.normal(0, 0.05))
        ring = np.sin(2 * np.pi * base * t) * np.exp(-t / 0.022)
        ring2 = 0.45 * np.sin(2 * np.pi * base * 2.3 * t) * np.exp(-t / 0.010)
        burst = rng.normal(0, 1, len(t)) * np.exp(-t / 0.009)
        pulse = gain * (ring + ring2 + 0.6 * burst)
        idx = (start + np.arange(len(t))) % n
        np.add.at(out, idx, pulse)
    return out


def v8(rpm, seconds, seed, lope, blower):
    raw = v8_strokes(rpm, seconds, seed, lope)
    body = one_pole(raw, 900)
    crackle = one_pole(one_pole(raw, 1200, high=True), 4000) * 0.35
    rumble = one_pole(raw, 90) * 0.9
    t = np.arange(len(raw)) / RATE
    rng = np.random.default_rng(seed + 10)
    # the blower's whine, its three-lobed rotors turning half as fast again as the crank, and its harmonic
    f = rpm / 60 * 1.5 * 6
    whine = blower * (np.sin(2 * np.pi * f * t) + 0.3 * np.sin(2 * np.pi * 2 * f * t))
    hiss = one_pole(one_pole(rng.normal(0, 1, len(raw)), 700, high=True), 3500) * 0.06
    # no knock to peak it, so it is held lower to sound about as loud as the diesel, a little over
    return finish(body + crackle + rumble + whine + hiss, 0.5)


def v8_start(seed):
    """The V8's starter spinning it over quickly, a catch, a blip of the throttle and down to its loping tickover."""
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
        period = RATE / (rpm / 60 * 4)
        if time >= 0.45:
            base = 82 if 'LRRLRLLR'[k % 8] == 'L' else 94
            pulse = (np.sin(2 * np.pi * base * tt) * np.exp(-tt / 0.022)
                     + 0.45 * np.sin(2 * np.pi * base * 2.3 * tt) * np.exp(-tt / 0.010)
                     + 0.6 * rng.normal(0, 1, length) * np.exp(-tt / 0.009))
            k += 1
        else:
            pulse = 0.4 * np.sin(2 * np.pi * 140 * tt) * np.exp(-tt / 0.02)
        end = min(n, i + length)
        out[i:end] += pulse[:end - i]
        i += int(period)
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
    # whole cycles of eight strokes: 1,000 rpm fires 66 2/3 times a second, 136 strokes in 2.04 s; 4,400 rpm 293 1/3,
    # 440 in 1.5 s; and whole turns of the blower's whine
    write_ogg(v8(1000, 2.04, 4, lope=0.22, blower=0.02), 'gasoline_low')
    write_ogg(v8(4400, 1.5, 5, lope=0.06, blower=0.07), 'gasoline_high')
    write_ogg(v8_start(6), 'gasoline_start')
    print('wrote', sorted(os.listdir(OUT)))
