"""
The off-roader's engine sounds, made from nothing (0.48.0's were a four-cylinder diesel's, gone with the car's diesel in
0.66.0): since 0.55.0 the gasoline engine's, a V6 since 0.61.0 (a supercharged V8 before it): a 90 degree V6 whose two
banks share three crankpins, so it fires odd, two beats a quarter turn apart and then a longer wait, its banks taking
turns into their own pipes; at a tickover (1,000 rpm) and revving (4,400 rpm), each a loop a whole number of cycles
long so it repeats without a seam; and its starter's quick turn, a catch and a blip of the throttle. The game plays
each loop faster or slower as the engine is, crossfading the two (CarClient.java).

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


def finish(x, gain=0.8):
    x = x - x.mean()
    peak = np.max(np.abs(x))
    return x / peak * gain if peak > 0 else x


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
    # whole two-turn cycles of six strokes: 1,000 rpm runs 8 1/3 a second, 17 in 2.04 s; 4,400 rpm 36 2/3, 55 in 1.5 s
    write_ogg(v6(1000, 2.04, 4, lope=0.12), 'gasoline_low')
    write_ogg(v6(4400, 1.5, 5, lope=0.05), 'gasoline_high')
    write_ogg(v6_start(6), 'gasoline_start')
    print('wrote', sorted(os.listdir(OUT)))
