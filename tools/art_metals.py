"""Iron's, steel's, aluminium's and titanium's kinetic parts drawn by hand (0.111.0), in the casing designs Taran
picked, and brass's.

Taran, 9 Dec 2026, on the card after copper's kinetic parts (0.110.0): "Other metals' kinetic parts" next. So this
draws every kinetic part of iron, steel, aluminium and titanium, in each look the metal comes in, the way art_kinetic
draws copper's: shafts, cogwheels, brackets, casings, gearboxes, clutches, gearshifts, chain drives and chain
gearshifts, each a grid of letters, with no random shades or flecks. The woods' stay as they are (Taran, on copper's
batch).

The casings keep the designs Taran picked on 5 Dec 2026 (gen_casings.py: iron's riveted plate, steel's bolted plate
since 0.103.0, aluminium's ribbed extrusion, titanium's socket-head screws). Each is a frame two pixels wide round a
panel sunk in its shadow, as Create draws its casings, and a wall of casing joins up from Create's 47 connected tiles,
each framed only where the wall ends. So a design is typed in pieces here, as letters, and laid out for whatever
frame a face has (face_rows), by the design's own rules: the frame lit along its top and left, the panel's first
pixel inside it in the gap's shadow and its second in the frame's cast shadow on the lit sides, and a head (a rivet,
a bolt, a screw) in each framed corner casting its shadow down and to the right. Typed: each design's panel (a 16 by
16 grid that tiles), its head, and the letters' places along the metal's palette. gen_assets.casing_texture asks here
for every face of these metals' casings, so their connected sheets, the encased cogs' slotted sides, the Pressurizers'
faces and the shades of their machines follow the drawings.

One drawing, many palettes (hand_drawn's rule 8). Every grid is typed in the same letters:
  a to l     the metal, darkest to brightest: each a place along the look's palette (T), from 0.85 of the way into
             its shadow to past its light, as gen_casings shades it
  A to L     the same where a patch lies: rust on exposed iron and steel, the bare iron or steel left showing in
             weathered iron and steel's rust, brighter flakes on rusted, the next temper colour on tinted titanium
  y, z       a hole's lit far wall and its depth
  r, s, t    redstone behind a clutch's slot or a gearshift's channels, dull or lit
Copper's drawings (art_kinetic) are typed in a to h; COPPER swaps their letters for these, so the shafts, cogwheels,
brackets, bushings, chain and slots are copper's own drawings in each metal. Patches lie where art_kinetic's masks put
copper's patina: EARLY (crevices and seams) for the first rust, LATE (the raised parts) for what is left of the metal
in weathered rust, for rusted iron's flakes and for titanium's temper colours.
"""
from PIL import Image

import art_kinetic
import gen_casings
import hand_drawn
from hand_drawn import draw, lay, rows_of, texture

METALS = {
    'iron': ['iron', 'exposed_iron', 'weathered_iron', 'rusted_iron'],
    'steel': ['steel', 'exposed_steel', 'weathered_steel', 'rusted_steel'],
    'aluminium': ['aluminium'],
    'titanium': ['titanium', 'gold_tinted_titanium', 'purple_tinted_titanium', 'blue_tinted_titanium'],
}
LOOKS = [look for looks in METALS.values() for look in looks]
METAL_OF = {look: metal for metal, looks in METALS.items() for look in looks}
# titanium's tints only hold parts: its shafts and cogs never heat, so they come plain (gen_assets.holds_only)
HOLDS_ONLY = METALS['titanium'][1:]

# Each look's palette, from gen_assets.PALETTES: base, dark, light (the colours its casings were drawn in since 0.101.0)
SOURCES = {
    'iron': ('#C4C4C4', '#868686', '#E6E6E6'),
    'exposed_iron': ('#B5A99E', '#80766E', '#D6CDC4'),
    'weathered_iron': ('#A36E4C', '#72482E', '#C48E66'),
    'rusted_iron': ('#8C4B27', '#5C2D15', '#B2683A'),
    'steel': ('#525357', '#333338', '#7C7A7B'),
    'exposed_steel': ('#5E5652', '#3A3432', '#847A74'),
    'weathered_steel': ('#7A4E36', '#503222', '#9A6A4A'),
    'rusted_steel': ('#763E22', '#4A2412', '#9A5832'),
    'aluminium': ('#CCD3DA', '#929BA6', '#EEF2F6'),
    'titanium': ('#8E8A87', '#4A4746', '#E2DED9'),
    'gold_tinted_titanium': ('#A3916F', '#62523A', '#E4D5B3'),
    'purple_tinted_titanium': ('#8D7790', '#514154', '#D0BBD0'),
    'blue_tinted_titanium': ('#747E98', '#3E455A', '#BAC4D9'),
}
# Where each letter lies along a palette: 0 its dark, 0.5 its base, 1 its light; below 0 a share darker than its
# dark, past 1 on towards white (gen_casings.ramp)
T = {'a': -0.85, 'b': -0.6, 'c': -0.3, 'd': -0.1, 'e': 0.03, 'f': 0.18, 'g': 0.3, 'h': 0.45, 'i': 0.6, 'j': 0.75,
     'k': 1.0, 'l': 1.28}
METAL_LETTERS = 'abcdefghijkl'
# Patches, by look: which mask, the patch's palette (base, dark, light), how light a patch is against what it covers
# (gen_assets.RUST_PATCHES), and how much of the patch colour shows (titanium's temper colours are faint). A patch
# takes one colour for each third of the metal's letters, so a face keeps to 16 colours.
PATCHES = {
    'exposed_iron': ('EARLY', ('#C07C50', '#965C3C', '#DCA074'), 0.86, 1.0),
    'weathered_iron': ('LATE', ('#B5A99E', '#80766E', '#D6CDC4'), 1.04, 1.0),
    'rusted_iron': ('LATE', ('#C26A2C', '#8E481E', '#D88644'), 1.08, 1.0),
    'exposed_steel': ('EARLY', ('#7A4E36', '#503222', '#9A6A4A'), 1.08, 1.0),
    'weathered_steel': ('LATE', ('#525357', '#333338', '#7C7A7B'), 1.0, 1.0),
    'rusted_steel': ('LATE', ('#B0602A', '#7E4420', '#C8804A'), 1.08, 1.0),
    'gold_tinted_titanium': ('LATE', ('#937E8A', '#5E5058', '#C4B2BC'), 1.0, 0.55),
    'purple_tinted_titanium': ('LATE', ('#7A829E', '#4E5468', '#AEB4CC'), 1.0, 0.55),
    'blue_tinted_titanium': ('LATE', ('#879BA8', '#56646E', '#B8C8D2'), 1.0, 0.55),
}
PATCH_GROUPS = ('abcd', 'efgh', 'ijkl')
HOLE = {'y': '#2C2826', 'z': '#191615'}
REDSTONE = art_kinetic.REDSTONE
# the darkest any shade goes (gen_casings.DARKEST): where shadows overlap they stop short of black
DARKEST = 26


def hexed(c):
    return '#%02X%02X%02X' % tuple(c[:3])


def rgb(c):
    return hand_drawn.colour(c)[:3]


def lifted(c):
    lum = gen_casings.luma(c)
    return c if lum >= DARKEST else gen_casings.lift(c, DARKEST)


def shades(source):
    """The twelve metal letters' colours along a palette given as (base, dark, light)."""
    pal = tuple(rgb(c) for c in source)
    return {k: lifted(gen_casings.ramp(pal, t)) for k, t in T.items()}


def patch_colours(look):
    """The colour a patch takes over each third of a look's letters, at the lightness of what it covers."""
    if look not in PATCHES:
        return None
    _, source, light, strength = PATCHES[look]
    body = shades(SOURCES[look])
    patch = tuple(rgb(c) for c in source)
    out = {}
    for group in PATCH_GROUPS:
        mid = group[2]
        under = body[mid]
        target = gen_casings.ramp(patch, T[mid])
        k = gen_casings.luma(under) * light / max(1.0, gen_casings.luma(target))
        target = tuple(gen_casings.clamp(v * k) for v in target)
        colour = lifted(gen_casings.mix(under, target, strength))
        for ch in group:
            out[ch.upper()] = colour
    return out


def palette(look, lit=False, patches=True):
    """A look's letters: its metal, its patches (or the metal's own shades where it has none, or patches is off), the
    hole and the redstone."""
    body = shades(SOURCES[look])
    out = {k: hexed(c) for k, c in body.items()}
    spots = patch_colours(look) if patches else None
    out.update({k.upper(): hexed((spots or {}).get(k.upper(), c)) for k, c in body.items()})
    out.update(HOLE)
    out.update(REDSTONE[lit])
    return out


def mask_of(look):
    """'EARLY' or 'LATE': which of a drawing's two masks a look's patches lie on (None: no patches)."""
    return PATCHES[look][0] if look in PATCHES else None


def weather(rows, mask):
    """rows with every metal letter under an 'x' of mask (same size, '.' elsewhere) made a capital: a patch."""
    return [''.join(ch.upper() if m == 'x' and ch in METAL_LETTERS else ch for ch, m in zip(row, mrow))
            for row, mrow in zip(rows, mask)]


def look_of(rows, look, early, late):
    which = mask_of(look)
    if which == 'EARLY':
        return weather(rows, early)
    if which == 'LATE':
        return weather(rows, late)
    return rows


def transposed(rows):
    """A grid turned over on its diagonal from the upper left: what ran across it runs down it, its light still from
    the upper left."""
    return [''.join(row[x] for row in rows) for x in range(len(rows[0]))]


def rolled(rows, dx, dy):
    """A grid that tiles, moved dx across and dy down, wrapping."""
    h, w = len(rows), len(rows[0])
    return [''.join(rows[(y - dy) % h][(x - dx) % w] for x in range(w)) for y in range(h)]


# Copper's drawings (art_kinetic, letters a to h) in these letters
COPPER = {'a': 'c', 'b': 'd', 'c': 'e', 'd': 'g', 'e': 'h', 'f': 'j', 'g': 'k', 'h': 'l'}
COPPER.update({k.upper(): v.upper() for k, v in list(COPPER.items())})


def from_copper(rows):
    return hand_drawn.swap(rows, COPPER)


# ------------------------------------------------------------------------------------------------ the casings

LIGHT = gen_casings.LIGHT


class Design:
    """A metal's casing design, typed: its panel (16 by 16, tiling), its head and where it goes, and the shading
    gen_casings gives the design (frame_t, ring, ring2, cast), turned into letters along the metal's clean palette.
    A design draws in eight of the twelve letters (`letters`), picked by hand for its metal, as a pixel artist keeps
    a ramp short: so a face keeps to 16 colours with its patches, a hole and redstone, and a shadow falls in one shade
    along a side, not in four. Every shading lands on the nearest of them; `ring_base`, where given, is the letter
    the gap's shadow darkens, so the gap runs as one line past a panel of many (aluminium's ribs)."""

    def __init__(self, metal, panel, letters, frame_t=((0.32, 0.02), (1.3, 0.72)), ring=(0.6, 0.64, 0.72, 0.74),
                 ring2=(0.86, 0.88), head=None, cast=0.68, ring_base=None):
        self.metal, self.panel, self.letters, self.frame_t = metal, rows_of(panel), letters, frame_t
        self.ring, self.ring2, self.head, self.cast = ring, ring2, rows_of(head) if head else None, cast
        self.ring_base = ring_base
        self.colours = shades(SOURCES[metal])
        self.darker = {}
        for ch in ''.join(self.panel) + ''.join(self.head or []) + (ring_base or ''):
            assert ch in letters, (metal, ch, letters)

    def nearest(self, c):
        """The design's letter nearest a colour."""
        return min(self.letters, key=lambda m: sum((self.colours[m][i] - c[i]) ** 2 for i in range(3)))

    def snap(self, ch):
        """A metal letter (or a patch's capital) the design does not draw in, as the nearest one it does."""
        low = ch.lower()
        if low not in METAL_LETTERS or low in self.letters:
            return ch
        out = self.nearest(self.colours[low])
        return out.upper() if ch.isupper() else out

    def darken(self, ch, k):
        """The letter nearest ch's colour darkened (k under 1) or lightened (over 1) by a share k of its lightness: a
        shadow cast on it, or light caught."""
        if abs(k - 1) < 0.001 or ch not in METAL_LETTERS:
            return ch
        key = (ch, round(k, 3))
        if key not in self.darker:
            self.darker[key] = self.nearest(gen_casings.dim(self.colours[ch], k))
        return self.darker[key]

    def nearest_letter(self, t):
        return min(self.letters, key=lambda k: abs(T[k] - t))

    def frame_letter(self, sides, d):
        lit, unlit = self.frame_t[min(d, 1)]
        return self.nearest_letter(unlit + (lit - unlit) * gen_casings.lightness(sides))

    def notch_letter(self, corner, d, dx, dy):
        if (dx == 0) != (dy == 0):
            return self.nearest_letter((self.t_of(corner, 0) + self.t_of(corner, 1)) / 2)
        return self.frame_letter(corner, d)

    def t_of(self, sides, d):
        lit, unlit = self.frame_t[d]
        return unlit + (lit - unlit) * gen_casings.lightness(sides)

    def shadow(self, against, against2):
        k = 1.0
        for s, v in zip('tlbr', self.ring):
            if s in against:
                k *= v
        for s, v in zip('tl', self.ring2):
            if s in against2:
                k *= v
        return k


class Face:
    """A face of a design being drawn, framed on edges ('t', 'b', 'l', 'r') and notched at the inner corners notches
    ('tl' and so on), as letters: what Create's connected casings need for each tile, and a lone block's face (framed
    all round). Laid out by the design's rules (gen_casings.Layout): the frame lit along its top and left, the panel's
    first pixel inside it in the gap's shadow and its second in the frame's cast shadow on the lit sides, and the
    design's head (a rivet, a bolt, a screw) three pixels in from each framed corner, casting its shadow down and to
    the right. `heads` notes where each head and its shadow lie, for the masks and for what is cut into a face."""

    def __init__(self, design, edges='tblr', notches=(), details=True):
        self.design = design
        self.layout = layout = gen_casings.Layout(edges, tuple(notches or ()), 2)
        self.heads = {}  # (x, y): (corner, 'head' or 'cast', x and y from the head's top left, its size)
        rows = []
        for y in range(16):
            row = []
            for x in range(16):
                kind, a, d = layout.cells[(x, y)]
                if kind == 'frame':
                    row.append(design.frame_letter(a, d))
                elif kind == 'notch':
                    dx = x if a[1] == 'l' else 15 - x
                    dy = y if a[0] == 't' else 15 - y
                    row.append(design.notch_letter(a, d, dx, dy))
                else:
                    k = design.shadow(a, d)
                    under = design.ring_base if design.ring_base and k < 1 else design.panel[y][x]
                    row.append(design.darken(under, k))
            rows.append(row)
        if details and design.head:
            n = len(design.head)
            for corner, _, _ in layout.corners():
                hx, hy = gen_casings.corner_head(layout, corner, n)
                for j in range(n):
                    for i in range(n):
                        rows[hy + j][hx + i] = design.head[j][i]
                        self.heads[(hx + i, hy + j)] = (corner, 'head', i, j, n)
                for i in range(1, n + 1):
                    for x, y in ((hx + n, hy + i), (hx + i, hy + n)):
                        if 0 <= x < 16 and 0 <= y < 16 and (x, y) not in self.heads:
                            rows[y][x] = design.darken(rows[y][x], design.cast)
                            self.heads[(x, y)] = (corner, 'cast', x - hx, y - hy, n)
        self.rows = rows

    def lines(self):
        return [''.join(r) for r in self.rows]

    def cut(self, ops, x0=0, y0=0):
        """Writes ops over the face from (x0, y0): a letter is laid as it is, '_' cuts the pixel away, and each of
        CUTS darkens or lightens what is there by its share (a slot's shadowed lip, its lit one); '.' keeps it."""
        for dy, row in enumerate(ops):
            for dx, ch in enumerate(row):
                x, y = x0 + dx, y0 + dy
                if ch == '.' or not (0 <= x < 16 and 0 <= y < 16):
                    continue
                if ch in CUTS:
                    self.rows[y][x] = self.design.darken(self.rows[y][x], CUTS[ch])
                elif ch == '_':
                    self.rows[y][x] = '.'
                else:
                    self.rows[y][x] = ch
        return self


# What a slot or channel cut in a face does to the metal round it: '<' its lip in shadow, '>' its lit lip; '(' and ')'
# the softer shadows over and under the slot a cog's teeth show through
CUTS = {'<': 0.45, '(': 0.7, ')': 0.86, '>': 1.22}


def turned_edges(edges):
    """edges turned over on the diagonal from the upper left, as turned() turns a drawing: top for left, bottom for
    right."""
    return ''.join(sorted(({'t': 'l', 'l': 't', 'b': 'r', 'r': 'b'}[s] for s in edges), key='tblr'.index))


# Iron's riveted plate: a pale plate of iron in a bright frame, a domed rivet near each corner (gen_casings.IronRiveted).
# The plate shows a few faint dashes along the way it was rolled, spread evenly so a wall of it reads as rolled plate
# and not as the same stain on every block.
IRON = Design('iron', '''
ffffffffffffffff
ffffffffffffffff
fffffffffeeeefff
ffffffffffffffff
ffffffffffffffff
ffffffffffffffff
fffeeeefffffffff
ffffffffffffffff
ffffffffffffffff
ffffffffffeeeeff
ffffffffffffffff
ffffffffffffffff
fffffeeeefffffff
ffffffffffffffff
ffffffffffffffff
eeffffffffffffee
''', 'bcefgjkl', ring_base='f', head='''
lj
jg
''')

# Steel's bolted plate: dark plate flecked with flakes of mill scale, in a thick frame, a hex bolt in each corner
# (gen_casings.SteelBolted). The flakes are small and spread evenly, so a wall of it reads as hot-rolled plate.
STEEL = Design('steel', '''
hhhhhhhhhhhhhhhh
hhgghhhhhhhhhhhh
hhhghhhhhhhhhhhh
hhhhhhhhhgggghhh
hhhhhhhhhhghhhhh
hhhhhhhhhhhhhhhh
hhhhhhhhhhhhhhhh
hhhhhgghhhhhhhhh
hhhhhghhhhhhhhhh
hhhhhhhhhhhhgghh
hhhhhhhhhhhhhggh
hhhhhhhhhhhhhhhh
hhhhhhhgghhhhhhh
hhhhhhhhghhhhhhh
hhhhhhhhhhhhhhhh
hhhhhhhhhhhhhhhh
''', 'bceghjkl', ring_base='h', frame_t=((0.34, 0.02), (1.3, 0.72)), head='''
lkj
kjh
jhg
''', cast=0.62)

# Aluminium's ribbed extrusion: upright ribs, each bright along its rounded top and shaded into the groove beside it
# (gen_casings.AluminiumRibbed)
ALUMINIUM = Design('aluminium', '\n'.join(['gcljgcljgcljgclj'] * 16), 'bcdfghjl', frame_t=((0.22, -0.1), (1.32, 0.72)),
                   ring=(0.66, 0.74, 0.8, 0.9), ring2=(1.0, 1.0), ring_base='g')

# Titanium's socket-head screws: a slim polished frame round a matte, bead-blasted face, a socket-head screw in each
# corner (gen_casings.TitaniumSocket)
TITANIUM = Design('titanium', '\n'.join(['h' * 16] * 16), 'defghjkl', ring_base='h', frame_t=((0.3, 0.0), (1.3, 0.7)),
                  head='''
klj
ldh
jhg
''', cast=0.62)

DESIGNS = {'iron': IRON, 'steel': STEEL, 'aluminium': ALUMINIUM, 'titanium': TITANIUM}


def design_of(look):
    return DESIGNS[METAL_OF[look]]


# ------------------------------------------------------------------------------------------------ where patches lie

# A casing's patches, drawn by hand in two parts, as each face of a wall of casing is framed differently. The frame's
# masks lie over its frame, the corners of frame where a wall turns in and the gap just inside the frame; the panel's
# over the rest of the panel, and tile, so a wall's patches run on from block to block. EARLY, where rust starts: the
# gap along the bottom, where water stands, its lower corners and a little round the top left; the bottom of the
# frame; spots on the panel. LATE, the raised parts that keep their metal longest: the frame's lit top and left, its
# bottom's middle, broad patches in the middle of the panel. Each head adds its own (mask_rows).
FRAME_EARLY = rows_of('''
................
................
..xx............
..x.............
................
................
.............x..
.............x..
................
................
..x.............
..x..........x..
.xx..........xx.
.xxxx.....xxxxx.
..xx......xxx...
................
''')
FRAME_LATE = rows_of('''
...xxxx.........
..xxxxxxx.......
................
................
x...............
xx..............
xx..............
x...............
................
................
................
................
................
................
..........xxxx..
...........xx...
''')
PANEL_EARLY = rows_of('''
................
................
................
................
................
................
..........x.....
........xxx.....
.......xx.......
................
................
...xx...........
....xx..........
................
................
..............xx
''')
PANEL_LATE = rows_of('''
................
................
................
................
......xxx.......
.....xxxxx......
......xxxx......
.......xx.......
................
..x.......xx....
.xxx.....xxxx...
..xx......xx....
................
................
................
................
''')


def mask_rows(face, which):
    """The mask (EARLY or LATE) for a face as it is framed: the frame's over its frame, notches and gap, the panel's
    over the rest, and round each head the rust that gathers in its shadow (EARLY: all of it under a bottom head, the
    lower edge of it under a top one) or the bare top it keeps (LATE)."""
    frame, panel = (FRAME_EARLY, PANEL_EARLY) if which == 'EARLY' else (FRAME_LATE, PANEL_LATE)
    out = []
    for y in range(16):
        row = []
        for x in range(16):
            head = face.heads.get((x, y))
            if head:
                corner, part, i, j, n = head
                if which == 'EARLY':
                    on = part == 'cast' and (corner[0] == 'b' or j == n)
                else:
                    on = part == 'head' and i + j <= n - 2
                row.append('x' if on else '.')
                continue
            kind, against, _ = face.layout.cells[(x, y)]
            row.append((frame if kind != 'panel' or against else panel)[y][x])
        out.append(''.join(row))
    return out


def weathered(face, look):
    """A face's letters with a look's patches written in."""
    which = mask_of(look)
    rows = face.lines()
    return weather(rows, mask_rows(face, which)) if which else rows


# ------------------------------------------------------------------------------------------------ the casing family

# Copper's drawings in these letters: the bushing a shaft comes out of, the chain and the chain gearshift's window
BUSHING = from_copper(art_kinetic.BUSHING)
CHAIN_RUN = from_copper(art_kinetic.CHAIN_RUN)
WINDOW = from_copper(art_kinetic.WINDOW)

# A clutch's slot across the middle with the redstone in it, its upper lip in shadow and its lower lip lit, cut
# through the frame's inner edge as copper's is (art_kinetic.CLUTCH)
CLUTCH = rows_of('''
.<<<<<<<<<<<<<<.
.ssssttttttssss.
.rrrrssssssrrrr.
.>>>>>>>>>>>>>>.
''')

# A gearshift's two channels down the panel with the redstone in them, the shadow of each left wall and the light on
# each right one (art_kinetic.GEARSHIFT); the corner heads give way to them
GEARSHIFT = rows_of('''
st>....<st>
st>....<st>
st>....<st>
st>....<st>
tt>....<tt>
tt>....<tt>
tt>....<tt>
tt>....<tt>
st>....<st>
st>....<st>
st>....<st>
st>....<st>
''')


def drawn(rows, look, lit=False, patches=True, design=None):
    """A face's letters drawn in a look's colours, each in one of its design's eight letters (Design.snap): copper's
    bushing, chain and window come in letters a design may not draw in."""
    design = design or design_of(look)
    return draw([''.join(design.snap(ch) for ch in row) for row in rows], palette(look, lit, patches))


def bushing_rows(look):
    return look_of(BUSHING, look, art_kinetic.BUSHING_EARLY, art_kinetic.BUSHING_LATE)


def casing_rows(look, edges='tblr', notches=(), hole=False, design=None, details=True):
    rows = weathered(Face(design or design_of(look), edges, notches, details), look)
    return lay(rows, bushing_rows(look), 4, 4) if hole else rows


def casing(look, hole=False, edges='tblr', notches=(), patches=True, design=None, details=True):
    """A casing's face, framed on edges and notched at notches as casing_texture's are, with the bushing a shaft
    comes out of (hole): what gen_assets asks for every face built on these metals' casings. design and details are
    for the cards (OPTIONS): another design of the metal's, and a face without its heads."""
    return drawn(casing_rows(look, edges, notches, hole, design, details), look, patches=patches, design=design)


def gearbox(look, patches=True, design=None, details=True):
    return casing(look, hole=True, patches=patches, design=design, details=details)


# The shades a metal's machines are recoloured in, darkest first, as art_kinetic.MACHINE_FRAME and MACHINE_PANEL are
# copper's (gen_assets.recoloured places each pixel along these by its brightness). Taran, 15 Dec 2026: "update the
# weakest textures for functional machines in titanium, iron, copper, steel, and aluminum". Till 0.146.0 these metals'
# machines took every shade of their casing, its rivet heads' glints and its seams' shadows too, so the spruce grain
# in Create's panels came out as grey speckle at full contrast. Now, as copper's always have, the frame takes the
# letters the casing's frame is drawn in and the panel a few of its panel's, each repeated as often as it shows there,
# so a machine's panel reads as the same plate as the casing beside it and the grain fades to a shadow line or two.
# One list for each metal, every look of it in its own palette (rust still goes on in gen_assets.rust_patches).
MACHINE_FRAME = 'eeegjjjjjkkl'
MACHINE_PANELS = {'iron': 'bbcccceeffff', 'steel': 'cceeeegghhhh', 'aluminium': 'ccddddfggggj',
                  'titanium': 'ddeeeeffhhhh'}


def machine_shades(look):
    """The colours of a machine's frame and panel in a look (gen_assets.casing_shades): titanium's tints in their own
    palettes, without patches."""
    table = palette(look, patches=False)
    return [rgb(table[ch]) for ch in MACHINE_FRAME], [rgb(table[ch]) for ch in MACHINE_PANELS[METAL_OF[look]]]


def clutch(look, lit, turned=False):
    """A clutch's side: the slot across it (along it on a turned face, whose panel stays upright)."""
    face = Face(design_of(look))
    if turned:
        face.cut(transposed(CLUTCH), 6, 0)
    else:
        face.cut(CLUTCH, 0, 6)
    return drawn(weathered(face, look), look, lit)


def gearshift(look, lit, turned=False):
    face = Face(design_of(look), details=False)
    if turned:
        face.cut(transposed(GEARSHIFT), 2, 3)
    else:
        face.cut(GEARSHIFT, 3, 2)
    return drawn(weathered(face, look), look, lit)


def frame(look):
    """The casing's frame alone, round the end of a clutch or gearshift, the panel behind showing through."""
    return drawn(art_kinetic.frame_rows(weathered(Face(design_of(look), details=False), look)), look)


# A chain drive's faces as copper's (art_kinetic.chain_drive): framed top and bottom, running on into the next drive's
# with the chain in its channel across the middle; the ends framed on the closed side, the chain running out from
# behind the bushing; a chain gearshift's window over the chain. Turned, each runs up and down: the frame turned with
# it, the panel and its heads upright.
CHAIN_KINDS = {
    # kind: (edges, chain's columns, bushing, window)
    'side': ('tb', (0, 16), False, False),
    'gearshift': ('tb', (0, 16), False, True),
    'end': ('tbl', (8, 16), True, False),
    'end_left': ('tbr', (0, 8), True, False),
    'middle': ('tb', (0, 16), True, False),
}


def chain_rows(design):
    """Copper's chain in a design's letters, its channel's upper edge in the shadow of the lip above and its lower lip
    catching the light, each a shade of the design's own panel: copper's lips are shades of copper's panel."""
    shadow, lip = design.darken(design.ring_base, 0.45), design.darken(design.ring_base, 1.25)
    return [shadow * 16] + CHAIN_RUN[1:5] + [lip * 16]


def chain_drive(look, kind, lit=False, turned=False):
    edges, (x0, x1), hole, window = CHAIN_KINDS[kind]
    chain = [row[x0:x1] for row in chain_rows(design_of(look))]
    if turned:
        face = Face(design_of(look), turned_edges(edges)).cut(transposed(chain), 5, x0)
    else:
        face = Face(design_of(look), edges).cut(chain, x0, 5)
    rows = weathered(face, look)
    if hole:
        rows = lay(rows, bushing_rows(look), 4, 4)
    if window:
        rows = lay(rows, transposed(WINDOW) if turned else WINDOW, *((4, 5) if turned else (5, 4)))
    return drawn(rows, look, lit)


# The encased cogs' slotted sides (gen_assets.encased_cog_side): the slot a small cog's teeth show through, four pixels
# high across the panel, its upper lip in shadow, and open through the frame on a side that joins the next cog. The
# heads beside it stand proud of the shadow.
ENCASED = ['iron', 'steel', 'aluminium'] + METALS['titanium']


def encased_side(look, open_left=False, open_right=False):
    face = Face(design_of(look))
    x0, x1 = (0 if open_left else 2), (16 if open_right else 14)
    for x in range(2, 14):
        for y, k in ((5, CUTS['(']), (10, CUTS[')'])):
            if (x, y) not in face.heads or face.heads[(x, y)][1] == 'cast':
                face.rows[y][x] = face.design.darken(face.rows[y][x], k)
    for y in range(6, 10):
        for x in range(x0, x1):
            face.rows[y][x] = '.'
    return drawn(weathered(face, look), look)


def encased_inside(look):
    """The casing's inside, seen past a cog's teeth through its slot (Create's model has a floor and a ceiling there,
    which Create draws in the wood of its own casings' panels): the casing's metal in its own shade."""
    design = design_of(look)
    return drawn([[design.darken(design.ring_base, 0.6)] * 16 for _ in range(16)], look)


def encased_side_connected(look):
    """The two by two sheet the slotted sides join up from, laid out as Create's: alone, joined on the left, joined
    on the right, joined on both."""
    sheet = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    for tx, ty in ((0, 0), (1, 0), (0, 1), (1, 1)):
        sheet.paste(encased_side(look, open_left=tx == 1, open_right=ty == 1), (tx * 16, ty * 16))
    return sheet


# ------------------------------------------------------------------------------------------------ shafts, cogs, brackets

# Copper's own drawings (art_kinetic) in each metal, their patches where copper's patina lies
def axis(look):
    rows = look_of(from_copper(art_kinetic.AXIS), look, art_kinetic.AXIS_EARLY, art_kinetic.AXIS_LATE)
    return draw(lay(art_kinetic.blank(16, 16), rows, 6, 0), palette(look))


def axis_top(look):
    rows = look_of(from_copper(art_kinetic.AXIS_TOP), look, art_kinetic.AXIS_TOP_EARLY, art_kinetic.AXIS_TOP_LATE)
    return draw(lay(art_kinetic.blank(16, 16), rows, 6, 6), palette(look))


def cogwheel(look):
    return draw(look_of(from_copper(art_kinetic.COGWHEEL), look, art_kinetic.COGWHEEL_EARLY,
                        art_kinetic.COGWHEEL_LATE), palette(look))


def large_cogwheel(look):
    return draw(look_of(from_copper(art_kinetic.LARGE_COGWHEEL), look, art_kinetic.LARGE_COGWHEEL_EARLY,
                        art_kinetic.LARGE_COGWHEEL_LATE), palette(look))


def bracket(look, kind):
    if kind == 'bracket':
        rows = look_of(from_copper(art_kinetic.BRACKET), look, art_kinetic.BRACKET_EARLY, art_kinetic.BRACKET_LATE)
    else:
        rows = look_of(from_copper(art_kinetic.BRACKET_PLATE), look, art_kinetic.BRACKET_PLATE_EARLY,
                       art_kinetic.BRACKET_PLATE_LATE)
    return draw(rows, palette(look))


# ------------------------------------------------------------------------------------------------ brass

# Brass's parts, polished like a clock's works (Taran, 0.23.0) and never tarnished: no casing design of gen_casings'
# but its own, as gen_assets painted it from 0.23.0 to 0.110.0, a smooth bevel round a plate with one fine groove inset
# in it, the bushing a plain polished ring, and a fine chain. Typed in the same letters, a to l, each a place along the
# polished brass's shine (BRASS_SHINE, gen_assets' own) from its shadow to its glint. Brass has no clutches,
# gearshifts or brackets of these (its bracket is a clock bridge).
BRASS_SHINE = ('#4A2A08', '#7A4C12', '#A67022', '#CC9838', '#E6B852', '#F6D87E', '#FFF2C0')
BRASS_T = {'a': 0.06, 'b': 0.2, 'c': 0.3, 'd': 0.38, 'e': 0.44, 'f': 0.5, 'g': 0.56, 'h': 0.62, 'i': 0.68,
           'j': 0.76, 'k': 0.86, 'l': 0.95}
BRASS_HOLE = {'y': '#3A2410', 'z': '#1E1208'}


def shine(t):
    stops = [rgb(c) for c in BRASS_SHINE]
    t = max(0.0, min(1.0, t)) * (len(stops) - 1)
    i = min(int(t), len(stops) - 2)
    return gen_casings.mix(stops[i], stops[i + 1], t - i)


def brass_palette():
    out = {k: hexed(shine(t)) for k, t in BRASS_T.items()}
    out.update({k.upper(): v for k, v in list(out.items())})
    out.update(BRASS_HOLE)
    return out


# A brass face framed all round: the bevel's outer edge and its face lit along the top and left, a pixel of its
# shadow inside them, then the groove (d) with its lower and right edges catching the light (h), round the plate (g),
# polished: a sheen runs across it from lower left to upper right, as across copper's casing (Taran, 9 Dec 2026, chose
# the sheen on copper's)
BRASS_CASING = rows_of('''
kkkkkkkkkkkkkkkk
kiiiiiiiiiiiiiib
kieeeeeeeeeeeedb
kieddddddddddhdb
kiedhhhhhhhhdhdb
kiedhggghihgdhdb
kiedhgghihggdhdb
kiedhghihggfdhdb
kiedhhihggfgdhdb
kiedhihggfggdhdb
kiedhhggfgggdhdb
kiedhggfggggdhdb
kieddddddddddhdb
kiehhhhhhhhhhgdb
kiddddddddddddeb
kbbbbbbbbbbbbbbb
''')
# without the sheen, as brass's casing was painted to 0.110.0 (on a card: OPTIONS['brass_panel'])
BRASS_PLAIN = rows_of('''
kkkkkkkkkkkkkkkk
kiiiiiiiiiiiiiib
kieeeeeeeeeeeedb
kieddddddddddhdb
kiedhhhhhhhhdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kiedhgggggggdhdb
kieddddddddddhdb
kiehhhhhhhhhhgdb
kiddddddddddddeb
kbbbbbbbbbbbbbbb
''')
# Framed top and bottom only, running on into the next face: the groove along both
BRASS_TB = rows_of('''
kkkkkkkkkkkkkkkk
iiiiiiiiiiiiiiii
eeeeeeeeeeeeeeee
dddddddddddddddd
hhhhhhhhhhhhhhhh
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
dddddddddddddddd
hhhhhhhhhhhhhhhh
dddddddddddddddd
bbbbbbbbbbbbbbbb
''')
# The bushing: a polished ring lit on its upper left round the arbor's hole, in a fine dark ring
BRASS_BUSHING = rows_of('''
.bbbbbb.
bbkkkkbb
bkkzzeeb
bkzzzyeb
bkzzyyeb
bkezyeeb
bbeeeebb
.bbbbbb.
''')
# A fine chain, as a fusee's: flat links three pixels long, lit along their tops, joined by pins
BRASS_CHAIN = rows_of('''
bbbb
cccc
jkhd
hgfc
cccc
eeee
''')
BRASS_CHAIN_RUN = [row * 4 for row in BRASS_CHAIN]
# Copper's shafts and cogs in brass's letters
BRASS_FROM_COPPER = {'a': 'b', 'b': 'c', 'c': 'd', 'd': 'f', 'e': 'g', 'f': 'i', 'g': 'j', 'h': 'l'}


def brass_face(edges):
    if edges == 'tblr':
        return list(BRASS_CASING)
    if edges == 'tbl':
        return [a[:5] + b[5:] for a, b in zip(BRASS_CASING, BRASS_TB)]
    if edges == 'tbr':
        return [b[:12] + a[12:] for a, b in zip(BRASS_CASING, BRASS_TB)]
    assert edges == 'tb', edges
    return list(BRASS_TB)


def brass_casing(hole=False, rows=None):
    rows = list(rows or brass_face('tblr'))
    return draw(lay(rows, BRASS_BUSHING, 4, 4) if hole else rows, brass_palette())


def brass_chain_drive(kind):
    edges, (x0, x1), hole, _ = CHAIN_KINDS[kind]
    rows = lay(brass_face(edges), [row[x0:x1] for row in BRASS_CHAIN_RUN], x0, 5)
    if hole:
        rows = lay(rows, BRASS_BUSHING, 4, 4)
    return draw(rows, brass_palette())


def brass(rows):
    return hand_drawn.swap(rows, BRASS_FROM_COPPER)


# ------------------------------------------------------------------------------------------------ the textures

def turned(img):
    return art_kinetic.turned(img)


for _look in LOOKS:
    texture(f'block/{_look}_casing', lambda look=_look: casing(look))
    texture(f'block/{_look}_gearbox', lambda look=_look: gearbox(look))
    texture(f'block/{_look}_frame', lambda look=_look: frame(look), wrap=False)
    for _lit, _state in ((False, 'off'), (True, 'on')):
        texture(f'block/{_look}_clutch_{_state}', lambda look=_look, lit=_lit: clutch(look, lit))
        texture(f'block/{_look}_gearshift_{_state}', lambda look=_look, lit=_lit: gearshift(look, lit))
        texture(f'block/{_look}_chain_gearshift_{_state}',
                lambda look=_look, lit=_lit: chain_drive(look, 'gearshift', lit))
        # the same running along the shaft, or up and down, for the faces Create's models show turned; the panel
        # and its heads stay upright (aluminium's ribs stand on every face)
        texture(f'block/{_look}_clutch_{_state}_turned', lambda look=_look, lit=_lit: clutch(look, lit, True))
        texture(f'block/{_look}_gearshift_{_state}_turned', lambda look=_look, lit=_lit: gearshift(look, lit, True))
        texture(f'block/{_look}_chain_gearshift_{_state}_turned',
                lambda look=_look, lit=_lit: chain_drive(look, 'gearshift', lit, True))
    texture(f'block/{_look}_chain_drive', lambda look=_look: chain_drive(look, 'side'))
    texture(f'block/{_look}_chain_drive_turned', lambda look=_look: chain_drive(look, 'side', turned=True))
    for _kind in ('end', 'end_left', 'middle'):
        texture(f'block/{_look}_chain_drive_{_kind}', lambda look=_look, kind=_kind: chain_drive(look, kind))
    # the chain running up from the bushing (the end_left drawing turned) or down (end's), or both ways (middle's)
    texture(f'block/{_look}_chain_drive_end_up', lambda look=_look: chain_drive(look, 'end_left', turned=True))
    texture(f'block/{_look}_chain_drive_end_down', lambda look=_look: chain_drive(look, 'end', turned=True))
    texture(f'block/{_look}_chain_drive_middle_turned', lambda look=_look: chain_drive(look, 'middle', turned=True))
    for _kind in ('bracket', 'bracket_plate'):
        texture(f'block/{_look}_{_kind}', lambda look=_look, kind=_kind: bracket(look, kind), wrap=False)
    if _look in ENCASED:
        texture(f'block/{_look}_encased_cogwheel_side', lambda look=_look: encased_side(look))
        texture(f'block/{_look}_encased_cogwheel_side_connected', lambda look=_look: encased_side_connected(look))
        texture(f'block/{_look}_encased_inside', lambda look=_look: encased_inside(look))
    if _look in HOLDS_ONLY:
        continue
    texture(f'block/{_look}_axis', lambda look=_look: axis(look))
    texture(f'block/{_look}_cogwheel_axis', lambda look=_look: axis(look))
    texture(f'block/{_look}_axis_top', lambda look=_look: axis_top(look), wrap=False)
    texture(f'block/{_look}_cogwheel', lambda look=_look: cogwheel(look), wrap=False)
    texture(f'block/{_look}_large_cogwheel', lambda look=_look: large_cogwheel(look), wrap=False)

texture('block/brass_casing', lambda: brass_casing())
texture('block/brass_gearbox', lambda: brass_casing(hole=True))
texture('block/brass_chain_drive', lambda: brass_chain_drive('side'))
texture('block/brass_chain_drive_turned', lambda: turned(brass_chain_drive('side')))
for _kind in ('end', 'end_left', 'middle'):
    texture(f'block/brass_chain_drive_{_kind}', lambda kind=_kind: brass_chain_drive(kind))
texture('block/brass_chain_drive_end_up', lambda: turned(brass_chain_drive('end_left')))
texture('block/brass_chain_drive_end_down', lambda: turned(brass_chain_drive('end')))
texture('block/brass_chain_drive_middle_turned', lambda: turned(brass_chain_drive('middle')))
texture('block/brass_axis', lambda: draw(lay(art_kinetic.blank(16, 16), brass(art_kinetic.AXIS), 6, 0), brass_palette()))
texture('block/brass_cogwheel_axis',
        lambda: draw(lay(art_kinetic.blank(16, 16), brass(art_kinetic.AXIS), 6, 0), brass_palette()))
texture('block/brass_axis_top',
        lambda: draw(lay(art_kinetic.blank(16, 16), brass(art_kinetic.AXIS_TOP), 6, 6), brass_palette()), wrap=False)
texture('block/brass_cogwheel', lambda: draw(brass(art_kinetic.COGWHEEL), brass_palette()), wrap=False)
texture('block/brass_large_cogwheel', lambda: draw(brass(art_kinetic.LARGE_COGWHEEL), brass_palette()), wrap=False)


# ------------------------------------------------------------------------------------------------ options on cards

OPTIONS = {}

# B for iron's and steel's plates: plain, as titanium's is
IRON_PLAIN = Design('iron', '\n'.join(['f' * 16] * 16), IRON.letters, ring_base='f', head='\n'.join(IRON.head))
STEEL_PLAIN = Design('steel', '\n'.join(['h' * 16] * 16), STEEL.letters, ring_base='h', frame_t=STEEL.frame_t,
                     head='\n'.join(STEEL.head), cast=STEEL.cast)

OPTIONS['metal_plates'] = {
    'title': "Iron's and steel's plates: faint marks, or plain",
    'cols': 4,
    'looks': {
        'A': ('rolling dashes on iron, flakes of mill scale on steel (as built)', [
            ('iron casing', lambda: casing('iron')),
            ('exposed iron gearbox', lambda: gearbox('exposed_iron')),
            ('steel casing', lambda: casing('steel')),
            ('steel gearbox', lambda: gearbox('steel'))]),
        'B': ('plain, as titanium\'s', [
            ('iron casing', lambda: casing('iron', design=IRON_PLAIN)),
            ('exposed iron gearbox', lambda: gearbox('exposed_iron', design=IRON_PLAIN)),
            ('steel casing', lambda: casing('steel', design=STEEL_PLAIN)),
            ('steel gearbox', lambda: gearbox('steel', design=STEEL_PLAIN))]),
    },
}
OPTIONS['gearbox_heads'] = {
    'title': "A gearbox's face: the casing's corner heads round its bushing, or the bushing alone",
    'cols': 4,
    'looks': {
        'A': ('heads round the bushing, as on the casing (as built)', [
            ('iron', lambda: gearbox('iron')),
            ('steel', lambda: gearbox('steel')),
            ('titanium', lambda: gearbox('titanium')),
            ('weathered iron', lambda: gearbox('weathered_iron'))]),
        'B': ('the bushing alone', [
            ('iron', lambda: gearbox('iron', details=False)),
            ('steel', lambda: gearbox('steel', details=False)),
            ('titanium', lambda: gearbox('titanium', details=False)),
            ('weathered iron', lambda: gearbox('weathered_iron', details=False))]),
    },
}
OPTIONS['brass_panel'] = {
    'title': "Brass's casing: a polished sheen, or plain",
    'cols': 2,
    'looks': {
        'A': ("a sheen across it, as on copper's (as built)", [
            ('casing', lambda: brass_casing()),
            ('gearbox', lambda: brass_casing(hole=True))]),
        'B': ('plain, as it was', [
            ('casing', lambda: brass_casing(rows=BRASS_PLAIN)),
            ('gearbox', lambda: brass_casing(hole=True, rows=BRASS_PLAIN))]),
    },
}
