"""The blocks of the mod's metals, each drawn as that metal is worked rather than as a recoloured vanilla block: steel
as tread plate, aluminium polished, bronze beaten by hand, titanium faced on a lathe. Each takes the metal's colours
(base, shade, light) and returns a 16x16 texture that tiles. (0.61.1 drew tin rolled and beaded and lead dressed over a
roll too; 0.65.0 gave them back 0.52.2's drawings at Taran's ask, gen_assets.RESTYLED_METAL_BLOCKS.)"""
import math
import random

from PIL import Image


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))


def drawn(fn):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tuple(fn(x, y)) + (255,))
    return img


def bevelled(x, y, base, light, dark, k):
    """the block's own edge, lit along its top and left, shaded along its bottom and right (None inside it)"""
    if (x == 0 or y == 0) and not (x == 15 or y == 15):
        return mix(base, light, k)
    if x == 15 or y == 15:
        return mix(base, dark, k)
    return None


def steel(base, dark, light):
    """tread plate: rows of short raised bars, each turned the other way from its neighbours, lit on their upper sides
    and casting a pixel of shadow below; four by four to a block, so a floor of it runs on unbroken"""
    rnd = random.Random(7)
    n = 4

    def f(x, y):
        cx, cy = x % n, y % n
        u = cx if (x // n + y // n) % 2 == 0 else n - 1 - cx
        if u + cy == n - 1 and 0 < cy < n - 1:
            return mix(base, light, 0.9)
        if u + cy == n - 2 and 0 < cy < n - 1:
            return mix(base, light, 0.45)
        if u + cy == n and 1 < cy:
            return mix(base, dark, 0.85)
        return mix(base, light if rnd.random() < 0.5 else dark, rnd.uniform(0, 0.08))
    return drawn(f)


def aluminium(base, dark, light):
    """polished: no seams or bolts, just a soft sheen across a face that is brightest up and to the left, and a bright
    edge along its top and left"""
    def f(x, y):
        if (x == 0 or y == 0) and (x, y) not in ((15, 0), (0, 15)):
            return light
        if x == 15 or y == 15:
            return dark
        t = 0.82 - 0.5 * (x + y) / 28 + 0.12 * math.exp(-((x - y * 0.6 - 4.5) ** 2) / 5.0)
        return mix(dark, light, t)
    return drawn(f)


def bronze(base, dark, light):
    """bronze beaten by hand: a few broad, shallow hammer marks, each a hollow lit on its far side and shaded on its
    near; a bevelled edge"""
    marks = ((4.2, 4.4, 3.2), (11.0, 3.6, 2.9), (8.0, 9.0, 3.3), (3.4, 11.6, 2.8), (12.6, 11.6, 3.0))

    def f(x, y):
        b = bevelled(x, y, base, light, dark, 0.6)
        if b:
            return b
        for (cx, cy, r) in marks:
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            if math.hypot(dx, dy) < r:
                lit = (dx * 0.6 + dy * 0.75) / r
                if lit > 0.15:
                    return mix(base, light, min(0.7, lit * 0.75))
                if lit < -0.15:
                    return mix(base, dark, min(0.6, -lit * 0.55))
                return base
        return base
    return drawn(f)


def titanium(base, dark, light):
    """titanium faced on a lathe: fine rings about the middle of the block, the light catching them along one diagonal;
    a chamfered edge"""
    def f(x, y):
        b = bevelled(x, y, base, light, dark, 0.45)
        if b:
            return b
        r = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        ring = 0.045 if int(r) % 2 == 0 else -0.02
        ang = math.atan2(y + 0.5 - 8, x + 0.5 - 8)
        t = ring + 0.07 * math.cos(2 * (ang + math.pi / 4))
        return mix(base, light if t > 0 else dark, abs(t) * 2.2)
    return drawn(f)


DRAWINGS = {'steel': steel, 'aluminium': aluminium, 'bronze': bronze, 'titanium': titanium}


def texture(metal, base, dark, light):
    return DRAWINGS[metal](base, dark, light)
