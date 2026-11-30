"""
The blast furnace, its hot blast stoves and the Bessemer converter (0.53.0, Taran's "Yes please" of 2026-11-30 to a
blast furnace multiblock for making steel). gen_assets.py calls run() after gen_arc_furnace, passing itself; this file
owns their textures, models, blockstates, loot, recipes and Ponder schematics, and adds to the lang and tag files
written before it. Pig iron's molten metal, rough metal and crucible melting are gen_assets.py's (MOLTEN, ROUGH_METAL,
METAL_FORMS), and top gas and hot blast are in its CHEMICALS, as for every metal and chemical.

The furnace's sections are three blocks across, drawn here facing north (the taphole to the north) in pixels from a
section's lowest north-west corner, to the same numbers as BlastFurnaceSection.java:
- the hearth, two tall: a red brick plinth; the steel jacket, eight-sided, riveted plates under a band; the fire brick
  arch of the taphole on its front with the iron runner out from it; the slag notch's arch and trough on its west;
- the bosh: a riveted steel shell, the bustle pipe round it and eight tuyeres under the pipe, whose peepholes glow while
  it burns;
- a stack ring: three courses of fire brick under a riveted steel band, narrower than the bosh;
- the top: the throat, a deck of plates over it, the charging hopper, four uptakes rising from its corners to their
  bleeders, and a railing of Create's girders between them.
The stove is two across and seven tall, drawn facing north with its burner to the north: a red brick plinth, a riveted
steel shell and a stepped dome with the flue. The converter is one block: a cradle of Create's industrial iron, drawn
as the block, and its vessel, a steel pear lined with fire brick, its mouth to the south, which tips
(BessemerConverterRenderer draws it).

A section's layers are drawn by its middle blocks (a model reaches a block either side of its own): the hearth's lower
layer by its foot's middle, its upper by the core; its runner and notch reach further out, so its front and west middles
draw those. A stove's layer is drawn by its north-west block.

Textures are painted as Create paints its own (gen_rocket_looks): a few shades each, picked by hand. Pale fire brick
for the stack, the darker blue-grey steel of the arc furnace's vessel for the jacket, bands and shells, red brick for
the plinths, sand in the runner, and Create's own industrial iron, girders and the arc furnace's deck plates.
"""
import math

import gen_arc_furnace as A
import gen_rocket_looks as R

G = None  # gen_assets, set by run()

STEEL = R.STEEL
GLOW = R.GLOW
# fire brick: pale buff, darkest first
FIRE_BRICK = [(146, 116, 88), (163, 131, 100), (178, 146, 112), (192, 160, 124), (205, 174, 137), (216, 188, 151),
              (226, 201, 166)]
# the plinths' red brick, darkest first
RED_BRICK = [(104, 58, 45), (121, 68, 52), (137, 79, 59), (152, 90, 66), (166, 101, 74), (180, 114, 85)]
# the runner's and trough's sand lining
SAND = [(150, 128, 94), (166, 144, 108), (181, 159, 121), (196, 175, 136)]
# the clay that plugs the taphole, and what is charged in the stack, seen from above when no top is on it
CLAY = [(98, 80, 66), (114, 94, 78), (130, 108, 90)]
BURDEN = [(86, 76, 68), (98, 86, 76), (110, 96, 84)]
# pig iron: a darker, warmer grey than steel, as a cast pig is (nine shades for Create's ingot drawing)
PIG_IRON_SHADES = [(35, 33, 32), (46, 43, 41), (61, 57, 54), (79, 74, 70), (99, 93, 88), (120, 113, 107),
                   (143, 135, 128), (169, 160, 152), (196, 186, 176)]

FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
INDUSTRIAL_IRON = 'create:block/industrial_iron_block'

# the parts that draw a section (BlastFurnaceSection: x + 3z + 9y) and the corner of each one's block, in pixels
FOOT, CORE, FRONT, WEST = 4, 13, 10, 12
FRAMES = {FOOT: (16, 0, 16), CORE: (16, 16, 16), FRONT: (16, 16, 0), WEST: (0, 16, 16)}

# widths across the flats of the sections' eight-sided bodies (BlastFurnaceSection's insets: 48 less twice each)
JACKET, BOSH, RING, THROAT = 40, 44, 38, 32
# the taphole's arch and opening, the runner and its lip; the slag notch's arch, opening and trough (BlastFurnaceSection)
ARCH = ((17, 8, 1), (31, 28, 4))
TAPHOLE = (21, 27, 19, 25)
RUNNER = ((20, 16, -7), (28, 18, 4))
NOTCH_ARCH = ((1, 8, 17), (4, 26, 31))
NOTCH_OPENING = (21, 27, 19, 23)
TROUGH = ((-6, 17, 22), (4, 19, 26))
# the bustle pipe round the bosh, the tuyeres under it and how far out of the bosh's flats they stand (the side ones
# stop short of the section's edge, so their peepholes stand proud of them where a model can reach)
BUSTLE = (6, 13)
TUYERE_WIDE, TUYERE_OUT, TUYERE_DIAGONAL_OUT = 2, 1.8, 4
# the top's uptakes (their corners), how high they and their bleeders rise, and the girders between them
UPTAKES = ((4, 4), (38, 4), (4, 38), (38, 38))
UPTAKE_TOP, BLEEDER_TOP = 24, 30

# the stove (HotBlastStove): widths of its shell and dome steps, and its burner on the plinth's front
STOVE_SHELL = 28
STOVE_DOME = ((100, 104, 24), (104, 108, 18), (108, 111, 12))
STOVE_TOP = 112
BURNER = ((11, 2, -3), (21, 10, 0))
PEEPHOLE = ((15, 5), (17, 7))

# the converter's vessel, modelled mouth to the south: its body, shoulder and nose, and the nose's offset to the mouth
VESSEL_BODY, VESSEL_SHOULDER, VESSEL_NOSE = (12, 2, 11), (10, 11, 13), (6, 13, 15.5)
NOSE_OUT = 2.5


def run(gen):
    global G
    G = gen
    R.G = gen
    A.G = gen
    textures()
    models()
    blockstates()
    data()
    tags()
    ponder()
    lang()


def tex(name):
    return f'mcremix:block/blast_furnace/{name}'


def save(img, name):
    G.save_png(img, G.asset('textures', 'block', 'blast_furnace', name + '.png'))


shade = A.shade
painted = A.painted


# ------------------------------------------------------------------------------------------------ painting

def brick_at(x, y, pal, base, dark=0, course=4, length=8, seed=0):
    """
    A pixel of bricks in running bond, courses `course` tall and bricks `length` long. Each brick is lit along its top
    row and has its mortar along its foot and right end two shades down from it, darker by a share of its own
    lightness rather than a dark colour; one brick in five is a shade off its neighbours.
    """
    row = y // course
    sx = x + (length // 2 if row % 2 else 0)
    brick, px, py = sx // length, sx % length, y % course
    if py == course - 1 or px == length - 1:
        return shade(pal, base - 2 + dark)
    v = base + dark + (1 if py == 0 else 0)
    k = (brick * 7 + row * 13 + seed) % 5
    if k == 0:
        v -= 1
    return shade(pal, v)


def stave_dark(x):
    """How much darker a column of a flat is than its middle, as Create shades its fluid tank's faces: none across its
    middle, down to two at its edges."""
    return (R.stave(x) - 5) // 2


def band_at(x, y, rows, dark):
    """A riveted steel band `rows` deep, row 0 its top: lit along its top, shadowed along its foot, a rivet every five
    pixels."""
    if y == 0:
        return shade(STEEL, 6 + dark)
    if y == rows - 1:
        return shade(STEEL, 2 + dark)
    if y == 1 and (x - 1) % 5 == 0:
        return shade(STEEL, 7)
    if y == 2 and (x - 2) % 5 == 0 and rows > 3:
        return shade(STEEL, 2)
    return shade(STEEL, 4 + dark)


def fire_brick():
    return painted(16, 16, lambda x, y: brick_at(x, y, FIRE_BRICK, 4))


def red_brick():
    return painted(16, 16, lambda x, y: brick_at(x, y, RED_BRICK, 3, seed=3))


def stack_side():
    """A stack ring's flats, in the rows they share (row 0 the ring's top): a riveted steel band four rows deep over
    three courses of fire brick, each flat a little darker at its edges so the ring reads round."""
    def at(x, y):
        y %= 16
        dark = stave_dark(x)
        if y < 4:
            return band_at(x, y, 4, dark)
        return brick_at(x, y - 4, FIRE_BRICK, 4, dark // 2, seed=x // 16)
    return painted(32, 32, at)


def bosh_side():
    """The bosh's flats: riveted steel cooling plates, two rows of them, each lit along its top with rivets under it."""
    def at(x, y):
        y %= 16
        dark = stave_dark(x)
        py = y % 8
        if py == 0:
            return shade(STEEL, 6 + dark)
        if py == 7:
            return shade(STEEL, 2 + dark)
        if py == 1 and (x - 1) % 5 == 0:
            return shade(STEEL, 7)
        if py == 2 and (x - 2) % 5 == 0:
            return shade(STEEL, 2)
        return shade(STEEL, 4 + dark)
    return painted(32, 32, at)


def hearth_side():
    """The hearth's jacket, in the rows its flats share (row 0 at its top, 24 rows down to the plinth): a band three
    rows deep, then riveted plates in two rows."""
    def at(x, y):
        dark = stave_dark(x)
        if y < 3:
            return band_at(x, y, 3, dark)
        py = (y - 3) % 11
        if py == 0:
            return shade(STEEL, 5 + dark)
        if py == 10:
            return shade(STEEL, 2 + dark)
        if py == 1 and (x - 3) % 5 == 0:
            return shade(STEEL, 7)
        if py == 2 and (x - 4) % 5 == 0:
            return shade(STEEL, 2)
        return shade(STEEL, 3 + dark)
    return painted(32, 32, at)


def stove_shell():
    """A stove's shell, a block of it to each 16 rows: steel plates riveted at their joints, a groove under each and a
    row of rivets over it, a little darker at each flat's edges."""
    def at(x, y):
        y %= 16
        dark = stave_dark(x)
        if y == 15:
            return shade(STEEL, 2 + dark)
        if y == 0:
            return shade(STEEL, 6 + dark)
        if y == 1 and (x - 1) % 4 == 0:
            return shade(STEEL, 7)
        if y == 2 and (x - 2) % 4 == 0:
            return shade(STEEL, 2)
        return shade(STEEL, 4 + dark + (1 if (x + 3) % 11 == 0 else 0))
    return painted(32, 32, at)


def steel():
    return A.steel(STEEL, 4)


def sand():
    """Sand rammed into the runner: a flat buff, a few grains lit or shadowed."""
    def at(x, y):
        k = (x * 7 + y * 11) % 17
        return shade(SAND, 3 if k == 0 else 0 if k == 5 else 2 if (x + y) % 2 else 1)
    return painted(16, 16, at)


def glow():
    """Fire seen through a peephole or the taphole's plug: white hot at its heart, orange at its edges."""
    def at(x, y):
        d = max(abs(x + 0.5 - 8), abs(y + 0.5 - 8)) / 8
        return GLOW[max(1, min(5, round(5 - d * 4)))]
    return painted(16, 16, at)


def arch(width, height, opening, plug_glow):
    """
    The front of a fire brick arch `width` across and `height` tall, from the texture's top left: an opening (x0, x1,
    y0, y1 in pixels from the arch's left and foot) with a rounded top, ringed by a course of lighter voussoirs, and in
    it the clay plug, glowing at its heart while the furnace burns. The arch is the same either way round.
    """
    x0, x1, y0, y1 = opening

    def at(x, y):
        if x >= width or y >= height:
            return None
        fy = height - 0.5 - y
        fx = x + 0.5
        cx = (x0 + x1) / 2
        inside = x0 <= fx < x1 and y0 <= fy < y1 and not (fy >= y1 - 1 and (fx < x0 + 1 or fx >= x1 - 1))
        if inside:
            if plug_glow:
                d = max(abs(fx - cx) / ((x1 - x0) / 2), abs(fy - (y0 + y1) / 2) / ((y1 - y0) / 2))
                return GLOW[max(0, min(3, round(3 - d * 3)))]
            return shade(CLAY, 1 if fy > y0 + 1 else 0)
        ring = x0 - 2 <= fx < x1 + 2 and y0 <= fy < y1 + 2 and not (fy >= y1 + 1 and (fx < x0 - 1 or fx >= x1 + 1))
        if ring:
            edge = fy >= y1 + 1 or fx < x0 - 1 or fx >= x1 + 1
            return shade(FIRE_BRICK, 4 if edge else 5)
        return brick_at(x, y, FIRE_BRICK, 4, seed=7)
    return painted(32, 32, at)


def cap(w, colour_at=None, size=None):
    """The top or foot of an eight-sided body w across its flats, cut to an octagon: steel, lit at its outer edge where it
    shows round what stands on it."""
    img = R.sheet(size or R.size_for(w))
    R.octagon_mask(img, w, colour_at or (lambda x, y, depth, lit: shade(STEEL, (6 if lit > 0 else 3) if depth < 1
                                                                        else 4)))
    return img


def ring_top():
    """A stack ring's top with nothing on it: its band's steel round its edge, the fire brick inside it, and what is
    charged in it in the middle."""
    def at(x, y, depth, lit):
        if depth < 1:
            return shade(STEEL, 6 if lit > 0 else 3)
        if depth < 2:
            return shade(STEEL, 4)
        if depth < 5:
            return shade(FIRE_BRICK, 2 if depth < 3 else 3)
        return shade(BURDEN, 1 + (1 if (x * 5 + y * 3) % 7 == 0 else 0))
    return cap(RING, at)


def hopper_top():
    """The charging hopper's mouth, seen from above: a lit steel rim round the charging bell's cone down inside it."""
    def at(x, y):
        r = max(abs(x + 0.5 - 8), abs(y + 0.5 - 8))
        if r > 7:
            return shade(STEEL, 6 if x < 8 or y < 8 else 3)
        if r > 6:
            return shade(STEEL, 2)
        if r < 2:
            return shade(STEEL, 5)
        return shade(STEEL, 3 if r < 4 else 2)
    return painted(16, 16, at)


def bleeder_top():
    """A bleeder's mouth: a steel rim round its dark throat."""
    def at(x, y):
        r = max(abs(x + 0.5 - 8), abs(y + 0.5 - 8))
        return shade(STEEL, 1 if r < 1.5 else 5 if r > 2.5 else 3)
    return painted(16, 16, at)


def converter_shell():
    """The converter's vessel, its rows from the top of the block: two riveted bands round plain steel."""
    def at(x, y):
        if y in (6, 11):
            return shade(STEEL, 6)
        if y in (7, 12):
            return shade(STEEL, 3)
        if y == 8 and x % 3 == 1:
            return shade(STEEL, 7)
        return shade(STEEL, 4 + (1 if x in (5, 10) else 0))
    return painted(16, 16, at)


def mouth_ring():
    """The converter's mouth from above: a ring of fire brick a pixel wide round its opening, which is left clear."""
    img = R.sheet(16)
    R.octagon_mask(img, VESSEL_NOSE[0], lambda x, y, depth, lit: shade(FIRE_BRICK, 5 if lit > 0 else 3)
                   if depth < 1 else None)
    for y in range(16):
        for x in range(16):
            sx, sy = abs(x + 0.5 - 8), abs(y + 0.5 - 8)
            a = VESSEL_NOSE[0] / 2
            if min(a - sx, a - sy, (a * math.sqrt(2) - sx - sy) / math.sqrt(2)) >= 1:
                img.putpixel((x, y), R.CLEAR)
    return img


def lining():
    """The fire brick lining inside the converter's nose: a darker buff, scorched."""
    return painted(16, 16, lambda x, y: brick_at(x, y, FIRE_BRICK, 2, course=3, length=5, seed=2))


def mouth_floor():
    """The floor inside the converter's mouth, the lining's brick cut to the nose's octagon."""
    return cap(VESSEL_NOSE[0], lambda x, y, depth, lit: brick_at(x, y, FIRE_BRICK, 1, course=3, length=5, seed=5))


def intake():
    """The wind box's intake on the cradle's side: a steel flange round a grille, where a fan or a pipe meets it."""
    def at(x, y):
        r = max(abs(x + 0.5 - 8), abs(y + 0.5 - 8))
        if r > 6:
            return None
        if r > 5:
            return shade(STEEL, 6 if x < 8 or y < 8 else 3)
        return shade(STEEL, 2 if (x + y) % 3 == 0 else 4)
    return painted(16, 16, at)


def textures():
    save(fire_brick(), 'fire_brick')
    save(red_brick(), 'red_brick')
    save(stack_side(), 'stack_side')
    save(bosh_side(), 'bosh_side')
    save(hearth_side(), 'hearth_side')
    save(stove_shell(), 'stove_shell')
    save(steel(), 'steel')
    save(sand(), 'sand')
    save(glow(), 'glow')
    w, h = ARCH[1][0] - ARCH[0][0], ARCH[1][1] - ARCH[0][1]
    opening = (TAPHOLE[0] - ARCH[0][0], TAPHOLE[1] - ARCH[0][0], TAPHOLE[2] - ARCH[0][1], TAPHOLE[3] - ARCH[0][1])
    save(arch(w, h, opening, False), 'taphole')
    save(arch(w, h, opening, True), 'taphole_lit')
    nw, nh = NOTCH_ARCH[1][2] - NOTCH_ARCH[0][2], NOTCH_ARCH[1][1] - NOTCH_ARCH[0][1]
    save(arch(nw, nh, (NOTCH_OPENING[0] - NOTCH_ARCH[0][2], NOTCH_OPENING[1] - NOTCH_ARCH[0][2],
                       NOTCH_OPENING[2] - NOTCH_ARCH[0][1], NOTCH_OPENING[3] - NOTCH_ARCH[0][1]), False), 'notch')
    for w in (JACKET, BOSH, THROAT, STOVE_SHELL) + tuple(d[2] for d in STOVE_DOME) + (VESSEL_BODY[0],
                                                                                    VESSEL_SHOULDER[0]):
        save(cap(w), f'cap_{w}')
    save(ring_top(), 'ring_top')
    save(hopper_top(), 'hopper_top')
    save(bleeder_top(), 'bleeder_top')
    save(converter_shell(), 'converter_shell')
    save(mouth_ring(), 'mouth')
    save(lining(), 'lining')
    save(mouth_floor(), 'mouth_floor')
    save(intake(), 'intake')
    G.save_png(G.create_item_texture('ingot', PIG_IRON_SHADES), G.asset('textures', 'item', 'pig_iron.png'))


# ------------------------------------------------------------------------------------------------ geometry

face = R.face
element = R.element
tiled = A.tiled
shifted = A.shifted


def octagon(w, y0, y1, texture, centre, row_top=None, top=None, bottom=None, size=32, light=False, inward=False):
    """
    An eight-sided body w across its flats from y0 to y1 round `centre` (x, z), each flat mapped from `texture`'s rows,
    row 0 at the height row_top (y1 unless told), the design centred across it; top and bottom are faces for its ends.
    """
    rt = y1 if row_top is None else row_top

    def flat(i, s):
        return face(texture, R.facet_uv(s, y0, y1, rt, size))
    body = R.octagon(w, y0, y1, flat, top, bottom, light, inward)
    return shifted(body, centre[0] - R.C, 0, centre[1] - R.C)


def framed(elements, frame):
    """Elements in a section's pixels into the frame of the block that draws them, checked to lie where a model can
    reach."""
    out = shifted(elements, *(-v for v in frame))
    for e in out:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, (frame, e)
    return out


def box(frm, to, texture, faces='nsewud', size=16, light=False):
    return tiled(frm, to, texture, faces, size, light)


MIDDLE = (24, 24)


def hearth_lower():
    """The hearth's foot: the plinth and the jacket's first half block."""
    out = box((0, 0, 0), (48, 8, 48), '#red_brick')
    out += octagon(JACKET, 8, 16, '#jacket', MIDDLE, row_top=32)
    return out


def hearth_upper(lit):
    """The hearth's upper layer: the rest of the jacket under its band, the taphole's arch on its front and the slag
    notch's arch on its west, each a fire brick arch with its clay plug, the taphole's glowing while it burns."""
    out = octagon(JACKET, 16, 32, '#jacket', MIDDLE, row_top=32, top=R.cap_face('#cap_jacket', JACKET))
    # each arch is a box of fire brick, tiled as the rest, with its face drawn on a face of no thickness in front
    (ax0, ay0, az0), (ax1, ay1, az1) = ARCH
    out += box((ax0, ay0, az0), (ax1, ay1, az1), '#fire_brick', 'ewu')
    out.append(element((ax0, ay0, az0), (ax1, ay1, az0), {
        'north': face('#taphole_lit' if lit else '#taphole', [0, 0, (ax1 - ax0) / 2, (ay1 - ay0) / 2])}))
    (nx0, ny0, nz0), (nx1, ny1, nz1) = NOTCH_ARCH
    out += box((nx0, ny0, nz0), (nx1, ny1, nz1), '#fire_brick', 'nsu')
    out.append(element((nx0, ny0, nz0), (nx0, ny1, nz1), {
        'west': face('#notch', [0, 0, (nz1 - nz0) / 2, (ny1 - ny0) / 2])}))
    if lit:
        # the taphole's plug glows in the dark: its opening again over the arch, lit, its top corners left out as the
        # opening's are rounded
        x0, x1, y0, y1 = TAPHOLE
        z = az0 - 0.02
        out.append(element((x0, y0, z), (x1, y1 - 1, z), {'north': face('#glow', [4, 5, 12, 12])}, light=True))
        out.append(element((x0 + 1, y1 - 1, z), (x1 - 1, y1, z), {'north': face('#glow', [5, 4, 11, 5])}, light=True))
    return out


def runner():
    """The iron runner out of the taphole: a steel trough lined with sand, cantilevered out over the block in front,
    the stream leaving its end (BlastFurnaceSection.LIP)."""
    (x0, y0, z0), (x1, y1, z1) = RUNNER
    out = box((x0, y0, z0), (x1, y1, z1), {'n': '#steel', 'e': '#steel', 'w': '#steel', 'd': '#steel', 'u': '#sand'},
              'newud')
    for a, b in ((x0, x0 + 1.5), (x1 - 1.5, x1)):
        out += box((a, y1, z0), (b, y1 + 2, z1), '#steel', 'newu')
    return out


def notch_trough():
    """The slag notch's trough, out from the notch over the block beside the hearth's west, where slag falls from its
    end (BlastFurnaceSection.NOTCH)."""
    (x0, y0, z0), (x1, y1, z1) = TROUGH
    out = box((x0, y0, z0), (x1, y1, z1), {'n': '#steel', 's': '#steel', 'w': '#steel', 'd': '#steel', 'u': '#sand'},
              'nswud')
    for a, b in ((z0, z0 + 1.5), (z1 - 1.5, z1)):
        out += box((x0, y1, a), (x1, y1 + 1.5, b), '#steel', 'nswu')
    return out


def tuyere_boxes(lit):
    """
    The eight tuyeres under the bustle pipe, each a short steel stock down from the pipe into a flat of the bosh, a
    peephole on its face that glows while the furnace burns: four on the flats facing the sides, out to the pipe over
    them, and four on the flats between, turned 45 degrees and reaching further, to the pipe's corners
    (BlastFurnaceSection.TUYERES are their peepholes).
    """
    out = []
    half, a = TUYERE_WIDE / 2, BOSH / 2
    c = 24
    texture = '#glow' if lit else '#cap_bosh'
    sides = {s: face('#steel', [4, 4, 6, 9]) for s in ('north', 'south', 'east', 'west', 'down')}
    lo, hi, eps = 2, 4, 0.02

    def peephole(frm, to, out_face, angle=0, origin=(c, c)):
        """The peephole on a stock's outer face, low on it, a hair proud so it never fights the face."""
        x0, x1, z0, z1 = frm[0], to[0], frm[2], to[2]
        g = {'north': ((x0 + 0.5, lo, z0 - eps), (x1 - 0.5, hi, z0 - eps)),
             'south': ((x0 + 0.5, lo, z1 + eps), (x1 - 0.5, hi, z1 + eps)),
             'west': ((x0 - eps, lo, z0 + 0.5), (x0 - eps, hi, z1 - 0.5)),
             'east': ((x1 + eps, lo, z0 + 0.5), (x1 + eps, hi, z1 - 0.5))}[out_face]
        out.append(element(g[0], g[1], {out_face: face(texture, [6, 6, 10, 10])}, angle, light=lit, origin=origin))

    for side, (frm, to) in {
            'north': ((c - half, 1, c - a - TUYERE_OUT), (c + half, BUSTLE[0], c - a)),
            'south': ((c - half, 1, c + a), (c + half, BUSTLE[0], c + a + TUYERE_OUT)),
            'west': ((c - a - TUYERE_OUT, 1, c - half), (c - a, BUSTLE[0], c + half)),
            'east': ((c + a, 1, c - half), (c + a + TUYERE_OUT, BUSTLE[0], c + half))}.items():
        out.append(element(frm, to, sides))
        peephole(frm, to, side)
    # the turned ones: a stock running north to south, turned about its own middle to lie along the diagonal, its
    # north end out to the north-west or north-east, its south end to the south-east or south-west
    mid = a + TUYERE_DIAGONAL_OUT / 2
    for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        cx, cz = c + sx * mid / math.sqrt(2), c + sz * mid / math.sqrt(2)
        angle = 45 if sx == sz else -45
        frm, to = (cx - half, 1, cz - TUYERE_DIAGONAL_OUT / 2), (cx + half, BUSTLE[0], cz + TUYERE_DIAGONAL_OUT / 2)
        out.append(element(frm, to, sides, angle, origin=(cx, cz)))
        peephole(frm, to, 'north' if sz < 0 else 'south', angle, (cx, cz))
    return out


def bosh(lit):
    """The bosh: its riveted shell, the bustle pipe round it and the tuyeres under the pipe."""
    out = octagon(BOSH, 0, 16, '#bosh_side', MIDDLE, top=R.cap_face('#cap_bosh', BOSH))
    y0, y1 = BUSTLE
    out += box((0, y0, 0), (48, y1, 6), '#steel', 'nsewud')
    out += box((0, y0, 42), (48, y1, 48), '#steel', 'nsewud')
    out += box((0, y0, 6), (6, y1, 42), '#steel', 'ewud')
    out += box((42, y0, 6), (48, y1, 42), '#steel', 'ewud')
    out += tuyere_boxes(lit)
    return out


def stack():
    """A stack ring: fire brick under a riveted band, its top showing round what stands on it."""
    return octagon(RING, 0, 16, '#stack_side', MIDDLE, top=R.cap_face('#ring_top', RING))


def top():
    """
    The top: the throat under a deck of plates, the charging hopper over the throat, four uptakes from the deck's corners
    up to their bleeders, where top gas nothing draws off burns, and a railing of Create's girders between them.
    """
    out = octagon(THROAT, 0, 8, '#steel_flat', MIDDLE, row_top=16, size=16)
    out.append(element((0, 8, 0), (48, 10, 48), {
        'up': face('#deck', [0, 0, 16, 16]), 'down': face('#deck', [0, 0, 16, 16]),
        'north': face('#deck_side', [0, 0, 16, 2]), 'south': face('#deck_side', [0, 0, 16, 2]),
        'east': face('#deck_side', [0, 0, 16, 2]), 'west': face('#deck_side', [0, 0, 16, 2])}))
    out += box((16, 10, 16), (32, 16, 32), {'n': '#steel', 's': '#steel', 'e': '#steel', 'w': '#steel',
                                            'u': '#hopper_top'}, 'nsewu')
    for x, z in UPTAKES:
        out += box((x, 10, z), (x + 6, UPTAKE_TOP, z + 6), '#steel', 'nsewu')
        out += box((x + 0.5, UPTAKE_TOP, z + 0.5), (x + 5.5, UPTAKE_TOP + 3, z + 5.5), '#steel', 'nsewud')
        out.append(element((x + 1.5, UPTAKE_TOP + 3, z + 1.5), (x + 4.5, BLEEDER_TOP, z + 4.5), {
            'north': face('#steel', [6, 2, 9, 5]), 'south': face('#steel', [6, 2, 9, 5]),
            'east': face('#steel', [6, 2, 9, 5]), 'west': face('#steel', [6, 2, 9, 5]),
            'up': face('#bleeder_top', [6.5, 6.5, 9.5, 9.5])}))
    # the girders between the uptakes, sitting on the deck
    out += A.girder_x(0, 10, 10, 38)
    out += A.girder_x(40, 10, 10, 38)
    out += A.girder_z(0, 10, 10, 38)
    out += A.girder_z(40, 10, 10, 38)
    return out


SECTION_TEXTURES = {
    'particle': tex('fire_brick'), 'fire_brick': tex('fire_brick'), 'red_brick': tex('red_brick'),
    'jacket': tex('hearth_side'), 'cap_jacket': tex(f'cap_{JACKET}'), 'taphole': tex('taphole'),
    'taphole_lit': tex('taphole_lit'), 'notch': tex('notch'), 'steel': tex('steel'), 'steel_flat': tex('steel'),
    'sand': tex('sand'), 'glow': tex('glow'), 'bosh_side': tex('bosh_side'), 'cap_bosh': tex(f'cap_{BOSH}'),
    'stack_side': tex('stack_side'), 'ring_top': tex('ring_top'), 'deck': 'mcremix:block/arc_furnace/deck',
    'deck_side': 'mcremix:block/arc_furnace/deck_side', 'hopper_top': tex('hopper_top'),
    'bleeder_top': tex('bleeder_top'), 'pole_side': 'create:block/girder_pole_side', 'girder': 'create:block/girder',
}


# the stove, in its own pixels: 32 across

STOVE_MIDDLE = (16, 16)


def stove_base(lit):
    """The stove's foot: its plinth, its burner on the front with a peephole that glows while it burns, flanges either
    side where the gas and air mains would meet it, and the shell's first half block."""
    out = box((0, 0, 0), (32, 6, 32), '#red_brick')
    out += octagon(STOVE_SHELL, 6, 16, '#shell', STOVE_MIDDLE, row_top=16)
    (bx0, by0, bz0), (bx1, by1, bz1) = BURNER
    out += box((bx0, by0, bz0), (bx1, by1, bz1), '#steel', 'newud')
    out += box((14, by1, -2), (18, by1 + 3, 2.5), '#steel', 'newu')
    (px0, py0), (px1, py1) = PEEPHOLE
    out.append(element((px0, py0, bz0 - 0.02), (px1, py1, bz0 - 0.02),
                       {'north': face('#glow' if lit else '#cap_shell', [6, 6, 10, 10])}, light=lit))
    out += box((30, 7, 12), (32, 13, 20), '#steel', 'nsewu')
    out += box((0, 7, 12), (2, 13, 20), '#steel', 'nsewu')
    return out


def stove_shell_layer():
    """A block of the shell."""
    return octagon(STOVE_SHELL, 0, 16, '#shell', STOVE_MIDDLE)


def stove_dome():
    """The top block: the shell's last four pixels, the dome stepping in over it and the flue on top."""
    y = 6 * 16
    out = octagon(STOVE_SHELL, 0, STOVE_DOME[0][0] - y, '#shell', STOVE_MIDDLE, row_top=16,
                  top=R.cap_face('#cap_shell', STOVE_SHELL))
    for y0, y1, w in STOVE_DOME:
        out += octagon(w, y0 - y, y1 - y, '#steel_flat', STOVE_MIDDLE, row_top=16, size=16,
                       top=R.cap_face(f'#cap_{w}', w))
    out += box((14, STOVE_DOME[-1][1] - y, 14), (18, STOVE_TOP + 2 - y, 18),
               {'n': '#steel', 's': '#steel', 'e': '#steel', 'w': '#steel', 'u': '#bleeder_top'}, 'nsewu')
    return out


STOVE_TEXTURES = {
    'particle': tex('stove_shell'), 'red_brick': tex('red_brick'), 'shell': tex('stove_shell'),
    'cap_shell': tex(f'cap_{STOVE_SHELL}'), 'steel': tex('steel'), 'steel_flat': tex('steel'), 'glow': tex('glow'),
    'bleeder_top': tex('bleeder_top'), **{f'cap_{w}': tex(f'cap_{w}') for _, _, w in STOVE_DOME},
}


# the converter, in its own block's pixels

def cradle():
    """
    The converter's cradle, as the block draws it facing north: a base plate and two stands of Create's industrial iron;
    the west one holds the drive shaft's bearing, open where the shaft's end turns in it, and the east one the wind box,
    with its intake on its side where a fan or a pipe meets it.
    """
    out = box((1, 0, 1), (15, 2, 15), '#iron')
    # the west stand, round the shaft's bearing
    out += box((0, 0, 5), (2, 6, 11), '#iron', 'nsewu')
    out += box((0, 10, 5), (2, 11, 11), '#iron', 'nsewu')
    out += box((0, 6, 5), (2, 10, 6), '#iron', 'nsew')
    out += box((0, 6, 10), (2, 10, 11), '#iron', 'nsew')
    # the east stand and its wind box
    out += box((14, 0, 5), (16, 11, 11), '#iron', 'nsewu')
    out += box((13, 5, 5.5), (14, 11, 10.5), '#steel', 'nswu')
    out.append(element((16.02, 2.5, 2.5), (16.02, 13.5, 13.5), {'east': face('#intake', [2.5, 2.5, 13.5, 13.5])}))
    return out


def vessel():
    """
    The vessel, mouth to the south: an eight-sided steel body on its trunnions, banded, narrowing at its shoulder to a
    nose set towards its mouth side, as a converter's is, lined inside with fire brick; it tips about the trunnions
    through the middle of the block.
    """
    w, y0, y1 = VESSEL_BODY
    out = octagon(w, y0, y1, '#shell', (8, 8), row_top=16, size=16, top=R.cap_face('#cap_body', w),
                  bottom=R.cap_face('#cap_body', w))
    w, y0, y1 = VESSEL_SHOULDER
    mid = 8 + NOSE_OUT / 2
    out += octagon(w, y0, y1, '#shell', (8, mid), row_top=16, size=16, top=R.cap_face('#cap_shoulder', w))
    w, y0, y1 = VESSEL_NOSE
    nose = 8 + NOSE_OUT
    out += octagon(w, y0, y1, '#shell', (8, nose), row_top=16, size=16, top=R.cap_face('#mouth', w))
    out += octagon(w - 0.2, y0, y1, '#lining', (8, nose), row_top=16, size=16, inward=True)
    # the floor inside its mouth, cut to the nose's octagon, a hair over the shoulder's top
    out.append(element((8 - w / 2, y0 + 0.02, nose - w / 2), (8 + w / 2, y0 + 0.02, nose + w / 2),
                       {'up': R.cap_face('#mouth_floor', w)}))
    # the trunnions, either side, and the collar round the body they are set in
    out += box((0, 6.5, 6.5), (2, 9.5, 9.5), '#steel', 'nsewud')
    out += box((14, 6.5, 6.5), (16, 9.5, 9.5), '#steel', 'nsewud')
    out += box((1.5, 6, 6), (14.5, 10, 10), '#steel', 'ewud')
    return out


CONVERTER_TEXTURES = {
    'particle': tex('converter_shell'), 'iron': INDUSTRIAL_IRON, 'steel': tex('steel'), 'intake': tex('intake'),
    'shell': tex('converter_shell'), 'cap_body': tex(f'cap_{VESSEL_BODY[0]}'),
    'cap_shoulder': tex(f'cap_{VESSEL_SHOULDER[0]}'), 'lining': tex('lining'), 'mouth': tex('mouth'),
    'mouth_floor': tex('mouth_floor'),
}

BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}


def model(name, elements, textures):
    G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'),
                 {**BASE, 'textures': textures, 'elements': elements})


def item_model(name, elements, textures, k, centre, middle, gui, turn=225):
    """A section's item: the whole of it shrunk by k about its middle, which goes to the middle of the block."""
    small = shifted(R.scaled(elements, k, (centre[0], 0, centre[1])), 8 - centre[0], 0, 8 - centre[1])
    for e in small:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, (name, e)
    G.write_json(G.asset('models', 'item', name + '.json'), {
        **BASE, 'textures': textures, 'elements': R.untinted(small), 'display': R.display(k, middle, gui, turn)})


def models():
    lower, upper, upper_lit = hearth_lower(), hearth_upper(False), hearth_upper(True)
    model('hearth_lower', framed(lower, FRAMES[FOOT]), SECTION_TEXTURES)
    model('hearth_upper', framed(upper, FRAMES[CORE]), SECTION_TEXTURES)
    model('hearth_upper_lit', framed(upper_lit, FRAMES[CORE]), SECTION_TEXTURES)
    model('hearth_runner', framed(runner(), FRAMES[FRONT]), SECTION_TEXTURES)
    model('hearth_notch', framed(notch_trough(), FRAMES[WEST]), SECTION_TEXTURES)
    model('bosh', framed(bosh(False), FRAMES[FOOT]), SECTION_TEXTURES)
    model('bosh_lit', framed(bosh(True), FRAMES[FOOT]), SECTION_TEXTURES)
    model('stack', framed(stack(), FRAMES[FOOT]), SECTION_TEXTURES)
    model('top', framed(top(), FRAMES[FOOT]), SECTION_TEXTURES)
    # every other block draws nothing, but crumbles as its section does
    for name, particle in (('part', 'fire_brick'), ('stove_part', 'stove_shell')):
        G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'), {'textures': {'particle': tex(particle)}})

    model('stove_base', stove_base(False), STOVE_TEXTURES)
    model('stove_base_lit', stove_base(True), STOVE_TEXTURES)
    model('stove_shell', stove_shell_layer(), STOVE_TEXTURES)
    model('stove_dome', stove_dome(), STOVE_TEXTURES)

    model('converter_cradle', cradle(), CONVERTER_TEXTURES)
    G.write_json(G.asset('models', 'block', 'bessemer_converter', 'vessel.json'),
                 {**BASE, 'textures': CONVERTER_TEXTURES, 'elements': vessel()})

    # the items
    hearth = lower + upper + runner() + notch_trough()
    item_model('blast_furnace_hearth', hearth, SECTION_TEXTURES, 0.5, MIDDLE, 8, 0.21)
    item_model('blast_furnace_bosh', bosh(False), SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21)
    item_model('blast_furnace_stack', stack(), SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21)
    item_model('blast_furnace_top', top(), SECTION_TEXTURES, 0.5, MIDDLE, 7.5, 0.21)
    stove = stove_base(False)
    for layer in range(1, 6):
        stove += shifted(stove_shell_layer(), 0, layer * 16, 0)
    stove += shifted(stove_dome(), 0, 6 * 16, 0)
    item_model('hot_blast_stove', stove, STOVE_TEXTURES, 0.25, STOVE_MIDDLE, 14.25, 0.12)
    G.write_json(G.asset('models', 'item', 'bessemer_converter.json'), {
        **BASE, 'textures': CONVERTER_TEXTURES, 'elements': R.untinted(cradle() + vessel()),
        'display': R.display(1, 8, 0.625, 225)})
    G.write_json(G.asset('models', 'item', 'pig_iron.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'mcremix:item/pig_iron'}})


def apply(name, facing, folder='blast_furnace'):
    a = {'model': f'mcremix:block/{folder}/{name}'}
    if FACING_Y[facing]:
        a['y'] = FACING_Y[facing]
    return a


# the blocks that draw each section, and what they draw, lit or not
SECTION_DRAWS = {
    'hearth': {FOOT: ('hearth_lower', False), CORE: ('hearth_upper', True), FRONT: ('hearth_runner', False),
               WEST: ('hearth_notch', False)},
    'bosh': {FOOT: ('bosh', True)},
    'stack': {FOOT: ('stack', False)},
    'top': {FOOT: ('top', False)},
}
SECTION_PARTS = {'hearth': 18, 'bosh': 9, 'stack': 9, 'top': 9}


def blockstates():
    for kind, draws in SECTION_DRAWS.items():
        cases = []
        for facing in FACING_Y:
            for part, (name, lights) in draws.items():
                if lights:
                    for lit in ('false', 'true'):
                        cases.append({'when': {'part': str(part), 'facing': facing, 'lit': lit},
                                      'apply': apply(name + ('_lit' if lit == 'true' else ''), facing)})
                else:
                    cases.append({'when': {'part': str(part), 'facing': facing}, 'apply': apply(name, facing)})
        others = '|'.join(str(p) for p in range(18) if p not in draws)
        cases.append({'when': {'part': others}, 'apply': {'model': 'mcremix:block/blast_furnace/part'}})
        G.write_json(G.asset('blockstates', f'blast_furnace_{kind}.json'), {'multipart': cases})

    cases = []
    for facing in FACING_Y:
        for lit in ('false', 'true'):
            cases.append({'when': {'part': '0', 'facing': facing, 'lit': lit},
                          'apply': apply('stove_base' + ('_lit' if lit == 'true' else ''), facing)})
        cases.append({'when': {'part': '4|8|12|16|20', 'facing': facing}, 'apply': apply('stove_shell', facing)})
        cases.append({'when': {'part': '24', 'facing': facing}, 'apply': apply('stove_dome', facing)})
    others = '|'.join(str(p) for p in range(28) if p % 4)
    cases.append({'when': {'part': others}, 'apply': {'model': 'mcremix:block/blast_furnace/stove_part'}})
    G.write_json(G.asset('blockstates', 'hot_blast_stove.json'), {'multipart': cases})

    G.write_json(G.asset('blockstates', 'bessemer_converter.json'), {'variants': {
        f'facing={facing}': apply('converter_cradle', facing) for facing in FACING_Y}})


# ------------------------------------------------------------------------------------------------ data

SECTIONS = ['blast_furnace_hearth', 'blast_furnace_bosh', 'blast_furnace_stack', 'blast_furnace_top']
# what a blast furnace smelts, and the pig iron each gives: an ingot's worth an ore, a block of raw iron nine
ORES = [('raw_iron', ['minecraft:raw_iron'], 90), ('raw_iron_block', ['minecraft:raw_iron_block'], 810),
        ('iron_ore', ['minecraft:iron_ore', 'minecraft:deepslate_iron_ore'], 90),
        ('hematite', ['mcremix:hematite'], 90), ('magnetite', ['mcremix:magnetite'], 90),
        ('bog_iron', ['mcremix:bog_iron'], 90), ('crushed_raw_iron', ['create:crushed_raw_iron'], 90)]
FLUX = ['create:limestone', 'minecraft:calcite', 'mcremix:chalk', 'mcremix:quicklime']


def data():
    # each section and the stove drops once, from whichever block is broken: the rest go with it, dropping nothing (a
    # player's break drops from the middle of the foot, or the stove's core), so a drill or an explosion that takes one
    # block still leaves the item
    for name in SECTIONS + ['hot_blast_stove', 'bessemer_converter']:
        G.write_json(G.data('mcremix', 'loot_tables', 'blocks', name + '.json'), G.loot_self(name))

    steel_plate = {'tag': 'forge:plates/steel'}
    bricks = G.item('minecraft:bricks')
    pipe = G.item('mcremix:steel_fluid_pipe')
    shaped = lambda name, pattern, key, count=1: G.recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': pattern, 'key': key,
        'result': G.item(f'mcremix:{name}', count)})
    # the hearth: a steel jacket round a crucible on a stone brick plinth
    shaped('blast_furnace_hearth', ['PBP', 'BCB', 'SSS'],
           {'P': steel_plate, 'B': bricks, 'C': G.item('mcremix:crucible'), 'S': G.item('minecraft:stone_bricks')})
    # the bosh: brick in steel with the bustle pipe and tuyeres round it
    shaped('blast_furnace_bosh', ['PFP', 'FBF', 'PFP'], {'P': steel_plate, 'F': pipe, 'B': bricks})
    # a stack ring: brick bound in steel, hollow; two at a time
    shaped('blast_furnace_stack', ['PBP', 'B B', 'PBP'], {'P': steel_plate, 'B': bricks}, 2)
    # the top: the charging hopper between two uptakes, on a deck with girders round it
    shaped('blast_furnace_top', ['FGF', 'PHP', 'P P'],
           {'F': pipe, 'G': G.item('create:metal_girder'), 'P': steel_plate, 'H': G.item('minecraft:hopper')})
    # the stove: a steel shell full of brick over a burner
    shaped('hot_blast_stove', ['PFP', 'PBP', 'PBP'], {'P': steel_plate, 'F': pipe, 'B': bricks})
    # the converter: a brick-lined steel pot on a shaft in an industrial iron cradle
    shaped('bessemer_converter', ['P P', 'PBP', 'ISI'],
           {'P': steel_plate, 'B': bricks, 'I': G.item('create:industrial_iron_block'), 'S': G.item('create:shaft')})

    for name, items, iron in ORES:
        ingredient = [G.item(i) for i in items] if len(items) > 1 else G.item(items[0])
        G.recipe(f'blast_furnace/{name}', {
            'type': 'mcremix:blast_furnace', 'ingredients': [ingredient],
            'results': [{'fluid': 'mcremix:molten_pig_iron', 'amount': iron}]})

    # top gas poisons and slows whoever breathes it (BlastFurnaceGasCloud); armour does nothing for it
    G.write_json(G.data('mcremix', 'damage_type', 'blast_furnace_gas.json'),
                 {'message_id': 'mcremix.blast_furnace_gas', 'scaling': 'when_caused_by_living_non_player',
                  'exhaustion': 0.0})


def tags():
    import gen_decor as D
    blocks = [f'mcremix:{n}' for n in SECTIONS + ['hot_blast_stove', 'bessemer_converter']]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks)
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + ['mcremix:rough_pig_iron'])
    D.add_tag('forge', 'items', 'ingots/pig_iron', ['mcremix:pig_iron'])
    D.add_tag('mcremix', 'items', 'blast_furnace_flux', FLUX)
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['mcremix:blast_furnace_gas'])


# ------------------------------------------------------------------------------------------------ Ponder

def turned(local, facing, width):
    """Where a part a local offset from a multiblock's lowest north-west corner, as drawn facing north, is when it faces
    {@code facing}: the whole turns about its middle column, as BlastFurnaceSection.turn and HotBlastStove.turn do."""
    x, y, z = local
    n = width - 1
    return {'north': (x, y, z), 'east': (n - z, y, x), 'south': (n - x, y, n - z), 'west': (z, y, n - x)}[facing]


def section_blocks(b, kind, origin, facing='north', lit=False):
    """A whole section into a Ponder schematic, its lowest north-west corner at origin."""
    ox, oy, oz = origin
    for part in range(SECTION_PARTS[kind]):
        x, y, z = turned((part % 3, part // 9, part // 3 % 3), facing, 3)
        b[(ox + x, oy + y, oz + z)] = (f'mcremix:blast_furnace_{kind}', {'part': str(part), 'facing': facing,
                                                                         'lit': 'true' if lit else 'false'})


def furnace_blocks(b, origin, rings=2):
    """A whole furnace faced north, from its hearth's lowest north-west corner: hearth, bosh, rings and top; returns the
    top's height."""
    ox, oy, oz = origin
    section_blocks(b, 'hearth', (ox, oy, oz))
    section_blocks(b, 'bosh', (ox, oy + 2, oz))
    for ring in range(rings):
        section_blocks(b, 'stack', (ox, oy + 3 + ring, oz))
    section_blocks(b, 'top', (ox, oy + 3 + rings, oz))
    return oy + 3 + rings


def stove_blocks(b, origin, facing='north'):
    """A whole stove from its lowest north-west corner."""
    ox, oy, oz = origin
    for part in range(28):
        x, y, z = turned((part % 2, part // 4, part // 2 % 2), facing, 2)
        b[(ox + x, oy + y, oz + z)] = ('mcremix:hot_blast_stove', {'part': str(part), 'facing': facing,
                                                                  'lit': 'false'})


def fan(facing):
    return ('create:encased_fan', {'facing': facing})


def pipe(*sides):
    return G.axis_pipe('mcremix:steel_fluid_pipe', *sides)


def pump(facing):
    return ('mcremix:steel_mechanical_pump', {'facing': facing, 'waterlogged': 'false'})


SUPPORT = ('create:industrial_iron_block', {})


def ponder():
    """
    The three scenes' schematics, each on the steel plant's floor, every furnace faced north (its taphole to the north,
    the front left of a Ponder scene, and its slag notch on its own left, the west, the front right).

    blast_furnace/intro, 9 by 9: a furnace with two rings, its hearth's lowest north-west corner at (3, 1, 3), so its
    core is at (4, 2, 4), its bosh at y 3, its rings at 4 and 5 and its top at 6; a depot under the runner at (4, 1, 2)
    and one under the slag notch's trough at (2, 1, 4); an encased fan against the bosh's west side at (2, 3, 3),
    blowing east, turned through a shaft at (1, 3, 3) by a creative motor at (0, 3, 3) on a pier of industrial iron;
    and a chute over the top's middle at (4, 7, 4).

    blast_furnace/stove, 9 by 9: a furnace from (4, 1, 2) (bosh at y 3, top at 6), depots under its runner at (5, 1, 1)
    and its notch at (3, 1, 3); a stove faced west (its burner to the west), from (1, 1, 5) to (2, 7, 6); top gas from
    the top's west side at (3, 6, 4) across to (2, 6, 4), down a steel pipe with a steel pump at (2, 3, 4) and into the
    stove's plinth from (2, 1, 4); an encased fan at (1, 1, 7) blowing north into the plinth, a creative motor at
    (1, 1, 8) behind it; and hot blast out of the plinth's east side at (3, 1, 5), north to (3, 1, 4), up through a
    steel pump at (3, 2, 4) and into the bosh's west side from (3, 3, 4).

    blast_furnace/converter, 7 by 7: a converter at (3, 2, 3) facing north, on a stand of industrial iron from (1, 1, 3)
    to (5, 1, 3); its shaft into its west side from (2, 2, 3), turned by a creative motor at (1, 2, 3); an encased fan
    against its east side, its wind box, at (4, 2, 3), blowing west, a creative motor at (5, 2, 3) behind it; and a depot
    under its lip at (3, 1, 2).
    """
    b = {}
    G.plate(b, 9, 'plant')
    furnace_blocks(b, (3, 1, 3))
    b[(4, 1, 2)] = ('create:depot', {})
    b[(2, 1, 4)] = ('create:depot', {})
    b[(2, 3, 3)] = fan('east')
    b[(1, 3, 3)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(0, 3, 3)] = ('create:creative_motor', {'facing': 'east'})
    for y in (1, 2):
        b[(0, y, 3)] = SUPPORT
    b[(4, 7, 4)] = ('create:chute', {'facing': 'down', 'shape': 'normal', 'waterlogged': 'false'})
    G.lamp_post(b, 8, 8)
    G.save_structure('blast_furnace/intro', (9, 9, 9), b)

    b = {}
    G.plate(b, 9, 'plant')
    furnace_blocks(b, (4, 1, 2))
    b[(5, 1, 1)] = ('create:depot', {})
    b[(3, 1, 3)] = ('create:depot', {})
    stove_blocks(b, (1, 1, 5), 'west')
    # top gas from the top's west side down to the stove's plinth
    b[(3, 6, 4)] = pipe('east', 'west')
    b[(2, 6, 4)] = pipe('east', 'down')
    for y in (2, 4, 5):
        b[(2, y, 4)] = pipe('up', 'down')
    b[(2, 3, 4)] = pump('down')
    b[(2, 1, 4)] = pipe('up', 'south')
    # air from a fan blowing into the plinth's south side
    b[(1, 1, 7)] = fan('north')
    b[(1, 1, 8)] = ('create:creative_motor', {'facing': 'north'})
    # hot blast from the plinth's east side up into the bosh
    b[(3, 1, 5)] = pipe('west', 'north')
    b[(3, 1, 4)] = pipe('south', 'up')
    b[(3, 2, 4)] = pump('up')
    b[(3, 3, 4)] = pipe('down', 'east')
    G.lamp_post(b, 8, 8)
    G.save_structure('blast_furnace/stove', (9, 9, 9), b)

    b = {}
    G.plate(b, 7, 'plant')
    for x in range(1, 6):
        b[(x, 1, 3)] = SUPPORT
    b[(3, 2, 3)] = ('mcremix:bessemer_converter', {'facing': 'north'})
    b[(2, 2, 3)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(1, 2, 3)] = ('create:creative_motor', {'facing': 'east'})
    b[(4, 2, 3)] = fan('west')
    b[(5, 2, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(3, 1, 2)] = ('create:depot', {})
    G.lamp_post(b, 6, 6)
    G.save_structure('blast_furnace/converter', (7, 5, 7), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    import gen_decor as D
    text = {
        'block.mcremix.blast_furnace_hearth': 'Blast Furnace Hearth',
        'block.mcremix.blast_furnace_bosh': 'Blast Furnace Bosh',
        'block.mcremix.blast_furnace_stack': 'Blast Furnace Stack Ring',
        'block.mcremix.blast_furnace_top': 'Blast Furnace Top',
        'block.mcremix.hot_blast_stove': 'Hot Blast Stove',
        'block.mcremix.bessemer_converter': 'Bessemer Converter',
        'item.mcremix.pig_iron': 'Pig Iron',
        'item.mcremix.pig_iron.tooltip.summary': (
            'What a _blast furnace_ makes: iron with _4%_ carbon in it, brittle and quick to melt (_Searing_). A '
            '_Bessemer Converter_ blows it into _steel_.'),
        'block.mcremix.rough_pig_iron.tooltip.summary': (
            'Molten pig iron that _set where it spilled_. Mine it for the pig iron back: an ingot for every _90 mB_ in '
            'it.'),
        'block.mcremix.blast_furnace_hearth.tooltip.summary': (
            'The foot of a _blast furnace_, three across. Stack on it a _bosh_, _one to four stack rings_ and a _top_: '
            'each section set on another lines up with it.'),
        'block.mcremix.blast_furnace_hearth.tooltip.condition1': 'Tapping',
        'block.mcremix.blast_furnace_hearth.tooltip.behaviour1': (
            'Molten _pig iron_ gathers in it, 18 ingots at most, and runs from the _taphole_ once something under the '
            'runner takes it: a _converter_, _crucible_ or _sand molds_. A _redstone_ signal keeps it plugged.'),
        'block.mcremix.blast_furnace_hearth.tooltip.condition2': 'Slag',
        'block.mcremix.blast_furnace_hearth.tooltip.behaviour2': (
            'Slag runs from the _notch_ on its left onto a _depot_, _belt_ or _chest_ under the trough; funnels take it '
            'from any hearth block too.'),
        'block.mcremix.blast_furnace_bosh.tooltip.summary': (
            'Where the blast goes in. An _encased fan_ against its side gives air, _1 mB a tick for every 16 RPM_; '
            'pipe in _air_ or _hot blast_ too. The blast sets the pace, up to _two ores a second_.'),
        'block.mcremix.blast_furnace_stack.tooltip.summary': (
            'Each ring past the first gets _half an ore more_ out of every coke: two ores a coke on one ring, three '
            'and a half on four.'),
        'block.mcremix.blast_furnace_top.tooltip.summary': (
            'Charge _ore_, _coke_ and _flux_ (limestone, calcite, chalk or quicklime) in at the top or its sides. Every '
            'mB of blast gives a mB of _top gas_ here for pipes to draw off; what nothing draws _burns off_.'),
        'block.mcremix.blast_furnace_top.tooltip.condition1': 'Lighting',
        'block.mcremix.blast_furnace_top.tooltip.behaviour1': (
            'Use _flint and steel_ on any block once it holds coke. Out of coke, it goes out; a _shovel_ puts it out.'),
        'block.mcremix.hot_blast_stove.tooltip.summary': (
            'Two across, seven tall. Burns _top gas_, _hydrogen_, _fuel gas_ or _ethylene_ piped into its plinth to '
            'heat its bricks, up to _1,300 °C_, and blows _air_ through them as _hot blast_ once they pass _900 °C_.'),
        'block.mcremix.hot_blast_stove.tooltip.condition1': 'Hot blast',
        'block.mcremix.hot_blast_stove.tooltip.behaviour1': (
            'Pipe it into a bosh with _steel_ pipes: it smelts _twice as fast_ on the same coke. A stove takes a mB of '
            'top gas for every _4_ of hot blast it gives.'),
        'block.mcremix.hot_blast_stove.tooltip.condition2': 'Lighting',
        'block.mcremix.hot_blast_stove.tooltip.behaviour2': (
            'Light it with _flint and steel_. Out of gas the flame goes out, but bricks still over _600 °C_ light the '
            'next gas themselves. A _shovel_ puts it out for good.'),
        'block.mcremix.bessemer_converter.tooltip.summary': (
            'Blows molten _pig iron_ into _steel_, 18 ingots at a time. Fill it _upright_ from the taphole, a crucible '
            'or a bucket.'),
        'block.mcremix.bessemer_converter.tooltip.condition1': 'Blowing',
        'block.mcremix.bessemer_converter.tooltip.behaviour1': (
            'A _fan_ blowing into its _wind box_, or _air_ or _oxygen_ piped in, blows through the metal: _250 mB of '
            'air_ or _50 of oxygen_ an ingot. The carbon burning keeps it molten; no heat needed.'),
        'block.mcremix.bessemer_converter.tooltip.condition2': 'Pouring',
        'block.mcremix.bessemer_converter.tooltip.behaviour2': (
            'Turn the shaft on its other side to _tip_ it, as a crucible tips. It pours its _steel_ first, onto molds, '
            'a crucible or the ground.'),
        'mcremix.blast_furnace.no_room': 'No room: %s is in the way',
        'mcremix.blast_furnace.no_hearth': 'This needs a hearth under it',
        'mcremix.blast_furnace.no_air': 'Nothing burns without air',
        'mcremix.blast_furnace.no_coke': 'Charge some coke first',
        'mcremix.hot_blast_stove.no_gas': 'Pipe in some gas to burn first',
        'mcremix.goggles.blast_furnace': 'Blast Furnace',
        'mcremix.goggles.blast_furnace.no_hearth': 'Not on a hearth',
        'mcremix.goggles.blast_furnace.no_bosh': 'Needs a bosh on the hearth',
        'mcremix.goggles.blast_furnace.no_ring': 'Needs a stack ring on the bosh',
        'mcremix.goggles.blast_furnace.too_many_rings': 'Too many rings: four at most',
        'mcremix.goggles.blast_furnace.no_top': 'Needs a top on the stack',
        'mcremix.goggles.blast_furnace.out_of_order': 'Out of order: hearth, bosh, rings, top',
        'mcremix.goggles.blast_furnace.turned': 'Its sections face different ways',
        'mcremix.goggles.blast_furnace.none': 'Complete',
        'mcremix.goggles.blast_furnace.rings': '%s rings: %s ores a coke, %s on hot blast',
        'mcremix.goggles.blast_furnace.burden': 'Charged: %s ore, %s coke, %s flux',
        'mcremix.goggles.blast_furnace.smelting': 'Smelting %s: %s%%',
        'mcremix.goggles.blast_furnace.blast': 'Blast: %s mB a tick',
        'mcremix.goggles.blast_furnace.hot_blast': 'Hot blast: %s mB a tick',
        'mcremix.goggles.blast_furnace.hearth': 'Hearth: %s / %s mB pig iron, %s / %s slag',
        'mcremix.goggles.blast_furnace.gas': 'Top gas: %s / %s mB',
        'mcremix.goggles.blast_furnace.flaring': 'Top gas: %s / %s mB, burning off',
        'mcremix.goggles.blast_furnace.tapping': 'Tapping',
        'mcremix.goggles.blast_furnace.working': 'Working',
        'mcremix.goggles.blast_furnace.incomplete': 'Incomplete',
        'mcremix.goggles.blast_furnace.unlit': 'Unlit: light it with flint and steel',
        'mcremix.goggles.blast_furnace.nothing_to_smelt': 'Nothing to smelt: charge ore at the top',
        'mcremix.goggles.blast_furnace.no_flux': 'No flux: charge limestone, calcite, chalk or quicklime',
        'mcremix.goggles.blast_furnace.no_blast': 'No blast: a fan into the bosh, or air piped in',
        'mcremix.goggles.blast_furnace.hearth_full': 'Hearth full: tap it',
        'mcremix.goggles.blast_furnace.slag_full': 'Full of slag: let it out of the notch',
        'mcremix.goggles.blast_furnace.out_of_coke': 'Out of coke: it went out',
        'mcremix.goggles.blast_furnace.no_air': 'No air: nothing burns here',
        'mcremix.goggles.hot_blast_stove.bricks': 'Checker bricks: %s °C',
        'mcremix.goggles.hot_blast_stove.burning': 'Burning %s, %s mB a tick',
        'mcremix.goggles.hot_blast_stove.hottest': 'Lit, at its hottest',
        'mcremix.goggles.hot_blast_stove.no_gas': 'No gas to burn',
        'mcremix.goggles.hot_blast_stove.unlit': 'Unlit: light it with flint and steel',
        'mcremix.goggles.hot_blast_stove.blowing': 'Blowing %s mB of hot blast a tick',
        'mcremix.goggles.hot_blast_stove.too_cool': 'Blows only over %s °C',
        'mcremix.goggles.hot_blast_stove.holds': 'Air %s, gas %s, hot blast %s mB',
        'mcremix.goggles.bessemer_converter.air': 'Blowing air, %s mB a tick',
        'mcremix.goggles.bessemer_converter.oxygen': 'Blowing oxygen, %s mB a tick',
        'mcremix.goggles.bessemer_converter.no_blast': 'No blast: a fan into its wind box, or air piped in',
        'mcremix.goggles.bessemer_converter.tipped': 'Blows only within %s° of upright',
        'entity.mcremix.blast_furnace_gas_cloud': 'Blast Furnace Gas',
        'death.attack.mcremix.blast_furnace_gas': '%1$s breathed in blast furnace gas',
        'death.attack.mcremix.blast_furnace_gas.player': '%1$s breathed in blast furnace gas while fighting %2$s',
        'mcremix.jei.blast_furnace': 'Blast Furnace',
        'mcremix.jei.blast_furnace.blast': '%s mB of blast, half that hot',
        'mcremix.jei.blast_furnace.coke': ('A coke smelts 2 ores on one stack ring, half an ore more for each ring past '
                                           'it, and twice as many on hot blast'),
        'mcremix.jei.blast_furnace.flux': 'A flux for every two ores, each making a slag',
        'mcremix.jei.blast_furnace.gas': 'A mB for every mB of blast: half as much on hot blast',
        'mcremix.jei.blast_furnace.fan': 'An encased fan blows in 1 mB of air a tick for every %s RPM',
        'mcremix.jei.bessemer_converter': 'Bessemer Converter',
        'mcremix.jei.bessemer_converter.air': '%s mB of air or %s of oxygen an ingot',
        'mcremix.jei.bessemer_converter.heat': 'No heat needed: the carbon burning keeps it molten',
        'mcremix.jei.bessemer_converter.fan': 'A fan into its wind box blows in 1 mB of air a tick for every %s RPM',
        'mcremix.jei.hot_blast_stove': 'Hot Blast Stove',
        'mcremix.jei.hot_blast_stove.heat': 'Each mB heats its bricks %s °C',
        'mcremix.jei.hot_blast_stove.hottest': 'Its bricks heat up to %s °C',
        'mcremix.jei.hot_blast_stove.blast': 'It blows hot blast once they pass %s °C, %s mB a tick',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
