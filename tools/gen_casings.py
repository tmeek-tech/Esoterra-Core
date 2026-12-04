"""Iron, Steel, Aluminium and Titanium Casing, drawn new (Taran, 2026-12-04: "Can you draw better textures for casing
blocks? Give three options for each.").

Each casing is a frame round a panel, as Create's are, and each design is drawn from a metal's palette (base, dark,
light, speck), so a weathered or tinted look of the metal (exposed iron, rusted steel, gold-tinted titanium...) draws
the same design in its own colours. A face is drawn for the edges that carry frame (top, bottom, left, right) and the
inner corners ('tl', 'tr', 'bl', 'br') that carry a corner of it where the panel runs on past both sides but not
across the diagonal: the connected-texture sheet (gen_assets.connected_casing_texture) puts the frame only round the
outside of a wall of casing. So a panel's drawing tiles, running on from block to block, and anything drawn once a
block (a bolt, a rivet) sits on the frame's corners.

Shading as in texture-style: tones are places along the metal's own palette (0 its dark, 0.5 its base, 1 its light),
shadows darken a colour by a share of its own lightness, nothing goes near black, and the light comes from the top
left. Contrast is held near Create's casings' (darkest 2% about two thirds of the mean, spread about a quarter of it).
"""
import math
import random

from PIL import Image


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def luma(c):
    return .299 * c[0] + .587 * c[1] + .114 * c[2]


def dim(c, k):
    """c darkened (k < 1) or lightened (k > 1) as a share of its own lightness."""
    return tuple(clamp(v * k) for v in c)


def ramp(pal, t):
    """A place along a palette: 0 its dark, 0.5 its base, 1 its light; below 0 a share darker than its dark, past 1
    on towards white, a little."""
    base, dark, light = pal[:3]
    if t < 0:
        return dim(dark, 1 + t * 0.6)
    if t <= 0.5:
        return mix(dark, base, t * 2)
    if t <= 1.0:
        return mix(base, light, t * 2 - 1)
    return mix(light, (255, 255, 255), min(0.45, (t - 1) * 1.5))


def tone(pal, t, k=1.0):
    return dim(ramp(pal, t), k)


def periodic_noise(rnd, cells, size=16):
    """Smooth value noise on a size by size square, the same at opposite edges so it tiles: one octave for each
    (pixels across a cell, weight)."""
    out = [[0.0] * size for _ in range(size)]
    for cell, weight in cells:
        n = max(1, round(size / cell))
        grid = [[rnd.random() for _ in range(n)] for _ in range(n)]
        for y in range(size):
            gy = (y + .5) * n / size - .5
            y0 = math.floor(gy)
            fy = (gy - y0) ** 2 * (3 - 2 * (gy - y0))
            for x in range(size):
                gx = (x + .5) * n / size - .5
                x0 = math.floor(gx)
                fx = (gx - x0) ** 2 * (3 - 2 * (gx - x0))
                r0, r1 = grid[y0 % n], grid[(y0 + 1) % n]
                top = r0[x0 % n] * (1 - fx) + r0[(x0 + 1) % n] * fx
                bottom = r1[x0 % n] * (1 - fx) + r1[(x0 + 1) % n] * fx
                out[y][x] += weight * (top * (1 - fy) + bottom * fy)
    return out


# ------------------------------------------------------------------------------------------------ the frame

CORNERS = ('tl', 'tr', 'bl', 'br')


class Layout:
    """Which part of a face each pixel is: frame (the side it lies along and how deep into the frame it is, 0 at
    the block's edge), a corner of frame where the wall turns in (a notch: its corner and depth), or panel (with the
    framed sides it lies against, for the shadow the frame casts on it)."""

    def __init__(self, edges, notches, width, rounded=0):
        self.edges, self.width = edges, width
        self.notches = tuple(notches or ())
        self.cells = {}
        w = width
        for y in range(16):
            for x in range(16):
                near = []
                if 't' in edges and y < w:
                    near.append(('t', y))
                if 'b' in edges and y > 15 - w:
                    near.append(('b', 15 - y))
                if 'l' in edges and x < w:
                    near.append(('l', x))
                if 'r' in edges and x > 15 - w:
                    near.append(('r', 15 - x))
                if near:
                    d = min(n[1] for n in near)
                    sides = ''.join(sorted((s for s, dd in near if dd == d), key='tblr'.index))
                    self.cells[(x, y)] = ('frame', sides, d)
                    continue
                for n in self.notches:
                    dx = x if n[1] == 'l' else 15 - x
                    dy = y if n[0] == 't' else 15 - y
                    if dx < w and dy < w:
                        self.cells[(x, y)] = ('notch', n, max(dx, dy))
                        break
                else:
                    self.cells[(x, y)] = ('panel', None, None)
        # the panel's corners rounded off where two framed sides meet, as Create's railway casing's are
        self.round = set()
        if rounded:
            for corner in CORNERS:
                if corner[0] not in edges or corner[1] not in edges:
                    continue
                for dx in range(rounded):
                    for dy in range(rounded):
                        if dx + dy < rounded:
                            x = w + dx if corner[1] == 'l' else 15 - w - dx
                            y = w + dy if corner[0] == 't' else 15 - w - dy
                            self.cells[(x, y)] = ('frame', corner, w - 1)
                            self.round.add((x, y))
        for (x, y), cell in list(self.cells.items()):
            if cell[0] == 'panel':
                self.cells[(x, y)] = ('panel', self.against(x, y), None)

    def against(self, x, y):
        """The sides on which this panel pixel touches frame."""
        out = set()
        for dx, dy, s in ((0, -1, 't'), (0, 1, 'b'), (-1, 0, 'l'), (1, 0, 'r')):
            cell = self.cells.get((x + dx, y + dy))
            if cell and cell[0] in ('frame', 'notch'):
                out.add(s)
        return frozenset(out)

    def kind(self, x, y):
        return self.cells[(x, y)][0]

    def corners(self):
        """Where the frame turns a corner, both its sides framed, or the wall turns in (a notch): the corners a
        once-a-block detail such as a bolt goes on, as (corner, x and y of its corner pixel)."""
        out = []
        for corner in CORNERS:
            x = 0 if corner[1] == 'l' else 15
            y = 0 if corner[0] == 't' else 15
            if (corner[0] in self.edges and corner[1] in self.edges) or corner in self.notches:
                out.append((corner, x, y))
        return out


# how lit each side's stretch of frame is, from 1 (facing the light) to 0 (facing away)
LIGHT = {'t': 1.0, 'l': 0.86, 'b': 0.0, 'r': 0.1}


def lightness(sides):
    """A stretch of frame along these sides (one, or two at a mitre): the mean of their light."""
    return sum(LIGHT[s] for s in sides) / len(sides)


def wobble(x, y, side, amount):
    """A small, fixed variation along a stretch of frame, the same every 16 pixels so a long frame runs on."""
    u = x if side in ('t', 'b') else y
    return amount * ((u * 5 + (3 if side in ('b', 'r') else 0)) % 7 - 3) / 3


def panel_shadow(against, top=0.74, left=0.8, bottom=0.9, right=0.92):
    """The share of light a panel pixel keeps beside the frame round it: the frame stands proud of the panel, so its
    top and left cast a shadow."""
    k = 1.0
    for s, v in (('t', top), ('l', left), ('b', bottom), ('r', right)):
        if s in against:
            k *= v
    return k


def draw(fn):
    img = Image.new('RGBA', (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), tuple(fn(x, y)) + (255,))
    return img


class Design:
    """One way of drawing a metal's casing. `frame_t` gives, for each depth into the frame from the block's edge, its
    tone where it faces the light and where it faces away; the panel tiles; details go on once a block."""
    key = ''
    title = ''
    blurb = ''
    width = 2
    rounded = 0
    frame_t = ((0.3, 0.0), (1.0, 0.42))
    wobble = 0.04
    shadows = (0.74, 0.8, 0.9, 0.92)

    def frame(self, pal, sides, d, x, y):
        lit, unlit = self.frame_t[min(d, len(self.frame_t) - 1)]
        t = unlit + (lit - unlit) * lightness(sides)
        if len(sides) == 1:
            t += wobble(x, y, sides, self.wobble)
        return tone(pal, t)

    def notch(self, pal, corner, d, x, y):
        """A corner of frame where a wall of casing turns in, as Create draws it: the ends of two frames meeting, the
        lip's tone at its inner pixel."""
        dx = x if corner[1] == 'l' else 15 - x
        dy = y if corner[0] == 't' else 15 - y
        if self.width == 2 and (dx == 0) != (dy == 0):
            return mix(self.frame(pal, corner, 0, x, y), self.frame(pal, corner, 1, x, y), 0.5)
        return self.frame(pal, corner, min(dx, dy) if self.width > 2 else d, x, y)

    def panel(self, pal, x, y):
        return tone(pal, 0.4)

    def details(self, px, pal, layout):
        pass

    def metal(self, layout, x, y):
        """Whether a pixel is metal, which rust and temper colours lie on: all of it, unless a design says."""
        return True

    def face(self, pal, edges='tblr', notches=()):
        layout = Layout(edges, notches, self.width, self.rounded)

        def fn(x, y):
            kind, a, d = layout.cells[(x, y)]
            if kind == 'frame':
                return self.frame(pal, a, d, x, y)
            if kind == 'notch':
                return self.notch(pal, a, d, x, y)
            return dim(self.panel(pal, x, y), panel_shadow(a, *self.shadows))
        img = draw(fn)
        self.details(img.load(), pal, layout)
        return img, layout


def put(px, x, y, c):
    px[x, y] = tuple(c) + (255,)


# ------------------------------------------------------------------------------------------------ iron
# a pale, mid-tier metal, worked by a smith; an Iron Casing never rusts, but its gearboxes and machines do

# stripped spruce's colours (vanilla's stripped_spruce_log), the log an iron casing is made on
SPRUCE = ((0x76, 0x5A, 0x35), (0x5C, 0x48, 0x2A), (0x8E, 0x6C, 0x40))


class IronOnLog(Design):
    key, title = 'log', 'Iron-bound log'
    blurb = ('A riveted iron frame round the stripped spruce it is made on, the boards lying across and nailed at '
             'the corners: Create\'s own way of drawing a casing.')
    frame_t = ((0.22, -0.06), (1.02, 0.36))
    shadows = (0.72, 0.78, 0.88, 0.9)

    def __init__(self):
        rnd = random.Random(4101)
        self.grain = [[rnd.uniform(-0.035, 0.035) for _ in range(16)] for _ in range(4)]
        for b in range(4):
            start, length = rnd.randrange(16), rnd.randint(5, 8)
            for i in range(length):
                self.grain[b][(start + i) % 16] -= 0.1

    def panel(self, pal, x, y):
        row, board = y % 4, (y // 4) % 4
        if row == 3:
            return tone(SPRUCE, 0.1)  # the seam under each board
        return tone(SPRUCE, (0.64, 0.52, 0.42)[row] + self.grain[board][x])

    def metal(self, layout, x, y):
        return layout.kind(x, y) != 'panel' or (x, y) in self.nails

    nails = {(2, 2), (13, 2), (2, 13), (13, 13)}

    def details(self, px, pal, layout):
        # an iron nail's head in each corner of the boards
        for corner, x, y in layout.corners():
            nx = 2 if corner[1] == 'l' else 13
            ny = 2 if corner[0] == 't' else 13
            put(px, nx, ny, tone(pal, 0.9))


def raised_rivet(px, pal, x, y, k=1.0):
    """A round-headed rivet on a plate: its head lit, a pixel of shadow below and to its right."""
    put(px, x, y, tone(pal, 1.1))
    put(px, x + 1, y + 1, dim(px[x + 1, y + 1][:3], 0.72 * k))
    put(px, x + 1, y, dim(px[x + 1, y][:3], 0.86 * k))
    put(px, x, y + 1, dim(px[x, y + 1][:3], 0.86 * k))


class IronRiveted(Design):
    key, title = 'riveted', 'Riveted plate'
    blurb = ('A plate of iron set in a bright frame and riveted at its corners, like an old boiler or a bridge\'s '
             'gusset.')
    frame_t = ((0.24, -0.05), (1.04, 0.38))
    shadows = (0.8, 0.84, 0.93, 0.95)

    def __init__(self):
        self.n = periodic_noise(random.Random(4201), ((8, 0.5), (4, 0.35), (2, 0.15)))

    def panel(self, pal, x, y):
        return tone(pal, 0.3 + 0.08 * (self.n[y][x] - 0.5))

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            raised_rivet(px, pal, 3 if corner[1] == 'l' else 11, 3 if corner[0] == 't' else 11)


class IronPanelled(Design):
    key, title = 'panelled', 'Cast panel'
    blurb = ('Cast iron, like a stove door or a Victorian pillar box: a frame, a groove and a raised bead round a '
             'smooth sunken panel.')
    width = 4
    # the block's edge, the lip, a groove, a bead
    frame_t = ((0.22, -0.06), (1.02, 0.4), (0.0, 0.14), (0.9, 0.3))
    shadows = (0.84, 0.86, 0.96, 0.97)

    def __init__(self):
        self.n = periodic_noise(random.Random(4301), ((4, 0.6), (2, 0.4)))

    def notch(self, pal, corner, d, x, y):
        dx = x if corner[1] == 'l' else 15 - x
        dy = y if corner[0] == 't' else 15 - y
        return self.frame(pal, corner, min(dx, dy), x, y)

    def panel(self, pal, x, y):
        return tone(pal, 0.26 + 0.05 * (self.n[y][x] - 0.5))


# ------------------------------------------------------------------------------------------------ steel
# dark gunmetal, as Create's girders and industrial iron are

def hex_bolt(px, pal, x, y):
    """A hex bolt's head two pixels across on a plate, lit on its upper left, a pixel of shadow below and right."""
    put(px, x, y, tone(pal, 0.92))
    put(px, x + 1, y, tone(pal, 0.7))
    put(px, x, y + 1, tone(pal, 0.62))
    put(px, x + 1, y + 1, tone(pal, 0.4))
    for sx, sy in ((x + 2, y + 1), (x + 1, y + 2), (x + 2, y + 2)):
        put(px, sx, sy, dim(px[sx, sy][:3], 0.8))


class SteelBolted(Design):
    key, title = 'bolted', 'Bolted plate'
    blurb = ('Heavy plate: a thick frame round a smooth, dark sheet of steel held by a hex bolt in each corner, and '
             'nothing else.')
    frame_t = ((0.36, 0.02), (1.06, 0.4))
    shadows = (0.8, 0.84, 0.93, 0.95)

    def __init__(self):
        self.n = periodic_noise(random.Random(4401), ((8, 0.6), (4, 0.4)))

    def panel(self, pal, x, y):
        return tone(pal, 0.36 + 0.06 * (self.n[y][x] - 0.5))

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            hex_bolt(px, pal, 3 if corner[1] == 'l' else 11, 3 if corner[0] == 't' else 11)


class SteelLouvred(Design):
    key, title = 'louvred', 'Louvred'
    blurb = ('A machine housing\'s vents: steel slats angled down across the panel, each lit along its top edge, '
             'with the dark between them.')
    frame_t = ((0.38, 0.02), (1.04, 0.4))
    shadows = (0.86, 0.85, 0.95, 0.92)

    def panel(self, pal, x, y):
        return tone(pal, (0.92, 0.6, 0.44, 0.1)[(y - 2) % 4])


def soft_rivet(px, pal, x, y):
    """A rivet head on dark steel: a lit pixel, its shadow a pixel below and to the right, kept soft so a row of them
    reads as a seam, not as dots."""
    put(px, x, y, tone(pal, 0.74))
    put(px, x + 1, y, dim(px[x + 1, y][:3], 0.84))
    put(px, x, y + 1, dim(px[x, y + 1][:3], 0.84))
    put(px, x + 1, y + 1, dim(px[x + 1, y + 1][:3], 0.7))


class SteelRiveted(Design):
    key, title = 'riveted', 'Riveted hatch'
    blurb = ('A dark steel plate riveted all round inside its frame, like a ship\'s hatch or the girders Create '
             'builds with.')
    frame_t = ((0.34, 0.02), (1.04, 0.38))

    def __init__(self):
        self.n = periodic_noise(random.Random(4501), ((8, 0.5), (4, 0.5)))

    def panel(self, pal, x, y):
        return tone(pal, 0.34 + 0.07 * (self.n[y][x] - 0.5))

    def details(self, px, pal, layout):
        # a rivet every four pixels a pixel in from each framed side, so a long wall's rivets run on evenly
        heads = set()
        for i in (3, 7, 11):
            if 't' in layout.edges:
                heads.add((i, 3))
            if 'b' in layout.edges:
                heads.add((i, 11))
            if 'l' in layout.edges:
                heads.add((3, i))
            if 'r' in layout.edges:
                heads.add((11, i))
        for corner in layout.notches:
            heads.add((3 if corner[1] == 'l' else 11, 3 if corner[0] == 't' else 11))
        for x, y in sorted(heads):
            soft_rivet(px, pal, x, y)


# ------------------------------------------------------------------------------------------------ aluminium
# pale, a little blue, shiny; no bolts or seams (Taran, 0.36.3)

class AluminiumBrushed(Design):
    key, title = 'brushed', 'Brushed, rounded'
    blurb = ('Brushed aluminium with rounded corners and a bright rim, no bolts or seams: clean, like the inside of '
             'an aircraft.')
    rounded = 2
    frame_t = ((0.4, 0.06), (1.12, 0.5))
    shadows = (0.86, 0.88, 0.97, 0.97)

    def __init__(self):
        rnd = random.Random(4401)
        rows = [rnd.uniform(-0.07, 0.07) for _ in range(16)]
        self.streak = [[rows[y] + rnd.uniform(-0.025, 0.025) for _ in range(16)] for y in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.66 + self.streak[y][x])


class AluminiumRibbed(Design):
    key, title = 'ribbed', 'Ribbed extrusion'
    blurb = ('Extruded like the heat sink: upright ribs, each bright along its rounded top and shaded into the groove '
             'beside it.')
    frame_t = ((0.4, 0.06), (1.12, 0.5))
    shadows = (0.86, 0.95, 0.97, 1.0)

    def panel(self, pal, x, y):
        return tone(pal, (1.04, 0.8, 0.52, 0.26)[(x - 2) % 4])


class AluminiumPolished(Design):
    key, title = 'polished', 'Mirror-polished'
    blurb = ('Polished to a mirror: a bright rim round a smooth face that a soft sheen runs across, the shiniest of '
             'the three.')
    frame_t = ((0.46, 0.1), (1.2, 0.56))
    shadows = (0.9, 0.92, 0.98, 0.98)

    def panel(self, pal, x, y):
        # a soft band of reflected light across the face, on the diagonal; it runs on unbroken across a wall
        s = math.cos(2 * math.pi * ((x - y) % 16 - 7.5) / 16)
        return tone(pal, 0.62 + 0.16 * s)


# ------------------------------------------------------------------------------------------------ titanium
# warmer and paler than steel, polished; heat tints what holds its parts gold, purple and blue

class TitaniumBevel(Design):
    key, title = 'bevel', 'Polished bevel'
    blurb = ('Machined and polished: a wide chamfer, bright where it faces the light, round a smooth, finely brushed '
             'face.')
    width = 3
    frame_t = ((0.42, -0.02), (1.12, 0.18), (0.92, 0.34))
    shadows = (0.9, 0.9, 1.0, 1.0)

    def __init__(self):
        rnd = random.Random(4601)
        self.streak = [rnd.uniform(-0.035, 0.035) for _ in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.56 + self.streak[y])


class TitaniumWaffle(Design):
    key, title = 'waffle', 'Waffle grid'
    blurb = ('A rocket tank\'s skin: the plate milled into square pockets, leaving a grid of ribs, so it is light '
             'and stiff.')
    frame_t = ((0.38, -0.02), (1.08, 0.38))

    def panel(self, pal, x, y):
        u, v = x % 8, y % 8
        # ribs two pixels wide down the middle of each block and across it, lit on their upper and left faces; kept
        # close to the pockets' tone so the grid reads as milled into the plate, not as a window's bars
        if u in (7, 0) or v in (7, 0):
            if v == 7 or (u == 7 and v != 0):
                return tone(pal, 0.72)
            return tone(pal, 0.58)
        # a pocket's floor, shaded under its upper and left walls
        if v == 1 or u == 1:
            return tone(pal, 0.38)
        if v == 6 or u == 6:
            return tone(pal, 0.52)
        return tone(pal, 0.47)


def socket_screw(px, pal, corner):
    """A socket-head cap screw on a frame's corner, a round head three pixels across lit up and to the left, the hex
    socket in its middle a darker pixel."""
    cx = 2 if corner[1] == 'l' else 13
    cy = 2 if corner[0] == 't' else 13
    head = ((0.84, 1.0, 0.7), (0.92, 0.22, 0.55), (0.66, 0.5, 0.4))
    for j in range(3):
        for i in range(3):
            put(px, cx - 1 + i, cy - 1 + j, tone(pal, head[j][i]))


class TitaniumSocket(Design):
    key, title = 'socket', 'Socket-head screws'
    blurb = ('Precision-made: a slim polished frame held by a socket-head screw at each corner, round a matte, '
             'bead-blasted face.')
    frame_t = ((0.36, -0.02), (1.06, 0.36))
    shadows = (0.84, 0.86, 0.96, 0.97)

    def __init__(self):
        rnd = random.Random(4701)
        self.grain = [[rnd.uniform(-0.02, 0.02) for _ in range(16)] for _ in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.46 + self.grain[y][x])

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            socket_screw(px, pal, corner)


DESIGNS = {
    'iron': [IronOnLog(), IronRiveted(), IronPanelled()],
    'steel': [SteelBolted(), SteelLouvred(), SteelRiveted()],
    'aluminium': [AluminiumBrushed(), AluminiumRibbed(), AluminiumPolished()],
    'titanium': [TitaniumBevel(), TitaniumWaffle(), TitaniumSocket()],
}


def design(metal, key):
    for d in DESIGNS[metal]:
        if d.key == key:
            return d
    raise KeyError((metal, key))
