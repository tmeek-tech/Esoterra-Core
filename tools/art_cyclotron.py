"""
The pictures of the cyclotron's parts (0.135.0): its magnet, RF cavities, ion injector, target station, beamline and
turbo pumps, as shape_cyclotron.py lays them out. Each texture is a sheet of named regions (REGIONS) that the shapes map
their faces to, a texel to a pixel, and big surfaces (the magnet's top) are drawn whole, eighty pixels across, so a
design runs across the blocks they cover instead of repeating block by block.

Bare metal (card 151's pick): the magnet's yoke is Create's industrial iron, which it is built of, in its own palette
and depth (a lit edge where a face turns, a dark line where one meets another, domed bolts with a shadow below and right);
copper coils banded by steel clamps, or a superconducting coil's welded stainless cryostat; the vacuum chamber and its
ports stainless. Marks are few, and darkened as a share of their surface's own lightness (texture-style).
"""
import math

from PIL import Image

import art_accelerator as A

CLEAR = (0, 0, 0, 0)
SQ2 = math.sqrt(2)

# Create's industrial iron, darkest first (its own textures' colours)
IRON = [(0x2b, 0x2b, 0x2e), (0x35, 0x34, 0x38), (0x3f, 0x3e, 0x42), (0x44, 0x44, 0x44), (0x49, 0x48, 0x48),
        (0x4f, 0x4f, 0x4f), (0x59, 0x58, 0x58), (0x67, 0x61, 0x61), (0x75, 0x71, 0x71), (0x81, 0x7e, 0x7e),
        (0x8d, 0x8b, 0x8b), (0x98, 0x97, 0x97)]
STAINLESS = A.STAINLESS
STEEL = A.STEEL
COPPER = A.COPPER
# a coil's turns are bare copper, wound with a glass-epoxy tape that shows dark amber between them
EPOXY = [(70, 46, 26), (88, 60, 34), (108, 76, 42)]

# ---------------------------------------------------------------------------------------------------- sheets
SIZE = {}
REGIONS = {}


def sheet(name, size, regions):
    SIZE[name] = size
    REGIONS[name] = regions


L_CUT = 16 * SQ2          # the magnet's plates' cut corners, 22.6 pixels along
COIL_CUT = 14 * SQ2       # the coils' rings', 19.8
CHAMBER_CUT = 8 * SQ2     # the dee chamber's, 11.3

sheet('yoke', 64, {
    'plate': (0, 0, 48, 10), 'plate_cut': (0, 10, L_CUT, 20),
    'rim': (0, 20, 48, 28), 'rim_cut': (0, 28, L_CUT, 36),
    'step': (48, 0, 64, 2), 'step_cut': (0, 36, L_CUT, 38),
    'post': (24, 36, 42, 64), 'post_end': (42, 36, 48, 64),
    'lug': (48, 4, 56, 9), 'lug_edge': (56, 4, 58, 9), 'lug_top': (48, 10, 56, 12),
})
for _name in ('yoke_top', 'yoke_rim', 'yoke_under', 'coil_top', 'cryostat_top'):
    sheet(_name, 80, {})
sheet('coil', 64, {'flat': (0, 0, 40, 10), 'cut': (0, 10, COIL_CUT, 20)})
sheet('cryostat', 64, {'flat': (0, 0, 40, 10), 'cut': (0, 10, COIL_CUT, 20)})
sheet('chamber', 64, {
    'flat': (0, 0, 40, 8), 'cut': (0, 8, CHAMBER_CUT, 16),
    'flange': (40, 0, 52, 12), 'flange_edge': (52, 0, 64, 2), 'flange_side': (52, 2, 54, 14),
    'tube': (0, 16, 10, 24), 'tube_top': (10, 16, 18, 26),
    'viewport': (40, 12, 46, 18), 'viewport_edge': (46, 12, 52, 13),
    'bushing': (52, 14, 56, 18), 'bushing_side': (56, 14, 58, 18), 'stud': (58, 14, 60, 16),
    'plaque': (0, 26, 14, 32),
})


TANK_FLAT, TANK_BAND = 14.9117, 15.7401          # an RF cavity tank's flats, 18 and 19 out
sheet('cavity', 64, {
    'flat_h': (0, 0, TANK_FLAT, 28), 'flat_v': (16, 0, 44, TANK_FLAT),
    'band_h': (0, 29, TANK_BAND, 31), 'band_v': (46, 0, 48, TANK_BAND),
    'saddle_side': (0, 32, 30, 40), 'saddle_top': (0, 40, 30, 44), 'saddle_end': (30, 32, 34, 40),
    'drive_end': (34, 32, 46, 36), 'drive_side': (34, 36, 46, 40), 'drive_top': (48, 0, 60, 12),
    'motor_end': (34, 40, 42, 42), 'motor_side': (34, 42, 42, 44), 'motor_top': (48, 12, 56, 20),
})
sheet('cavity_cap', 48, {'cap': (5, 5, 43, 43)})
sheet('cavity_back', 48, {'cap': (5, 5, 43, 43)})
sheet('amplifier', 64, {
    'back': (0, 0, 28, 30), 'side': (28, 0, 40, 30), 'top': (0, 30, 28, 42), 'front': (28, 30, 56, 60),
    'window_lit': (40, 0, 50, 7),
})


F = lambda r: 2 * r * math.tan(math.radians(22.5))   # an eight-sided body's flat, r out
sheet('injector', 64, {
    'plate': (0, 0, F(7.5), 1.5), 'coil': (8, 0, 8 + F(7), 10.5), 'neck': (16, 0, 16 + F(3), 3.5),
    'chamber': (20, 0, 20 + F(5), 8), 'ring': (20, 10, 20 + F(5.5), 11), 'ring_top': (48, 16, 59, 27),
    'insulator': (26, 0, 26 + F(4), 1.5), 'insulator_neck': (26, 2, 26 + F(3), 3),
    'cap': (30, 0, 30 + F(2.5), 1),
    'plate_top': (0, 16, 15, 31), 'chamber_top': (16, 16, 26, 26), 'insulator_top': (28, 16, 36, 24),
    'cap_top': (40, 16, 45, 21),
    'window': (48, 0, 53, 5), 'window_edge': (48, 6, 53, 6.5), 'gas': (56, 0, 57, 10),
})
sheet('pump', 32, {
    'body_h': (0, 0, F(5), 10), 'body_v': (6, 0, 16, F(5)), 'rib_h': (0, 12, F(5.5), 13), 'rib_v': (6, 6, 7, 6 + F(5.5)),
    'drive_top': (16, 0, 24, 4), 'drive_side': (16, 6, 20, 14), 'drive_back': (24, 0, 32, 8),
})
sheet('beamline', 64, {
    'pipe_h': (0, 0, F(3), 12), 'pipe_v': (4, 0, 16, F(3)), 'flange_h': (0, 14, F(4), 16), 'flange_v': (4, 4, 6, 4 + F(4)),
    'flange_face': (16, 0, 24, 8), 'quad_h': (24, 0, 24 + F(7), 8), 'quad_v': (32, 0, 40, F(7)),
    'quad_face': (40, 0, 54, 14), 'coil_end': (56, 0, 59, 3), 'coil_side': (56, 4, 59, 5),
    'dipole_plate': (0, 20, 14, 23), 'dipole_top': (16, 16, 30, 30), 'dipole_wall': (0, 24, 14, 32),
    'dipole_wall_short': (32, 16, 44, 24), 'dipole_wall_in': (0, 32, 14, 40), 'dipole_wall_in_short': (32, 24, 44, 32),
    'dipole_wall_end': (14, 32, 16, 40), 'dipole_coil': (16, 32, 26, 34), 'dipole_coil_top': (16, 34, 26, 44),
    'chamber_side': (28, 32, 36, 40), 'flange_square': (36, 32, 44, 40), 'flange_edge': (36, 40, 44, 42),
})
sheet('station', 64, {
    'plinth': (0, 0, 46, 14), 'plate_edge': (0, 14, 48, 16), 'plinth_top': (0, 16, 48, 64),
    'lead': (48, 0, 62, 14), 'lead_top': (48, 14, 62, 28),
})
sheet('station_parts', 64, {
    'chamber_front': (0, 0, 14, 15), 'chamber_back': (14, 0, 28, 15), 'chamber_side': (28, 0, 44, 15),
    'chamber_top': (44, 0, 58, 16), 'motor_end': (58, 0, 62, 5), 'motor_side': (58, 6, 64, 11),
    'yoke_end': (0, 16, 12, 30), 'yoke_side': (12, 16, 24, 30), 'yoke_top': (24, 16, 36, 28),
    'coil_end': (36, 16, 39, 28), 'coil_face': (40, 16, 50, 28),
    'bridge_end': (0, 32, 20, 35), 'bridge_top': (0, 36, 20, 48), 'tube': (20, 32, 28, 48), 'tube_v': (28, 32, 44, 40),
    'port_front': (44, 32, 58, 42), 'port_side': (44, 42, 58, 52), 'port_top': (0, 48, 14, 62),
    'inside': (16, 48, 32, 64),
})
# paint on the beamline's magnets (card 151's pick): a quadrupole's red, a bending magnet's blue
RED = [(92, 26, 24), (118, 34, 30), (146, 44, 36), (172, 56, 44), (196, 72, 54), (216, 96, 72), (232, 124, 96)]
BLUE = [(28, 44, 82), (36, 56, 104), (46, 72, 128), (58, 90, 150), (74, 110, 170), (98, 134, 188), (128, 160, 204)]
LEAD = [(52, 54, 66), (64, 66, 80), (78, 80, 96), (92, 95, 112), (108, 111, 128), (126, 129, 146), (148, 151, 166)]
CERAMIC = [(150, 140, 124), (176, 166, 150), (200, 192, 176), (222, 216, 202), (238, 234, 224)]


def cell_region(cx, cz):
    """A block's sixteen-pixel cell of an eighty-pixel picture of the magnet's top."""
    return (cx * 16, cz * 16, cx * 16 + 16, cz * 16 + 16)


# ---------------------------------------------------------------------------------------------------- drawing

def blank(size):
    return Image.new('RGBA', (size, size), CLEAR)


def pick(pal, i):
    return pal[max(0, min(len(pal) - 1, int(i)))]


def put(img, x, y, c):
    if 0 <= x < img.size[0] and 0 <= y < img.size[1]:
        img.putpixel((int(x), int(y)), tuple(c[:3]) + ((c[3],) if len(c) > 3 else (255,)))


def paint(img, region, at):
    """Fills a region (u0, v0, u1, v1; fractional ends round up) with at(x, y, w, h) in its own pixels (None leaves a
    pixel clear)."""
    u0, v0, u1, v1 = region
    x0, y0 = int(u0), int(v0)
    w, h = int(math.ceil(u1 - x0)), int(math.ceil(v1 - y0))
    for y in range(h):
        for x in range(w):
            c = at(x, y, w, h)
            if c is not None:
                put(img, x0 + x, y0 + y, c)


def bolt(img, x, y, pal, base):
    """A 2x2 domed bolt head at (x, y), lit top-left, and its shadow below and right."""
    A.bolt(img, int(x), int(y), pal, base)


def noise(x, y, seed=0):
    """A steady pseudo-random number in [0, 1) for a pixel."""
    n = (x * 374761393 + y * 668265263 + seed * 2147483647) & 0xFFFFFFFF
    n = ((n ^ (n >> 13)) * 1274126177) & 0xFFFFFFFF
    return ((n ^ (n >> 16)) & 0xFFFF) / 65536


def smooth(x, y, seed=0, cell=5.0):
    """Value noise: a steady random field that changes smoothly over about a cell's pixels, in [0, 1)."""
    gx, gy = x / cell, y / cell
    x0, y0 = math.floor(gx), math.floor(gy)
    fx, fy = gx - x0, gy - y0
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    n = lambda i, j: noise(i, j, seed)
    top = n(x0, y0) * (1 - fx) + n(x0 + 1, y0) * fx
    bottom = n(x0, y0 + 1) * (1 - fx) + n(x0 + 1, y0 + 1) * fx
    return top * (1 - fy) + bottom * fy


def mottle(x, y, pal, base, seed=0, calm=False):
    """A forged surface's faint mottling, as Create's industrial iron is: patches of the base shade and the one above,
    a few pixels across, with now and then a patch a shade below; never single specks. Calm, for a big surface, has
    fewer."""
    r = smooth(x, y, seed, 4.0)
    up, down = (0.8, 0.1) if calm else (0.62, 0.22)
    return pick(pal, base + (1 if r > up else -1 if r < down else 0))


def octagon_rho(x, z, a, b, c=40):
    """How far out a pixel's middle is in an eight-sided outline round (c, c), as a share of the outline (1 on it)."""
    dx, dz = abs(x + 0.5 - c), abs(z + 0.5 - c)
    return max(dx / a, dz / a, (dx + dz) / (b * SQ2))


def octagon_depth(x, z, a, b, c=40):
    """How many pixels in from an eight-sided outline a pixel's middle is (negative outside)."""
    dx, dz = abs(x + 0.5 - c), abs(z + 0.5 - c)
    return min(a - dx, a - dz, (b * SQ2 - dx - dz) / SQ2)


def cut_b(nw_sum):
    return (80 - nw_sum) / SQ2


PLATE = (40, cut_b(16))
BOSS = (24, cut_b(48))
COIL = (34, cut_b(26))
CHAMBER = (28, cut_b(32))


# ---------------------------------------------------------------------------------------------------- the yoke's sides

def band_shade(r, h):
    """A plate's side from top to bottom: a lit bevel where it turns from the top, the forged face, a groove a third of
    the way up, and a dark line along its foot."""
    if r == 0:
        return 10
    if r == 1:
        return 8
    if r == h - 1:
        return 2
    if r == h - 3:
        return 3
    if r == h - 2:
        return 7
    return None


def plate_side(img, region, bolts):
    def at(x, y, w, h):
        s = band_shade(y, h)
        if s is not None:
            return pick(IRON, s)
        return mottle(x + int(region[0]) * 7, y, IRON, 5, 3)
    paint(img, region, at)
    u0, v0 = int(region[0]), int(region[1])
    for bx in bolts:
        bolt(img, u0 + bx, v0 + 3, IRON, 8)


def post_face(img, region):
    """A return post's outer face, 18 by 28, as Create's industrial iron is framed: a lit frame round a sunken,
    mottled panel, a rivet at each corner of it."""
    def at(x, y, w, h):
        if x == 0 or y == 0:
            return pick(IRON, 2)
        if x == w - 1 or y == h - 1:
            return pick(IRON, 1)
        if x == 1 or y == 1:
            return pick(IRON, 8)
        if x == w - 2 or y == h - 2:
            return pick(IRON, 5)
        if x == 2 or y == 2:
            return pick(IRON, 2)
        if x == w - 3 or y == h - 3:
            return pick(IRON, 7)
        return mottle(x, y, IRON, 6, 7)
    paint(img, region, at)
    u0, v0 = int(region[0]), int(region[1])
    for bx, by in ((1, 1), (16, 1), (1, 26), (16, 26)):
        put(img, u0 + bx, v0 + by, pick(IRON, 11))


def post_end(img, region):
    def at(x, y, w, h):
        if x == 0:
            return pick(IRON, 8)
        if x == w - 1:
            return pick(IRON, 2)
        if y == 0:
            return pick(IRON, 8)
        if y == h - 1:
            return pick(IRON, 2)
        return mottle(x, y, IRON, 4, 11)
    paint(img, region, at)


def lug(img, region, edge, top):
    def at(x, y, w, h):
        if 3 <= x <= 4 and 1 <= y <= 2:
            return pick(IRON, 1)
        if y == 0:
            return pick(IRON, 9)
        if x == 0:
            return pick(IRON, 7)
        if x == w - 1:
            return pick(IRON, 3)
        return mottle(x, y, IRON, 5, 13)
    paint(img, region, at)
    paint(img, edge, lambda x, y, w, h: pick(IRON, 7 if y == 0 else 4))
    paint(img, top, lambda x, y, w, h: pick(IRON, 9 if y == 0 else 7))


def yoke():
    img = blank(64)
    R = REGIONS['yoke']
    plate_side(img, R['plate'], (6, 22, 38))
    plate_side(img, R['plate_cut'], (5, 15))
    plate_side(img, R['rim'], (6, 22, 38))
    plate_side(img, R['rim_cut'], (5, 15))
    paint(img, R['step'], lambda x, y, w, h: pick(IRON, 10 if y == 0 else 7))
    paint(img, R['step_cut'], lambda x, y, w, h: pick(IRON, 10 if y == 0 else 7))
    post_face(img, R['post'])
    post_end(img, R['post_end'])
    lug(img, R['lug'], R['lug_edge'], R['lug_top'])
    return img


# ---------------------------------------------------------------------------------------------------- the yoke's top

def yoke_top():
    """The raised middle of the upper plate, over the poles: machined iron, a lit edge where it turns down to the rim,
    and a ring of bolts round the ion injector's seat."""
    a, b = BOSS
    img = blank(80)
    bolts = []
    for k in range(8):
        t = math.radians(22.5 + 45 * k)
        bolts.append((40 + 17 * math.cos(t), 40 + 17 * math.sin(t)))
    for z in range(80):
        for x in range(80):
            d = octagon_depth(x, z, a, b)
            if d < 0:
                continue
            if d < 1:
                c = pick(IRON, 9)
            else:
                # the injector's seat: a groove eight pixels out from the middle, all round it
                seat = octagon_depth(x, z, 11, 11 * 1.08)
                if -1 < seat <= 0:
                    c = pick(IRON, 2)
                elif 0 < seat <= 1:
                    c = pick(IRON, 7)
                else:
                    c = mottle(x, z, IRON, 6, 17, calm=True)
            put(img, x, z, c)
    for bx, bz in bolts:
        bolt(img, round(bx - 1), round(bz - 1), IRON, 7)
    return img


def yoke_rim():
    """The upper plate's rim round the raised middle: a lit edge where it turns down its sides, a row of bolts round it,
    and the raised middle's shadow at its foot."""
    a, b = PLATE
    img = blank(80)
    for z in range(80):
        for x in range(80):
            d = octagon_depth(x, z, a, b)
            if d < 0:
                continue
            boss = octagon_depth(x, z, *BOSS)
            if d < 1:
                c = pick(IRON, 9)
            elif -1 < boss <= 0:
                c = pick(IRON, 2)
            else:
                c = mottle(x, z, IRON, 5, 19, calm=True)
            put(img, x, z, c)
    # bolts round the rim, four pixels in from its edge, every eight along its straight sides and two on each cut
    for i in range(6):
        u = 20 + 8 * i
        for bx, bz in ((u - 1, 3), (u - 1, 75), (3, u - 1), (75, u - 1)):
            bolt(img, bx, bz, IRON, 6)
    for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        mx, mz = 40 + sx * 32, 40 + sz * 32          # the cut's middle
        nx, nz = -sx / SQ2, -sz / SQ2                # in from it
        tx, tz = sx / SQ2, -sz / SQ2                 # along it
        for t in (-6, 6):
            bolt(img, round(mx + 4 * nx + t * tx - 1), round(mz + 4 * nz + t * tz - 1), IRON, 6)
    return img


def yoke_under():
    a, b = PLATE
    img = blank(80)
    for z in range(80):
        for x in range(80):
            d = octagon_depth(x, z, a, b)
            if d >= 0:
                put(img, x, z, pick(IRON, 9) if d < 1 else mottle(x, z, IRON, 4, 23))
    return img


# ---------------------------------------------------------------------------------------------------- the coils

def coil_flat(img, region, clamps):
    """A copper coil's outside: its turns, each two pixels, lit along the top and shaded along the bottom, with the
    tape's dark amber showing between every few, and steel clamps holding the stack."""
    def at(x, y, w, h):
        for c in clamps:
            if c <= x < c + 3:
                if y == 0:
                    return pick(STEEL, 9)
                if y == h - 1:
                    return pick(STEEL, 2)
                return pick(STEEL, 8 if x == c else 3 if x == c + 2 else 6)
        if y == h - 1:
            return pick(EPOXY, 0)
        if y == 0:
            return pick(COPPER, 6)
        return pick(COPPER, 5) if y % 2 == 1 else pick(COPPER, 3)
    paint(img, region, at)


def coil():
    img = blank(64)
    R = REGIONS['coil']
    coil_flat(img, R['flat'], (3, 18, 34))
    coil_flat(img, R['cut'], (8,))
    return img


def cryostat_flat(img, region, welds):
    """A superconducting coil's cryostat: brushed stainless, welded where its plates meet (a dark line and a lit one),
    a bolted flange along its top."""
    def at(x, y, w, h):
        if y == 0:
            return pick(STAINLESS, 7)
        if y == 1:
            return pick(STAINLESS, 3)
        if y == h - 1:
            return pick(STAINLESS, 1)
        for wx in welds:
            if x == wx:
                return pick(STAINLESS, 2)
            if x == wx + 1:
                return pick(STAINLESS, 6)
        return pick(STAINLESS, 5 if noise(x, y, 29) > 0.2 else 4)
    paint(img, region, at)
    u0, v0 = int(region[0]), int(region[1])
    for wx in welds:
        bolt(img, u0 + wx - 4, v0 + 4, STAINLESS, 4)


def cryostat():
    img = blank(64)
    R = REGIONS['cryostat']
    cryostat_flat(img, R['flat'], (13, 27))
    cryostat_flat(img, R['cut'], (10,))
    return img


def coil_top():
    """The top of a copper coil's ring, seen round the chamber: its turns' edges, ring inside ring."""
    a, b = COIL
    img = blank(80)
    for z in range(80):
        for x in range(80):
            d = octagon_depth(x, z, a, b)
            if d < 0:
                continue
            if d < 1:
                c = pick(COPPER, 6)
            else:
                turn = int(d / 1.5)
                c = pick(EPOXY, 1) if turn % 2 else pick(COPPER, 4 if turn % 4 == 0 else 3)
            put(img, x, z, c)
    return img


def cryostat_top():
    a, b = COIL
    img = blank(80)
    for z in range(80):
        for x in range(80):
            d = octagon_depth(x, z, a, b)
            if d < 0:
                continue
            put(img, x, z, pick(STAINLESS, 7) if d < 1 else pick(STAINLESS, 2) if 3 <= d < 4 else
                pick(STAINLESS, 5))
    return img


# ---------------------------------------------------------------------------------------------------- the dee chamber

def chamber():
    img = blank(64)
    R = REGIONS['chamber']

    def rim(x, y, w, h):
        # the chamber's two halves, bolted along the flange where they meet
        if y == 0:
            return pick(STAINLESS, 6)
        if y == h - 1:
            return pick(STAINLESS, 1)
        if y in (3, 4):
            return pick(STAINLESS, 7 if y == 3 else 2)
        return pick(STAINLESS, 4 if noise(x, y, 31) > 0.15 else 3)
    paint(img, R['flat'], rim)
    paint(img, R['cut'], rim)
    for bx in (2, 10, 18, 26, 34):
        put(img, R['flat'][0] + bx, R['flat'][1] + 3, pick(STAINLESS, 8))
    # a port's flange, seen face on: a ring of bolts round a blanking plate in its middle
    def flange(x, y, w, h):
        d = max(abs(x + 0.5 - 6), abs(y + 0.5 - 6))
        if x == 0 or y == 0:
            return pick(STEEL, 8)
        if x == w - 1 or y == h - 1:
            return pick(STEEL, 2)
        if d < 3:
            return pick(STEEL, 6 if x + y < 11 else 5)
        if d < 3.6:
            return pick(STEEL, 2 if x + y < 12 else 7)
        return pick(STEEL, 5)
    paint(img, R['flange'], flange)
    u0, v0 = int(R['flange'][0]), int(R['flange'][1])
    for bx, by in ((1, 1), (9, 1), (1, 9), (9, 9)):
        bolt(img, u0 + bx, v0 + by, STEEL, 5)
    paint(img, R['flange_edge'], lambda x, y, w, h: pick(STEEL, 7 if y == 0 else 4))
    paint(img, R['flange_side'], lambda x, y, w, h: pick(STEEL, 6 if x == 0 else 4))
    paint(img, R['tube'], lambda x, y, w, h: pick(STAINLESS, 4 if y == 0 else 0 if y == h - 1 else
                                                   1 if x == 1 else 4 if x == 2 else 3))
    paint(img, R['tube_top'], lambda x, y, w, h: pick(STAINLESS, 4 if x == 0 else 3))
    # a viewport: a steel ring round dark glass
    def view(x, y, w, h):
        if x == 0 or y == 0:
            return pick(STAINLESS, 7)
        if x == w - 1 or y == h - 1:
            return pick(STAINLESS, 2)
        return pick(A.GLASS_DARK, 2 if (x, y) == (1, 1) else 0 if x + y > 6 else 1)
    paint(img, R['viewport'], view)
    paint(img, R['viewport_edge'], lambda x, y, w, h: pick(STAINLESS, 5))
    paint(img, R['bushing'], lambda x, y, w, h: (226, 222, 210) if x + y < 3 else (196, 190, 178) if x + y < 5
          else (160, 154, 144))
    paint(img, R['bushing_side'], lambda x, y, w, h: (200, 194, 182) if y % 2 == 0 else (150, 144, 134))
    paint(img, R['stud'], lambda x, y, w, h: (240, 200, 110) if x + y == 0 else (196, 150, 70))
    return img


# ---------------------------------------------------------------------------------------------------- RF cavities

def copper_flat(x, y, w, h, across_is_x=True):
    """An RF cavity tank's flat: copper plate, lit along one edge where it folds from the next flat and shaded along
    the other, welded across its middle into two courses."""
    a, b = (x, y) if across_is_x else (y, x)       # across the flat, along the tank
    n = (w if across_is_x else h)
    m = (h if across_is_x else w)
    if a == 0:
        return pick(COPPER, 6)
    if a == n - 1:
        return pick(COPPER, 2)
    if b == m // 2 - 1:
        return pick(COPPER, 2)
    if b == m // 2:
        return pick(COPPER, 6)
    r = smooth(a, b, 41, 4.0)
    return pick(COPPER, 5 if r > 0.86 else 4)


def cavity():
    img = blank(64)
    R = REGIONS['cavity']
    paint(img, R['flat_h'], lambda x, y, w, h: copper_flat(x, y, w, h, True))
    paint(img, R['flat_v'], lambda x, y, w, h: copper_flat(x, y, w, h, False))
    paint(img, R['band_h'], lambda x, y, w, h: pick(COPPER, 6 if y == 0 else 3) if 0 < x < w - 1
          else pick(COPPER, 5))
    paint(img, R['band_v'], lambda x, y, w, h: pick(COPPER, 6 if x == 0 else 3) if 0 < y < h - 1
          else pick(COPPER, 5))

    def saddle(x, y, w, h):
        if y == 0:
            return pick(STEEL, 8)
        if y == h - 1:
            return pick(STEEL, 1)
        if x in (0, w - 1):
            return pick(STEEL, 3)
        return pick(STEEL, 5 if smooth(x, y, 43) > 0.3 else 4)
    paint(img, R['saddle_side'], saddle)
    u0, v0 = int(R['saddle_side'][0]), int(R['saddle_side'][1])
    for bx in (2, 26):
        bolt(img, u0 + bx, v0 + 4, STEEL, 6)
    paint(img, R['saddle_top'], lambda x, y, w, h: pick(STEEL, 7 if y == 0 else 6))
    paint(img, R['saddle_end'], saddle)
    drive = lambda x, y, w, h: pick(STEEL, 8 if y == 0 else 2 if y == h - 1 else 5)
    paint(img, R['drive_end'], drive)
    paint(img, R['drive_side'], drive)

    def drive_top(x, y, w, h):
        if x == 0 or y == 0:
            return pick(STEEL, 8)
        if x == w - 1 or y == h - 1:
            return pick(STEEL, 3)
        return pick(STEEL, 6)
    paint(img, R['drive_top'], drive_top)
    u0, v0 = int(R['drive_top'][0]), int(R['drive_top'][1])
    for bx, by in ((1, 1), (9, 1), (1, 9), (9, 9)):
        bolt(img, u0 + bx, v0 + by, STEEL, 6)
    # the motor: Create-coloured brass end bells round a steel body
    paint(img, R['motor_end'], lambda x, y, w, h: pick(A.GOLD, 4 if y == 0 else 2))
    paint(img, R['motor_side'], lambda x, y, w, h: pick(A.GOLD, 4 if y == 0 else 2) if x in (0, w - 1)
          else pick(STEEL, 7 if y == 0 else 4))
    paint(img, R['motor_top'], lambda x, y, w, h: pick(A.GOLD, 3) if x in (0, w - 1) else
          pick(STEEL, 7 if 3 <= y <= 4 else 5))
    return img


def cavity_cap(back=False):
    """A tank's end, eight-sided, 38 across: copper, its flange bolted round its edge, and on the front the stem's
    mounting boss, on the back the coupling loop's port from the amplifier."""
    img = blank(48)
    r = 19
    for y in range(48):
        for x in range(48):
            d = octagon_depth(x, y, r, r, 24)
            if d < 0:
                continue
            if d < 1:
                c = pick(COPPER, 6)
            elif d < 2:
                c = pick(COPPER, 5)
            elif d < 3:
                c = pick(COPPER, 2)
            else:
                c = pick(COPPER, 5 if smooth(x, y, 47 if back else 45, 5.0) > 0.86 else 4)
            put(img, x, y, c)
    for k in range(8):
        t = math.radians(22.5 + 45 * k)
        bolt(img, round(24 + 16.6 * math.cos(t) - 1), round(24 + 16.6 * math.sin(t) - 1), COPPER, 4)
    if back:
        # the coupling loop's port, high on the back, above the cabinet
        for y in range(9, 16):
            for x in range(20, 28):
                put(img, x, y, pick(STEEL, 8 if y == 9 or x == 20 else 3 if y == 15 or x == 27 else 5))
    else:
        for y in range(48):
            for x in range(48):
                d = octagon_depth(x, y, 8, 8, 24)
                if 0 <= d < 1:
                    put(img, x, y, pick(COPPER, 2))
                elif 1 <= d < 2:
                    put(img, x, y, pick(COPPER, 6))
    return img


def amplifier():
    """The RF amplifier's cabinet: steel, louvred where its valve's heat goes, a window on its back where the valve
    glows while it drives the cavity, and the terminals under it on a Bakelite plate."""
    img = blank(64)
    R = REGIONS['amplifier']

    def panel(x, y, w, h):
        if x == 0 or y == 0:
            return pick(STEEL, 8)
        if x == w - 1 or y == h - 1:
            return pick(STEEL, 2)
        if x == 1 or y == 1:
            return pick(STEEL, 3)
        return pick(STEEL, 5 if smooth(x, y, 53) > 0.3 else 4)

    def back(x, y, w, h):
        if 9 <= x < 19 and 15 <= y < 22:
            # the valve's window: dark glass, the valve's anode a dull grey shape inside
            if x in (9, 18) or y in (15, 21):
                return pick(STEEL, 2)
            if 12 <= x <= 15 and 16 <= y <= 20:
                return pick(STEEL, 3)
            return pick(A.GLASS_DARK, 1)
        if 7 <= x < 21 and 23 <= y < 29:
            return pick(A.BAKELITE, 2 if y == 23 else 1)
        # louvres in its upper half
        if 3 <= y <= 12 and 3 <= x < w - 3:
            return pick(STEEL, 2) if y % 3 == 0 else pick(STEEL, 7) if y % 3 == 1 else pick(STEEL, 5)
        return panel(x, y, w, h)
    paint(img, R['back'], back)

    def side(x, y, w, h):
        if 3 <= y <= 15 and 2 <= x < w - 2:
            return pick(STEEL, 2) if y % 3 == 0 else pick(STEEL, 7) if y % 3 == 1 else pick(STEEL, 5)
        return panel(x, y, w, h)
    paint(img, R['side'], side)

    def top(x, y, w, h):
        if 3 <= x < w - 3 and 2 <= y < h - 2:
            return pick(STEEL, 2) if x % 2 == 0 else pick(STEEL, 6)
        return panel(x, y, w, h)
    paint(img, R['top'], top)
    paint(img, R['front'], panel)

    def lit(x, y, w, h):
        if x in (0, w - 1) or y in (0, h - 1):
            return None
        d = math.hypot(x + 0.5 - w / 2, y + 0.5 - h / 2)
        return (255, 236, 176) if d < 1.6 else (255, 178, 92) if d < 2.8 else (226, 120, 56)
    paint(img, R['window_lit'], lit)
    return img


# ---------------------------------------------------------------------------------------------------- painters

def panel(pal, base, seed=0, frame=True):
    """Create's depth: a frame lit along its top and left, shaded along its bottom and right, a dark gap inside it,
    and the sunken panel."""
    def at(x, y, w, h):
        if frame:
            if x == 0 or y == 0:
                return pick(pal, base + 3)
            if x == w - 1 or y == h - 1:
                return pick(pal, base - 2)
            if x == 1 or y == 1:
                return pick(pal, base - 2)
            if x == w - 2 or y == h - 2:
                return pick(pal, base + 1)
        return pick(pal, base + (1 if smooth(x, y, seed, 4.0) > 0.7 else 0))
    return at


def edged(pal, base, seed=0):
    """A plain face lit along its top and shaded along its bottom: a band, a rim, an edge."""
    def at(x, y, w, h):
        if y == 0 and h > 1:
            return pick(pal, base + 2)
        if y == h - 1 and h > 2:
            return pick(pal, base - 2)
        return pick(pal, base + (1 if smooth(x, y, seed, 4.0) > 0.75 else 0))
    return at


def flat_of(pal, base, seed=0, across_is_x=True):
    """A flat of an eight-sided body: lit along one edge, shaded along the other."""
    def at(x, y, w, h):
        a = x if across_is_x else y
        n = w if across_is_x else h
        if a == 0:
            return pick(pal, base + 2)
        if a == n - 1 and n > 2:
            return pick(pal, base - 2)
        return pick(pal, base + (1 if smooth(x, y, seed, 4.0) > 0.75 else 0))
    return at


def disc(img, region, r, at):
    """An eight-sided disc r out, centred in a square region, clear outside it; at(depth in from its edge, x, y)."""
    u0, v0, u1, v1 = region
    c = ((u0 + u1) / 2, (v0 + v1) / 2)
    for y in range(int(v0), int(math.ceil(v1))):
        for x in range(int(u0), int(math.ceil(u1))):
            dx, dy = abs(x + 0.5 - c[0]), abs(y + 0.5 - c[1])
            d = min(r - dx, r - dy, (r * SQ2 - dx - dy) / SQ2)
            if d >= 0:
                col = at(d, x - u0, y - v0)
                if col is not None:
                    put(img, x, y, col)


def louvres(pal, base):
    def at(x, y, w, h):
        k = y % 3
        return pick(pal, base - 3 if k == 0 else base + 2 if k == 1 else base)
    return at


# ---------------------------------------------------------------------------------------------------- the injector

def injector():
    img = blank(64)
    R = REGIONS['injector']
    paint(img, R['plate'], lambda x, y, w, h: pick(STEEL, 8 if y == 0 else 4))
    # the solenoid: copper turns a pixel each, a steel clamp down its middle
    paint(img, R['coil'], lambda x, y, w, h: pick(STEEL, 7) if x == w // 2 else
          pick(COPPER, 5 if y % 2 == 0 else 3) if y < h - 1 else pick(EPOXY, 0))
    paint(img, R['neck'], flat_of(STAINLESS, 4, 61))
    paint(img, R['chamber'], flat_of(STAINLESS, 5, 63))
    paint(img, R['insulator'], lambda x, y, w, h: pick(CERAMIC, 4 if y == 0 else 2))
    paint(img, R['insulator_neck'], lambda x, y, w, h: pick(CERAMIC, 1))
    paint(img, R['cap'], lambda x, y, w, h: pick(A.GOLD, 4))
    disc(img, R['plate_top'], 7.5, lambda d, x, y: pick(STEEL, 9) if d < 1 else pick(STEEL, 6))
    disc(img, R['chamber_top'], 5, lambda d, x, y: pick(STAINLESS, 7) if d < 1 else pick(STAINLESS, 5))
    paint(img, R['ring'], lambda x, y, w, h: pick(STAINLESS, 7))
    disc(img, R['ring_top'], 5.5, lambda d, x, y: pick(STAINLESS, 7) if d < 1 else pick(STAINLESS, 4))
    disc(img, R['insulator_top'], 4, lambda d, x, y: pick(CERAMIC, 4) if d < 1 else pick(CERAMIC, 3))
    disc(img, R['cap_top'], 2.5, lambda d, x, y: pick(A.GOLD, 5) if d < 0.8 else pick(A.GOLD, 4))
    # its window: a steel rim round violet glass, where the arc glows
    paint(img, R['window'], lambda x, y, w, h: pick(STAINLESS, 7) if x == 0 or y == 0 else
          pick(STAINLESS, 2) if x == w - 1 or y == h - 1 else pick(A.VIOLET_GLASS, 1 if x + y > 3 else 2))
    paint(img, R['window_edge'], lambda x, y, w, h: pick(STAINLESS, 4))
    paint(img, R['gas'], lambda x, y, w, h: pick(STAINLESS, 6 if x == 0 else 4))
    return img


# ---------------------------------------------------------------------------------------------------- the pump

def pump():
    img = blank(32)
    R = REGIONS['pump']
    paint(img, R['body_h'], flat_of(STAINLESS, 5, 71))
    paint(img, R['body_v'], flat_of(STAINLESS, 5, 71, False))
    paint(img, R['rib_h'], lambda x, y, w, h: pick(STAINLESS, 7))
    paint(img, R['rib_v'], lambda x, y, w, h: pick(STAINLESS, 7))
    paint(img, R['drive_top'], panel(STEEL, 5, 73, frame=False))
    paint(img, R['drive_side'], louvres(STEEL, 5))
    paint(img, R['drive_back'], panel(STEEL, 5, 75))
    return img


# ---------------------------------------------------------------------------------------------------- the beamline

def beamline():
    img = blank(64)
    R = REGIONS['beamline']
    paint(img, R['pipe_h'], flat_of(STAINLESS, 5, 81))
    paint(img, R['pipe_v'], flat_of(STAINLESS, 5, 81, False))
    paint(img, R['flange_h'], lambda x, y, w, h: pick(STEEL, 8 if x == 0 else 5))
    paint(img, R['flange_v'], lambda x, y, w, h: pick(STEEL, 8 if y == 0 else 5))
    disc(img, R['flange_face'], 4, lambda d, x, y: pick(STEEL, 8) if d < 0.8 else pick(STEEL, 2) if d > 2.4 else
         pick(STEEL, 5))
    paint(img, R['quad_h'], flat_of(RED, 3, 83))
    paint(img, R['quad_v'], flat_of(RED, 3, 83, False))

    def quad_face(d, x, y):
        # a quadrupole's end: its red yoke round four dark poles, which meet round the pipe in the middle
        if d < 1:
            return pick(RED, 5)
        dx, dy = abs(x + 0.5 - 7), abs(y + 0.5 - 7)
        if abs(dx - dy) < 1.6 and max(dx, dy) < 5.5:
            return pick(IRON, 6 if x + y < 14 else 3)
        return pick(RED, 3)
    disc(img, R['quad_face'], 7, quad_face)
    paint(img, R['coil_end'], lambda x, y, w, h: pick(COPPER, 6 if x + y < 2 else 4))
    paint(img, R['coil_side'], lambda x, y, w, h: pick(COPPER, 4))
    paint(img, R['dipole_plate'], edged(BLUE, 3, 85))
    paint(img, R['dipole_top'], panel(BLUE, 3, 87))
    for name in ('dipole_wall', 'dipole_wall_short'):
        paint(img, R[name], panel(BLUE, 3, 89))
    for name in ('dipole_wall_in', 'dipole_wall_in_short'):
        paint(img, R[name], lambda x, y, w, h: pick(BLUE, 2))
    paint(img, R['dipole_wall_end'], lambda x, y, w, h: pick(BLUE, 4))
    paint(img, R['dipole_coil'], lambda x, y, w, h: pick(COPPER, 5 if y == 0 else 3))
    paint(img, R['dipole_coil_top'], lambda x, y, w, h: pick(COPPER, 4 if (x + y) % 3 else 3))
    paint(img, R['chamber_side'], lambda x, y, w, h: pick(STAINLESS, 4))

    def flange_sq(x, y, w, h):
        if x == 0 or y == 0:
            return pick(STEEL, 8)
        if x == w - 1 or y == h - 1:
            return pick(STEEL, 2)
        if 2 <= x <= 5 and 2 <= y <= 5:
            return pick(STEEL, 2 if x == 2 or y == 2 else 4)
        return pick(STEEL, 5)
    paint(img, R['flange_square'], flange_sq)
    paint(img, R['flange_edge'], lambda x, y, w, h: pick(STEEL, 6))
    return img


# ---------------------------------------------------------------------------------------------------- the station

def station():
    img = blank(64)
    R = REGIONS['station']

    def plinth(x, y, w, h):
        # three framed steel panels, a block each, the plinth's own steel casing's look
        px = x % 16 if x < 46 else 15
        k = 15 if x >= 45 else px
        return panel(STEEL, 5, 91)(k if x < 45 else 15, y, 16, h) if 0 <= x else None
    paint(img, R['plinth'], lambda x, y, w, h: panel(STEEL, 5, 91)((x + 1) % 16, y, 16, h) if x < 47 else None)
    paint(img, R['plate_edge'], lambda x, y, w, h: pick(STEEL, 8 if y == 0 else 4))
    paint(img, R['plinth_top'], lambda x, y, w, h: panel(STEEL, 5, 93)(x % 16, y % 16, 16, 16))

    def lead(x, y, w, h):
        # lead bricks laid in courses of four pixels, each joint a line of shadow
        course = y // 4
        if y % 4 == 3:
            return pick(LEAD, 1)
        if (x + (course % 2) * 4) % 8 == 7:
            return pick(LEAD, 1)
        if y % 4 == 0:
            return pick(LEAD, 5)
        return pick(LEAD, 4 if smooth(x, y, 95, 3.0) > 0.4 else 3)
    paint(img, R['lead'], lead)
    paint(img, R['lead_top'], lambda x, y, w, h: pick(LEAD, 1) if x % 7 == 6 or y % 7 == 6 else pick(LEAD, 4))
    return img


def station_parts():
    img = blank(64)
    R = REGIONS['station_parts']
    paint(img, R['chamber_front'], panel(STAINLESS, 4, 101))
    paint(img, R['chamber_side'], panel(STAINLESS, 4, 103))

    def back(x, y, w, h):
        # where the beam comes in: a flange in the middle
        if 3 <= x <= 10 and 3 <= y <= 10:
            if x in (3, 10) or y in (3, 10):
                return pick(STEEL, 7 if x == 3 or y == 3 else 3)
            return pick(STEEL, 2 if 5 <= x <= 8 and 5 <= y <= 8 else 5)
        return panel(STAINLESS, 4, 105)(x, y, w, h)
    paint(img, R['chamber_back'], back)

    def top(x, y, w, h):
        # its window over the wheel: open, the wheel seen through it (TargetStationRenderer)
        d = math.hypot(x + 0.5 - 7, y + 0.5 - 8)
        if d < 5.2:
            return None
        if d < 6.2:
            return pick(STEEL, 3 if y < 8 else 8)
        return panel(STAINLESS, 4, 107)(x, y, w, h)
    paint(img, R['chamber_top'], top)
    paint(img, R['motor_end'], lambda x, y, w, h: pick(A.GOLD, 4 if y == 0 else 2))
    paint(img, R['motor_side'], lambda x, y, w, h: pick(A.GOLD, 3) if x in (0, w - 1) else pick(STEEL, 6 if y == 0 else 4))
    paint(img, R['yoke_end'], panel(BLUE, 3, 109))
    paint(img, R['yoke_side'], panel(BLUE, 3, 111))
    paint(img, R['yoke_top'], panel(BLUE, 3, 113))
    paint(img, R['coil_end'], lambda x, y, w, h: pick(COPPER, 5 if y % 2 == 0 else 3))
    paint(img, R['coil_face'], lambda x, y, w, h: pick(COPPER, 5 if y % 2 == 0 else 3) if 0 < x < w - 1
          else pick(STEEL, 6))
    paint(img, R['bridge_end'], edged(BLUE, 3, 115))
    paint(img, R['bridge_top'], panel(BLUE, 3, 117))
    paint(img, R['tube'], flat_of(STAINLESS, 4, 119))
    paint(img, R['tube_v'], flat_of(STAINLESS, 4, 119, False))

    def port_front(x, y, w, h):
        # a hatch the filled traps come out of
        if 3 <= x <= 10 and 2 <= y <= 7:
            return pick(STEEL, 2) if x in (3, 10) or y in (2, 7) else pick(STEEL, 4)
        return panel(STEEL, 5, 121)(x, y, w, h)
    paint(img, R['port_front'], port_front)
    paint(img, R['port_side'], panel(STEEL, 5, 123))
    paint(img, R['port_top'], panel(STEEL, 5, 125))
    paint(img, R['inside'], lambda x, y, w, h: pick(STEEL, 1 if (x + y) % 5 else 0))
    return img


# ---------------------------------------------------------------------------------------------------- as built

def amplifier_block():
    """The RF amplifier as built, a block: a steel cabinet, louvred, its valve behind a window, a dial under it."""
    img = blank(16)
    def at(x, y, w, h):
        if 4 <= x <= 11 and 3 <= y <= 9:
            if x in (4, 11) or y in (3, 9):
                return pick(STEEL, 2)
            if 6 <= x <= 9 and 4 <= y <= 8:
                return pick(STEEL, 3 if y > 5 else 4)
            return pick(A.GLASS_DARK, 1)
        if 11 <= y <= 13 and 3 <= x <= 12:
            return louvres(STEEL, 5)(x, y - 11, w, h)
        return panel(STEEL, 5, 131)(x, y, w, h)
    paint(img, (0, 0, 16, 16), at)
    return img


def amplifier_block_top():
    img = blank(16)
    def at(x, y, w, h):
        if 3 <= x <= 12 and 3 <= y <= 12:
            return pick(STEEL, 2) if x % 2 == 0 else pick(STEEL, 6)
        return panel(STEEL, 5, 133)(x, y, w, h)
    paint(img, (0, 0, 16, 16), at)
    return img


# ---------------------------------------------------------------------------------------------------- all of them

def textures():
    return {'yoke': yoke(), 'yoke_top': yoke_top(), 'yoke_rim': yoke_rim(), 'yoke_under': yoke_under(),
            'coil': coil(), 'cryostat': cryostat(), 'coil_top': coil_top(), 'cryostat_top': cryostat_top(),
            'chamber': chamber(), 'cavity': cavity(), 'cavity_cap': cavity_cap(), 'cavity_back': cavity_cap(True),
            'amplifier': amplifier(), 'injector': injector(), 'pump': pump(), 'beamline': beamline(),
            'station': station(), 'station_parts': station_parts()}
