"""
The blast furnace, its hot blast stoves and the Bessemer converter (0.53.0, Taran's "Yes please" of 2026-11-30 to a
blast furnace multiblock for making steel), the furnace and stoves formed since 0.70.0 from what they are built of
(BlastFurnaceSection, HotBlastStove), of stone bricks since 0.78.0. gen_assets.py calls run() after gen_arc_furnace,
passing itself; this file owns their textures, models, blockstates and Ponder schematics, the converter's loot and
recipe, and adds to the lang and tag files written before it. Pig iron's molten metal, rough metal and crucible melting
are gen_assets.py's (MOLTEN, METAL_FORMS; its rough metal is drawn in art_workshop.py's ROUGH_METAL), and top gas and
hot blast are in its CHEMICALS, as for every metal and chemical.

The furnace's sections are three blocks across, drawn here facing north (the taphole to the north) in pixels from a
section's lowest north-west corner, to the same numbers as BlastFurnaceSection.java. Since 0.105.0 (Taran, of Claude's
directions: "What would it look like with A's shape but with blocks?", "A1 might look good", then "For the blast
furnace, just build your recommended picks") it has a real furnace's shape in the blocks it is built of: straight at
its hearth, swelling through its bosh to the belly and tapering up its stack to the top.
- the hearth, two tall: a stone brick plinth; the steel jacket, eight-sided, riveted plate under a band; the stone
  arch of the taphole on its front with the iron runner out from it; the slag notch's arch and trough on its west;
- the bosh: an eight-sided shell of standing steel pipes, swelling from its foot (on a flange as wide as the jacket) to
  the belly; the bustle pipe round its middle, out to the section's edge, and eight tuyere stocks down from it, whose
  peepholes glow while it burns;
- a stack ring: eight-sided, a step narrower at its top than at its foot, each ring a course narrower than the one under
  it (BlastFurnaceSectionBlock.COURSE, a model for each course: stack_0 to stack_3); stone bricks on its flats facing
  the sides, bound in riveted steel casing on its corners, and a band round the top of every other ring;
- the top: a smooth steel cone from its ring's width up to a flat top round the charging hopper, two courses of plate
  lapped and riveted up its slant and a band at its foot where its ring has none (top_0 to top_3), a Hopper's bowl
  sitting on it (0.78.0, Taran: "Make it with stone bricks instead of normal bricks and have fewer round shapes on the
  top. The goal is to make it look good and also believable"); and only where a pipe joins the middle of a side, a
  square duct out to it (DUCT), where its top gas goes.
The stove is two across and seven tall, its burner to the north: a stone brick plinth with the burner on its front, and
on it a steel body, eight flats round like the furnace's rings, plate lapped and riveted in courses, two bands, a
cone like the furnace's top and a vent out of the cone's top (0.147.0, Taran: "I just don't think it fits"; a round
body under a dome from 0.105.0, Taran: "the column and the domed stove are both cylinders in real life"). The converter is one block: a cradle of Create's industrial iron, drawn as the block, and its
vessel, a steel pear lined with fire brick, its mouth to the south, which tips (BessemerConverterRenderer draws it).

A section's layers are drawn by its middle blocks (a model reaches a block either side of its own): the hearth's lower
layer by its foot's middle, its upper by the core, the bosh, a ring and the top by their middle; the hearth's runner and
notch reach further out, so its front and west middles draw those. The top's ducts are drawn by the blocks they stand
in. The bosh, rings and top look the same from every side, so their models are never turned (an OBJ model turned by its
blockstate loses its baked shading). A stove's plinth is drawn by its north-west block, turned with the stove; each
layer of its body by the block at that layer's north-west corner in the world, unturned (STOVE_NORTH_WEST).

The smooth parts are shapes turned about an upright axis, meshes for Forge's OBJ loader written by tools/gen_obj.py
(shared with the rocket's nose), each block's set in one OBJ file with a material for each texture, their shading baked
in. The rest are block model boxes. The furnace's textures are unrolled a flat at a time (gen_obj's FACET), painted by
how far up the profile a texel is, and so is the stove's body (since 0.147.0; once round it, WRAP, before), cut a
block at a time.

Textures are painted as Create paints its own (gen_rocket_looks): a few shades each, picked by hand. Stone bricks in
vanilla's own shades for the plinths, arches and stack rings; the furnace's steel in the Steel Casing's palette, in the
steel column's clean patches (plate); the bosh's and bustle's pipes in the Steel Pipe's shades; sand in the runner, and
Create's own industrial iron; the top's hopper is vanilla's.
"""
import math
import os
import random
import tempfile

from PIL import Image

import gen_arc_furnace as A
import gen_casings as C
import gen_obj as O
import gen_rocket_looks as R

G = None  # gen_assets, set by run()

STEEL = R.STEEL
GLOW = R.GLOW
# fire brick: pale buff, darkest first
FIRE_BRICK = [(146, 116, 88), (163, 131, 100), (178, 146, 112), (192, 160, 124), (205, 174, 137), (216, 188, 151),
              (226, 201, 166)]
# Since 0.70.0 (Taran: "have the blast furnace look more like the blocks it's made of" and "Make sure the blast furnace
# texture has good shading and details") each part is drawn in the colours and patterns of the blocks it forms from:
# Stone Bricks since 0.78.0 (vanilla's Bricks before it), in vanilla's own seven shades; the mod's Steel Casing, its
# flats the furnace's steel (plate(): the casing's palette in the steel column's clean patches since 0.105.0) and its
# other parts in its palette's shades (CASING); and the mod's Steel Pipe (the top's hopper is vanilla's own). Each
# palette is the block's own, darkest first
STONE = [(90, 89, 90), (99, 99, 99), (106, 109, 106), (120, 118, 120), (127, 127, 127), (139, 137, 139),
         (156, 153, 156)]
CASING = None  # the Steel Casing's ten shades, set by run() from its palette (casing_shades)
# where on the Steel Casing's palette each of CASING's ten shades lies (gen_casings.tone: 0 its dark, 0.5 its base, 1
# its light), darkest first: its frame's dark outer edge (0.02) and lit face (1.3), as gen_casings draws the casing
# (0.103.0, Taran: "draw new textures for the steel column and the blast furnace that look like part of the same
# family" as the bolted Steel Casing, "Make sure the textures keep up with Create's quality")
CASING_TONES = (0.02, 0.14, 0.25, 0.36, 0.45, 0.55, 0.72, 0.88, 1.1, 1.3)


def casing_shades():
    return [C.tone(G.PALETTES['steel'], t) for t in CASING_TONES]
PIPE = [(60, 61, 65), (69, 70, 74), (78, 79, 83), (88, 88, 92), (100, 99, 102), (112, 110, 112), (124, 122, 123)]
# a Steel Pipe's shading across it, eight pixels wide, as the block draws its pipe: lit down its middle
PIPE_ROUND = [1, 3, 5, 6, 6, 5, 3, 1]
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

# The furnace's shape (0.105.0, Taran's pick of Claude's "A1": a real furnace's shape in the blocks it is built of),
# BlastFurnaceSection's numbers: widths across the flats of its eight-sided body. The hearth's jacket is straight; the
# bosh swells from its foot up to the belly, its widest; and the stack narrows from the belly up, each ring STEP
# narrower at its top than at its foot (BlastFurnaceSectionBlock.COURSE says how far up it a ring is), so the top's
# cone starts from the last ring's width, however many rings there are.
JACKET, BOSH_FOOT, BELLY, STEP = 40, 36, 44, 3
MAX_RINGS = 4  # BlastFurnaceSection.MAX_RINGS


def ring_width(course):
    """A stack ring's width at its foot, `course` rings up the stack (at its top, the next ring's)."""
    return BELLY - STEP * course
# the taphole's arch and opening, the runner and its lip; the slag notch's arch, opening and trough (BlastFurnaceSection)
ARCH = ((17, 8, 1), (31, 28, 4))
TAPHOLE = (21, 27, 19, 25)
RUNNER = ((20, 16, -7), (28, 18, 4))
NOTCH_ARCH = ((1, 8, 17), (4, 26, 31))
NOTCH_OPENING = (21, 27, 19, 23)
TROUGH = ((-6, 17, 22), (4, 19, 26))
# the bustle pipe round the bosh (BlastFurnaceSection.BUSTLE_Y0, BUSTLE_Y1): a Steel Pipe's eight pixels, from and to
# up the bosh, bent round it in eight runs, its middle BUSTLE_MIDDLE from the furnace's axis, so its outside is the
# section's edge, as far out as a model reaches; and the tuyeres, a stock down from its middle on each flat, in to the
# bosh, the peephole on each glowing while it burns (BlastFurnaceSection.TUYERES are just out from them)
BUSTLE = (4, 12)
BUSTLE_MIDDLE = 20
TUYERE_WIDE, TUYERE_FOOT, TUYERE_FROM = 2, 0.5, 19.5
# the top's cone (gen_obj): from the last ring's edge up to a flat top CONE_TOP_R from its axis, CONE_TOP_Y up, where the
# hopper sits (BlastFurnaceSection.CONE_TOP_R, CONE_TOP_Y)
CONE_TOP_R, CONE_TOP_Y = 9, 10


def top_cone_profile(course):
    """The top's cone, its (y, r) from the top section's foot up, r the distance of its flats from its axis, on the
    ring of course `course`."""
    return [(0, ring_width(course + 1) / 2), (CONE_TOP_Y, CONE_TOP_R), (CONE_TOP_Y, 0)]
# the hopper on it: the bowl of a Hopper, as the block draws its own (from, to in pixels, as vanilla's model has it),
# in the middle block's top six pixels; its funnel and spout would be inside the cone, so they are left out
HOPPER_BOWL = (((16, 10, 16), (32, 11, 32)), ((16, 11, 16), (18, 16, 32)), ((30, 11, 16), (32, 16, 32)),
               ((18, 11, 16), (30, 16, 18)), ((18, 11, 30), (30, 16, 32)))
# a duct out of the middle of the north side to where a pipe joins it, in that block's own pixels (any other side's is
# this one turned): a square steel duct a pipe's size from inside the cone and the hopper's side out to a flange at the
# block's face, which the pipe's own flange meets (BlastFurnaceSection's DUCT is its rough shape)
DUCT = ((4, 4, 0), (12, 12, 17))
DUCT_FLANGE = ((3, 3, 0), (13, 13, 1))

# the stove (HotBlastStove), domed in 0.105.0 (Taran: "The domed stove looks better", "the column and the domed stove
# are both cylinders in real life", "I also like how the domed stove sits on top of the stone bricks") and made to fit the
# furnace beside it in 0.147.0 (Taran: "I just don't think it fits"): eight-sided as the furnace is, STOVE_R from its
# axis to its flats, on a plinth of stone bricks STOVE_PLINTH tall; its plate in riveted courses, lapped at each of
# STOVE_LAPS; a riveted band round it at each of STOVE_BANDS, standing STOVE_BAND_OUT proud; a cone on it, as the
# furnace's top, STOVE_CONE tall up to a flat ring STOVE_CONE_TOP from its axis, and a vent out of that, its lip round
# its mouth (HotBlastStove.FLUE); and the burner on the plinth's front. No dome: the style guide has none (Taran, 9 Dec)
STOVE_R, STOVE_SIDES, STOVE_PLINTH = 14, 8, 8
STOVE_BANDS, STOVE_BAND_OUT = ((52, 54), (99, 101)), 0.75
STOVE_LAPS = (30, 77)
STOVE_CONE, STOVE_CONE_TOP, STOVE_VENT, STOVE_VENT_TOP = 10.5, 4, 2.5, 114.5
STOVE_LAYERS = 7
BURNER = ((11, 2, -3), (21, 10, 0))
PEEPHOLE = ((15, 5), (17, 7))

# the converter's vessel, modelled mouth to the south: its body, shoulder and nose, and the nose's offset to the mouth
VESSEL_BODY, VESSEL_SHOULDER, VESSEL_NOSE = (12, 2, 11), (10, 11, 13), (6, 13, 15.5)
NOSE_OUT = 2.5


def run(gen):
    global G, CASING
    G = gen
    R.G = gen
    A.G = gen
    CASING = casing_shades()
    textures()
    models()
    blockstates()
    data()
    tags()
    ponder()
    lang()


def tex(name):
    return f'esoterra_core:block/blast_furnace/{name}'


def save(img, name):
    G.save_png(img, G.asset('textures', 'block', 'blast_furnace', name + '.png'))


shade = A.shade
painted = A.painted


# ------------------------------------------------------------------------------------------------ painting

def brick_at(x, y, pal, base, dark=0, course=4, length=8, seed=0):
    """
    A pixel of the converter's fire bricks in running bond, courses `course` tall and bricks `length` long. Each brick
    is lit along its top row and has its mortar along its foot and right end two shades down from it, darker by a share
    of its own lightness rather than a dark colour; one brick in five is a shade off its neighbours.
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


# the body of a stone brick, by its row from its top: lit along its top, darkening to its foot, as vanilla's are
STONE_ROWS = (6, 5, 4, 4, 4, 3, 2)


def stone_at(x, y, dark=0, seed=0):
    """
    A pixel of Stone Bricks laid as vanilla's are: courses eight pixels tall, bricks sixteen long, each course set half a
    brick along, a dark joint at each brick's right end and a course of mortar under it, darkest where a joint meets it.
    Each brick is lit along its top and left end and darkens to its foot, a few pixels a shade off for the stone's grain
    (fewer than vanilla's, but as much contrast). `dark` takes shades off, for a flat's edge as it turns from the light.
    """
    course, py = y // 8, y % 8
    sx = x + (8 if course % 2 else 0)
    j, brick = sx % 16, sx // 16
    if py == 7:
        return shade(STONE, 0 if j in (14, 15, 0) else 1)
    if j == 15:
        return shade(STONE, 0)
    if py == 6:
        return shade(STONE, 2)
    if py == 0:
        return shade(STONE, (5 if j in (0, 14) else 6) - dark)
    if j == 0:
        return shade(STONE, (6 if py < 4 else 5) - dark)
    v = STONE_ROWS[py]
    k = ((brick * 73 + course * 151 + j * 37 + py * 91 + seed * 29) * 2654435761 >> 13) % 9
    return shade(STONE, v + (1 if k == 0 else -1 if k == 1 else 0) - dark)


# How the hearth's jacket is drawn: each flat as the furnace's plate (plate()), in riveted courses where each block of
# casing it formed from meets the next, the plate above lapping over the one below (0.104.0's pick of three looks, for
# Taran's "New furnace look, done better"; since 0.105.0 the rest of the furnace's steel is drawn as Claude's "A1" drew
# it: stack_side, top_cone, bosh_side, bustle, stove_body).

# a rivet's head, two pixels across, domed and lit on its upper left: the riveted casing's
RIVET = ((1.05, 0.72), (0.6, 0.36))


def steel_tone(t):
    """A tone of the Steel Casing's palette (gen_casings.tone: 0 its dark, 0.5 its base, 1 its light)."""
    return C.tone(G.PALETTES['steel'], t)


def heads_across(w, n=2, every=4):
    """Where n-pixel heads go across a flat w wide, every few pixels, centred, a pixel clear of either edge."""
    count = (w - 2 - n) // every + 1
    span = every * (count - 1) + n
    first = (w - span) // 2
    return [first + every * k for k in range(count)]


SHELLS = {}


def shell_face(w, h, joints):
    """
    A flat of the hearth's jacket w by h pixels, its rows top down, with a riveted lap at each row in `joints` (where
    one block of casing met the next as it was built): the plate above's edge lit, its shadow under it, a row of rivets
    through both.
    """
    key = (w, h, joints)
    if key in SHELLS:
        return SHELLS[key]
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = plate(x, y) + (255,)

    def put(x, y, t):
        if 0 <= x < w and 0 <= y < h:
            px[x, y] = steel_tone(t) + (255,)

    def dark(x, y, k):
        if 0 <= x < w and 0 <= y < h:
            px[x, y] = C.dim(px[x, y][:3], k) + (255,)

    def head(x0, y0, tones, cast):
        n = len(tones)
        for j, row in enumerate(tones):
            for i, t in enumerate(row):
                put(x0 + i, y0 + j, t)
        for i in range(1, n + 1):
            dark(x0 + n, y0 + i, cast)
            dark(x0 + i, y0 + n, cast)

    for j in joints:
        for x in range(w):
            put(x, j, 1.15)
            put(x, j + 1, -0.05)
            dark(x, j + 2, 0.84)
        for x0 in heads_across(w):
            head(x0, j + 3, RIVET, 0.76)
    C.off_black(img)
    SHELLS[key] = img
    return img


def shell_at(x, y, w, h, joints, flat=None):
    """
    A pixel of a flat of the furnace's steel (shell_face), x and y from its top left; a texture column outside the flat
    takes its nearest, and the flat's outermost columns lie a shade darker, where it meets the next (`flat` its width
    on the octagon, if given).
    """
    c = shell_face(w, h, joints).getpixel((min(max(x, 0), w - 1), min(max(y, 0), h - 1)))[:3]
    if flat is not None and flat_edge(x + (32 - w) // 2, flat) < 1:
        c = C.dim(c, 0.88)
    return c


def flat_edge(x, w, size=32):
    """How far texel column x is from the nearer edge of a flat of an eight-sided body w across (the flat's design centred
    across a texture `size` wide), in pixels."""
    return w * R.T8 / 2 - abs(x + 0.5 - size / 2)


def stone_brick():
    """Stone Bricks, as the blocks the hearth's and stove's plinths are built of."""
    return painted(16, 16, lambda x, y: stone_at(x, y, seed=3))


def patch_grid(seed, size=16, dark=0.27, light=0.73):
    """
    The steel column's clean patches (gen_column.patches, 0.105.0, Taran: "make the old texture more stylized instead of
    realistic"), on a square `size` across: smooth noise that tiles, cut into three levels (-1, 0, 1) and cleaned of
    lone pixels (a pixel unlike all four of its neighbours takes the commonest of theirs, twice over).
    """
    n = C.periodic_noise(random.Random(seed), ((8, 0.6), (4, 0.4)), size)
    g = [[(-1 if n[y][x] < dark else 1 if n[y][x] > light else 0) for x in range(size)] for y in range(size)]
    for _ in range(2):
        out = [row[:] for row in g]
        for y in range(size):
            for x in range(size):
                near = [g[(y + dy) % size][(x + dx) % size] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))]
                if g[y][x] not in near:
                    out[y][x] = max(set(near), key=near.count)
        g = out
    return g


PATCHES = []
# the furnace's and stove's plate: a tone of the Steel Casing's palette, and how far a patch lies off it (since 0.105.0
# lighter than 0.104.0's 0.4, which read near black on the smooth parts' darker sides)
PLATE_TONE, PATCH_STEP = 0.55, 0.09


def plate(x, y):
    """
    A pixel of the furnace's steel: plate in the Steel Casing's palette with a few clean patches a little lighter or
    darker, drawn as the steel column is since 0.105.0, so the plant's steel is one family.
    """
    if not PATCHES:
        PATCHES.extend(patch_grid(4401))
    return steel_tone(PLATE_TONE + PATCH_STEP * PATCHES[y % 16][x % 16])


def rivet_at(x, row, middle, half):
    """
    How a texel of a flat `half` either side of its middle (texture column `middle`) is lit if a rivet is there, or
    None: a column of rivets two pixels in from each edge, every four pixels, each drawn as the steel column's are (its
    head lit, a half-lit pixel right of it, its shadow under it).
    """
    if row % 4 not in (1, 2):
        return None
    for head in (math.floor(middle - half) + 2, math.ceil(middle + half) - 4):
        if row % 4 == 1 and x == head:
            return 1.3
        if row % 4 == 1 and x == head + 1:
            return 0.8
        if row % 4 == 2 and x == head:
            return 0.1
    return None


# a band round the furnace, its rows from its top: lit along its edge, its face, riveted every four pixels, and its
# underside in shadow; the plate under it in its shadow too (0.105.0: the stack's bands, as Claude's "A1" drew them,
# at every other ring, so the stack doesn't read as a pile of barrels)
BAND = (1.2, 0.72, 0.05)


def band_at(row, x):
    """A pixel of a band, `row` rows down from its top (0 to 2)."""
    t = BAND[row]
    if row == 1 and (x - 1) % 4 == 0:
        t = 1.35
    elif row == 2 and (x - 2) % 4 == 0:
        t = -0.05
    return steel_tone(t)


STRIP = []


def pipe_strip(across, along):
    """
    A pixel of the Steel Pipe's own side, as the block draws its pipe (Create's sheet, steel_pipes.png, its plain strip:
    eight pixels across the pipe, sixteen along it), so the bosh's pipes and the bustle pipe are the pipes they form from.
    """
    if not STRIP:
        img = Image.open(G.asset('textures', 'block', 'steel_pipes.png')).convert('RGB')
        STRIP.extend([[img.getpixel((a, b)) for b in range(16)] for a in range(8)])
    return STRIP[min(7, max(0, across))][along % 16]


SIZE = (32, 32)


# the flange round the bosh's foot, standing on the hearth's top as wide as its jacket: its pipes' foot ring
BOSH_FLANGE = 1


def bosh_shape():
    """The bosh: the flange round its foot, and the bosh swelling from it up to the belly."""
    return O.Revolved([(0, JACKET / 2), (BOSH_FLANGE, JACKET / 2), (BOSH_FLANGE, BOSH_FOOT / 2), (16, BELLY / 2)])


def bustle_shape():
    """The bustle pipe, bent round the bosh in eight runs: its underside, outside and top (its inside is in the
    bosh)."""
    lo, hi = BUSTLE
    inner, outer = BUSTLE_MIDDLE - 4, BUSTLE_MIDDLE + 4
    return O.Revolved([(lo, inner), (lo, outer), (hi, outer), (hi, inner)])


def ring_profile(course):
    """A stack ring, narrowing up it, `course` rings up the stack."""
    return [(0, ring_width(course) / 2), (16, ring_width(course + 1) / 2)]


def cap_shape(r, y=16):
    """The flat top of a smooth part r from its axis, where nothing stands on it yet."""
    return O.Revolved([(y, r), (y, 0)])


def bosh_side():
    """
    The bosh's flats: Steel Pipes, as the ring it forms from, standing side by side round it, each the Steel Pipe's own
    side, with a flange round their tops under the stack, lit along its top and shadowed under it; in the bustle pipe's
    shadow just under it.
    """
    shape = bosh_shape()
    rise = shape.length - shape.slant[2]

    def paint(i, j, along, inset, x):
        if i < 2:
            # the flange round its foot: its face, and its top lit where it shows round the pipes
            return C.dim(pipe_strip(3, x), 0.8 if i == 0 else 1.15)
        y = BOSH_FLANGE + along * (16 - BOSH_FLANGE) / rise
        row = 15 - min(15, int(y))
        c = pipe_strip((x - 8) % 8, row)
        k = 1.15 if row == 0 else 0.7 if row == 1 else 0.7 if BUSTLE[0] - 1 <= y < BUSTLE[0] else 1.0
        return C.dim(c, k)
    return facet(shape, SIZE, paint)


def bosh_top():
    """The bosh's top, where nothing stands on it yet: its pipes' flanges, lit at its edge."""
    def paint(i, j, along, inset, x):
        return pipe_strip(3 if along < 1 else 6, x) if along < 3 else shade(BURDEN, 1)
    return facet(cap_shape(BELLY / 2), SIZE, paint)


def bustle():
    """
    The bustle pipe, in the Steel Pipe's own colours, shaded as the round pipe it is: lit along its upper outside, where
    its top turns down, and darkening down its outside to its underside; a flange where each of its eight runs meets the
    next, lit along its edge.
    """
    lit = sorted((pipe_strip(a, 4) for a in range(8)), key=sum)  # its eight shades, darkest first
    outside = (7, 6, 6, 5, 4, 3, 2, 1)  # top down

    def paint(i, j, along, inset, x):
        k = min(7, int(along))
        if i == 0:
            c = lit[1]
        elif i == 1:
            c = lit[outside[7 - k]]
        else:
            c = lit[(7, 7, 6, 6, 5, 4, 3, 3)[k]]
        if inset < 1:
            return lit[7]
        return C.dim(c, 0.72) if inset < 2 else c
    return facet(bustle_shape(), SIZE, paint)


def stack_side(course, stone):
    """
    A stack ring's flats, `course` rings up: on those facing the sides Stone Bricks (stone), as the blocks built into it
    there; on its corners the furnace's steel, as the casing built into it there, its plate running on from ring to
    ring, riveted down both edges where it binds the stone. Every other ring has a band round its top, binding the
    whole.
    """
    shape = O.Revolved(ring_profile(course))
    banded = course % 2 == 1

    def paint(i, j, along, inset, x):
        row = 15 - min(15, int(along * 16 / shape.length))
        if banded and row < len(BAND):
            return band_at(row, x)
        if stone:
            c = stone_at(x, row, seed=x // 16 + 3 * course)
        else:
            t = rivet_at(x, row, SIZE[0] / 2, shape.half_width(along))
            c = plate(x, row) if t is None else steel_tone(t)
        return C.dim(c, 0.8) if banded and row == len(BAND) else c
    return facet(shape, SIZE, paint)


def ring_top():
    """A stack ring's top, where nothing stands on it yet: the casing's frame round its edge, the stone inside it, and
    what is charged in it in the middle; the same for every ring, painted in from its edge."""
    def paint(i, j, along, inset, x):
        if along < 1:
            return steel_tone(1.1)
        if along < 2:
            return steel_tone(0.55)
        if along < 5:
            return stone_at(x, j, 1 if along < 3 else 0, seed=5)
        return shade(BURDEN, 1 + (1 if (x * 5 + j * 3) % 7 == 0 else 0))
    return facet(cap_shape(BELLY / 2), SIZE, paint)


def top_cone(course):
    """
    The top's cone on the ring of course `course`: the furnace's steel, in two courses of plate up its slant, the upper
    lapping over the lower, riveted along its edge; lit along its top edge; its flat top round the hopper's foot, lit;
    and where the ring under it has no band round its top, a band round its foot instead, so one binds the stack's top
    whatever ring it ends on.
    """
    shape = O.Revolved(top_cone_profile(course))
    slant = shape.slant[1]
    lap = int(slant / 2)

    def paint(i, j, along, inset, x):
        if i == 1:
            return steel_tone(0.95)
        if along > slant - 1:
            return steel_tone(1.15)
        if course % 2 == 0 and along < len(BAND):
            return band_at(len(BAND) - 1 - int(along), x)
        if int(along) == lap:
            return steel_tone(1.3 if (x - 1) % 4 == 0 else 1.0)
        if int(along) == lap - 1:
            return steel_tone(0.15)
        return plate(x, j)
    return facet(shape, SIZE, paint)


def stove_profile():
    """
    The stove's eight-sided body from its plinth up, its (y, r) and what each segment of it is, for painting: plate,
    with a pair at each block's foot so each layer's block can draw its own part (gen_obj's above and below); each band,
    a step out, its face and a step back; the cone up to its flat top ring; and the vent, its lip and its mouth.
    """
    profile, kinds = [(STOVE_PLINTH, STOVE_R)], []

    def to(y, r, kind):
        profile.append((y, r))
        kinds.append(kind)
    stops = [(y, None) for y in range(16, 16 * (STOVE_LAYERS - 1) + 1, 16)] + [(b0, b1) for b0, b1 in STOVE_BANDS]
    for y, band_top in sorted(stops):
        to(y, STOVE_R, 'plate')
        if band_top is not None:
            to(y, STOVE_R + STOVE_BAND_OUT, 'band_under')
            to(band_top, STOVE_R + STOVE_BAND_OUT, 'band')
            to(band_top, STOVE_R, 'band_over')
    foot = profile[-1][0]
    to(foot + STOVE_CONE, STOVE_CONE_TOP, 'cone')
    to(foot + STOVE_CONE, STOVE_VENT, 'cone_top')
    to(STOVE_VENT_TOP - 1, STOVE_VENT, 'vent')
    to(STOVE_VENT_TOP - 1, STOVE_VENT + 0.75, 'lip_under')
    to(STOVE_VENT_TOP, STOVE_VENT + 0.75, 'lip')
    to(STOVE_VENT_TOP, 0, 'mouth')
    return profile, kinds


# the stove's texture: one flat's drawing, which every flat shows (gen_obj's FACET), and once up the body; its clean
# patches from a grid as tall as it, so they don't repeat up it, lighter ones only (darker ones read as stains, 0.105.0)
STOVE_BODY_SIZE = (16, 128)
STOVE_PATCHES = []


def stove_plate(x, row):
    """A pixel of the stove's plate: the furnace's, its patches not repeating up the body."""
    if not STOVE_PATCHES:
        STOVE_PATCHES.extend(patch_grid(4407, STOVE_BODY_SIZE[1]))
    return steel_tone(PLATE_TONE + PATCH_STEP * max(0, STOVE_PATCHES[row % 128][x % 128]))


def stove_shape():
    return O.Revolved(stove_profile()[0], STOVE_SIDES, mode=O.FACET)


def stove_body():
    """
    A flat of the stove's body, drawn as the furnace's steel is, so the stove and the furnace read as one plant: plate
    in its clean patches, darker where each flat turns from the next (no rivets down the flats: a column on every flat read
    as dice); a lap at each of STOVE_LAPS, as the furnace's top is lapped (the plate above's edge lit and riveted, its
    shadow under it); each band lit along its top and riveted round its face, its shadow on the plate under it; the cone in two
    courses lapped and riveted, as the furnace's top is, lit along its top edge; the vent steel pipe, lit round its lip,
    dark down its mouth.
    """
    shape = stove_shape()
    kinds = stove_profile()[1]
    w, h = STOVE_BODY_SIZE
    under = {b0 - 1 for b0, _ in STOVE_BANDS}
    cone = kinds.index('cone')
    cone_slant = shape.slant[cone + 1] - shape.slant[cone]
    cone_lap = int(cone_slant / 2)
    middle = w / 2

    def body(x, y, inset, half):
        """The body's plate at height y (pixels up), texel column x, inset pixels in from the flat's edge."""
        row = int(y)
        for lap in STOVE_LAPS:
            d = lap - row  # rows under the lap's edge: the plate above's edge, lit and riveted, then its shadow
            if d == 0:
                return steel_tone(1.3 if (x - 1) % 4 == 0 else 1.0)
            if d == 1:
                return steel_tone(0.15)
            if d == 2:
                return C.dim(stove_plate(x, row), 0.84)
        c = stove_plate(x, row)
        if row in under:
            c = C.dim(c, 0.8)
        if inset < 1:
            c = C.dim(c, 0.88)
        return c

    def at(x, trow):
        s = min(max(h - trow - 0.5, 0.01), shape.length - 0.01)
        i = max(k for k in range(len(shape.profile) - 1) if shape.slant[k] <= s)
        along = s - shape.slant[i]
        kind = kinds[i]
        half = shape.half_width(s)
        inset = half - abs(x + 0.5 - middle)
        if kind == 'plate':
            return body(x, shape.y_at(s), inset, half)
        if kind == 'band_under':
            return steel_tone(0.3)
        if kind == 'band':
            return band_at(0 if along >= 1 else 1, x)
        if kind == 'band_over':
            return steel_tone(1.0)
        if kind == 'cone':
            if along > cone_slant - 1:
                return steel_tone(1.15)
            if int(along) == cone_lap:
                return steel_tone(1.3 if (x - 1) % 4 == 0 else 1.0)
            if int(along) == cone_lap - 1:
                return steel_tone(0.15)
            c = stove_plate(x, trow)
            return C.dim(c, 0.88) if inset < 1 else c
        if kind == 'cone_top':
            return steel_tone(0.95)
        if kind == 'vent':
            return shade(PIPE, 4)
        if kind == 'lip_under':
            return shade(PIPE, 2)
        if kind == 'lip':
            return shade(PIPE, 6)
        return mouth(STOVE_VENT + 0.75 - along, STOVE_VENT, throat=0)
    return painted(w, h, at)


def peephole():
    """A peephole's glass while nothing burns behind it: dark, a glint at its corner."""
    return painted(16, 16, lambda x, y: shade(PIPE, 3 if (x, y) == (7, 7) else 0))


def hearth_side():
    """
    The hearth's jacket, the ring of Steel Casing it forms from, in the rows its flats share (row 0 at its top, 24 rows
    down to the plinth): the furnace's steel, a joint under its band and another where its two blocks meet (row 16).
    """
    return painted(32, 32, lambda x, y: shell_at(x - 8, y, 16, 24, (0, 16), JACKET))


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
    The front of a stone arch `width` across and `height` tall, from the texture's top left: an opening (x0, x1, y0, y1
    in pixels from the arch's left and foot) with a rounded top, ringed by a course of voussoirs on end, each lit along
    its outer edge and a dark joint between, and in it the clay plug, glowing at its heart while the furnace burns; round
    it, Stone Bricks. The arch is the same either way round.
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
            # the plug, set back in the arch: in its shadow along its top
            return shade(CLAY, 0 if fy > y1 - 2 else 1 if fy > y0 + 1 else 2)
        ring = x0 - 2 <= fx < x1 + 2 and y0 <= fy < y1 + 2 and not (fy >= y1 + 1 and (fx < x0 - 1 or fx >= x1 + 1))
        if ring:
            # the voussoirs: up the sides they stand two pixels wide, over the top two pixels tall, a joint every third
            side = fx < x0 or fx >= x1
            along = int(fy) if side else int(fx)
            if along % 3 == 2:
                return shade(STONE, 1)
            outer = fx < x0 - 1 or fx >= x1 + 1 or fy >= y1 + 1
            return shade(STONE, (6 if along % 3 == 0 else 5) if outer else 3)
        return stone_at(x, y, seed=7)
    return painted(32, 32, at)


def cap(w, colour_at=None, size=None, pal=STEEL):
    """The top or foot of an eight-sided body w across its flats, cut to an octagon: metal of the palette, lit at its outer
    edge where it shows round what stands on it."""
    img = R.sheet(size or R.size_for(w))
    lit_at = len(pal) - 2
    R.octagon_mask(img, w, colour_at or (lambda x, y, depth, lit: shade(pal, (lit_at if lit > 0 else lit_at - 3)
                                                                        if depth < 1 else lit_at - 2)))
    return img


def facet(shape, size, paint):
    """
    A texture for a smooth shape (gen_obj's FACET: one flat's drawing, which every flat shows), painted by where on the
    profile each texel is: paint(i, j, along, inset, x) gives the colour of the texel `along` pixels up the profile's
    segment i (from its first pair; j its row so, counted from 0) and `inset` pixels in from the edge of its flat.
    Texels past the shape's top or foot take the nearest row's colour, so nothing round a flat's edge shows through.
    """
    w, h = size

    def at(x, y):
        s = min(max(h - y - 0.5, 0.01), shape.length - 0.01)
        i = max(k for k in range(len(shape.profile) - 1) if shape.slant[k] <= s)
        along = s - shape.slant[i]
        return paint(i, int(along), along, shape.half_width(s) - abs(x + 0.5 - w / 2), x)
    return painted(w, h, at)


def mouth(radius, rim, pal=PIPE, lit=6, throat=1):
    """An open mouth seen from above, `radius` from its middle: its lip lit out past `rim`, its throat dark inside."""
    return shade(pal, lit if radius > rim else throat)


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


def textures():
    save(stone_brick(), 'stone_brick')
    for course in range(MAX_RINGS):
        save(stack_side(course, True), f'stack_stone_{course}')
        save(stack_side(course, False), f'stack_casing_{course}')
        save(top_cone(course), f'top_cone_{course}')
    save(ring_top(), 'ring_top')
    save(bosh_side(), 'bosh_side')
    save(bosh_top(), 'bosh_top')
    save(bustle(), 'bustle')
    save(hearth_side(), 'hearth_side')
    save(stove_body(), 'stove_body')
    save(peephole(), 'peephole')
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
    # the jacket's top its casing's, the converter's its steel
    for w, pal in ((JACKET, CASING), (VESSEL_BODY[0], STEEL), (VESSEL_SHOULDER[0], STEEL)):
        save(cap(w, pal=pal), f'cap_{w}')
    save(converter_shell(), 'converter_shell')
    save(mouth_ring(), 'mouth')
    save(lining(), 'lining')
    save(mouth_floor(), 'mouth_floor')
    G.save_png(G.create_item_texture('ingot', PIG_IRON_SHADES), G.asset('textures', 'item', 'pig_iron.png'))
    import gen_chem_items  # the carbon black a shut stove cracks out of methane (0.142.0), a heap of powder
    G.save_png(gen_chem_items.texture('carbon_black'), G.asset('textures', 'item', 'carbon_black.png'))


# ------------------------------------------------------------------------------------------------ geometry

face = R.face
element = R.element
tiled = A.tiled
shifted = A.shifted


def octagon(w, y0, y1, texture, centre, row_top=None, top=None, bottom=None, size=32, light=False, inward=False):
    """
    An eight-sided body w across its flats from y0 to y1 round `centre` (x, z), each flat mapped from `texture`'s rows,
    row 0 at the height row_top (y1 unless told), the design centred across it; top and bottom are faces for its ends.
    `texture` may be a pair: one for the flats facing the sides and one for those on the corners.
    """
    rt = y1 if row_top is None else row_top

    def flat(i, s):
        return face(texture if isinstance(texture, str) else texture[i % 2], R.facet_uv(s, y0, y1, rt, size))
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
    out = box((0, 0, 0), (48, 8, 48), '#stone_brick')
    out += octagon(JACKET, 8, 16, '#jacket', MIDDLE, row_top=32)
    return out


def hearth_upper(lit):
    """The hearth's upper layer: the rest of the jacket under its band, the taphole's arch on its front and the slag
    notch's arch on its west, each a stone arch with its clay plug, the taphole's glowing while it burns."""
    out = octagon(JACKET, 16, 32, '#jacket', MIDDLE, row_top=32, top=R.cap_face('#cap_jacket', JACKET))
    # each arch is a box of stone brick, tiled as the rest, with its face drawn on a face of no thickness in front
    (ax0, ay0, az0), (ax1, ay1, az1) = ARCH
    out += box((ax0, ay0, az0), (ax1, ay1, az1), '#stone_brick', 'ewu')
    out.append(element((ax0, ay0, az0), (ax1, ay1, az0), {
        'north': face('#taphole_lit' if lit else '#taphole', [0, 0, (ax1 - ax0) / 2, (ay1 - ay0) / 2])}))
    (nx0, ny0, nz0), (nx1, ny1, nz1) = NOTCH_ARCH
    out += box((nx0, ny0, nz0), (nx1, ny1, nz1), '#stone_brick', 'nsu')
    out.append(element((nx0, ny0, nz0), (nx0, ny1, nz1), {
        'west': face('#notch', [0, 0, (nz1 - nz0) / 2, (ny1 - ny0) / 2])}))
    if lit:
        # the taphole's plug glows in the dark: its opening again over the arch, lit, its top corners left out as the
        # opening's are rounded
        x0, x1, y0, y1 = TAPHOLE
        z = az0 - 0.1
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
    The eight tuyeres, a steel stock down from the bustle pipe's middle on each flat of the bosh, standing just off it,
    its peephole low on its outer face, glowing while the furnace burns: four on the flats facing the sides, and four
    turned 45 degrees on those between (BlastFurnaceSection.TUYERES are just out from the peepholes).
    """
    out = []
    c, w = MIDDLE[0], TUYERE_WIDE
    lo, hi = TUYERE_FOOT, BUSTLE[0]
    mid = TUYERE_FROM + w / 2
    sides = {s: face('#steel', [4, 4, 6, 9]) for s in ('north', 'south', 'east', 'west', 'down')}
    texture = '#glow' if lit else '#peephole'
    eps = 0.1  # the peephole stands this proud of the stock's face: any closer and it flickers

    def stock(cx, cz, out_face, angle=0):
        frm, to = (cx - w / 2, lo, cz - w / 2), (cx + w / 2, hi, cz + w / 2)
        out.append(element(frm, to, sides, angle, origin=(cx, cz)))
        x0, x1, z0, z1 = frm[0], to[0], frm[2], to[2]
        y0, y1 = lo + 0.5, lo + 2.5
        g = {'north': ((x0 + 0.5, y0, z0 - eps), (x1 - 0.5, y1, z0 - eps)),
             'south': ((x0 + 0.5, y0, z1 + eps), (x1 - 0.5, y1, z1 + eps)),
             'west': ((x0 - eps, y0, z0 + 0.5), (x0 - eps, y1, z1 - 0.5)),
             'east': ((x1 + eps, y0, z0 + 0.5), (x1 + eps, y1, z1 - 0.5))}[out_face]
        out.append(element(g[0], g[1], {out_face: face(texture, [6, 6, 10, 10])}, angle, light=lit, origin=(cx, cz)))

    for out_face, (dx, dz) in (('north', (0, -1)), ('east', (1, 0)), ('south', (0, 1)), ('west', (-1, 0))):
        stock(c + dx * mid, c + dz * mid, out_face)
    # the turned ones: a stock turned about its own middle to face along the diagonal, its north face out to the
    # north-west or north-east, its south face to the south-east or south-west
    for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        stock(c + sx * mid / math.sqrt(2), c + sz * mid / math.sqrt(2), 'north' if sz < 0 else 'south',
              45 if sx == sz else -45)
    return out


def bosh_shapes():
    """The bosh's smooth shapes: the bosh, its top where nothing stands on it yet, and the bustle pipe round it."""
    at = (MIDDLE[0], 0, MIDDLE[1])
    return [(bosh_shape(), at, 'bosh', SIZE, None), (cap_shape(BELLY / 2), at, 'bosh_top', SIZE, None),
            (bustle_shape(), at, 'bustle', SIZE, None)]


def ring_shapes(course):
    """A stack ring's smooth shapes, `course` rings up: stone on its flats facing the sides, casing on its corners, its
    top where nothing stands on it yet."""
    at = (MIDDLE[0], 0, MIDDLE[1])
    profile = ring_profile(course)
    return [(O.Revolved(profile, flats=(0, 2, 4, 6)), at, 'stone', SIZE, None),
            (O.Revolved(profile, flats=(1, 3, 5, 7)), at, 'casing', SIZE, None),
            (cap_shape(ring_width(course + 1) / 2), at, 'top', SIZE, None)]


def top_shapes(course):
    """The top's smooth shape (0.53.6; since 0.78.0 its cone alone), on the ring of course `course`: (shape, where its
    axis stands, its material, its texture's size, which way it lies if it lies on its side)."""
    return [(O.Revolved(top_cone_profile(course)), (MIDDLE[0], 0, MIDDLE[1]), 'cone', SIZE, None)]


def hopper():
    """The hopper on the top's cone: a Hopper's bowl, its floor and four walls, each face mapped as vanilla maps its own
    (the texture under where it stands): its walls' tops `top`, their sides and the floor's `side`, and the floor's top
    and underside `inside`."""
    floor, *walls = HOPPER_BOWL
    out = box(*floor, {'n': '#side', 's': '#side', 'w': '#side', 'e': '#side', 'u': '#inside', 'd': '#inside'})
    for n, (frm, to) in enumerate(walls):
        out += box(frm, to, {k: '#side' for k in 'nsew'} | {'u': '#top'}, 'nsewu' if n < 2 else 'nsu')
    return out


def duct():
    """A duct out of the top's north middle, in that block's pixels, where a pipe joins it: a square steel duct from
    inside the cone and the hopper's side out to the block's face, and a flange round its end that the pipe's meets."""
    out = box(*DUCT, '#steel', 'newud')
    out += box(*DUCT_FLANGE, '#steel', 'nsewud')
    return out


SECTION_TEXTURES = {
    'particle': tex('stone_brick'), 'stone_brick': tex('stone_brick'),
    'jacket': tex('hearth_side'), 'cap_jacket': tex(f'cap_{JACKET}'), 'taphole': tex('taphole'),
    'taphole_lit': tex('taphole_lit'), 'notch': tex('notch'), 'steel': tex('steel'),
    'sand': tex('sand'), 'glow': tex('glow'), 'peephole': tex('peephole'),
}
# the smooth shapes' textures, by their materials: the bosh's, each ring's and the top's on each ring
BOSH_SHAPE_TEXTURES = {'particle': tex('bosh_side'), 'bosh': tex('bosh_side'), 'bosh_top': tex('bosh_top'),
                       'bustle': tex('bustle')}


def ring_textures(course):
    return {'particle': tex('stone_brick'), 'stone': tex(f'stack_stone_{course}'),
            'casing': tex(f'stack_casing_{course}'), 'top': tex('ring_top')}


def top_shape_textures(course):
    return {'particle': tex(f'top_cone_{course}'), 'cone': tex(f'top_cone_{course}')}


# the top's boxes: its hopper, a Hopper's own textures, and its ducts
TOP_TEXTURES = {'particle': tex('top_cone_0'), 'top': 'minecraft:block/hopper_top',
                'side': 'minecraft:block/hopper_outside', 'inside': 'minecraft:block/hopper_inside', 'steel': tex('steel')}


# the stove, in its own pixels: 32 across

STOVE_MIDDLE = (16, 16)


def stove_base(lit):
    """The stove's foot: its plinth, its burner on the front with a peephole that glows while it burns, and flanges
    either side where the gas and air mains would meet it. Its body is smooth (stove_shapes)."""
    out = box((0, 0, 0), (32, STOVE_PLINTH, 32), '#stone_brick')
    (bx0, by0, bz0), (bx1, by1, bz1) = BURNER
    out += box((bx0, by0, bz0), (bx1, by1, bz1), '#steel', 'newud')
    out += box((14, by1, -2), (18, by1 + 3, 2.5), '#steel', 'newu')
    (px0, py0), (px1, py1) = PEEPHOLE
    out.append(element((px0, py0, bz0 - 0.1), (px1, py1, bz0 - 0.1),
                       {'north': face('#glow' if lit else '#peephole', [6, 6, 10, 10])}, light=lit))
    out += box((30, STOVE_PLINTH + 1, 12), (32, STOVE_PLINTH + 7, 20), '#steel', 'nsewud')
    out += box((0, STOVE_PLINTH + 1, 12), (2, STOVE_PLINTH + 7, 20), '#steel', 'nsewud')
    return out


def stove_shapes(layer=None):
    """The stove's eight-sided body, bands, cone and vent, about its axis; the part of it a layer's block draws, if given
    (each layer is drawn by the block at its north-west corner however the stove faces, its axis at that block's
    corner, since a blockstate can't turn an OBJ model's shading)."""
    cut = () if layer is None else ((16 * layer, 16 * layer + 16 if layer < STOVE_LAYERS - 1 else None),)
    return [(stove_shape(), (STOVE_MIDDLE[0], 0, STOVE_MIDDLE[1]), 'body', STOVE_BODY_SIZE, None, *cut)]


STOVE_TEXTURES = {
    'particle': tex('stove_body'), 'stone_brick': tex('stone_brick'), 'steel': tex('steel'), 'glow': tex('glow'),
    'peephole': tex('peephole'),
}
STOVE_SHAPE_TEXTURES = {'particle': tex('stove_body'), 'body': tex('stove_body')}


# the converter, in its own block's pixels

def cradle():
    """
    The converter's cradle, as the block draws it facing north: a base plate and two stands of Create's industrial iron;
    the west one holds the drive shaft's bearing, open where the shaft's end turns in it, and the east one the wind box,
    where a fan or a pipe meets its side. Its intake, a panel 0.1 proud of that side and wider than the stand, is gone
    since 0.86.0 (Taran: "Remove the extra plane on the left side of the bessemer converter").
    """
    out = box((1, 0, 1), (15, 2, 15), '#iron')
    # the west stand, round the shaft's bearing
    out += box((0, 0, 5), (2, 6, 11), '#iron', 'nsewu')
    out += box((0, 10, 5), (2, 11, 11), '#iron', 'nsewu')
    out += box((0, 6, 5), (2, 10, 6), '#iron', 'nsew')
    out += box((0, 6, 10), (2, 10, 11), '#iron', 'nsew')
    # the east stand and its wind box
    out += box((14, 0, 5), (16, 11, 11), '#iron', 'nsewu')
    # the wind box's top a little under the vessel's (y 11), which stands over it upright
    out += box((13, 5, 5.5), (14, 10.9, 10.5), '#steel', 'nswu')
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
    # the floor inside its mouth, cut to the nose's octagon, 0.1 over the shoulder's top (closer flickers)
    out.append(element((8 - w / 2, y0 + 0.1, nose - w / 2), (8 + w / 2, y0 + 0.1, nose + w / 2),
                       {'up': R.cap_face('#mouth_floor', w)}))
    # the trunnions, either side, and the collar round the body they are set in; their ends stop 0.1 inside the
    # stands' faces, as ends flush with them flicker (the east one's inner end is in the collar)
    out += box((0.1, 6.5, 6.5), (2, 9.5, 9.5), '#steel', 'nsewud')
    out += box((14.1, 6.5, 6.5), (15.9, 9.5, 9.5), '#steel', 'nsewud')
    out += box((1.5, 6, 6), (14.5, 10, 10), '#steel', 'ewud')
    return out


CONVERTER_TEXTURES = {
    'particle': tex('converter_shell'), 'iron': INDUSTRIAL_IRON, 'steel': tex('steel'),
    'shell': tex('converter_shell'), 'cap_body': tex(f'cap_{VESSEL_BODY[0]}'),
    'cap_shoulder': tex(f'cap_{VESSEL_SHOULDER[0]}'), 'lining': tex('lining'), 'mouth': tex('mouth'),
    'mouth_floor': tex('mouth_floor'),
}

BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}


def model(name, elements, textures):
    G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'),
                 {**BASE, 'textures': textures, 'elements': elements})


# a shape laid on its side, its axis out of the way it lies: its upright axis turned to point that way, its flats round
# it (the one that faced north faces down)
LAID = {'north': lambda x, y, z: (x, z, -y), 'east': lambda x, y, z: (y, z, x), 'south': lambda x, y, z: (-x, z, y),
        'west': lambda x, y, z: (-y, z, -x)}


def write_obj(location, shapes, frame=(0, 0, 0), colours=True, transform=None):
    """
    Writes smooth shapes as one OBJ file at `location` ('block/blast_furnace/top' for
    models/block/blast_furnace/top.obj), in the frame of the block that draws them (its corner in the drawing's
    pixels, as framed() takes), with a material library beside it naming each material's texture after it (a model's
    textures give them). Each shape is (shape, where its foot's axis stands (x, y, z) in the drawing's pixels, its
    material, its texture's size, the way it lies on its side or None, and if it is cut to the part between two heights,
    (above, below), gen_obj's, either None for no cut). gen_obj writes each upright about its own axis;
    here it is laid down if it lies, its normals and the shading baked from them turned with it, and moved into place.
    transform: a last move of each vertex in pixels, for an item drawn at another size. Returns the model's location.
    """
    path = G.asset('models', *location.split('/')) + '.obj'
    lib = os.path.basename(path)[:-4] + '.mtl'
    lines = ['# made by tools/gen_blast_furnace.py with tools/gen_obj.py', f'mtllib {lib}']
    count = 0
    with tempfile.TemporaryDirectory() as tmp:
        for n, (shape, at, material, size, laid, *cut) in enumerate(shapes):
            part = os.path.join(tmp, f'{n}.obj')
            above, below = cut[0] if cut else (None, None)
            shape.write(part, size, centre=(0, 0), foot=0, colours=colours, material=material, above=above,
                        below=below)
            with open(part) as f:
                written = f.read().splitlines()
            turn = LAID[laid] if laid else (lambda x, y, z: (x, y, z))
            normals = []
            lines.append(f'o {material}_{n}')
            for line in written:
                kind, *v = line.split(' ')
                if kind == 'v':
                    p = turn(*(float(c) * 16 for c in v))
                    p = tuple(p[k] + at[k] - frame[k] for k in range(3))
                    if transform:
                        p = transform(p)
                    lines.append('v %.6f %.6f %.6f' % tuple(c / 16 for c in p))
                elif kind == 'vn':
                    normals.append(turn(*(float(c) for c in v)))
                    lines.append('vn %.6f %.6f %.6f' % normals[-1])
                elif kind == 'vt':
                    lines.append(line)
            if colours:
                for normal in normals:
                    c = O.shade(*normal)
                    lines.append('vc %.4f %.4f %.4f 1' % (c, c, c))
            lines.append(f'usemtl {material}')
            for line in written:
                if line.startswith('f '):
                    lines.append('f ' + ' '.join('/'.join(str(int(i) + count) for i in corner.split('/'))
                                                 for corner in line.split()[1:]))
            count += sum(1 for line in written if line.startswith('v '))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        f.write('\n'.join(lines) + '\n')
    with open(os.path.join(os.path.dirname(path), lib), 'w') as f:
        f.write('# made by tools/gen_blast_furnace.py: each material takes the texture its model names after it\n')
        for material in dict.fromkeys(shape[2] for shape in shapes):
            f.write(f'newmtl {material}\nmap_Kd #{material}\n')
    return f'esoterra_core:models/{location}.obj'


def smooth_model(name, shapes, textures, frame):
    """A block model of smooth shapes, drawn by the block whose corner is at `frame` in the drawing's pixels."""
    G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'),
                 O.obj_model(write_obj(f'block/blast_furnace/{name}', shapes, frame), textures))


def item_model(name, elements, textures, k, centre, middle, gui, turn=225, shapes=None, shape_textures=None):
    """A section's item: the whole of it shrunk by k about its middle, which goes to the middle of the block; its smooth
    shapes, if it has any, from an OBJ copy of them shrunk the same way, lit by their normals as items are."""
    small = shifted(R.scaled(elements, k, (centre[0], 0, centre[1])), 8 - centre[0], 0, 8 - centre[1])
    for e in small:
        for v in e['from'] + e['to']:
            assert -16 <= v <= 32, (name, e)
    display = R.display(k, middle, gui, turn)
    boxes = {**BASE, 'textures': textures, 'elements': R.untinted(small)}
    if not shapes:
        G.write_json(G.asset('models', 'item', name + '.json'), {**boxes, 'display': display})
        return

    def transform(p):
        x, y, z = p
        return 8 + (x - centre[0]) * k, y * k, 8 + (z - centre[1]) * k
    smooth = O.obj_model(write_obj(f'item/{name}', shapes, colours=False, transform=transform), shape_textures,
                         item=True)
    if not elements:
        G.write_json(G.asset('models', 'item', name + '.json'), {**smooth, 'display': display})
        return
    G.write_json(G.asset('models', 'item', name + '.json'), {
        'loader': 'forge:composite', 'textures': {'particle': textures['particle']},
        'children': {'boxes': boxes, 'smooth': smooth}, 'display': display})


def models():
    lower, upper, upper_lit = hearth_lower(), hearth_upper(False), hearth_upper(True)
    model('hearth_lower', framed(lower, FRAMES[FOOT]), SECTION_TEXTURES)
    model('hearth_upper', framed(upper, FRAMES[CORE]), SECTION_TEXTURES)
    model('hearth_upper_lit', framed(upper_lit, FRAMES[CORE]), SECTION_TEXTURES)
    model('hearth_runner', framed(runner(), FRAMES[FRONT]), SECTION_TEXTURES)
    model('hearth_notch', framed(notch_trough(), FRAMES[WEST]), SECTION_TEXTURES)
    model('bosh', framed(tuyere_boxes(False), FRAMES[FOOT]), SECTION_TEXTURES)
    model('bosh_lit', framed(tuyere_boxes(True), FRAMES[FOOT]), SECTION_TEXTURES)
    smooth_model('bosh_smooth', bosh_shapes(), BOSH_SHAPE_TEXTURES, FRAMES[FOOT])
    for course in range(MAX_RINGS):
        smooth_model(f'stack_{course}', ring_shapes(course), ring_textures(course), FRAMES[FOOT])
        smooth_model(f'top_{course}', top_shapes(course), top_shape_textures(course), FRAMES[FOOT])
    model('top_hopper', framed(hopper(), FRAMES[FOOT]), TOP_TEXTURES)
    model('top_duct', duct(), TOP_TEXTURES)
    # every other block draws nothing, but crumbles as its section does
    for name, particle in (('part', 'stone_brick'), ('stove_part', 'stove_body')):
        G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'), {'textures': {'particle': tex(particle)}})

    model('stove_base', stove_base(False), STOVE_TEXTURES)
    model('stove_base_lit', stove_base(True), STOVE_TEXTURES)
    for layer in range(STOVE_LAYERS):
        smooth_model(f'stove_smooth_{layer}', stove_shapes(layer), STOVE_SHAPE_TEXTURES, (0, 16 * layer, 0))

    model('converter_cradle', cradle(), CONVERTER_TEXTURES)
    G.write_json(G.asset('models', 'block', 'bessemer_converter', 'vessel.json'),
                 {**BASE, 'textures': CONVERTER_TEXTURES, 'elements': vessel()})

    # the items
    hearth = lower + upper + runner() + notch_trough()
    item_model('blast_furnace_hearth', hearth, SECTION_TEXTURES, 0.5, MIDDLE, 8, 0.21)
    item_model('blast_furnace_bosh', tuyere_boxes(False), SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21, shapes=bosh_shapes(),
               shape_textures=BOSH_SHAPE_TEXTURES)
    item_model('blast_furnace_stack', [], SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21, shapes=ring_shapes(0),
               shape_textures=ring_textures(0))
    item_model('blast_furnace_top', hopper(), TOP_TEXTURES, 0.5, MIDDLE, 7, 0.21, shapes=top_shapes(1),
               shape_textures=top_shape_textures(1))
    item_model('hot_blast_stove', stove_base(False), STOVE_TEXTURES, 0.25, STOVE_MIDDLE, 14.3, 0.12,
               shapes=stove_shapes(), shape_textures=STOVE_SHAPE_TEXTURES)
    G.write_json(G.asset('models', 'item', 'bessemer_converter.json'), {
        **BASE, 'textures': CONVERTER_TEXTURES, 'elements': R.untinted(cradle() + vessel()),
        'display': R.display(1, 8, 0.625, 225)})
    G.write_json(G.asset('models', 'item', 'pig_iron.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/pig_iron'}})
    G.write_json(G.asset('models', 'item', 'carbon_black.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/carbon_black'}})


# A blockstate turns a model's faces but not the shading an OBJ model bakes into its colours, so a smooth model turned a
# quarter would shade its east and west flats as its north and south ones. So smooth models are never turned: the
# bosh, the rings and the top's cone (and the hopper on it) stand round the section's middle the same whichever way it
# faces, and the stove's body is drawn a layer at a time by the block at the layer's north-west corner, whichever of its
# parts that is (STOVE_NORTH_WEST: HotBlastStove's parts turned about its middle), its axis at that block's corner.
# the top's side middles (BlastFurnaceSection's parts), each by the way out of it as drawn facing north, in degrees
# round from north as a blockstate turns a model: where a duct stands out to a pipe (the top_duct model faces north)
DUCTS = {1: 0, 5: 90, 7: 180, 3: 270}
STOVE_NORTH_WEST = {'north': 0, 'east': 2, 'south': 3, 'west': 1}


def apply(name, facing, folder='blast_furnace'):
    a = {'model': f'esoterra_core:block/{folder}/{name}'}
    if FACING_Y[facing]:
        a['y'] = FACING_Y[facing]
    return a


def smooth(name):
    return {'model': f'esoterra_core:block/blast_furnace/{name}'}


# the blocks that draw each section's boxes, and what they draw, lit or not; each section's smooth shapes are drawn by
# its foot's middle too (blockstates)
SECTION_DRAWS = {
    'hearth': {FOOT: ('hearth_lower', False), CORE: ('hearth_upper', True), FRONT: ('hearth_runner', False),
               WEST: ('hearth_notch', False)},
    'bosh': {FOOT: ('bosh', True)},
    'stack': {},
    'top': {},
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
        drawing = set(draws)
        if kind == 'bosh':
            cases.append({'when': {'part': str(FOOT)}, 'apply': smooth('bosh_smooth')})
        if kind in ('stack', 'top'):
            # each ring, and the top on it, as wide as how far up the stack it is (COURSE)
            drawing.add(FOOT)
            for course in range(MAX_RINGS):
                cases.append({'when': {'part': str(FOOT), 'course': str(course)}, 'apply': smooth(f'{kind}_{course}')})
        if kind == 'top':
            # the hopper on the cone, and a duct out of each side's middle a pipe joins (DUCT)
            cases.append({'when': {'part': str(FOOT)}, 'apply': apply('top_hopper', 'north')})
            for facing in FACING_Y:
                for part, turn in DUCTS.items():
                    a = {'model': 'esoterra_core:block/blast_furnace/top_duct'}
                    if (FACING_Y[facing] + turn) % 360:
                        a['y'] = (FACING_Y[facing] + turn) % 360
                    cases.append({'when': {'part': str(part), 'facing': facing, 'duct': 'true'}, 'apply': a})
        others = '|'.join(str(p) for p in range(18) if p not in drawing)
        cases.append({'when': {'part': others}, 'apply': smooth('part')})
        G.write_json(G.asset('blockstates', f'blast_furnace_{kind}.json'), {'multipart': cases})

    cases = []
    for facing in FACING_Y:
        for lit in ('false', 'true'):
            cases.append({'when': {'part': '0', 'facing': facing, 'lit': lit},
                          'apply': apply('stove_base' + ('_lit' if lit == 'true' else ''), facing)})
        corner = STOVE_NORTH_WEST[facing]
        for layer in range(STOVE_LAYERS):
            cases.append({'when': {'part': str(4 * layer + corner), 'facing': facing},
                          'apply': smooth(f'stove_smooth_{layer}')})
        # every other block draws nothing, but crumbles as the stove does
        others = '|'.join(str(p) for p in range(4 * STOVE_LAYERS) if p and p % 4 != corner)
        cases.append({'when': {'part': others, 'facing': facing}, 'apply': smooth('stove_part')})
    G.write_json(G.asset('blockstates', 'hot_blast_stove.json'), {'multipart': cases})

    G.write_json(G.asset('blockstates', 'bessemer_converter.json'), {'variants': {
        f'facing={facing}': apply('converter_cradle', facing) for facing in FACING_Y}})


# ------------------------------------------------------------------------------------------------ data

SECTIONS = ['blast_furnace_hearth', 'blast_furnace_bosh', 'blast_furnace_stack', 'blast_furnace_top']
# what a blast furnace smelts, and the pig iron each gives: an ingot's worth an ore, a block of raw iron nine
ORES = [('raw_iron', ['minecraft:raw_iron'], 90), ('raw_iron_block', ['minecraft:raw_iron_block'], 810),
        ('iron_ore', ['minecraft:iron_ore', 'minecraft:deepslate_iron_ore'], 90),
        ('hematite', ['esoterra_core:hematite'], 90), ('magnetite', ['esoterra_core:magnetite'], 90),
        ('bog_iron', ['esoterra_core:bog_iron'], 90)]
FLUX = ['create:limestone', 'minecraft:calcite', 'esoterra_core:chalk', 'esoterra_core:quicklime']


def data():
    # the sections and the stove have no loot tables or recipes: since 0.70.0 they form from what they are built of
    # (BlastFurnaceSection, HotBlastStove) and come apart into it, each formed block dropping what went into its place
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'bessemer_converter.json'),
                 G.loot_self('bessemer_converter'))
    # the converter: a brick-lined steel pot on a shaft in an industrial iron cradle
    G.recipe('bessemer_converter', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['P P', 'PBP', 'ISI'],
        'key': {'P': {'tag': 'forge:plates/steel'}, 'B': G.item('minecraft:bricks'),
                'I': G.item('create:industrial_iron_block'), 'S': G.item('create:shaft')},
        'result': G.item('esoterra_core:bessemer_converter')})

    for name, items, iron in ORES:
        ingredient = [G.item(i) for i in items] if len(items) > 1 else G.item(items[0])
        G.recipe(f'blast_furnace/{name}', {
            'type': 'esoterra_core:blast_furnace', 'ingredients': [ingredient],
            'results': [{'fluid': 'esoterra_core:molten_pig_iron', 'amount': iron}]})

    # carbon black (0.142.0), cracked out of methane by a shut stove: a tyre takes two in place of two of its six
    # rubber, as Goodrich's tyres took it from about 1912 to wear several times longer, and it is a black dye, as
    # lampblack was
    G.recipe('compacting/tyre_from_carbon_black', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [G.item('esoterra_core:rubber')] * 4 + [G.item('esoterra_core:carbon_black')] * 2
        + [G.item('esoterra_core:steel_nugget')] * 2,
        'results': [G.item('esoterra_core:tyre')]})
    G.recipe('black_dye_from_carbon_black', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'black_dye',
        'ingredients': [G.item('esoterra_core:carbon_black')], 'result': G.item('minecraft:black_dye')})

    # top gas poisons and slows whoever breathes it (BlastFurnaceGasCloud); armour does nothing for it
    G.write_json(G.data('esoterra_core', 'damage_type', 'blast_furnace_gas.json'),
                 {'message_id': 'esoterra_core.blast_furnace_gas', 'scaling': 'when_caused_by_living_non_player',
                  'exhaustion': 0.0})


def tags():
    import gen_decor as D
    blocks = [f'esoterra_core:{n}' for n in SECTIONS + ['hot_blast_stove', 'bessemer_converter']]
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', blocks)
    D.add_tag('minecraft', 'blocks', 'needs_stone_tool', blocks + ['esoterra_core:rough_pig_iron'])
    D.add_tag('forge', 'items', 'ingots/pig_iron', ['esoterra_core:pig_iron'])
    D.add_tag('esoterra_core', 'items', 'blast_furnace_flux', FLUX)
    D.add_tag('minecraft', 'damage_type', 'bypasses_armor', ['esoterra_core:blast_furnace_gas'])


# ------------------------------------------------------------------------------------------------ Ponder

def turned(local, facing, width):
    """Where a part a local offset from a multiblock's lowest north-west corner, as drawn facing north, is when it faces
    {@code facing}: the whole turns about its middle column, as BlastFurnaceSection.turn and HotBlastStove.turn do."""
    x, y, z = local
    n = width - 1
    return {'north': (x, y, z), 'east': (n - z, y, x), 'south': (n - x, y, n - z), 'west': (z, y, n - x)}[facing]


def section_blocks(b, kind, origin, facing='north', lit=False, ducts=(), course=0):
    """A whole section into a Ponder schematic, its lowest north-west corner at origin; `ducts`, the top's parts a pipe
    joins; `course`, how far up the stack a ring is, or for the top the ring it stands on (BlastFurnaceSectionBlock's
    COURSE, which the world works out as the furnace is built)."""
    ox, oy, oz = origin
    for part in range(SECTION_PARTS[kind]):
        x, y, z = turned((part % 3, part // 9, part // 3 % 3), facing, 3)
        b[(ox + x, oy + y, oz + z)] = (f'esoterra_core:blast_furnace_{kind}', {
            'part': str(part), 'facing': facing, 'lit': 'true' if lit else 'false',
            'duct': 'true' if part in ducts else 'false', 'course': str(course)})


def furnace_blocks(b, origin, rings=2, ducts=()):
    """A whole furnace faced north, from its hearth's lowest north-west corner: hearth, bosh, rings and top, with a duct
    out of each of the top's parts in `ducts`; returns the top's height."""
    ox, oy, oz = origin
    section_blocks(b, 'hearth', (ox, oy, oz))
    section_blocks(b, 'bosh', (ox, oy + 2, oz))
    for ring in range(rings):
        section_blocks(b, 'stack', (ox, oy + 3 + ring, oz), course=ring)
    section_blocks(b, 'top', (ox, oy + 3 + rings, oz), ducts=ducts, course=rings - 1)
    return oy + 3 + rings


def stove_blocks(b, origin, facing='north'):
    """A whole stove from its lowest north-west corner."""
    ox, oy, oz = origin
    for part in range(28):
        x, y, z = turned((part % 2, part // 4, part // 2 % 2), facing, 2)
        b[(ox + x, oy + y, oz + z)] = ('esoterra_core:hot_blast_stove', {'part': str(part), 'facing': facing,
                                                                  'lit': 'false'})


def fan(facing):
    return ('create:encased_fan', {'facing': facing})


def pipe(*sides):
    return G.axis_pipe('esoterra_core:steel_fluid_pipe', *sides)


def pump(facing):
    return ('esoterra_core:steel_mechanical_pump', {'facing': facing, 'waterlogged': 'false'})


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
    a duct out of the middle of the top's west side at (4, 6, 3), along a steel pipe from (3, 6, 3) to (2, 6, 3), down
    it with a steel pump at (2, 3, 3), south through (2, 1, 4) and into the stove's plinth; an encased fan at (1, 1, 7)
    blowing north into the plinth, a creative motor at (1, 1, 8) behind it; and hot blast out of the plinth's east side
    at (3, 1, 5), north to (3, 1, 4), up through a steel pump at (3, 2, 4) and into the bosh's west side from
    (3, 3, 4).

    blast_furnace/converter, 7 by 7: a converter at (3, 2, 3) facing north, on a stand of industrial iron from (1, 1, 3)
    to (5, 1, 3); its shaft into its west side from (2, 2, 3), turned by a creative motor at (1, 2, 3); an encased fan
    against its east side, its wind box, at (4, 2, 3), blowing west, a creative motor at (5, 2, 3) behind it; and a depot
    under its lip at (3, 1, 2).

    blast_furnace/thermal_black (0.142.0), 7 by 7: a stove faced west from (1, 2, 4) to (2, 8, 5), at the back right so
    its top clears the title, and up a block so its plinth can be drawn from below: industrial iron under two of its
    plinth's corners at (1, 1, 4) and (2, 1, 5); under the others a hopper at (1, 1, 5), into a chest at (0, 1, 5), and
    a steel pipe at (2, 1, 4) out of the plinth's underside, north through a steel pump at (2, 1, 3) into a steel tank
    two high at (2, 1, 2) for the hydrogen; a lever on the plinth's west side at (0, 2, 4), beside the burner; and
    methane out of a steel tank two high at (5, 1, 5), west through a steel pump at (4, 1, 5) and up a steel pipe at
    (3, 1, 5) into the plinth's east side from (3, 2, 5).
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
    furnace_blocks(b, (4, 1, 2), ducts=(3,))
    b[(5, 1, 1)] = ('create:depot', {})
    b[(3, 1, 3)] = ('create:depot', {})
    stove_blocks(b, (1, 1, 5), 'west')
    # top gas from the duct out of the top's west side down to the stove's plinth
    b[(3, 6, 3)] = pipe('east', 'west')
    b[(2, 6, 3)] = pipe('east', 'down')
    for y in (2, 4, 5):
        b[(2, y, 3)] = pipe('up', 'down')
    b[(2, 3, 3)] = pump('down')
    b[(2, 1, 3)] = pipe('up', 'south')
    b[(2, 1, 4)] = pipe('north', 'south')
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
    b[(3, 2, 3)] = ('esoterra_core:bessemer_converter', {'facing': 'north'})
    b[(2, 2, 3)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(1, 2, 3)] = ('create:creative_motor', {'facing': 'east'})
    b[(4, 2, 3)] = fan('west')
    b[(5, 2, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(3, 1, 2)] = ('create:depot', {})
    G.lamp_post(b, 6, 6)
    G.save_structure('blast_furnace/converter', (7, 5, 7), b)

    b = {}
    G.plate(b, 7, 'plant')
    stove_blocks(b, (1, 2, 4), 'west')
    b[(1, 1, 4)] = SUPPORT
    b[(2, 1, 5)] = SUPPORT
    b[(1, 1, 5)] = ('minecraft:hopper', {'facing': 'west', 'enabled': 'true'})
    b[(0, 1, 5)] = ('minecraft:chest', {'facing': 'west', 'type': 'single', 'waterlogged': 'false'})
    b[(2, 1, 4)] = pipe('up', 'north')
    b[(2, 1, 3)] = pump('north')
    b[(0, 2, 4)] = ('minecraft:lever', {'face': 'wall', 'facing': 'west', 'powered': 'false'})
    b[(4, 1, 5)] = pump('west')
    b[(3, 1, 5)] = pipe('east', 'up')
    b[(3, 2, 5)] = pipe('down', 'west')
    for x, z, fluid, amount in ((2, 2, None, 0), (5, 5, 'esoterra_core:methane', 12000)):
        for y in (1, 2):
            b[(x, y, z)] = ('esoterra_core:steel_fluid_tank',
                            {'top': 'true' if y == 2 else 'false', 'bottom': 'true' if y == 1 else 'false',
                             'shape': 'plain'},
                            G.tank_nbt((x, y, z), (x, 1, z), 1, 2, fluid, amount, be='esoterra_core:steel_fluid_tank',
                                       window=False))
    G.lamp_post(b, 6, 1)
    G.save_structure('blast_furnace/thermal_black', (7, 10, 7), b)


# ------------------------------------------------------------------------------------------------ text

def lang():
    import gen_decor as D
    text = {
        'block.esoterra_core.blast_furnace_hearth': 'Blast Furnace Hearth',
        'block.esoterra_core.blast_furnace_bosh': 'Blast Furnace Bosh',
        'block.esoterra_core.blast_furnace_stack': 'Blast Furnace Stack Ring',
        'block.esoterra_core.blast_furnace_top': 'Blast Furnace Top',
        'block.esoterra_core.hot_blast_stove': 'Hot Blast Stove',
        'block.esoterra_core.bessemer_converter': 'Bessemer Converter',
        'item.esoterra_core.pig_iron': 'Pig Iron',
        'item.esoterra_core.pig_iron.tooltip.summary': (
            'What a _blast furnace_ makes: iron with _4%%_ carbon in it, brittle and quick to melt (_Searing_). A '
            '_Bessemer Converter_ blows it into _steel_.'),
        'block.esoterra_core.rough_pig_iron.tooltip.summary': (
            'Molten pig iron that _set where it spilled_. Mine it for the pig iron back: an ingot for every _90 mB_ in '
            'it.'),
        'block.esoterra_core.blast_furnace_hearth.tooltip.summary': (
            'The foot of a _blast furnace_, three across. Build a _bosh_ on it, then _one to four stack rings_ and a '
            '_top_, each forming from its own blocks.'),
        'block.esoterra_core.blast_furnace_hearth.tooltip.condition1': 'Tapping',
        'block.esoterra_core.blast_furnace_hearth.tooltip.behaviour1': (
            'Molten _pig iron_ gathers in it, 18 ingots at most, and runs from the _taphole_ once something under the '
            'runner takes it: a _converter_, _crucible_ or _sand molds_. A _redstone_ signal keeps it plugged.'),
        'block.esoterra_core.blast_furnace_hearth.tooltip.condition2': 'Slag',
        'block.esoterra_core.blast_furnace_hearth.tooltip.behaviour2': (
            'Slag runs from the _notch_ on its left onto a _depot_, _belt_ or _chest_ under the trough; funnels take it '
            'from any hearth block too.'),
        'block.esoterra_core.blast_furnace_bosh.tooltip.summary': (
            'Where the blast goes in. An _encased fan_ against its side gives air, _1 mB a tick for every 16 RPM_; '
            'pipe in _air_ or _hot blast_ too. The blast sets the pace, up to _two ores a second_.'),
        'block.esoterra_core.blast_furnace_stack.tooltip.summary': (
            'Each ring past the first gets _half an ore more_ out of every coke: two ores a coke on one ring, three '
            'and a half on four.'),
        'block.esoterra_core.blast_furnace_top.tooltip.summary': (
            'Charge _ore_, _coke_ and _flux_ (limestone, calcite, chalk or quicklime) in at the top or its sides. Every '
            'mB of blast gives a mB of _top gas_, for pipes at the _middle of a side_ to draw off; what nothing draws '
            '_burns off_ at the hopper.'),
        'block.esoterra_core.blast_furnace_top.tooltip.condition1': 'Lighting',
        'block.esoterra_core.blast_furnace_top.tooltip.behaviour1': (
            'Use _flint and steel_ on any block once it holds coke. Out of coke, it goes out; a _shovel_ puts it out.'),
        'block.esoterra_core.hot_blast_stove.tooltip.summary': (
            'Two across, seven tall. Burns _top gas_, _hydrogen_, _fuel gas_, _methane_ or _ethylene_ piped into its '
            'plinth to heat its bricks, up to _1,300 °C_, and blows _air_ through them as _hot blast_ once they pass '
            '_900 °C_.'),
        'block.esoterra_core.hot_blast_stove.tooltip.condition1': 'Hot blast',
        'block.esoterra_core.hot_blast_stove.tooltip.behaviour1': (
            'Pipe it with _steel_ pipes into a _bosh_, which smelts _twice as fast_ on the same coke; a _Beehive '
            'Oven\'s footing_, whose fire it fans a level hotter, up to _Blazing_; or a _Steel Furnace_, whose fuel '
            'burns a level hotter. A stove takes a mB of top gas for every _4_ of hot blast it gives.'),
        'block.esoterra_core.hot_blast_stove.tooltip.condition2': 'Lighting',
        'block.esoterra_core.hot_blast_stove.tooltip.behaviour2': (
            'Light it with _flint and steel_. Out of gas the flame goes out, but bricks still over _600 °C_ light the '
            'next gas themselves. A _shovel_ puts it out for good.'),
        'block.esoterra_core.hot_blast_stove.tooltip.condition3': 'Cracking',
        'block.esoterra_core.hot_blast_stove.tooltip.behaviour3': (
            'A _redstone_ signal into its plinth shuts its burner and air. Shut and over _900 °C_, it cracks _methane_ '
            'or _fuel gas_ into _hydrogen_, drawn off _under_ its plinth, and _carbon black_, taken out of its plinth. '
            'With the signal off, hot bricks light it again.'),
        'item.esoterra_core.carbon_black': 'Carbon Black',
        'item.esoterra_core.carbon_black.tooltip.summary': (
            'Soot cracked out of _methane_ or _fuel gas_ by a shut _hot blast stove_. Tyres take it in place of some '
            'rubber, and it makes _black dye_.'),
        'block.esoterra_core.bessemer_converter.tooltip.summary': (
            'Blows molten _pig iron_ into _steel_, 18 ingots at a time. Fill it _upright_ from the taphole, a crucible '
            'or a bucket.'),
        'block.esoterra_core.bessemer_converter.tooltip.condition1': 'Blowing',
        'block.esoterra_core.bessemer_converter.tooltip.behaviour1': (
            'A _fan_ blowing into its _wind box_, or _air_ or _oxygen_ piped in, blows through the metal: _250 mB of '
            'air_ or _50 of oxygen_ an ingot. The carbon burning keeps it molten; no heat needed.'),
        'block.esoterra_core.bessemer_converter.tooltip.condition2': 'Pouring',
        'block.esoterra_core.bessemer_converter.tooltip.behaviour2': (
            'Turn the shaft on its other side to _tip_ it, as a crucible tips. It pours its _steel_ first, onto molds, '
            'a crucible or the ground.'),
        'esoterra_core.blast_furnace.no_air': 'Nothing burns without air',
        'esoterra_core.blast_furnace.no_coke': 'Charge some coke first',
        'esoterra_core.hot_blast_stove.no_gas': 'Pipe in some gas to burn first',
        'esoterra_core.hot_blast_stove.shut': 'Shut by redstone: it will not light',
        'esoterra_core.goggles.blast_furnace': 'Blast Furnace',
        'esoterra_core.goggles.blast_furnace.no_hearth': 'Not on a hearth',
        'esoterra_core.goggles.blast_furnace.no_bosh': 'Needs a bosh on the hearth',
        'esoterra_core.goggles.blast_furnace.no_ring': 'Needs a stack ring on the bosh',
        'esoterra_core.goggles.blast_furnace.too_many_rings': 'Too many rings: four at most',
        'esoterra_core.goggles.blast_furnace.no_top': 'Needs a top on the stack',
        'esoterra_core.goggles.blast_furnace.out_of_order': 'Out of order: hearth, bosh, rings, top',
        'esoterra_core.goggles.blast_furnace.turned': 'Its sections face different ways',
        'esoterra_core.goggles.blast_furnace.none': 'Complete',
        'esoterra_core.goggles.blast_furnace.rings': '%s rings: %s ores a coke, %s on hot blast',
        'esoterra_core.goggles.blast_furnace.burden': 'Charged: %s ore, %s coke, %s flux',
        'esoterra_core.goggles.blast_furnace.smelting': 'Smelting %s: %s%%',
        'esoterra_core.goggles.blast_furnace.blast': 'Blast: %s mB a tick',
        'esoterra_core.goggles.blast_furnace.hot_blast': 'Hot blast: %s mB a tick',
        'esoterra_core.goggles.blast_furnace.hearth': 'Hearth: %s / %s mB pig iron, %s / %s slag',
        'esoterra_core.goggles.blast_furnace.gas': 'Top gas: %s / %s mB',
        'esoterra_core.goggles.blast_furnace.flaring': 'Top gas: %s / %s mB, burning off',
        'esoterra_core.goggles.blast_furnace.tapping': 'Tapping',
        'esoterra_core.goggles.blast_furnace.working': 'Working',
        'esoterra_core.goggles.blast_furnace.incomplete': 'Incomplete',
        'esoterra_core.goggles.blast_furnace.unlit': 'Unlit: light it with flint and steel',
        'esoterra_core.goggles.blast_furnace.nothing_to_smelt': 'Nothing to smelt: charge ore at the top',
        'esoterra_core.goggles.blast_furnace.no_flux': 'No flux: charge limestone, calcite, chalk or quicklime',
        'esoterra_core.goggles.blast_furnace.no_blast': 'No blast: a fan into the bosh, or air piped in',
        'esoterra_core.goggles.blast_furnace.hearth_full': 'Hearth full: tap it',
        'esoterra_core.goggles.blast_furnace.slag_full': 'Full of slag: let it out of the notch',
        'esoterra_core.goggles.blast_furnace.out_of_coke': 'Out of coke: it went out',
        'esoterra_core.goggles.blast_furnace.no_air': 'No air: nothing burns here',
        'esoterra_core.goggles.hot_blast_stove.bricks': 'Checker bricks: %s °C',
        'esoterra_core.goggles.hot_blast_stove.burning': 'Burning %s, %s mB a tick',
        'esoterra_core.goggles.hot_blast_stove.hottest': 'Lit, at its hottest',
        'esoterra_core.goggles.hot_blast_stove.no_gas': 'No gas to burn',
        'esoterra_core.goggles.hot_blast_stove.unlit': 'Unlit: light it with flint and steel',
        'esoterra_core.goggles.hot_blast_stove.blowing': 'Blowing %s mB of hot blast a tick',
        'esoterra_core.goggles.hot_blast_stove.too_cool': 'Blows only over %s °C',
        'esoterra_core.goggles.hot_blast_stove.holds': 'Air %s, gas %s, hot blast %s mB',
        'esoterra_core.goggles.hot_blast_stove.shut': 'Shut by redstone: no flame, no air',
        'esoterra_core.goggles.hot_blast_stove.cracking': 'Cracking %s, %s mB a tick',
        'esoterra_core.goggles.hot_blast_stove.cracks_only': 'Only methane or fuel gas cracks',
        'esoterra_core.goggles.hot_blast_stove.cracks_from': 'Cracks only over %s °C',
        'esoterra_core.goggles.hot_blast_stove.hydrogen_full': 'Hydrogen full: draw it off under the plinth',
        'esoterra_core.goggles.hot_blast_stove.carbon_black_full': 'Carbon black full: take it out',
        'esoterra_core.goggles.hot_blast_stove.cracked': 'Hydrogen %s mB, carbon black %s',
        # what hot blast does elsewhere (0.142.0)
        'block.esoterra_core.steel_furnace.tooltip.condition4': 'Oxygen and hot blast',
        'block.esoterra_core.steel_furnace.tooltip.behaviour4': (
            'Pipe _oxygen_ into its front, sides or top, a mB for every _2_ of fuel, and its fire burns _twice as hot_, '
            'a level past its fuel\'s best. _Hot blast_ from a stove, _4 mB_ for every mB of fuel, lifts its fuel\'s '
            'best a level too, on no more heat. The two never add up.'),
        'esoterra_core.goggles.beehive_oven.hot_blast': 'Hot blast: fanned to %s, heating twice as fast',
        'esoterra_core.goggles.steel_furnace.hot_blast': 'Fed hot blast: up to %s',
        'esoterra_core.jei.fanned.hot_blast': 'Hot blast piped into its footing, fanning a %s fire',
        'esoterra_core.jei.steel_furnace_fuel.hot_blast': (
            'With %s mB of hot blast piped in for every mB of it, it burns a level hotter at most'),
        'esoterra_core.goggles.bessemer_converter.air': 'Blowing air, %s mB a tick',
        'esoterra_core.goggles.bessemer_converter.oxygen': 'Blowing oxygen, %s mB a tick',
        'esoterra_core.goggles.bessemer_converter.no_blast': 'No blast: a fan into its wind box, or air piped in',
        'esoterra_core.goggles.bessemer_converter.tipped': 'Blows only within %s° of upright',
        'entity.esoterra_core.blast_furnace_gas_cloud': 'Blast Furnace Gas',
        'death.attack.esoterra_core.blast_furnace_gas': '%1$s breathed in blast furnace gas',
        'death.attack.esoterra_core.blast_furnace_gas.player': '%1$s breathed in blast furnace gas while fighting %2$s',
        'esoterra_core.jei.blast_furnace': 'Blast Furnace',
        'esoterra_core.jei.blast_furnace.blast': '%s mB of blast, half that hot',
        'esoterra_core.jei.blast_furnace.coke': ('A coke smelts 2 ores on one stack ring, half an ore more for each ring past '
                                           'it, and twice as many on hot blast'),
        'esoterra_core.jei.blast_furnace.flux': 'A flux for every two ores, each making a slag',
        'esoterra_core.jei.blast_furnace.gas': 'A mB for every mB of blast: half as much on hot blast',
        'esoterra_core.jei.blast_furnace.fan': 'An encased fan blows in 1 mB of air a tick for every %s RPM',
        'esoterra_core.jei.bessemer_converter': 'Bessemer Converter',
        'esoterra_core.jei.bessemer_converter.air': '%s mB of air or %s of oxygen',
        'esoterra_core.jei.bessemer_converter.heat': 'No heat needed: the carbon burning keeps it molten',
        'esoterra_core.jei.bessemer_converter.fan': 'A fan into its wind box blows in 1 mB of air a tick for every %s RPM',
        'esoterra_core.jei.hot_blast_stove': 'Hot Blast Stove',
        'esoterra_core.jei.hot_blast_stove.heat': 'Each mB heats its bricks %s °C',
        'esoterra_core.jei.hot_blast_stove.hottest': 'Its bricks heat up to %s °C',
        'esoterra_core.jei.hot_blast_stove.blast': 'It blows hot blast once they pass %s °C, %s mB a tick',
        'esoterra_core.jei.thermal_black': 'Thermal Black',
        'esoterra_core.jei.thermal_black.shut': 'Shut by a redstone signal into its plinth: no flame, no air',
        'esoterra_core.jei.thermal_black.bar': 'Shut, with bricks over %s °C',
        'esoterra_core.jei.thermal_black.rate': 'Up to %s mB a tick, each taking %s °C from its bricks',
        'esoterra_core.jei.thermal_black.hydrogen': 'Drawn off under its plinth',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
