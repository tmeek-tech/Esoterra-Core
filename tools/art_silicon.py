"""The silicon wafers' pictures, hand-drawn (0.116.0, hand_drawn.py; Taran, 2026-12-10: "make a more realistic recipe
chain for silicon wafers and add p and n type doping. Give etched wafers a shiny rainbow texture"): the dopants, the
quartz crucible, the boules and every stage of a wafer, and the Crystal Puller's own faces and the parts its renderer
draws inside it (gen_silicon.py writes the models and recipes).

A wafer is a disc seen face on, 14 pixels across, cut with the flats real wafers have along their edge so the two
types can be told apart in the hand (the P/N look card's pick, as SEMI's flats for <100> wafers): a long primary flat
at the bottom of both, and a shorter secondary flat at the left of a P-type wafer and at the top of an N-type one, a
quarter turn and a half turn from the primary. P-type silicon is tinted a touch warm, N-type a touch cool. Polished,
it is a mirror, drawn in diagonal bands of the light it throws back, a bright streak across its upper left; sawn, it is
matte grey with the saw's lines across it; fired, its oxide film is the royal blue a thermal oxide of about a tenth of a
micron shows. Etched, the oxide is cut into a grid of dies, which throws the light back as a rainbow that runs across
it as the light moves (an animated texture of eight frames, blended): the dies are tinted by their diagonal across the
wafer, the hue stepping on a frame at a time, the bare silicon of the streets between them silver, and a fixed glint
along the streak where the light catches it.

Letters in the wafers' grids: a highlight, b light, c body, d shade, e deep shade; p and o the outline on its lit and
shaded sides, about 0.47 and 0.38 of the body beside it, never near-black (gen_car_items' rule for items).
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}


# ================================================================================================ wafers

def disc(flats=()):
    """The pixels of a wafer 14 across (x and y 1 to 14) with its flats cut: 'bottom' takes its last two rows (the
    primary flat), 'top' its first row and 'left' its first column (a secondary flat)."""
    inside = {(x + 1, y + 1) for y in range(14) for x in range(14) if (x + .5 - 7) ** 2 + (y + .5 - 7) ** 2 <= 49}
    if 'bottom' in flats:
        inside = {(x, y) for x, y in inside if y <= 12}
    if 'top' in flats:
        inside = {(x, y) for x, y in inside if y >= 2}
    if 'left' in flats:
        inside = {(x, y) for x, y in inside if x >= 2}
    return inside


def outline(inside):
    """The pixels round a shape, each 'p' on its lit side (up and to the left of its middle) or 'o' on its shaded side."""
    cx = sum(x for x, _ in inside) / len(inside)
    cy = sum(y for _, y in inside) / len(inside)
    out = {}
    for x, y in inside:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            n = (x + dx, y + dy)
            if n not in inside and 0 <= n[0] < 16 and 0 <= n[1] < 16:
                out[n] = 'p' if (n[0] - cx) + (n[1] - cy) < 0 else 'o'
    return out


def grid(cells):
    """16 rows from {(x, y): letter}."""
    return [''.join(cells.get((x, y), '.') for x in range(16)) for y in range(16)]


# the bands a mirror throws back, by x + y (2 at the upper left to 28 at the lower right)
def mirror_band(s):
    if s <= 8:
        return 'b'
    if s <= 10:
        return 'a'
    if s <= 12:
        return 'b'
    if s <= 18:
        return 'c'
    if s <= 22:
        return 'd'
    return 'e'


# a sawn face is matte: lit softly to the upper left, the saw's lines across it a step darker
def matte_band(s):
    return 'b' if s <= 11 else 'c' if s <= 20 else 'd'


SAW_LINES = (4, 8, 11)

FLATS = {'p': ('bottom', 'left'), 'n': ('bottom', 'top')}


def polished(kind):
    inside = disc(FLATS[kind])
    cells = {(x, y): mirror_band(x + y) for x, y in inside}
    cells.update(outline(inside))
    return grid(cells)


def sawn(kind):
    inside = disc(FLATS[kind])
    cells = {(x, y): ('d' if y in SAW_LINES and matte_band(x + y) != 'd' else 'e' if y in SAW_LINES
                      else matte_band(x + y)) for x, y in inside}
    cells.update(outline(inside))
    return grid(cells)


def lapped(kind):
    """Halfway down the line: lapped flat and etched clean of the saw's marks, not yet polished: matte, no lines."""
    inside = disc(FLATS[kind])
    cells = {(x, y): matte_band(x + y) for x, y in inside}
    cells.update(outline(inside))
    return grid(cells)


def shift(hexes, dr, dg, db):
    out = {}
    for k, v in hexes.items():
        r, g, b, _ = H.colour(v)
        out[k] = '#%02X%02X%02X' % tuple(max(0, min(255, c + d)) for c, d in ((r, dr), (g, dg), (b, db)))
    return out


# polished silicon: a grey mirror with the faint blue of the sky it throws back
MIRROR = {'a': '#EDF0F4', 'b': '#C9CED7', 'c': '#A5ABB6', 'd': '#878D99', 'e': '#727884', 'p': '#565A63',
          'o': '#43464E'}
# sawn and lapped silicon: matte, lighter and flatter
MATTE = {'b': '#B9BCC2', 'c': '#A8ABB2', 'd': '#999CA4', 'e': '#8C8F97', 'p': '#53555B', 'o': '#424449'}
# the faint warmth of a P-type wafer and the faint cool of an N-type one (the look card's pick)
TINT = {'p': (7, 1, -6), 'n': (-6, 0, 7)}


def wafer_colours(base, kind):
    return shift(base, *TINT[kind])


for kind in ('p', 'n'):
    texture(f'item/{kind}_type_wafer', lambda kind=kind: H.draw(polished(kind), wafer_colours(MIRROR, kind)),
            wrap=False)
    texture(f'item/sawn_{kind}_type_wafer', lambda kind=kind: H.draw(sawn(kind), wafer_colours(MATTE, kind)),
            wrap=False)
    texture(f'item/incomplete_{kind}_type_wafer', lambda kind=kind: H.draw(lapped(kind), wafer_colours(MATTE, kind)),
            wrap=False)


# ------------------------------------------------------------------------------------------------ oxide and etching

# the oxide of a fired wafer, royal blue, with the primary flat only (either type is fired into the same wafer)
OXIDE = {'a': '#C3CDF5', 'b': '#7C8EE0', 'c': '#5468C6', 'd': '#4453A8', 'e': '#394690', 'p': '#2E3668',
         'o': '#272D55'}


def oxidized():
    inside = disc(('bottom',))
    cells = {(x, y): mirror_band(x + y) for x, y in inside}
    cells.update(outline(inside))
    return grid(cells)


texture('item/oxidized_wafer', lambda: H.draw(oxidized(), OXIDE), wrap=False)

# The etched wafer (Taran: "Give etched wafers a shiny rainbow texture"): the light a patterned wafer throws back runs
# across it in a rainbow, as the light moves. Each pixel takes a hue of RAINBOW by its diagonal across the wafer, BAND
# pixels to a hue, the hues stepping on a frame at a time; the streets cut between its dies, STREET pixels apart, take
# the same hue a shade darker (A to H), so the grid shows through the sheen without breaking it; a glint (w) lies along
# the mirror's streak at the upper left, and a ring of the oxide (r, R) round the edge where no die is cut.
STREET = 4
BAND = 2
RAINBOW = '01234567'
STREETS = 'ABCDEFGH'
ETCHED = {
    # the hues, a rainbow seen in a mirror of silver-blue: each mixed a little toward the wafer's own grey
    '0': '#A184DC', '1': '#7A94E2', '2': '#5FAEC4', '3': '#79C48E', '4': '#CFC870', '5': '#E6A370', '6': '#DF839E',
    '7': '#BA7FCA',
    'w': '#F4F2FB', 'r': '#5468C6', 'R': '#4453A8', 'p': '#3A3E58', 'o': '#2F3248',
}
# each street a little under three quarters of its hue's lightness
ETCHED.update({dark: '#%02X%02X%02X' % tuple(round(c * 0.72) for c in H.colour(ETCHED[hue])[:3])
               for hue, dark in zip(RAINBOW, STREETS)})
FRAMES = 8


def etched_frame(frame, street=STREET, grid_on=True, dies=False):
    """One frame of the etched wafer. The look card's other drawings: no grid at all (grid_on False, a sheen alone),
    and each die one colour with grey streets (dies True)."""
    inside = disc(('bottom',))
    cells = {}
    rim = {(x, y) for x, y in inside if any((x + dx, y + dy) not in inside for dx, dy in ((1, 0), (-1, 0), (0, 1),
                                                                                           (0, -1)))}
    for x, y in inside:
        d = x + y
        if dies:
            d = (x // street + y // street) * BAND
        hue = ((d + frame * BAND) // BAND) % len(RAINBOW)
        if (x, y) in rim:
            cells[(x, y)] = 'r' if x + y < 15 else 'R'
        elif grid_on and (x % street == 0 or y % street == 0):
            cells[(x, y)] = ('g' if x + y < 15 else 'G') if dies else STREETS[hue]
        elif x + y in (9, 10):
            cells[(x, y)] = 'w'
        else:
            cells[(x, y)] = RAINBOW[hue]
    cells.update(outline(inside))
    return grid(cells)


def etched(**look):
    """The eight frames, one under the next, for the game to run through (gen_silicon writes its .mcmeta)."""
    rows = []
    for frame in range(FRAMES):
        rows += etched_frame(frame, **look)
    return H.draw(rows, dict(ETCHED, g='#8E94A2', G='#7C8290'))


texture('item/etched_wafer', etched, colours=16, wrap=False)
OPTIONS['etched_wafer'] = {
    'title': 'Etched wafer: a rainbow sheen over its dies, the sheen alone, or each die its own colour',
    'cols': 3,
    'looks': {
        'A': ('the sheen over a grid of dies (as built)', [('etched_wafer', etched)]),
        'B': ('the sheen alone', [('etched_wafer', lambda: etched(grid_on=False))]),
        'C': ('each die its own colour, grey streets', [('etched_wafer', lambda: etched(dies=True))]),
    },
}


def incomplete_etched():
    """Partway through its layers: the oxide cut into dies, not yet all its layers, so no rainbow yet."""
    inside = disc(('bottom',))
    cells = {}
    for x, y in inside:
        s = x + y
        if x % STREET == 0 or y % STREET == 0:
            cells[(x, y)] = 'b' if s < 15 else 'c'
        else:
            cells[(x, y)] = 'c' if s < 15 else 'd'
    cells.update(outline(inside))
    return grid(cells)


texture('item/incomplete_etched_wafer', lambda: H.draw(incomplete_etched(), OXIDE), wrap=False)


# ================================================================================================ dies

# The dies a saw cuts from a wafer (0.119.0, Taran, 2026-12-10: "make components crafted with dies cut from wafers
# instead of using the whole wafer"): a square chip of the wafer seen face on, DIE pixels across from DIE_AT, the saw's
# cut edge showing a pixel thick along its bottom and right, as a tile's would lit from the upper left. A P or N die is
# a piece of its polished wafer, the same mirror bands and bright streak; with no flats to tell them apart it carries
# its type's tint more strongly than the wafer does, P warm and N cool. An etched die is one die of an etched wafer:
# the rainbow running across it as across the wafer, inside the margin of bare silver silicon the street left round it,
# with its bond pads (k), where a chip's gold wires are bonded, set into that margin's inner edge.
DIE_AT, DIE = 3, 10
# the sawn edge: s along the bottom, S down the right, darker
DIE_EDGE = {'s': '#7A808B', 'S': '#6A707A'}
DIE_TINT = {'p': (11, 3, -8), 'n': (-8, 0, 11)}
# the bond pads along each side of an etched die, counted from its corner (the look card's pick: two a side)
DIE_PADS = (3, 6)


def die_shape():
    """The die's face and the cut edge showing below and to the right of it."""
    end = DIE_AT + DIE
    face = {(x, y) for x in range(DIE_AT, end) for y in range(DIE_AT, end)}
    edge = {(x, end) for x in range(DIE_AT + 1, end + 1)} | {(end, y) for y in range(DIE_AT + 1, end)}
    return face, edge


def die_cells(face_letter):
    face, edge = die_shape()
    cells = {(x, y): face_letter(x, y) for x, y in face}
    cells.update({(x, y): 's' if y == DIE_AT + DIE else 'S' for x, y in edge})
    cells.update(outline(face | edge))
    return cells


def die(kind):
    """A P or N die: its wafer's mirror, banded as the wafer is across the same diagonal."""
    return grid(die_cells(lambda x, y: mirror_band(x + y - 2)))


def die_colours(kind):
    return dict(shift(MIRROR, *DIE_TINT[kind]), **DIE_EDGE)


for kind in ('p', 'n'):
    texture(f'item/{kind}_type_die', lambda kind=kind: H.draw(die(kind), die_colours(kind)), wrap=False)


def etched_die_frame(frame, pads=DIE_PADS):
    """One frame of the etched die. The look card's other drawings: the rainbow alone (pads ()), and pads all round
    (pads 'all', every other pixel of the margin's inner edge)."""
    def letter(x, y):
        i, j = x - DIE_AT, y - DIE_AT
        ring = min(i, j, DIE - 1 - i, DIE - 1 - j)
        if ring == 0:
            return 'g' if i + j < DIE else 'G'
        corner = i in (1, DIE - 2) and j in (1, DIE - 2)
        along = j if i in (1, DIE - 2) else i
        if ring == 1 and not corner and (along in pads if pads != 'all' else (i + j) % 2 == 0):
            return 'k'
        if i + j in (3, 4):
            return 'w'
        return RAINBOW[((x + y + frame * BAND) // BAND) % len(RAINBOW)]
    return grid(die_cells(letter))


def etched_die(**look):
    rows = []
    for frame in range(FRAMES):
        rows += etched_die_frame(frame, **look)
    # outlined as the P and N dies are, silicon round its edge where the wafer's is oxide
    return H.draw(rows, dict(ETCHED, g='#C9CED7', G='#A5ABB6', k='#E6E9EE', p=MIRROR['p'], o=MIRROR['o'], **DIE_EDGE))


texture('item/etched_die', etched_die, colours=16, wrap=False)
OPTIONS['etched_die'] = {
    'title': 'Etched die: two bond pads a side, the rainbow alone, or pads all round',
    'cols': 3,
    'looks': {
        'A': ('two bond pads a side (as built)', [('etched_die', etched_die)]),
        'B': ('the rainbow alone, in its silver margin', [('etched_die', lambda: etched_die(pads=()))]),
        'C': ('bond pads all round', [('etched_die', lambda: etched_die(pads='all'))]),
    },
}


# ================================================================================================ boules

# A boule lies as vanilla's tools do, from its tail at the lower left to its crown at the upper right, where the cone
# of its shoulder narrows to the neck and the seed it was drawn from. Each pixel is placed by where it lies along the
# boule (u, from the tail) and across it (v, toward the lower right), the boule as round as BOULE_RADIUS along its
# body; a round body is lit across it in bands from its upper left edge (a) to its lower right (e).
BOULE_TAIL = (2.2, 13.8)
BOULE_LENGTH = 13.9
BOULE_RADIUS = 2.75
ROOT2 = 2 ** 0.5


def boule_radius(u):
    if u < 0 or u > BOULE_LENGTH:
        return -1
    if u < 1.8:  # the tail, a blunt cone where the crystal was pulled clear of the melt
        return BOULE_RADIUS * (0.45 + 0.55 * u / 1.8)
    shoulder = BOULE_LENGTH - 4.6
    if u < shoulder:
        return BOULE_RADIUS
    if u < shoulder + 2.3:  # the shoulder, spread out from the neck as the crystal widened
        return BOULE_RADIUS - (BOULE_RADIUS - 0.95) * (u - shoulder) / 2.3
    return 0.8  # the neck and the seed above it


def boule_cells():
    cells, outside = {}, {}
    for y in range(16):
        for x in range(16):
            rx, ry = x + .5 - BOULE_TAIL[0], y + .5 - BOULE_TAIL[1]
            u, v = (rx - ry) / ROOT2, (rx + ry) / ROOT2
            r = boule_radius(u)
            if r > 0 and abs(v) <= r:
                if u > BOULE_LENGTH - 1.3:
                    cells[(x, y)] = 's' if v < 0 else 'S'  # the steel of the seed chuck
                else:
                    t = v / r
                    # one of the four ridges a <100> crystal grows along its length catches the light at t 0.4
                    cells[(x, y)] = 'a' if t < -0.45 else 'b' if t < -0.05 else 'c' if t < 0.3 else \
                        'b' if t < 0.5 and r == BOULE_RADIUS else 'd' if t < 0.7 else 'e'
            else:
                outside[(x, y)] = v
    body = set(cells)
    for (x, y), v in outside.items():
        if any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            cells[(x, y)] = 'p' if v < 0 else 'o'
    return grid(cells)


BOULE = {'a': '#E2E6ED', 'b': '#C1C6CF', 'c': '#A2A8B3', 'd': '#878D99', 'e': '#727884', 's': '#9A9790', 'S': '#77746E',
         'p': '#55595F', 'o': '#44474E'}
for kind in ('p', 'n'):
    texture(f'item/{kind}_type_boule', lambda kind=kind: H.draw(boule_cells(), wafer_colours(BOULE, kind)), wrap=False)


# ================================================================================================ drawn from shapes

def inside_poly(px, py, pts):
    """Whether the point (px, py) lies inside the polygon pts (even-odd rule)."""
    hit = False
    for (x1, y1), (x2, y2) in zip(pts, pts[1:] + pts[:1]):
        if (y1 > py) != (y2 > py) and px < x1 + (py - y1) * (x2 - x1) / (y2 - y1):
            hit = not hit
    return hit


def fill(cells, pts, letter):
    """Lays letter over every pixel whose middle lies inside the polygon pts (pixel corners are whole numbers)."""
    for y in range(16):
        for x in range(16):
            if inside_poly(x + .5, y + .5, pts):
                cells[(x, y)] = letter


def outlined(cells, lit=lambda x, y: True):
    """cells with their outline: each empty pixel beside one, 'p' where lit(x, y) says it is on the lit side, else
    'o'."""
    body = set(cells)
    out = dict(cells)
    for y in range(16):
        for x in range(16):
            if (x, y) not in body and any((x + dx, y + dy) in body for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out[(x, y)] = 'p' if lit(x, y) else 'o'
    return grid(out)


def upper_left_of(cells):
    """lit() for outlined: the side of the shape up and to the left of its middle."""
    cx = sum(x for x, _ in cells) / len(cells)
    cy = sum(y for _, y in cells) / len(cells)
    return lambda x, y: (x - cx) + (y - cy) < 0


# ------------------------------------------------------------------------------------------------ fluorite

# Fluorite: two purple cubes grown through each other, as fluorite twins, each seen corner on: its top lit (t), its left
# face (l) a step darker and its right face (r) in shade, the edges toward the light catching it (h, and k on the
# shaded face), the cube behind a step darker all round (T L R). A cube's faces are flat, so each is one colour.
FLUORITE_FRONT = rows_of('''
    ....hh....
    ..hhtthh..
    hhttttttth
    lhtttttthr
    lllhtthrrr
    llllhkrrrr
    llllhkrrrr
    llllhkrrrr
    ..llhkrr..
    ....hk....
''')
FLUORITE_BACK = rows_of('''
    ...hh...
    .hhTTTh.
    hTTTTTTh
    LhTTTTTR
    LLLhhRRR
    LLLLRRRR
    LLLLRRRR
    .LLLRRR.
    ...LR...
''')


def fluorite_cells():
    rows = H.lay(['.' * 16] * 16, FLUORITE_BACK, 1, 1)
    rows = H.lay(rows, FLUORITE_FRONT, 5, 5)
    return {(x, y): ch for y, row in enumerate(rows) for x, ch in enumerate(row) if ch != '.'}


FLUORITE = {'h': '#E6D3F8', 'k': '#9C78C6', 't': '#C9A3EC', 'l': '#A27BD0', 'r': '#7A56A6', 'T': '#B18BD8',
            'L': '#8C66BA', 'R': '#694893', 'p': '#4C3468', 'o': '#3B2852'}


def fluorite():
    cells = fluorite_cells()
    return H.draw(outlined(cells, upper_left_of(cells)), FLUORITE)


texture('item/fluorite', fluorite, wrap=False)


# ------------------------------------------------------------------------------------------------ quartz crucible

# The quartz crucible: a deep pot of fused quartz, milky white, seen a little from above: its rim a ring (a lit, b),
# its inside in the shade of its far wall (i) and lit on its near right (j), its side lit down the left (h), shaded to
# the right (d, e), rounding under at the foot.
QUARTZ_CRUCIBLE = rows_of('''
    ................
    ................
    ....pppppppp....
    ..ppaaaaaaaabp..
    .paaiiiiiiiibbo.
    .pabiiiiiiijjbo.
    .pabbiiijjjjbbo.
    .phaabbbbbbbbdo.
    .phhcccccccddeo.
    .phhcccccccddeo.
    .phhcccccccddeo.
    .phhcccccccddeo.
    ..phhcccccddeo..
    ..pphcccccddoo..
    ....ooddddoo....
    ................
''')
QUARTZ = {'a': '#FAFBFC', 'b': '#E3E8EC', 'h': '#F1F4F6', 'c': '#DCE1E6', 'd': '#C3CAD1', 'e': '#ADB5BE',
          'i': '#A4ADB7', 'j': '#C8CFD6', 'p': '#676D75', 'o': '#555A62'}
texture('item/quartz_crucible', lambda: H.draw(QUARTZ_CRUCIBLE, QUARTZ), wrap=False)


# ------------------------------------------------------------------------------------------------ photomask

# The photomask: a square plate of glass (g, its lit edges G and shaded k) with one layer of a chip's pattern on it in
# a film of iron oxide (m), four dies with the clear lines of their wiring through them, as the see-through iron oxide
# masks of the 1970s were. The glint of the glass (w) runs along its upper left.
PHOTOMASK = rows_of('''
    ................
    .pppppppppppppp.
    .pwGGGGGGGGGGGko
    .pGwgggggggggkko
    .pGgmmmmggmmmmko
    .pGgmgmmggmmgmko
    .pGgmmmmggmmmmko
    .pGgmmgmggmgmmko
    .pGgggggggggggko
    .pGgggggggggggko
    .pGgmmmmggmmmmko
    .pGgmgmmggmmgmko
    .pGgmmmmggmmmmko
    .pGkkkkkkkkkkkko
    .pkkkkkkkkkkkkko
    ..oooooooooooooo
''')
PHOTOMASK_COLOURS = {'w': '#F6FBFA', 'G': '#E0EEEE', 'g': '#C7DCDE', 'k': '#A2B9BC', 'm': '#8A5E4C',
                     'p': '#57656A', 'o': '#47545A'}
texture('item/photomask', lambda: H.draw(PHOTOMASK, PHOTOMASK_COLOURS), wrap=False)


# ------------------------------------------------------------------------------------------------ the dopants

def prism(cells, a, b, half, letters):
    """A crystal lying from a to b, half pixels to either side of its axis, its ends cut to points: its lit facet along
    its upper left side (letters[0]), its middle (letters[1]) and its shaded facet (letters[2])."""
    (ax, ay), (bx, by) = a, b
    length = ((bx - ax) ** 2 + (by - ay) ** 2) ** .5
    ux, uy = (bx - ax) / length, (by - ay) / length
    nx, ny = -uy, ux
    if nx + ny > 0:  # the side across it toward the upper left is the lit one
        nx, ny = -nx, -ny
    for y in range(16):
        for x in range(16):
            rx, ry = x + .5 - ax, y + .5 - ay
            u, v = rx * ux + ry * uy, -(rx * nx + ry * ny)
            if not 0 <= u <= length:
                continue
            w = half * min(1.0, u / 1.6 + 0.25, (length - u) / 1.6 + 0.25)
            if abs(v) <= w:
                cells[(x, y)] = letters[0] if v < -half / 3 else letters[1] if v <= half / 3 else letters[2]


# Borax as tincal: stubby prisms of a chalky white crystal grown across each other, each a lit facet, a face and a
# facet in shade, the one behind a step darker.
def borax_cells():
    cells = {}
    prism(cells, (5.5, 14.2), (14.2, 7.4), 1.9, 'ABC')
    prism(cells, (2.2, 12.6), (11.6, 2.4), 2.5, 'abc')
    return cells


BORAX = {'a': '#F8F7F3', 'b': '#E4E2DC', 'c': '#C9C6BE', 'A': '#E6E4DE', 'B': '#D0CDC6', 'C': '#B6B3AB',
         'p': '#6A6861', 'o': '#585650'}


def borax():
    cells = borax_cells()
    return H.draw(outlined(cells, upper_left_of(cells)), BORAX)


texture('item/borax', borax, wrap=False)

# Boric acid: a little heap of white flakes with a pearly lustre, flat scales catching the light (a) on its lit side
BORIC_ACID = rows_of('''
    ................
    ................
    ................
    ................
    ................
    .......pppp.....
    .....ppbaabpp...
    ....pbaabbbcco..
    ...pbbbbcaacdo..
    ..pbaabbbbcccdo.
    ..pbbbbccaaccdo.
    .pbbcaabcccdddeo
    .pbbbbcccccdddeo
    ..ooooooooooooo.
    ................
    ................
''')
BORIC = {'a': '#FCFCFA', 'b': '#E9EAE6', 'c': '#D6D8D3', 'd': '#C2C4BF', 'e': '#B0B2AD', 'p': '#696B66',
         'o': '#5A5C57'}
texture('item/boric_acid', lambda: H.draw(BORIC_ACID, BORIC), wrap=False)

# Boron oxide: a clear glassy lump, broken into flat facets with sharp edges: its top facet lit (b) and bright along
# its upper edges (w), its left facet (c) and its right one in shade (d), a chip off its foot (e), and the light caught
# again inside its shaded facet (w), as glass does.
def boron_oxide_cells():
    cells = {}
    fill(cells, [(3.5, 6), (8, 2.2), (12.6, 4.2), (9.2, 7.8)], 'b')
    fill(cells, [(3.5, 6), (9.2, 7.8), (8.4, 13.2), (2.6, 10.4)], 'c')
    fill(cells, [(9.2, 7.8), (12.6, 4.2), (14, 9.6), (8.4, 13.2)], 'd')
    fill(cells, [(8.4, 13.2), (14, 9.6), (12.8, 12.8)], 'e')
    for x, y in [(4, 5), (5, 5), (6, 4), (7, 3), (8, 3), (9, 3), (10, 3), (4, 6), (12, 7), (12, 8), (11, 9), (11, 10)]:
        if (x, y) in cells:
            cells[(x, y)] = 'w'
    return cells


BORON = {'w': '#F2F7FA', 'b': '#D4E0E8', 'c': '#B4C5D1', 'd': '#94A8B8', 'e': '#8195A6', 'p': '#56636D',
         'o': '#47535C'}


def boron_oxide():
    cells = boron_oxide_cells()
    return H.draw(outlined(cells, upper_left_of(cells)), BORON)


texture('item/boron_oxide', boron_oxide, wrap=False)

# Red phosphorus: a heap of its dark red powder, matte, lit on its upper left and shaded to its lower right
RED_PHOSPHORUS = rows_of('''
    ................
    ................
    ................
    ................
    ................
    .......pppp.....
    .....ppaabbpp...
    ....paabbbbcco..
    ...pabbbbbbccdo.
    ..pabbbbbbcccdo.
    ..pbbbbbbccccddo
    .pabbbbbcccccdeo
    .pbbbbccccddddeo
    ..ooooooooooooo.
    ................
    ................
''')
PHOSPHORUS = {'a': '#B54652', 'b': '#9A3445', 'c': '#842B3B', 'd': '#6E2332', 'e': '#5E1D2B', 'p': '#4A1820',
              'o': '#3D141B'}
texture('item/red_phosphorus', lambda: H.draw(RED_PHOSPHORUS, PHOSPHORUS), wrap=False)

# The phosphate briquette: a pillow of coke and pitch, lying long side on, flecked with the ivory of the bone meal (G,
# g) and the white of the quartz (q) pressed into it
PHOSPHATE_BRIQUETTE = rows_of('''
    ................
    ................
    ................
    ................
    ....pppppppp....
    ..pp776G6655pp..
    .p7766g665g544o.
    .p76G66654q443o.
    .p666g554G4433o.
    .p65544q44g332o.
    .p5544g44333g2o.
    ..o44433322211o.
    ...oo2221111oo..
    .....oooooo.....
    ................
    ................
''')
BRIQUETTE = {'7': '#9C9896', '6': '#7C7876', '5': '#64605E', '4': '#53504E', '3': '#45423F', '2': '#383533',
             '1': '#2D2A28', 'G': '#EFE4C8', 'g': '#C9BC9C', 'q': '#F4F2EE', 'p': '#2A2725', 'o': '#221F1D'}
texture('item/phosphate_briquette', lambda: H.draw(PHOSPHATE_BRIQUETTE, BRIQUETTE), wrap=False)


# ================================================================================================ the Crystal Puller

# The furnace's front (0.116.0): steel's bolted plate (art_metals.STEEL, as its other faces' steel_casing) with a round
# viewport in it, low enough to look down into the crucible: a bezel lit on its upper left (k) and shaded on its lower
# right (e), its inner lip the other way about (j and c), a shadow cast below it onto the plate, and through it the
# glass, clear but for a glint along its upper left (l). The hole is cut away; the furnace's inside shows through it.
PORTHOLE = (8.0, 8.5)
HOLE, BEZEL = 3.05, 4.45
GLINT = ((6, 8), (7, 7), (8, 6))


def puller_front():
    import art_metals as M
    face = M.Face(M.STEEL, details=False)
    rows = face.rows
    cx, cy = PORTHOLE
    for y in range(16):
        for x in range(16):
            dx, dy = x + .5 - cx, y + .5 - cy
            d = (dx * dx + dy * dy) ** .5
            toward = dx + dy  # below 0 up and to the left of the middle, toward the light
            if d < HOLE:
                rows[y][x] = 'l' if (x, y) in GLINT else '.'
            elif d < HOLE + 0.85:
                rows[y][x] = 'j' if toward > 0 else 'c'
            elif d < BEZEL:
                rows[y][x] = 'k' if toward < -1 else 'e' if toward > 1 else 'h'
            elif d < BEZEL + 0.9 and toward > 0.5:
                rows[y][x] = M.STEEL.darken(rows[y][x], 0.72)
    return M.drawn([''.join(r) for r in rows], 'steel')


texture('block/crystal_puller_front', puller_front, wrap=False)

# The furnace's inside, the hot zone: graphite felt (f, e) round a graphite heater, its bars (B lit, b) cut by slots (g)
# from the top and the bottom in turn, as a meander heater's are, between its two rings (n, N lit). Lit, the heater
# glows orange through the viewport and the felt a dull red beside it.
INSIDE = rows_of('''
    ffffeffffffeffff
    fefffffeffffffef
    NNNNNNNNNNNNNNNN
    nBbgBbnBbgBbnBbg
    nBbgBbnBbgBbnBbg
    gBbgBbgBbgBbgBbg
    gBbgBbgBbgBbgBbg
    gBbgBbgBbgBbgBbg
    gBbgBbgBbgBbgBbg
    gBbgBbgBbgBbgBbg
    gBbgBbgBbgBbgBbg
    gBbnBbgBbnBbgBbn
    gBbnBbgBbnBbgBbn
    nnnnnnnnnnnnnnnn
    ffeffffffefffffe
    fffffeffffffffff
''')
INSIDE_COLD = {'f': '#4E4D52', 'e': '#47464B', 'N': '#6E6D73', 'n': '#5A595E', 'B': '#78777D', 'b': '#64636A',
               'g': '#3C3B40'}
INSIDE_LIT = {'f': '#5E4036', 'e': '#55392F', 'N': '#E8914A', 'n': '#C86A34', 'B': '#F7B455', 'b': '#E5873C',
              'g': '#8E3A1C'}
texture('block/crystal_puller_inside', lambda: H.draw(INSIDE, INSIDE_COLD))
texture('block/crystal_puller_inside_lit', lambda: H.draw(INSIDE, INSIDE_LIT))

# The pull chamber's window glass: clear, but for two glints along it (w, v), where the window lies in the face
GLASS = rows_of('''
    ................
    ................
    ................
    ................
    ................
    ................
    .........w......
    ........w.......
    .......w....v...
    ......w....v....
    .....w....v.....
    ..........v.....
    ................
    ................
    ................
    ................
''')
texture('block/crystal_puller_glass', lambda: H.draw(GLASS, {'w': '#F0F6F8', 'v': '#D2E0E4'}), lone=0.5,
        wrap=False)

# The crucible the charge melts in: fused quartz, milky white (q, Q its lit inner lip, k in shadow at the foot of its
# walls and on the floor under its north and west walls), in a cup of graphite (s, S its lit lip, t the shadow at its
# foot). The cup's walls show rows 9-13; its floor rows 5-10. Hot, the graphite glows orange and the quartz a pale gold.
SUSCEPTOR = rows_of('''
    SSSSSSSSSSSSSSSS
    ssssssssssssssss
    ssssssssssssssss
    tttttttttttttttt
    ssssssssssssssss
    ssssssssssssssss
    SSSSSSSSSSSSSSSS
    ssssssssssssssss
    ssssssssssssssss
    SSSSSSSSSSSSSSSS
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    tttttttttttttttt
    SSSSSSSSSSSSSSSS
    ssssssssssssssss
''')
SUSCEPTOR_COLD = {'S': '#6A6A70', 's': '#58585E', 't': '#47474C'}
SUSCEPTOR_HOT = {'S': '#FFC266', 's': '#F2A24A', 't': '#D27A32'}
QUARTZ_WALL = rows_of('''
    qqqqqqqqqqqqqqqq
    qqqqqqqqqqqqqqqq
    qqqqqqqqqqqqqqqq
    qqqqqqqqqqqqqqqq
    qqqqqqqqqqqqqqqq
    qqqqqkkkkkkqqqqq
    qqqqqkkkkkkqqqqq
    qqqqqkqqqqqqqqqq
    qqqqqkqqqqqqqqqq
    QQQQQQQQQQQQQQQQ
    qqqqqqqqqqqqqqqq
    qqqqqqqqqqqqqqqq
    kkkkkkkkkkkkkkkk
    kkkkkkkkkkkkkkkk
    kkkkkkkkkkkkkkkk
    kkkkkkkkkkkkkkkk
''')
QUARTZ_COLD = {'Q': '#F4F6F8', 'q': '#DFE3E8', 'k': '#C9CED5'}
QUARTZ_HOT = {'Q': '#FFF2CC', 'q': '#FCE0A6', 'k': '#F2C988'}
texture('block/crystal_puller_susceptor', lambda: H.draw(SUSCEPTOR, SUSCEPTOR_COLD))
texture('block/crystal_puller_susceptor_hot', lambda: H.draw(SUSCEPTOR, SUSCEPTOR_HOT))
texture('block/crystal_puller_quartz', lambda: H.draw(QUARTZ_WALL, QUARTZ_COLD))
texture('block/crystal_puller_quartz_hot', lambda: H.draw(QUARTZ_WALL, QUARTZ_HOT))

# The melt: molten silicon, a liquid metal, bright as a mirror of the glowing hot zone round it: silver (m), lighter
# where it rises against the crucible's walls (R), and the glowing walls thrown back off it near them (h, r). Its
# pool shows the middle six pixels; nothing in it is ringed round its middle, which read as an eye.
MELT = rows_of('''
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmRRRRRRRRmmmm
    mmmmRhhhhhhrmmmm
    mmmmRhmmmmrrmmmm
    mmmmRhmmmmmrmmmm
    mmmmRhmmmmmrmmmm
    mmmmRhmmmmmrmmmm
    mmmmRrmmmmrrmmmm
    mmmmRrrrrrrrmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
''')
texture('block/crystal_puller_melt', lambda: H.draw(MELT, {'m': '#E2DED6', 'R': '#F6F2EC', 'h': '#F4CE96',
                                                           'r': '#E6B47C'}))

# The boule, as drawn growing in the puller: a grey crystal mirror-bright along its length, its faces banded upright
# (a ridge catching the light, a, its body b and its shade c) so it can be drawn out to any length without its
# picture stretching; the renderer tints it warm or cool by its type
BOULE_FACE = rows_of('\n'.join(['cbbaabcc' * 2] * 16))
texture('block/crystal_puller_boule', lambda: H.draw(BOULE_FACE, {'a': '#E4E8EE', 'b': '#C3C8D1', 'c': '#A6ACB7'}))
