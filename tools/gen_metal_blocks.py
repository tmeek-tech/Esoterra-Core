"""Titanium's block, faced on a lathe, drawn a pixel at a time in the metal's colours (base, shade, light): the one
drawing left here. The other metals' blocks are drawn by hand in art_metal_blocks.py since 0.146.0; Taran asked for
titanium's before texture back (15 Dec 2026), and its temper colours with it, which gen_assets draws from this in each
colour's palette."""
import math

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


DRAWINGS = {'titanium': titanium}


def texture(metal, base, dark, light):
    return DRAWINGS[metal](base, dark, light)
