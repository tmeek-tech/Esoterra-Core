"""
The blast furnace, its hot blast stoves and the Bessemer converter (0.53.0, Taran's "Yes please" of 2026-11-30 to a
blast furnace multiblock for making steel), the furnace and stoves formed since 0.70.0 from what they are built of
(BlastFurnaceSection, HotBlastStove), of stone bricks since 0.78.0. gen_assets.py calls run() after gen_arc_furnace,
passing itself; this file owns their textures, models, blockstates and Ponder schematics, the converter's loot and
recipe, and adds to the lang and tag files written before it. Pig iron's molten metal, rough metal and crucible melting
are gen_assets.py's (MOLTEN, ROUGH_METAL, METAL_FORMS), and top gas and hot blast are in its CHEMICALS, as for every
metal and chemical.

The furnace's sections are three blocks across, drawn here facing north (the taphole to the north) in pixels from a
section's lowest north-west corner, to the same numbers as BlastFurnaceSection.java:
- the hearth, two tall: a stone brick plinth; the steel jacket, eight-sided, riveted plates under a band; the stone
  arch of the taphole on its front with the iron runner out from it; the slag notch's arch and trough on its west;
- the bosh: a riveted steel shell, the bustle pipe round it and eight tuyeres under the pipe, whose peepholes glow while
  it burns;
- a stack ring: stone bricks on its flats facing the sides and steel casing on its corners, narrower than the bosh;
- the top: a smooth steel cone from the stack ring's edge up to the charging hopper, a Hopper's bowl sitting on it
  (0.78.0, Taran: "Make it with stone bricks instead of normal bricks and have fewer round shapes on the top. The goal
  is to make it look good and also believable", for 0.53.6's four round uptakes and four round ducts round a flared
  hopper); and only where a pipe joins the middle of a side, a square duct out to it (DUCT), where its top gas goes.
The stove is two across and seven tall, drawn facing north with its burner to the north: a stone brick plinth, a riveted
steel shell and a smooth cone with the flue on top. The converter is one block: a cradle of Create's industrial iron, drawn
as the block, and its vessel, a steel pear lined with fire brick, its mouth to the south, which tips
(BessemerConverterRenderer draws it).

A section's layers are drawn by its middle blocks (a model reaches a block either side of its own): the hearth's lower
layer by its foot's middle, its upper by the core; its runner and notch reach further out, so its front and west middles
draw those. The top's ducts are drawn by the blocks they stand in. A stove's layer is drawn by its north-west block.

The cones are smooth: shapes turned about an upright axis, meshes for Forge's OBJ loader written by tools/gen_obj.py
(shared with the rocket's nose), each block's set in one OBJ file with a material for each texture. The rest are block
model boxes. Their textures are unrolled a flat at a time (gen_obj's FACET), painted by how far up the profile a texel
is.

Textures are painted as Create paints its own (gen_rocket_looks): a few shades each, picked by hand. Stone bricks in
vanilla's own shades for the plinths, arches and stack rings, the darker blue-grey steel of the arc furnace's vessel for
the jacket, bands and shells, sand in the runner, and Create's own industrial iron; the top's hopper is vanilla's.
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
# flats the furnace's steel (shell_face, in the casing's palette and mill scale) and its other parts in its palette's
# shades (CASING); and the mod's Steel Pipe (the top's hopper is vanilla's own). Each palette is the block's own,
# darkest first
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

# widths across the flats of the sections' eight-sided bodies (BlastFurnaceSection's insets: 48 less twice each)
JACKET, BOSH, RING = 40, 44, 38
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
# the top's cone (gen_obj), its (y, r) from the top section's foot up, r the distance of its flats from its axis: from
# the stack ring's edge up at 45 degrees to a flat top, where the hopper sits (BlastFurnaceSection's rough shape
# follows it)
TOP_CONE = [(0, RING / 2), (10, 9), (10, 0)]
# the hopper on it: the bowl of a Hopper, as the block draws its own (from, to in pixels, as vanilla's model has it),
# in the middle block's top six pixels; its funnel and spout would be inside the cone, so they are left out
HOPPER_BOWL = (((16, 10, 16), (32, 11, 32)), ((16, 11, 16), (18, 16, 32)), ((30, 11, 16), (32, 16, 32)),
               ((18, 11, 16), (30, 16, 18)), ((18, 11, 30), (30, 16, 32)))
# a duct out of the middle of the north side to where a pipe joins it, in that block's own pixels (any other side's is
# this one turned): a square steel duct a pipe's size from inside the cone and the hopper's side out to a flange at the
# block's face, which the pipe's own flange meets (BlastFurnaceSection's DUCT is its rough shape)
DUCT = ((4, 4, 0), (12, 12, 17))
DUCT_FLANGE = ((3, 3, 0), (13, 13, 1))

# the stove (HotBlastStove): the width of its shell, and its burner on the plinth's front
STOVE_SHELL = 28
# its smooth top, from the stove's foot: a riveted band round the shell's top, the cone from it at 45 degrees, the
# flue and the lip round its mouth (HotBlastStove.FLUE)
STOVE_CONE = [(99, 14), (99, 14.75), (101, 14.75), (101, 14), (111, 4), (111, 2.5), (113.5, 2.5), (113.5, 3.25),
              (114.5, 3.25), (114.5, 0)]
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


# How the furnace's steel is drawn: its jacket, its stack rings' corners and its stoves' shells, each flat as plate in
# the Steel Casing's palette, mottled with the casing's mill scale, with a joint where each block of casing it formed
# from meets the next, lit as the casing's frame is and fastened with its heads. Three looks (0.104.0: Taran wanted the
# column and furnace in the bolted casing's family, and on seeing 0.103.0's casing faces stretched up each flat, "New
# furnace look, done better"); FURNACE_LOOK in the environment draws another, to compare.
FURNACE_LOOKS = {
    'riveted': 'Riveted courses',  # lap seams, each lit along the plate above's edge over its shadow, a row of rivets
    'banded': 'Steel bands',       # smooth plate under raised hoops, each clamped by one hex bolt on every flat
    'flanged': 'Bolted flanges',   # a flange ring at every joint, a bolt every four pixels along it, as the column's
}
FURNACE_LOOK = os.environ.get('FURNACE_LOOK', 'riveted')

# a rivet's and a small bolt's head, two pixels across, domed and lit on its upper left: the riveted casing's and the
# steel column's rivet, and the casing's bolt in small
RIVET = ((1.05, 0.72), (0.6, 0.36))
SMALL_BOLT = ((1.35, 0.85), (0.75, 0.3))
MILL = []


def mill(x, y):
    """The Steel Casing's mill scale (its bolted plate's own noise), about 0 to 1, tiling every 16 pixels."""
    if not MILL:
        MILL.extend(C.periodic_noise(random.Random(4401), ((8, 0.55), (4, 0.3), (2, 0.15))))
    return MILL[y % 16][x % 16]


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


def shell_face(w, h, joints, look=None):
    """
    A flat of the furnace's steel w by h pixels, its rows top down, with a joint at each row in `joints` (where one
    block of casing met the next as it was built), drawn in `look` (FURNACE_LOOK unless given).
    """
    look = look or FURNACE_LOOK
    key = (look, w, h, joints)
    if key in SHELLS:
        return SHELLS[key]
    img = Image.new('RGBA', (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            px[x, y] = steel_tone(0.4 + 0.22 * (mill(x, y) - 0.5)) + (255,)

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
        if look == 'riveted':
            # the plate above laps over this one: its edge lit, its shadow under it, a row of rivets through both
            for x in range(w):
                put(x, j, 1.15)
                put(x, j + 1, -0.05)
                dark(x, j + 2, 0.84)
            for x0 in heads_across(w):
                head(x0, j + 3, RIVET, 0.76)
        elif look == 'banded':
            # a hoop standing proud: lit along its top, its face, its underside in shadow and the shadow it casts
            for x in range(w):
                put(x, j, 1.3)
                put(x, j + 1, 0.92)
                put(x, j + 2, 0.74)
                put(x, j + 3, 0.0)
                dark(x, j + 4, 0.72)
            head((w - 3) // 2, j, C.BOLT, 0.62)
        else:
            # a flange ring, as the column's: lit along its top, its face, its underside, its shadow; a bolt every four
            # pixels along it
            for x in range(w):
                put(x, j, 1.3)
                put(x, j + 1, 0.86)
                put(x, j + 2, 0.72)
                put(x, j + 3, 0.05)
                dark(x, j + 4, 0.75)
            for x0 in heads_across(w):
                head(x0, j + 1, SMALL_BOLT, 0.7)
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


def stack_side():
    """A stack ring's flats facing the sides: Stone Bricks, as the blocks built into it there, a shade darker at each
    flat's edges so the ring reads round."""
    return painted(32, 32, lambda x, y: stone_at(x, y % 16, 1 if flat_edge(x, RING) < 1.5 else 0, seed=x // 16))


def stack_corner():
    """A stack ring's flats on its corners: the furnace's steel, as the casing built into it there, a joint at each
    ring's top."""
    return painted(32, 32, lambda x, y: shell_at(x - 8, y % 16, 16, 16, (0,), RING))


def bosh_side():
    """
    The bosh's flats: Steel Pipes, as the ring it forms from, standing side by side, each shaded round as the block's
    pipe is, with a flange at its top and foot, lit along its top and shadowed under it.
    """
    def at(x, y):
        y %= 16
        v = PIPE_ROUND[(x - 8) % 8]
        if y == 0 or y == 14:
            return shade(PIPE, v + 1)
        if y == 1 or y == 15:
            return shade(PIPE, v - 2)
        return shade(PIPE, v - (1 if flat_edge(x, BOSH) < 1 else 0))
    return painted(32, 32, at)


def bustle():
    """
    The bustle pipe round the bosh, seen from its side: a Steel Pipe laid along it, its rows shaded round over the pipe's
    height (BUSTLE: texture rows 3 to 9), lit along its top, and a flange where each block's pipe meets the next.
    """
    rows = {3: 3, 4: 5, 5: 6, 6: 6, 7: 5, 8: 4, 9: 2}

    def at(x, y):
        v = rows.get(y, 4)
        if x == 0:
            return shade(PIPE, v + 1)
        if x == 15:
            return shade(PIPE, v - 2)
        return shade(PIPE, v)
    return painted(16, 16, at)


def bustle_top():
    """The bustle pipe from above: the top of a pipe, lit, a flange across it where each block's pipe meets the next."""
    def at(x, y):
        if x == 0 or y == 0:
            return shade(PIPE, 6)
        if x == 15 or y == 15:
            return shade(PIPE, 3)
        return shade(PIPE, 5)
    return painted(16, 16, at)


def hearth_side():
    """
    The hearth's jacket, the ring of Steel Casing it forms from, in the rows its flats share (row 0 at its top, 24 rows
    down to the plinth): the furnace's steel, a joint under its band and another where its two blocks meet (row 16).
    """
    return painted(32, 32, lambda x, y: shell_at(x - 8, y, 16, 24, (0, 16), JACKET))


# a stove's shell from its plinth to the band round its top, in pixels: ten on the plinth's block, a block for each of
# the five layers of casing it forms from, and four under the band in the block above
STOVE_FOOT, STOVE_LAYERS, STOVE_HEAD = 10, 5, 4
STOVE_HEIGHT = STOVE_FOOT + 16 * STOVE_LAYERS + STOVE_HEAD


# where a stove's shell has its joints, down from the band round its top: where each layer of casing meets the next,
# and the lowest where the first meets the shell's foot on the plinth's block
STOVE_JOINTS = tuple(STOVE_HEAD + 16 * k for k in range(STOVE_LAYERS + 1))


def stove_at(x, y):
    """A pixel of a stove's shell on a flat, y down from the band round its top: the furnace's steel, a joint wherever
    one layer of the casing it formed from met the next."""
    return shell_at(x - 10, y, 12, STOVE_HEIGHT, STOVE_JOINTS, STOVE_SHELL)


def stove_shell():
    """The shell's middle courses, the four lower layers of casing (row 0 at a block's top)."""
    return painted(32, 32, lambda x, y: stove_at(x, STOVE_HEAD + 16 + y % 16))


def stove_shell_head():
    """The shell's top: rows 0 to 15 the top layer of casing, bolted under the frame round the shell's top, and rows 28
    to 31 that frame, the four pixels under the band in the block above (stove_dome)."""
    return painted(32, 32, lambda x, y: stove_at(x, y - 28 if y >= 28 else STOVE_HEAD + y % 16))


def stove_shell_foot():
    """The shell's foot, the ten pixels of it on the plinth's block (rows 0 to 9): bolted over the frame round its
    foot."""
    return painted(32, 32, lambda x, y: stove_at(x, STOVE_HEIGHT - STOVE_FOOT + min(y, STOVE_FOOT - 1)))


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


def ring_top():
    """A stack ring's top with nothing on it: the casing's frame round its edge, the stone inside it, and what is charged
    in it in the middle."""
    def at(x, y, depth, lit):
        if depth < 1:
            return shade(CASING, 9 if lit > 0 else 5)
        if depth < 2:
            return shade(CASING, 6)
        if depth < 5:
            return stone_at(x, y, 1 if depth < 3 else 0, seed=5)
        return shade(BURDEN, 1 + (1 if (x * 5 + y * 3) % 7 == 0 else 0))
    return cap(RING, at)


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


def plates(j, rows, inset, courses, x=0):
    """Row j of a cone's steel, `rows` up its slant in `courses` courses of the furnace's steel (FURNACE_LOOK): mill
    scale, and where one course meets the next its joint drawn as the shell's are, round the cone; each flat a shade
    darker along its edges, where it meets the next."""
    c = min(j, rows - 1) * courses // rows
    first, last = c * rows // courses, (c + 1) * rows // courses - 1
    t = 0.4 + 0.22 * (mill(x, j) - 0.5)
    rivet = (x - 1) % 4 == 0
    if FURNACE_LOOK == 'riveted':
        # j counts up the slant: the course above laps down over this one's top
        t = {last: -0.05, last - 1: 0.86 if rivet else t}.get(j, t)
        if c and j == first:
            t = 1.15
    elif FURNACE_LOOK == 'banded':
        if c and j == first + 1:
            t = 1.3
        elif c and j == first:
            t = 0.0
    else:
        if c and j == first + 1:
            t = 1.3
        elif c and j == first:
            t = 0.72 if not rivet else 1.25
        elif j == last and c < courses - 1:
            t = 0.05
    k = 0.88 if inset < 1 else 1.0
    return C.dim(steel_tone(t), k)


def mouth(radius, rim, pal=PIPE, lit=6, throat=1):
    """An open mouth seen from above, `radius` from its middle: its lip lit out past `rim`, its throat dark inside."""
    return shade(pal, lit if radius > rim else throat)


TOP_CONE_SIZE, STOVE_CONE_SIZE = (32, 32), (16, 32)


def top_cone():
    """
    The top's cone, Steel Casing as the blocks round its edge: two courses of plate up its slant, each lit along its top
    edge as the casing's frame is; and its flat top round the hopper's foot, lit.
    """
    shape = O.Revolved(TOP_CONE)
    cone_rows = round(shape.slant[1])

    def paint(i, j, along, inset, x):
        if i == 0:
            return plates(j, cone_rows, inset, 2, x)
        return shade(CASING, 8)
    return facet(shape, TOP_CONE_SIZE, paint)


def stove_cone():
    """A stove's top: a band round the shell's top, a Steel Casing frame lit along its upper edge, bolted, and the ledge
    over it; two courses of casing plate up the cone; the step to the flue, lit; and the flue, a Steel Pipe, its lip
    and its dark mouth."""
    shape = O.Revolved(STOVE_CONE)
    cone_rows = round(shape.slant[4] - shape.slant[3])

    def paint(i, j, along, inset, x):
        if i == 0:
            return shade(CASING, 2)
        if i == 1:
            # the band round the shell's top, fastened as the shell's joints are: rivets or small bolts every four
            # pixels, or the hoops' one hex bolt a flat (every eight)
            if j >= 1:
                return shade(CASING, 9)
            every = 8 if FURNACE_LOOK == 'banded' else 4
            return shade(CASING, 1 if (x - 1) % every == 0 else 6)
        if i == 2:
            return shade(CASING, 8)
        if i == 3:
            return plates(j, cone_rows, inset, 2, x)
        if i == 4:
            return shade(CASING, 7)
        if i == 5:
            return shade(PIPE, 3 if j == 0 else 4)
        if i == 6:
            return shade(PIPE, 1)
        if i == 7:
            return shade(PIPE, 6)
        return mouth(STOVE_CONE[-2][1] - along, 2.5, throat=0)
    return facet(shape, STOVE_CONE_SIZE, paint)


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
    save(stack_side(), 'stack_side')
    save(stack_corner(), 'stack_corner')
    save(bosh_side(), 'bosh_side')
    save(bustle(), 'bustle')
    save(bustle_top(), 'bustle_top')
    save(hearth_side(), 'hearth_side')
    save(stove_shell(), 'stove_shell')
    save(stove_shell_head(), 'stove_shell_head')
    save(stove_shell_foot(), 'stove_shell_foot')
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
    # the jacket's and stove's tops their casing's, the bosh's its pipes', the converter's its steel
    for w, pal in ((JACKET, CASING), (BOSH, PIPE), (STOVE_SHELL, CASING), (VESSEL_BODY[0], STEEL),
                   (VESSEL_SHOULDER[0], STEEL)):
        save(cap(w, pal=pal), f'cap_{w}')
    save(ring_top(), 'ring_top')
    save(top_cone(), 'top_cone')
    save(stove_cone(), 'stove_cone')
    save(converter_shell(), 'converter_shell')
    save(mouth_ring(), 'mouth')
    save(lining(), 'lining')
    save(mouth_floor(), 'mouth_floor')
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
    lo, hi, eps = 2, 4, 0.1

    def peephole(frm, to, out_face, angle=0, origin=(c, c)):
        """The peephole on a stock's outer face, low on it, 0.1 proud (any closer and they flicker)."""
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
    pipe = {k: '#bustle' for k in 'nsew'} | {'u': '#bustle_top', 'd': '#steel'}
    out += box((0, y0, 0), (48, y1, 6), pipe, 'nsewud')
    out += box((0, y0, 42), (48, y1, 48), pipe, 'nsewud')
    out += box((0, y0, 6), (6, y1, 42), pipe, 'ewud')
    out += box((42, y0, 6), (48, y1, 42), pipe, 'ewud')
    out += tuyere_boxes(lit)
    return out


def stack():
    """A stack ring: stone brick on its flats facing the sides and casing on its corners, as it is built, its top showing
    round what stands on it."""
    return octagon(RING, 0, 16, ('#stack_side', '#stack_corner'), MIDDLE, top=R.cap_face('#ring_top', RING))


def top_shapes():
    """The top's smooth shape (0.53.6; since 0.78.0 its cone alone): (shape, where its axis stands, its material, its
    texture's size, which way it lies if it lies on its side)."""
    return [(O.Revolved(TOP_CONE), (MIDDLE[0], 0, MIDDLE[1]), 'cone', TOP_CONE_SIZE, None)]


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
    'sand': tex('sand'), 'glow': tex('glow'), 'bosh_side': tex('bosh_side'), 'cap_bosh': tex(f'cap_{BOSH}'),
    'stack_side': tex('stack_side'), 'stack_corner': tex('stack_corner'), 'ring_top': tex('ring_top'),
    'bustle': tex('bustle'), 'bustle_top': tex('bustle_top'),
}
# the top's boxes: its hopper, a Hopper's own textures, and its ducts
TOP_TEXTURES = {'particle': tex('top_cone'), 'top': 'minecraft:block/hopper_top',
                'side': 'minecraft:block/hopper_outside', 'inside': 'minecraft:block/hopper_inside', 'steel': tex('steel')}
# the smooth shapes' textures, by their materials
TOP_SHAPE_TEXTURES = {'particle': tex('top_cone'), 'cone': tex('top_cone')}


# the stove, in its own pixels: 32 across

STOVE_MIDDLE = (16, 16)


def stove_base(lit):
    """The stove's foot: its plinth, its burner on the front with a peephole that glows while it burns, flanges either
    side where the gas and air mains would meet it, and the shell's first half block."""
    out = box((0, 0, 0), (32, 6, 32), '#stone_brick')
    out += octagon(STOVE_SHELL, 6, 16, '#shell_foot', STOVE_MIDDLE, row_top=16)
    (bx0, by0, bz0), (bx1, by1, bz1) = BURNER
    out += box((bx0, by0, bz0), (bx1, by1, bz1), '#steel', 'newud')
    out += box((14, by1, -2), (18, by1 + 3, 2.5), '#steel', 'newu')
    (px0, py0), (px1, py1) = PEEPHOLE
    out.append(element((px0, py0, bz0 - 0.1), (px1, py1, bz0 - 0.1),
                       {'north': face('#glow' if lit else '#cap_shell', [6, 6, 10, 10])}, light=lit))
    out += box((30, 7, 12), (32, 13, 20), '#steel', 'nsewu')
    out += box((0, 7, 12), (2, 13, 20), '#steel', 'nsewu')
    return out


def stove_shell_layer(texture='#shell'):
    """A block of the shell: one of its middle courses, or with '#shell_head' its top layer of casing."""
    return octagon(STOVE_SHELL, 0, 16, texture, STOVE_MIDDLE)


def stove_dome():
    """The top block's boxes: the shell's last four pixels, under the band round its top. Its cone is smooth
    (stove_shapes)."""
    return octagon(STOVE_SHELL, 0, 4, '#shell_head', STOVE_MIDDLE, row_top=32)


def stove_shapes():
    """The stove's smooth top: its band, cone and flue, about its axis."""
    return [(O.Revolved(STOVE_CONE), (STOVE_MIDDLE[0], 0, STOVE_MIDDLE[1]), 'cone', STOVE_CONE_SIZE, None)]


STOVE_TEXTURES = {
    'particle': tex('stove_shell'), 'stone_brick': tex('stone_brick'), 'shell': tex('stove_shell'),
    'shell_head': tex('stove_shell_head'), 'shell_foot': tex('stove_shell_foot'),
    'cap_shell': tex(f'cap_{STOVE_SHELL}'), 'steel': tex('steel'), 'glow': tex('glow'),
}
STOVE_SHAPE_TEXTURES = {'particle': tex('stove_shell'), 'cone': tex('stove_cone')}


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
    material, its texture's size, the way it lies on its side or None). gen_obj writes each upright about its own axis;
    here it is laid down if it lies, its normals and the shading baked from them turned with it, and moved into place.
    transform: a last move of each vertex in pixels, for an item drawn at another size. Returns the model's location.
    """
    path = G.asset('models', *location.split('/')) + '.obj'
    lib = os.path.basename(path)[:-4] + '.mtl'
    lines = ['# made by tools/gen_blast_furnace.py with tools/gen_obj.py', f'mtllib {lib}']
    count = 0
    with tempfile.TemporaryDirectory() as tmp:
        for n, (shape, at, material, size, laid) in enumerate(shapes):
            part = os.path.join(tmp, f'{n}.obj')
            shape.write(part, size, centre=(0, 0), foot=0, colours=colours, material=material)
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
    model('bosh', framed(bosh(False), FRAMES[FOOT]), SECTION_TEXTURES)
    model('bosh_lit', framed(bosh(True), FRAMES[FOOT]), SECTION_TEXTURES)
    model('stack', framed(stack(), FRAMES[FOOT]), SECTION_TEXTURES)
    smooth_model('top', top_shapes(), TOP_SHAPE_TEXTURES, FRAMES[FOOT])
    model('top_hopper', framed(hopper(), FRAMES[FOOT]), TOP_TEXTURES)
    model('top_duct', duct(), TOP_TEXTURES)
    # every other block draws nothing, but crumbles as its section does
    for name, particle in (('part', 'stone_brick'), ('stove_part', 'stove_shell')):
        G.write_json(G.asset('models', 'block', 'blast_furnace', name + '.json'), {'textures': {'particle': tex(particle)}})

    model('stove_base', stove_base(False), STOVE_TEXTURES)
    model('stove_base_lit', stove_base(True), STOVE_TEXTURES)
    model('stove_shell', stove_shell_layer(), STOVE_TEXTURES)
    model('stove_shell_head', stove_shell_layer('#shell_head'), STOVE_TEXTURES)
    model('stove_dome', stove_dome(), STOVE_TEXTURES)
    for facing, (x, z) in STOVE_TOP_BLOCK.items():
        smooth_model(f'stove_smooth_{facing}', stove_shapes(), STOVE_SHAPE_TEXTURES, (x * 16, 6 * 16, z * 16))

    model('converter_cradle', cradle(), CONVERTER_TEXTURES)
    G.write_json(G.asset('models', 'block', 'bessemer_converter', 'vessel.json'),
                 {**BASE, 'textures': CONVERTER_TEXTURES, 'elements': vessel()})

    # the items
    hearth = lower + upper + runner() + notch_trough()
    item_model('blast_furnace_hearth', hearth, SECTION_TEXTURES, 0.5, MIDDLE, 8, 0.21)
    item_model('blast_furnace_bosh', bosh(False), SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21)
    item_model('blast_furnace_stack', stack(), SECTION_TEXTURES, 0.5, MIDDLE, 4, 0.21)
    item_model('blast_furnace_top', hopper(), TOP_TEXTURES, 0.5, MIDDLE, 7, 0.21, shapes=top_shapes(),
               shape_textures=TOP_SHAPE_TEXTURES)
    stove = stove_base(False)
    for layer in range(1, 6):
        stove += shifted(stove_shell_layer('#shell_head' if layer == 5 else '#shell'), 0, layer * 16, 0)
    stove += shifted(stove_dome(), 0, 6 * 16, 0)
    item_model('hot_blast_stove', stove, STOVE_TEXTURES, 0.25, STOVE_MIDDLE, 14.3, 0.12, shapes=stove_shapes(),
               shape_textures=STOVE_SHAPE_TEXTURES)
    G.write_json(G.asset('models', 'item', 'bessemer_converter.json'), {
        **BASE, 'textures': CONVERTER_TEXTURES, 'elements': R.untinted(cradle() + vessel()),
        'display': R.display(1, 8, 0.625, 225)})
    G.write_json(G.asset('models', 'item', 'pig_iron.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/pig_iron'}})


# A blockstate turns a model's faces but not the shading an OBJ model bakes into its colours, so a smooth model turned a
# quarter would shade its east and west flats as its north and south ones. So smooth models are never turned: the
# top's cone (and the hopper on it) stand round its middle the same whichever way it faces, and the stove's cone has a
# model for each way,
# its axis at the corner of the block that draws it that the stove's middle is at: the block a stove faced each way
# has its top's north-west part (24) in, across its two by two (HotBlastStove's parts turned about its middle).
UNTURNED = {'top'}
# the top's side middles (BlastFurnaceSection's parts), each by the way out of it as drawn facing north, in degrees
# round from north as a blockstate turns a model: where a duct stands out to a pipe (the top_duct model faces north)
DUCTS = {1: 0, 5: 90, 7: 180, 3: 270}
STOVE_TOP_BLOCK = {'north': (0, 0), 'east': (1, 0), 'south': (1, 1), 'west': (0, 1)}


def apply(name, facing, folder='blast_furnace'):
    a = {'model': f'esoterra_core:block/{folder}/{name}'}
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
                elif name in UNTURNED:
                    if facing == 'north':
                        cases.append({'when': {'part': str(part)}, 'apply': apply(name, facing)})
                else:
                    cases.append({'when': {'part': str(part), 'facing': facing}, 'apply': apply(name, facing)})
        if kind == 'top':
            # the hopper on the cone, and a duct out of each side's middle a pipe joins (DUCT)
            cases.append({'when': {'part': str(FOOT)}, 'apply': apply('top_hopper', 'north')})
            for facing in FACING_Y:
                for part, turn in DUCTS.items():
                    a = {'model': 'esoterra_core:block/blast_furnace/top_duct'}
                    if (FACING_Y[facing] + turn) % 360:
                        a['y'] = (FACING_Y[facing] + turn) % 360
                    cases.append({'when': {'part': str(part), 'facing': facing, 'duct': 'true'}, 'apply': a})
        others = '|'.join(str(p) for p in range(18) if p not in draws)
        cases.append({'when': {'part': others}, 'apply': {'model': 'esoterra_core:block/blast_furnace/part'}})
        G.write_json(G.asset('blockstates', f'blast_furnace_{kind}.json'), {'multipart': cases})

    cases = []
    for facing in FACING_Y:
        for lit in ('false', 'true'):
            cases.append({'when': {'part': '0', 'facing': facing, 'lit': lit},
                          'apply': apply('stove_base' + ('_lit' if lit == 'true' else ''), facing)})
        cases.append({'when': {'part': '4|8|12|16', 'facing': facing}, 'apply': apply('stove_shell', facing)})
        cases.append({'when': {'part': '20', 'facing': facing}, 'apply': apply('stove_shell_head', facing)})
        cases.append({'when': {'part': '24', 'facing': facing}, 'apply': apply('stove_dome', facing)})
        cases.append({'when': {'part': '24', 'facing': facing},
                      'apply': {'model': f'esoterra_core:block/blast_furnace/stove_smooth_{facing}'}})
    others = '|'.join(str(p) for p in range(28) if p % 4)
    cases.append({'when': {'part': others}, 'apply': {'model': 'esoterra_core:block/blast_furnace/stove_part'}})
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


def section_blocks(b, kind, origin, facing='north', lit=False, ducts=()):
    """A whole section into a Ponder schematic, its lowest north-west corner at origin; `ducts`, the top's parts a pipe
    joins."""
    ox, oy, oz = origin
    for part in range(SECTION_PARTS[kind]):
        x, y, z = turned((part % 3, part // 9, part // 3 % 3), facing, 3)
        b[(ox + x, oy + y, oz + z)] = (f'esoterra_core:blast_furnace_{kind}', {
            'part': str(part), 'facing': facing, 'lit': 'true' if lit else 'false',
            'duct': 'true' if part in ducts else 'false'})


def furnace_blocks(b, origin, rings=2, ducts=()):
    """A whole furnace faced north, from its hearth's lowest north-west corner: hearth, bosh, rings and top, with a duct
    out of each of the top's parts in `ducts`; returns the top's height."""
    ox, oy, oz = origin
    section_blocks(b, 'hearth', (ox, oy, oz))
    section_blocks(b, 'bosh', (ox, oy + 2, oz))
    for ring in range(rings):
        section_blocks(b, 'stack', (ox, oy + 3 + ring, oz))
    section_blocks(b, 'top', (ox, oy + 3 + rings, oz), ducts=ducts)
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
            'What a _blast furnace_ makes: iron with _4%_ carbon in it, brittle and quick to melt (_Searing_). A '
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
            'Two across, seven tall. Burns _top gas_, _hydrogen_, _fuel gas_ or _ethylene_ piped into its plinth to '
            'heat its bricks, up to _1,300 °C_, and blows _air_ through them as _hot blast_ once they pass _900 °C_.'),
        'block.esoterra_core.hot_blast_stove.tooltip.condition1': 'Hot blast',
        'block.esoterra_core.hot_blast_stove.tooltip.behaviour1': (
            'Pipe it into a bosh with _steel_ pipes: it smelts _twice as fast_ on the same coke. A stove takes a mB of '
            'top gas for every _4_ of hot blast it gives.'),
        'block.esoterra_core.hot_blast_stove.tooltip.condition2': 'Lighting',
        'block.esoterra_core.hot_blast_stove.tooltip.behaviour2': (
            'Light it with _flint and steel_. Out of gas the flame goes out, but bricks still over _600 °C_ light the '
            'next gas themselves. A _shovel_ puts it out for good.'),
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
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
