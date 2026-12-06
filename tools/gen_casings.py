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
left. Depth as Create's casings have it (Taran, 2026-12-05, of the first drafts: "I think all of them are too flat"): a
frame standing proud and bright on every side, a dark gap just inside it, and a panel sunk in the frame's shadow, with
grain or relief of its own; rivets, bolts and screws domed, lit and casting a shadow. Contrast stays within Create's
own range (its casings' spread is a quarter to two thirds of their mean), and nothing goes darker than luma 26.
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
    framed sides it lies against, for the shadow the frame casts on it). A face is 16 pixels square, as a block's is,
    unless `size` gives another (a narrower flat of the blast furnace's casing, say)."""

    def __init__(self, edges, notches, width, rounded=0, size=(16, 16)):
        self.edges, self.width = edges, width
        self.w, self.h = size
        r, b = self.w - 1, self.h - 1
        self.notches = tuple(notches or ())
        self.cells = {}
        w = width
        for y in range(self.h):
            for x in range(self.w):
                near = []
                if 't' in edges and y < w:
                    near.append(('t', y))
                if 'b' in edges and y > b - w:
                    near.append(('b', b - y))
                if 'l' in edges and x < w:
                    near.append(('l', x))
                if 'r' in edges and x > r - w:
                    near.append(('r', r - x))
                if near:
                    d = min(n[1] for n in near)
                    sides = ''.join(sorted((s for s, dd in near if dd == d), key='tblr'.index))
                    self.cells[(x, y)] = ('frame', sides, d)
                    continue
                for n in self.notches:
                    dx = x if n[1] == 'l' else r - x
                    dy = y if n[0] == 't' else b - y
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
                            x = w + dx if corner[1] == 'l' else r - w - dx
                            y = w + dy if corner[0] == 't' else b - w - dy
                            self.cells[(x, y)] = ('frame', corner, w - 1)
                            self.round.add((x, y))
        for (x, y), cell in list(self.cells.items()):
            if cell[0] == 'panel':
                self.cells[(x, y)] = ('panel', self.against(x, y), self.against(x, y, 2))

    def against(self, x, y, k=1):
        """The sides on which this panel pixel has frame k pixels off, with panel between."""
        out = set()
        for dx, dy, s in ((0, -1, 't'), (0, 1, 'b'), (-1, 0, 'l'), (1, 0, 'r')):
            cell = self.cells.get((x + k * dx, y + k * dy))
            between = [self.cells.get((x + i * dx, y + i * dy)) for i in range(1, k)]
            if cell and cell[0] in ('frame', 'notch') and all(b and b[0] == 'panel' for b in between):
                out.add(s)
        return frozenset(out)

    def kind(self, x, y):
        return self.cells[(x, y)][0]

    def corners(self):
        """Where the frame turns a corner, both its sides framed, or the wall turns in (a notch): the corners a
        once-a-block detail such as a bolt goes on, as (corner, x and y of its corner pixel)."""
        out = []
        for corner in CORNERS:
            x = 0 if corner[1] == 'l' else self.w - 1
            y = 0 if corner[0] == 't' else self.h - 1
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


def draw(fn, size=(16, 16)):
    img = Image.new('RGBA', size)
    for y in range(size[1]):
        for x in range(size[0]):
            img.putpixel((x, y), tuple(fn(x, y)) + (255,))
    return img


def put(px, x, y, c):
    px[x, y] = tuple(c) + (255,)


# the floor the mod's darkest shadows keep to (CasingLookTests and FluidLookTests hold textures to luma 22)
DARKEST = 26


def lift(c, floor):
    """c lightened, keeping its hue, to a luma of `floor`."""
    lum = luma(c)
    if lum <= 0:
        return (floor, floor, floor)
    return tuple(clamp(v * floor / lum) for v in c)


def off_black(img):
    """img with its darkest pixels lifted to luma DARKEST: where shadows overlap (a ring's corner, a bolt's shadow on
    it) they stop short of black, as everywhere in the mod."""
    px = img.load()
    for y in range(img.height):
        for x in range(img.width):
            c = px[x, y][:3]
            if luma(c) < DARKEST:
                put(px, x, y, lift(c, DARKEST))
    return img


def shade(px, x, y, k, size=(16, 16)):
    """Darken what is drawn at x, y by a share of its own lightness (a shadow cast on it)."""
    if 0 <= x < size[0] and 0 <= y < size[1]:
        put(px, x, y, dim(px[x, y][:3], k))


def boss(px, pal, x, y, tones, cast=0.68, size=(16, 16)):
    """A raised head (a rivet, a bolt, a screw) of len(tones) pixels square at x, y: each pixel's tone given, lit on
    its upper left, and the shadow it casts a pixel down and to the right of it."""
    n = len(tones)
    for j in range(n):
        for i in range(n):
            put(px, x + i, y + j, tone(pal, tones[j][i]))
    for i in range(1, n + 1):
        shade(px, x + n, y + i, cast, size)
        shade(px, x + i, y + n, cast, size)


def corner_head(layout, corner, n):
    """Where an n-pixel head goes in a corner of a face's panel, three pixels in from its edges (its top left): in
    the middle across (or up) a face too narrow (or short) for two side by side, as on the blast furnace's stove."""
    x = 3 if corner[1] == 'l' else layout.w - 3 - n
    if layout.w - 3 - n < 3 + n + 1:
        x = (layout.w - n) // 2
    y = 3 if corner[0] == 't' else layout.h - 3 - n
    if layout.h - 3 - n < 3 + n + 1:
        y = (layout.h - n) // 2
    return x, y


RIVET = ((1.35, 0.85), (0.75, 0.3))
BOLT = ((1.3, 1.0, 0.72), (1.0, 0.66, 0.42), (0.72, 0.42, 0.22))


class Design:
    """One way of drawing a metal's casing, as Create draws its own: a frame standing proud round a sunken panel.
    `frame_t` gives, for each depth into the frame from the block's edge, its tone where it faces the light and where it
    faces away: an outline at the edge, then the frame's lit face, brighter than the panel on every side. The panel's
    first pixel inside the frame lies in the gap's shadow on every side (`ring`, for the top, left, bottom and right),
    and its second in the frame's cast shadow on the sides the light comes from (`ring2`). The panel tiles; details go
    on once a block."""
    key = ''
    title = ''
    blurb = ''
    width = 2
    rounded = 0
    frame_t = ((0.32, 0.02), (1.3, 0.72))
    wobble = 0.03
    ring = (0.6, 0.64, 0.72, 0.74)
    ring2 = (0.86, 0.88)

    def frame(self, pal, sides, d, x, y):
        lit, unlit = self.frame_t[min(d, len(self.frame_t) - 1)]
        t = unlit + (lit - unlit) * lightness(sides)
        if len(sides) == 1:
            t += wobble(x, y, sides, self.wobble)
        return tone(pal, t)

    def notch(self, pal, corner, d, x, y):
        """A corner of frame where a wall of casing turns in, as Create draws it: the ends of two frames meeting, the
        lip's tone at its inner pixel."""
        dx = x if corner[1] == 'l' else self.size[0] - 1 - x
        dy = y if corner[0] == 't' else self.size[1] - 1 - y
        if self.width == 2 and (dx == 0) != (dy == 0):
            return mix(self.frame(pal, corner, 0, x, y), self.frame(pal, corner, 1, x, y), 0.5)
        return self.frame(pal, corner, min(dx, dy) if self.width > 2 else d, x, y)

    def panel(self, pal, x, y):
        return tone(pal, 0.3)

    def details(self, px, pal, layout):
        pass

    def metal(self, layout, x, y):
        """Whether a pixel is metal, which rust and temper colours lie on: all of it, unless a design says."""
        return True

    def shadow(self, against, against2):
        k = 1.0
        for s, v in zip('tlbr', self.ring):
            if s in against:
                k *= v
        for s, v in zip('tl', self.ring2):
            if s in against2:
                k *= v
        return k

    def face(self, pal, edges='tblr', notches=(), size=(16, 16), details=True):
        """A face `size` pixels across (16 square, a block's, unless given) framed on `edges`, notched at `notches`:
        the image and its Layout. With details off, its frame and panel alone, for a block of the family that puts
        its own bolts on them (the steel column's sections)."""
        self.size = size
        layout = Layout(edges, notches, self.width, self.rounded, size)

        def fn(x, y):
            kind, a, d = layout.cells[(x, y)]
            if kind == 'frame':
                return self.frame(pal, a, d, x, y)
            if kind == 'notch':
                return self.notch(pal, a, d, x, y)
            return dim(self.panel(pal, x, y), self.shadow(a, d))
        img = draw(fn, size)
        px = img.load()
        if details:
            self.details(px, pal, layout)
        return off_black(img), layout


def along_edges(layout, inset, every=4, first=3):
    """Places a pixel `inset` in from each framed side, every few pixels along it, so that a long wall's run on evenly
    from block to block: the top left pixel of each 2-pixel head, as (x, y). A head that would straddle a block's edge
    where the wall runs on is drawn in halves, one in each block."""
    out = set()
    for u in range(-1, max(layout.w, layout.h)):
        if (u - first) % every:
            continue
        for e, (x, y), length in (('t', (u, inset), layout.w), ('b', (u, layout.h - 2 - inset), layout.w),
                                  ('l', (inset, u), layout.h), ('r', (layout.w - 2 - inset, u), layout.h)):
            if e in layout.edges and u < length:
                out.add((x, y))
    return out


def heads(px, pal, layout, places, tones=RIVET, cast=0.68):
    """2-pixel heads at the places along_edges gave, only their pixels on panel, cut where a block ends."""
    n = len(tones)
    for x, y in sorted(places):
        for j in range(n):
            for i in range(n):
                xx, yy = x + i, y + j
                if 0 <= xx < layout.w and 0 <= yy < layout.h and layout.kind(xx, yy) == 'panel':
                    put(px, xx, yy, tone(pal, tones[j][i]))
        for i in range(1, n + 1):
            for xx, yy in ((x + n, y + i), (x + i, y + n)):
                if 0 <= xx < layout.w and 0 <= yy < layout.h and layout.kind(xx, yy) == 'panel':
                    shade(px, xx, yy, cast, (layout.w, layout.h))


# ------------------------------------------------------------------------------------------------ iron
# a pale, mid-tier metal, worked by a smith; an Iron Casing never rusts, but its gearboxes and machines do

# stripped spruce's colours (vanilla's stripped_spruce_log), the log an iron casing is made on
SPRUCE = ((0x76, 0x5A, 0x35), (0x5C, 0x48, 0x2A), (0x8E, 0x6C, 0x40))


class IronOnLog(Design):
    key, title = 'log', 'Iron-bound log'
    blurb = ('A riveted iron frame round the stripped spruce it is made on, the boards lying across and nailed at '
             'the corners: Create\'s own way of drawing a casing.')
    frame_t = ((0.3, 0.0), (1.3, 0.74))
    ring = (0.56, 0.6, 0.7, 0.72)

    def __init__(self):
        rnd = random.Random(4101)
        self.grain = [[rnd.uniform(-0.06, 0.06) for _ in range(16)] for _ in range(4)]
        for b in range(4):
            for _ in range(2):
                start, length = rnd.randrange(16), rnd.randint(3, 7)
                for i in range(length):
                    self.grain[b][(start + i) % 16] -= 0.2

    def panel(self, pal, x, y):
        row, board = y % 4, (y // 4) % 4
        if row == 3:
            return tone(SPRUCE, -0.4)  # the gap under each board
        return tone(SPRUCE, (0.85, 0.55, 0.32)[row] + self.grain[board][x % 16])

    nails = ((3, 2), (12, 2), (3, 13), (12, 13))

    def metal(self, layout, x, y):
        return layout.kind(x, y) != 'panel' or (x, y) in self.nails

    def details(self, px, pal, layout):
        # an iron nail's head in each corner of the boards, and its shadow
        size = (layout.w, layout.h)
        for corner, x, y in layout.corners():
            nx = 3 if corner[1] == 'l' else layout.w - 4
            ny = 2 if corner[0] == 't' else layout.h - 3
            put(px, nx, ny, tone(pal, 1.1))
            shade(px, nx + 1, ny + 1, 0.62, size)
            shade(px, nx + 1, ny, 0.8, size)


class IronRiveted(Design):
    key, title = 'riveted', 'Riveted plate'
    blurb = ('A plate of iron set in a bright frame and riveted at its corners, like an old boiler or a bridge\'s '
             'gusset.')

    def __init__(self):
        self.n = periodic_noise(random.Random(4201), ((8, 0.5), (4, 0.3), (2, 0.2)))

    def panel(self, pal, x, y):
        return tone(pal, 0.12 + 0.2 * (self.n[y % 16][x % 16] - 0.5))

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            boss(px, pal, *corner_head(layout, corner, 2), RIVET, size=(layout.w, layout.h))


class IronPanelled(Design):
    key, title = 'panelled', 'Cast panel'
    blurb = ('Cast iron, like a stove door or a Victorian pillar box: a frame, a groove and a raised bead round a '
             'smooth sunken panel.')
    width = 4
    # the block's edge, the frame's face, a groove, a round bead lit on its upper left
    frame_t = ((0.3, 0.02), (1.3, 0.72), (-0.35, -0.2), (1.1, 0.1))
    ring = (0.66, 0.7, 0.8, 0.82)
    ring2 = (0.9, 0.92)

    def __init__(self):
        self.n = periodic_noise(random.Random(4301), ((4, 0.6), (2, 0.4)))

    def notch(self, pal, corner, d, x, y):
        dx = x if corner[1] == 'l' else self.size[0] - 1 - x
        dy = y if corner[0] == 't' else self.size[1] - 1 - y
        return self.frame(pal, corner, min(dx, dy), x, y)

    def panel(self, pal, x, y):
        # sand-cast: a fine, even grain
        return tone(pal, 0.16 + 0.16 * (self.n[y % 16][x % 16] - 0.5))


# ------------------------------------------------------------------------------------------------ steel
# dark gunmetal, as Create's girders and industrial iron are

class SteelBolted(Design):
    key, title = 'bolted', 'Bolted plate'
    blurb = ('Heavy plate: a thick frame round a sheet of dark steel, mottled with mill scale, held by a hex bolt in '
             'each corner.')
    frame_t = ((0.34, 0.02), (1.3, 0.72))

    def __init__(self):
        self.n = periodic_noise(random.Random(4401), ((8, 0.55), (4, 0.3), (2, 0.15)))

    def panel(self, pal, x, y):
        return tone(pal, 0.36 + 0.22 * (self.n[y % 16][x % 16] - 0.5))

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            boss(px, pal, *corner_head(layout, corner, 3), BOLT, cast=0.62, size=(layout.w, layout.h))


class SteelLouvred(Design):
    key, title = 'louvred', 'Louvred'
    blurb = ('A machine housing\'s vents: steel slats angled down across the panel, each lit along its top edge, '
             'with the dark between them.')
    frame_t = ((0.34, 0.02), (1.3, 0.72))
    ring = (0.66, 0.62, 0.78, 0.7)

    def panel(self, pal, x, y):
        return tone(pal, (1.15, 0.7, 0.46, -0.3)[(y - 2) % 4])


class SteelRiveted(Design):
    key, title = 'riveted', 'Riveted hatch'
    blurb = ('A dark steel plate riveted all round inside its frame, like a ship\'s hatch or the girders Create '
             'builds with.')
    frame_t = ((0.34, 0.02), (1.3, 0.72))

    def __init__(self):
        self.n = periodic_noise(random.Random(4501), ((8, 0.5), (4, 0.5)))

    def panel(self, pal, x, y):
        return tone(pal, 0.34 + 0.16 * (self.n[y % 16][x % 16] - 0.5))

    def details(self, px, pal, layout):
        # a rivet every four pixels a pixel in from each framed side, running on evenly along a wall; softer than a
        # lone rivet, so that a row of them reads as a seam rather than as dots
        places = along_edges(layout, 3)
        for corner in layout.notches:
            places.add((3 if corner[1] == 'l' else layout.w - 5, 3 if corner[0] == 't' else layout.h - 5))
        heads(px, pal, layout, places, ((1.0, 0.7), (0.58, 0.36)), 0.78)


# ------------------------------------------------------------------------------------------------ aluminium
# pale, a little blue, shiny; no bolts or seams (Taran, 0.36.3)

class AluminiumBrushed(Design):
    key, title = 'brushed', 'Brushed, rounded'
    blurb = ('Brushed aluminium with rounded corners and a bright rim, no bolts or seams: clean, like the inside of '
             'an aircraft.')
    rounded = 2
    frame_t = ((0.22, -0.1), (1.32, 0.72))
    ring = (0.62, 0.66, 0.76, 0.78)

    def __init__(self):
        rnd = random.Random(4401)
        rows = [rnd.uniform(-0.12, 0.12) for _ in range(16)]
        self.streak = [[rows[y] + rnd.uniform(-0.05, 0.05) for _ in range(16)] for y in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.14 + self.streak[y % 16][x % 16])


class AluminiumRibbed(Design):
    key, title = 'ribbed', 'Ribbed extrusion'
    blurb = ('Extruded like the heat sink: upright ribs, each bright along its rounded top and shaded into the groove '
             'beside it.')
    frame_t = ((0.22, -0.1), (1.32, 0.72))
    ring = (0.66, 0.74, 0.8, 0.9)

    def panel(self, pal, x, y):
        return tone(pal, (1.2, 0.72, 0.3, -0.25)[(x - 2) % 4])


class AluminiumPolished(Design):
    key, title = 'polished', 'Mirror-polished'
    blurb = ('Polished to a mirror: a bright rim round a face that the sky and the ground reflect across in broad, '
             'soft bands, the shiniest of the three.')
    frame_t = ((0.22, -0.1), (1.35, 0.74))
    ring = (0.64, 0.68, 0.78, 0.8)

    def panel(self, pal, x, y):
        # what a mirror shows, on the diagonal: a bright band of sky, then the dark of the ground; it runs on unbroken
        # across a wall
        s = ((x - y) % 16) / 16
        sky = math.exp(-((s - 0.22) / 0.075) ** 2)
        ground = math.exp(-((s - 0.68) / 0.18) ** 2)
        return tone(pal, 0.34 + 0.6 * sky - 0.32 * ground)


# ------------------------------------------------------------------------------------------------ titanium
# warmer and paler than steel, polished; heat tints what holds its parts gold, purple and blue

class TitaniumBevel(Design):
    key, title = 'bevel', 'Polished bevel'
    blurb = ('Machined and polished: a wide chamfer, bright where it faces the light and dark where it turns away, '
             'round a finely brushed face.')
    width = 3
    # the block's edge, the chamfer, the chamfer's inner edge
    frame_t = ((0.3, 0.0), (1.32, 0.06), (0.95, 0.42))
    ring = (0.64, 0.68, 0.76, 0.78)

    def __init__(self):
        rnd = random.Random(4601)
        self.streak = [rnd.uniform(-0.07, 0.07) for _ in range(16)]
        self.grain = [[rnd.uniform(-0.03, 0.03) for _ in range(16)] for _ in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.4 + self.streak[y % 16] + self.grain[y % 16][x % 16])


class TitaniumWaffle(Design):
    key, title = 'waffle', 'Waffle grid'
    blurb = ('A rocket tank\'s skin: the plate milled into square pockets, leaving a grid of ribs, so it is light '
             'and stiff.')
    frame_t = ((0.3, 0.0), (1.3, 0.72))

    def panel(self, pal, x, y):
        u, v = x % 8, y % 8
        # ribs two pixels wide down the middle of each block and across it: their upper and left faces lit
        rib_h, rib_v = v in (7, 0), u in (7, 0)
        if rib_h or rib_v:
            t = 0.0
            if rib_h:
                t = max(t, 1.05 if v == 7 else 0.62)
            if rib_v:
                t = max(t, 0.95 if u == 7 else 0.58)
            return tone(pal, t)
        # a pocket's floor, in the shadow of its upper and left walls, lit along its lower and right ones
        t = 0.32
        if v == 1 or u == 1:
            t = -0.1 if (v == 1 and u == 1) else 0.04
        elif v == 6 or u == 6:
            t = 0.5
        return tone(pal, t)


class TitaniumSocket(Design):
    key, title = 'socket', 'Socket-head screws'
    blurb = ('Precision-made: a slim polished frame round a matte, bead-blasted face held by a socket-head screw in '
             'each corner.')
    frame_t = ((0.3, 0.0), (1.3, 0.7))

    def __init__(self):
        rnd = random.Random(4701)
        self.grain = [[rnd.uniform(-0.05, 0.05) for _ in range(16)] for _ in range(16)]

    def panel(self, pal, x, y):
        return tone(pal, 0.4 + self.grain[y % 16][x % 16])

    SCREW = ((0.9, 1.3, 0.8), (1.2, -0.2, 0.55), (0.7, 0.45, 0.28))

    def details(self, px, pal, layout):
        for corner, x, y in layout.corners():
            boss(px, pal, *corner_head(layout, corner, 3), self.SCREW, cast=0.62, size=(layout.w, layout.h))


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
