"""
The rocket's sections as Create would draw them (0.47.0, Taran's ask of 2026-11-29: "Can you make the rocket look cool
when assembled in a way that fits Create's aesthetic?"; titanium in place of copper in 0.47.1: "Can you make it use
titanium? Get rid of the copper and give it textures that match Create's quality."). Bodies are eight-sided, as Create's
shafts and cogs are: riveted titanium kerosene tanks and polished aluminium oxygen tanks between brass bands, a cargo
hold in the item vault's navy, an engine bay of industrial iron on four titanium fins round a steel bell, and a titanium
nose tapering smoothly to a brass tip (0.54.0; it went up in steps before), with portholes, a hatch and a cabin of three
of Create's seats inside. The launch pad is a deck of andesite plates with a grate in its middle for the flame.

Textures are painted as Create paints its own: a few shades of each metal, picked by hand rather than by noise. Each
flat of a body is shaded as Create shades a face of its fluid tank, dark at its edges and light across its middle, so
the flats read as the staves of a barrel; seams are a dark groove over a lit row; frames are lit along their top and
left and shadowed along their bottom and right.

Each section is drawn by its core block alone (RocketSectionBlock), in the core's own frame: the section's middle column
is the core's, so a body is centred on x = z = 8 and spans -16 to 32. An eight-sided body is four boxes, two square and
two turned 45 degrees, each drawing only its two ends, which are the octagon's flats. A top or bottom is one square face,
cut to an octagon by its texture, so the models are cutout. Textures are 1 texel to the pixel, as vanilla's are.

The nose's cone can't be boxes and slope, so it is a mesh (tools/gen_obj.py, Forge's OBJ loader): eight flats, as the
body's, curving in to the tip, split between the two blocks up its middle that draw it.
"""
import math

from PIL import Image

import gen_obj

G = None  # gen_assets, set by run()

T8 = math.tan(math.pi / 8)  # an octagon's side over its width across the flats

# Create's own palettes, darkest first: brass (its brass block), the item vault's navy and its iron bands, industrial
# iron, andesite (its casing). Titanium is the mod's own warm grey and aluminium the mod's cool white, each in eight
# shades about as far apart as the eight of Create's copper fluid tank.
TITANIUM = [(94, 90, 88), (104, 100, 97), (114, 110, 106), (125, 121, 116), (135, 131, 125), (146, 142, 135),
            (158, 153, 146), (171, 166, 158)]
ALUMINIUM = [(150, 157, 166), (163, 170, 179), (176, 183, 191), (188, 195, 203), (199, 206, 213), (210, 216, 222),
             (220, 225, 230), (232, 236, 240)]
BRASS = [(114, 71, 49), (158, 105, 71), (191, 142, 85), (206, 160, 90), (215, 170, 94), (228, 183, 99),
         (238, 193, 104), (247, 203, 108), (251, 220, 125), (255, 235, 140)]
NAVY = [(49, 48, 55), (53, 52, 61), (57, 56, 66), (65, 65, 80), (68, 72, 90), (70, 78, 97), (73, 86, 105), (75, 94, 113)]
VAULT_IRON = [(105, 105, 98), (132, 130, 119), (159, 155, 147), (188, 182, 174)]
IRON = [(43, 43, 46), (53, 52, 56), (63, 62, 66), (68, 68, 68), (73, 72, 72), (79, 79, 79), (89, 88, 88),
        (103, 97, 97), (117, 113, 113), (141, 139, 139), (152, 151, 151)]
ANDESITE = [(53, 59, 57), (64, 69, 67), (73, 76, 74), (80, 83, 81), (88, 91, 88), (96, 99, 95), (104, 108, 104),
            (112, 117, 112), (130, 135, 132), (143, 150, 145), (154, 164, 157), (168, 179, 171)]
# a bell glowing as it fires, from dull red at its mouth to near white in its throat
GLOW = [(150, 44, 24), (196, 64, 28), (232, 106, 40), (250, 158, 66), (255, 212, 124), (255, 242, 206)]
STEEL = [(60, 60, 65), (68, 68, 73), (77, 77, 82), (86, 86, 91), (95, 95, 99), (104, 103, 107), (114, 113, 116),
         (124, 123, 126)]
# a porthole's glass, darkest first, the last its glint
GLASS = [(52, 64, 76), (64, 80, 94), (84, 104, 120), (176, 200, 212)]
# the colours heat leaves on steel, from the bell's throat outward: straw, bronze, purple, blue
HEAT = [(196, 170, 112), (164, 116, 78), (122, 92, 128), (88, 104, 150)]
FROST = (238, 243, 247)
# the hydrogen tank's blankets (0.54.0): a warm cream, apart from the oxygen tank's cool polished aluminium
CREAM = [(170, 163, 148), (184, 177, 162), (197, 191, 177), (209, 204, 191), (219, 215, 203), (228, 225, 214),
         (236, 234, 225), (243, 242, 235)]

CLEAR = (0, 0, 0, 0)


def run(gen):
    global G
    G = gen
    textures()
    models()
    fusion_heater()


# ------------------------------------------------------------------------------------------------ painting

def mix(a, b, k):
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def sheet(w, h=None, fill=CLEAR):
    return Image.new('RGBA', (w, h or w), fill)


def put(img, x, y, colour):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), tuple(colour[:3]) + (255,))


def paint(img, x, y, pal, i):
    """A pixel of the palette's shade i, held to the palette's ends."""
    put(img, x, y, pal[max(0, min(len(pal) - 1, i))])


# A body's flat, 19 pixels across, is centred on a 32-texel texture: columns 6 to 25, the outer two half shown. Create's
# fluid tank shades a face's columns dark at its edges and light across its middle, with a stave or two a shade down;
# each flat here is shaded the same way (0 at its edges, 5 across its middle).
STAVE = [0, 2, 3, 3, 4, 4, 5, 4, 5, 5, 5, 5, 4, 5, 4, 4, 3, 3, 2, 0]


def stave(x):
    return STAVE[min(max(x - 6, 0), len(STAVE) - 1)]


def fill(img, pal, shade):
    """Every pixel of the texture, shade(x, y) picking its palette shade."""
    for y in range(img.height):
        for x in range(img.width):
            paint(img, x, y, pal, shade(x, y))
    return img


def light(nx, ny):
    """How lit an edge facing (nx, ny) on the texture is, from -1 to 1: lit from the top left, as Create lights its
    bevels."""
    d = math.hypot(nx, ny) or 1
    return -(nx + ny) / d / math.sqrt(2)


def octagon_mask(img, w, colour_at=None):
    """Clears everything outside an octagon w across its flats, centred on the texture; colours what is inside,
    colour_at(x, y, depth, lit) choosing each pixel, where depth is how far in from the edge it is and lit how lit the
    nearest edge is."""
    size = img.width
    a = w / 2
    for y in range(size):
        for x in range(size):
            sx, sy = x + 0.5 - size / 2, y + 0.5 - size / 2
            dx, dy = abs(sx), abs(sy)
            depths = (a - dx, a - dy, (a * math.sqrt(2) - dx - dy) / math.sqrt(2))
            depth = min(depths)
            if depth < 0:
                img.putpixel((x, y), CLEAR)
            elif colour_at:
                k = depths.index(depth)
                normal = ((math.copysign(1, sx), 0), (0, math.copysign(1, sy)),
                          (math.copysign(1, sx), math.copysign(1, sy)))[k]
                c = colour_at(x, y, depth, light(*normal))
                if c is not None:
                    put(img, x, y, c)
    return img


def ring(img, cx, cy, r_out, r_in, pal, lit=6, shadow=3, clear=True, rim=None):
    """
    A round rim between two circles round (cx, cy), raised: its outer half lit on its top left and its inner half on
    its bottom right, each at most two shades from its own. Inside, cleared (a porthole) unless told not to; outside,
    rim gives the plate's shade for a pixel of shadow cast under its bottom right.
    """
    for y in range(img.height):
        for x in range(img.width):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            k = light(dx, dy)
            if d <= r_in:
                if clear:
                    img.putpixel((x, y), CLEAR)
            elif d <= r_out:
                outer = d > (r_in + r_out) / 2
                paint(img, x, y, pal, round(lit + 1.5 * k) if outer else round(shadow - 1.5 * k))
            elif rim and d <= r_out + 1 and k < -0.3:
                rim(x, y)


def bolt(img, x, y, pal, lit, dark):
    """A bolt head as Create draws one: a lit pixel, and a shadow beside and below it."""
    paint(img, x, y, pal, lit)
    paint(img, x + 1, y + 1, pal, dark)


def size_for(w):
    return 16 if w <= 16 else 32 if w <= 32 else 64


# ------------------------------------------------------------------------------------------------ textures

def tex(name):
    return f'esoterra_core:block/rocket/{name}'


def save(img, name):
    G.save_png(img, G.asset('textures', 'block', 'rocket', name + '.png'))


# the kerosene tank's two welded seams, as rows down from its top; row 0 sits under the band of the section above
SEAMS = (9, 19)


def titanium_plate():
    """
    The kerosene tank, drawn as Create draws its fluid tank but in titanium: three plates welded at two seams, each seam
    a dark groove over a lit row, with a rivet by each end of a seam.
    """
    def shade(x, y):
        i = stave(x)
        if y == 0:
            return i - 1
        if y in SEAMS:
            return min(i, 1)
        if y - 1 in SEAMS:
            return 1 if i == 0 else i + 2
        return i
    img = fill(sheet(32), TITANIUM, shade)
    for row in SEAMS:
        for x in (8, 23):
            bolt(img, x, row + 3, TITANIUM, 7, stave(x + 1) - 2)
    return img


def aluminium_plate():
    """
    The oxygen tank's aluminium, polished as the aluminium columns are: no seams or bolts, each flat shaded round with
    a bright streak left of its middle, and a ragged edge of frost along its foot, where the cold settles.
    """
    streak = {10: 1, 11: 2, 12: 2, 13: 1}
    img = fill(sheet(32), ALUMINIUM, lambda x, y: stave(x) + streak.get(x, 0) - (y == 0))
    frost = [2, 1, 3, 1, 0, 2, 1, 1, 3, 2, 0, 1, 2, 1, 1, 3, 1, 0, 2, 1, 2, 3, 1, 1, 0, 2, 1, 3, 2, 1, 1, 0]
    for x in range(32):
        for y in range(28 - frost[x], 29):
            put(img, x, y, mix(img.getpixel((x, y)), FROST, 0.6 if y > 28 - frost[x] else 0.35))
    return img


def navy_plate(door=False):
    """
    The cargo hold in the item vault's navy, each flat shaded as the vault's sides are, with the vault's iron bolts at
    its corners; on its north, a door framed in the vault's iron, its panel set back, with a brass handle.
    """
    img = fill(sheet(32), NAVY, lambda x, y: stave(x) + 1 - (y == 0))
    if not door:
        for x in (9, 21):
            for y in (4, 24):
                put(img, x, y, VAULT_IRON[3])
                put(img, x + 1, y, VAULT_IRON[2])
                put(img, x, y + 1, VAULT_IRON[1])
                put(img, x + 1, y + 1, VAULT_IRON[0])
        return img
    x0, x1, y0, y1 = 10, 21, 5, 28
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x == x0 or y == y0:
                put(img, x, y, VAULT_IRON[3 if x < x1 and y < y1 else 2])
            elif x == x1 or y == y1:
                put(img, x, y, VAULT_IRON[1])
            else:
                # set back behind the frame, so in its shadow along its top and left
                paint(img, x, y, NAVY, stave(x) - (x == x0 + 1 or y == y0 + 1))
    for y in (9, 23):
        put(img, x0 - 1, y, VAULT_IRON[2])
        put(img, x0 - 1, y + 1, VAULT_IRON[0])
    for y, i in ((15, 8), (16, 6), (17, 3)):
        paint(img, x1 - 2, y, BRASS, i)
    return img


def insulation():
    """
    The hydrogen tank (0.54.0), wrapped in cream blankets against the cold, quilted as Create quilts its seats: a
    stitched seam every seven rows, the blanket puffed a shade up under each and pulled a shade down over it, the
    panels stitched down the middle of every other band, a button where the stitches cross.
    """
    rows = (2, 9, 16, 23)

    def shade(x, y):
        i = stave(x) + 1
        if y in rows:
            return i - 2
        if y - 1 in rows:
            return i + 1
        if y + 1 in rows:
            return i - 1
        band = sum(1 for r in rows if y > r)
        if band % 2 == 1 and x in (15, 16):
            return i - 1
        return i
    img = fill(sheet(32), CREAM, shade)
    for i, r in enumerate(rows):
        if i % 2 == 0:
            for x in (15, 16):
                paint(img, x, r, CREAM, stave(x) - 2)
        else:
            paint(img, 15, r, CREAM, 0)
            paint(img, 16, r + 1, CREAM, stave(16))
    return img


def decoupler_plate():
    """
    The decoupler's ring (0.54.0): titanium, shaded round as the tanks are, split across its middle by the seam it
    parts along, a dark groove over a lit row, with a brass bolt either side of it every four pixels, the bolts that
    let go.
    """
    seam = 6

    def shade(x, y):
        i = stave(x)
        if y == 0:
            return i - 1
        if y == seam:
            return min(i, 1)
        if y == seam + 1:
            return 1 if i == 0 else i + 2
        return i
    img = fill(sheet(32), TITANIUM, shade)
    for x in range(8, 25, 4):
        bolt(img, x, seam - 2, BRASS, 8, 3)
        bolt(img, x, seam + 3, BRASS, 8, 3)
    return img


def iron_plate():
    """
    The engine bay in Create's industrial iron, each flat shaded round, with a rivet in each corner and three louvres
    across its middle to let the heat out, each a dark slot over a lit lip.
    """
    louvres = (6, 9, 12)

    def shade(x, y):
        i = stave(x) + 3
        if y == 0:
            return i - 1
        if 9 <= x <= 22:
            if y in louvres:
                return 2
            if y - 1 in louvres:
                return 8
        return i
    img = fill(sheet(32), IRON, shade)
    for x in (8, 23):
        for y in (2, 14):
            bolt(img, x, y, IRON, 10, stave(x + 1) + 1)
    return img


def bands():
    """A band three rows tall, a pixel proud of the body: brass, lit along its top edge and in shadow along its foot,
    with a rivet every five pixels; each flat a shade or two down at its edges, as the bodies are."""
    img = sheet(32)
    for x in range(32):
        e = 0 if stave(x) >= 4 else -1 if stave(x) >= 2 else -2
        for y, i in ((0, 8), (1, 6), (2, 4)):
            paint(img, x, y, BRASS, i + e)
    for x in (8, 13, 18, 23):
        bolt(img, x, 1, BRASS, 9, 2)
    return img


def bulkhead(w=48):
    """A section's top or bottom: a raised brass rim round a plate of industrial iron, with a ring of eight bolts and a
    round hatch in its middle."""
    size = size_for(w)
    img = sheet(size)
    c = size / 2

    def colour(x, y, depth, lit):
        if depth < 1:
            return BRASS[round(6 + 1.5 * lit)]
        if depth < 2:
            return BRASS[round(4 - 1.5 * lit)]
        if depth < 3 and lit > 0.3:
            return IRON[4]
        return IRON[6]
    octagon_mask(img, w, colour)
    for i in range(8):
        angle = math.pi / 8 + i * math.pi / 4
        r = w / 2 - 5
        bolt(img, int(c + math.cos(angle) * r), int(c + math.sin(angle) * r), IRON, 10, 4)
    for y in range(size):
        for x in range(size):
            if math.hypot(x + 0.5 - c, y + 0.5 - c) <= 5:
                put(img, x, y, IRON[5])
    ring(img, c, c, 7, 5, IRON, lit=9, shadow=4, clear=False, rim=lambda x, y: put(img, x, y, IRON[4]))
    for x in range(int(c) - 2, int(c) + 2):
        put(img, x, int(c) - 1, IRON[9])
        put(img, x, int(c), IRON[3])
    return img


def cabin_wall(window=False, hatch=False):
    """
    The cabin's titanium, rows 3 to 20 of the texture (21 to 4 pixels up the nose), shaded as the tanks are. A porthole
    is a raised brass rim round dark glass with a glint on it; seen from inside, the glass's face is turned away and
    not drawn, so the crew see out. The hatch is a titanium door, hinged in brass, with a brass wheel in its middle,
    four spokes to its hub.
    """
    img = fill(sheet(32), TITANIUM, lambda x, y: stave(x) - (y == 3))

    def wall(x, y):
        paint(img, x, y, TITANIUM, stave(x) - 2)
    if window:
        for y in range(32):
            for x in range(32):
                dx, dy = x + 0.5 - 16, y + 0.5 - 12
                if math.hypot(dx, dy) <= 3.0:
                    put(img, x, y, GLASS[2 if light(dx, dy) < -0.5 else 1 if dy > 0 else 0])
        for x, y in ((14, 10), (15, 10), (14, 11)):
            put(img, x, y, GLASS[3])
        ring(img, 16, 12, 4.5, 3.0, BRASS, clear=False, rim=wall)
    if hatch:
        x0, x1, y0, y1 = 10, 21, 4, 20
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if x in (x0, x1) and y in (y0, y1):
                    continue
                if x == x0 or y == y0:
                    paint(img, x, y, TITANIUM, 7)
                elif x == x1 or y == y1:
                    paint(img, x, y, TITANIUM, 1)
        for y in (7, 16):
            put(img, x0 - 1, y, BRASS[7])
            put(img, x0, y, BRASS[5])
            put(img, x0 - 1, y + 1, BRASS[4])
            put(img, x0, y + 1, BRASS[2])
        ring(img, 16, 12, 3.6, 2.4, BRASS, lit=7, shadow=4, clear=False,
             rim=lambda x, y: paint(img, x, y, TITANIUM, stave(x) - 1))
        for x, y, i in ((15, 11, 8), (16, 11, 6), (15, 12, 6), (16, 12, 3), (15, 10, 6), (16, 10, 5), (15, 13, 4),
                        (16, 13, 3), (14, 11, 6), (14, 12, 5), (17, 11, 4), (17, 12, 3)):
            put(img, x, y, BRASS[i])
        for x, y in ((14, 10), (17, 10), (14, 13), (17, 13)):
            paint(img, x, y, TITANIUM, stave(x) - 2)
    return img


def cabin_inside(window=False):
    """The cabin's walls inside, padded in the vault's navy and quilted in squares, a button at each corner, as Create
    quilts its seats; a porthole's brass rim seen from inside."""
    def shade(x, y):
        sx, sy = (x - 1) % 5, (y - 3) % 6
        if sx == 0 and sy == 0:
            return 1
        if sx == 0 or sy == 0:
            return 3
        if sx == 1 or sy == 1:
            return 6
        return 5
    img = fill(sheet(32), NAVY, shade)
    if window:
        ring(img, 16, 12, 4.0, 3.0, BRASS, lit=5, shadow=3)
    return img


def nose_cone():
    """
    One flat of the nose's cone unrolled (0.54.0), a texel to the pixel: the foot on the bottom row, the tip a slant of
    NOSE_CONE.length above it, every flat drawing the same. Titanium shaded across each flat as the body's flats are,
    dark at its edges, in three courses of plate, each seam a dark groove over a lit row with a rivet by each end; brass
    from CONE_BRASS up, raised a little on a lit collar. The shading up the cone is the mesh's own.
    """
    w, h = CONE_TEXTURE
    img = sheet(w, h)
    brass = NOSE_CONE.slant_at(CONE_BRASS)
    seams = [round(NOSE_CONE.slant_at(y)) for y in CONE_SEAMS]
    for row in range(h):
        s = h - row - 0.5
        half = NOSE_CONE.half_width(min(s, NOSE_CONE.length))
        for x in range(w):
            t = x + 0.5 - w / 2
            # across the flat as a body's flat is shaded, squeezed to the flat's width here
            i = STAVE[min(len(STAVE) - 1, max(0, int((t + half) / (2 * half) * len(STAVE))))] if half > 0.5 else 3
            if s >= brass:
                paint(img, x, row, BRASS, (3, 4, 5, 6, 6, 7)[i] + (2 if s - brass < 1 else 0))
            elif brass - s < 1 or any(seam <= s < seam + 1 for seam in seams):
                paint(img, x, row, TITANIUM, min(i, 1))
            elif any(seam - 1 <= s < seam for seam in seams):
                paint(img, x, row, TITANIUM, 1 if i == 0 else i + 2)
            else:
                paint(img, x, row, TITANIUM, i)
    for seam in seams:
        s = seam - 3.5
        half = NOSE_CONE.half_width(s)
        if half >= 5:
            for x in (math.floor(w / 2 - half + 2), math.floor(w / 2 + half - 2.5)):
                bolt(img, x, int(h - s), TITANIUM, 7, 3)
    return img


def brass_tip():
    """The fuel line's clamps: brass, in courses."""
    return fill(sheet(32), BRASS, lambda x, y: (8, 6, 5, 3)[y % 4])


def fin_texture():
    """
    A fin's side, a texel a pixel: column 0 at its root, 21 pixels out from the section's middle, row 0 at 32 pixels
    up the engine. Titanium, a shade down along its root where it meets the body, a line of rivets beside that, and its
    outline lit as the light catches the edge.
    """
    img = fill(sheet(32), TITANIUM, lambda x, y: 2 if x == 0 else 4)
    for y in range(FIN_TOP):
        edge = fin_reach(y) - FIN_ROOT - 1
        paint(img, edge, 31 - y, TITANIUM, 6)
        if edge > 2:
            paint(img, edge - 1, 31 - y, TITANIUM, 5)
    for y in (2, 6, 10, 14, 18, 22):
        bolt(img, 2, 31 - y - 1, TITANIUM, 7, 2)
    return img


def fin_edge():
    """A fin's leading and trailing edge: its titanium, lit as the light catches the edge, on one side of its two
    texels a shade more than the other."""
    return fill(sheet(32), TITANIUM, lambda x, y: 7 if x % 2 == 0 else 6)


def pipe_texture():
    """The fuel line, titanium: a face four texels across, lit down its second column as a round pipe is."""
    return fill(sheet(32), TITANIUM, lambda x, y: (2, 6, 5, 3)[x % 4])


# the bell, fired, as it heats (0.54.0: it glows hotter the longer it burns): each ring's top and foot as shades of
# GLOW, its throat first, or None for a ring still steel. Just lit, only its throat glows dull red; climbing, the glow
# spreads down it and brightens, until it is near white in the throat and orange at the mouth
HEAT_RINGS = [
    [(1, 0), None, None, None, None, None],
    [(2, 1), (1, 1), (1, 0), (0, 0), None, None],
    [(4, 3), (3, 2), (3, 2), (2, 1), (1, 1), (1, 0)],
    [(5, 4), (4, 4), (4, 3), (3, 2), (2, 2), (2, 1)],
]


def bell(heat=None):
    """
    The bell's rings, two rows each, texture row 2 at its throat (14 pixels up) to row 13 at its mouth (2 up): steel,
    each ring lit along its top, the four nearest the throat tinted as heat tints steel, blue at the throat out through
    purple and bronze to straw; firing, its rings glow as hot as it is.
    """
    img = sheet(32)
    for y in range(32):
        i = max(0, min(len(BELL) - 1, (y - 2) // 2))
        top = (y - 2) % 2 == 0
        glow = None if heat is None else HEAT_RINGS[heat][i]
        for x in range(32):
            if glow:
                c = GLOW[glow[0 if top else 1]]
            else:
                c = STEEL[6 if top else 4]
                if i < len(HEAT):
                    c = mix(c, HEAT[i], 0.28)
            put(img, x, y, c)
    return img


def bell_cap(w, heat=None):
    """A ring's ledge, or the bell's mouth seen from below: a lit rim round its dark inside, darkest toward the throat;
    or, firing, glowing toward the throat as the rings deeper in it glow."""
    ring = [b[0] for b in BELL].index(w)

    def colour(x, y, depth, lit):
        if heat is not None:
            # deeper in is nearer the throat: the rings above this one, a ring to every three pixels
            inner = max(0, ring - int(depth // 3))
            glow = HEAT_RINGS[heat][inner]
            if glow:
                return GLOW[glow[0] if depth >= 1.5 else glow[1]]
        if depth < 1.5:
            return STEEL[round(5 + lit)]
        return STEEL[2 if depth < 3 else 1 if depth < 6 else 0]
    return octagon_mask(sheet(size_for(w)), w, colour)


def plate(img, x0, y0, grate=False, bolts=True):
    """
    A 16-texel plate of the pad, framed as Create frames its andesite casing: an outer edge, then an inner one lit
    along its top and left. A deck plate is andesite alloy, bolted at its corners; the middle one is a grate of
    industrial iron, its bars lit along one side, for the flame to play on.
    """
    pal, field = (IRON, None) if grate else (ANDESITE, 7)
    for y in range(16):
        for x in range(16):
            far = x == 15 or y == 15
            if x in (0, 15) or y in (0, 15):
                i = 5 if (x, y) in ((0, 15), (15, 0)) else 3 if far else 6
            elif x in (1, 14) or y in (1, 14):
                i = 8 if (x == 14 or y == 14) else 10 if not grate else 9
            elif grate:
                i = (8, 6, 2)[(x - 2) % 3]
            else:
                i = field
            paint(img, x0 + x, y0 + y, pal, i)
    if bolts and not grate:
        for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
            bolt(img, x0 + x, y0 + y, ANDESITE, 11, 4)


def pad_top():
    """The deck, 48 texels across in the middle of 64: a grate in the middle of eight plates."""
    img = sheet(64)
    for py in range(3):
        for px in range(3):
            plate(img, 8 + 16 * px, 8 + 16 * py, grate=px == 1 and py == 1)
    return img


def pad_side():
    """A side of the deck, 48 by 16 in the top rows of 64 by 64: three plates, the middle one with a brass-rimmed fuel
    inlet, where pipes join."""
    img = sheet(64)
    for px in range(3):
        plate(img, 8 + 16 * px, 0)
    for y in range(16):
        for x in range(64):
            dx, dy = x + 0.5 - 32, y + 0.5 - 8
            if math.hypot(dx, dy) <= 2.2:
                put(img, x, y, IRON[4] if light(dx, dy) < -0.3 else IRON[2])
    ring(img, 32, 8, 3.8, 2.2, BRASS, clear=False, rim=lambda x, y: put(img, x, y, ANDESITE[4]))
    return img


def pad_vent():
    """
    A side of the deck along its flame trench (0.54.0), where the smoke rolls out: as its other sides, but the middle
    plate open on the trench, louvres of industrial iron across it, each a slot in shadow over a lit lip.
    """
    img = sheet(64)
    for px in range(3):
        plate(img, 8 + 16 * px, 0, bolts=px != 1)
    x0, x1, y0, y1 = 26, 37, 3, 12
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            if x == x0 or y == y0:
                put(img, x, y, IRON[3])
            elif x == x1 or y == y1:
                put(img, x, y, IRON[9])
            else:
                put(img, x, y, IRON[(2, 3, 8)[(y - y0 - 1) % 3]])
    return img


def pad_bottom():
    return fill(sheet(16), ANDESITE, lambda x, y: 3 if x in (0, 15) or y in (0, 15) else 5)


def textures():
    save(titanium_plate(), 'titanium')
    save(aluminium_plate(), 'aluminium')
    save(iron_plate(), 'iron')
    save(navy_plate(), 'navy')
    save(navy_plate(door=True), 'hold_door')
    save(bands(), 'bands')
    save(bulkhead(48), 'bulkhead')
    save(bulkhead(46), 'bulkhead_46')
    save(cabin_wall(), 'cabin')
    save(cabin_wall(window=True), 'cabin_window')
    save(cabin_wall(hatch=True), 'cabin_hatch')
    save(cabin_inside(), 'cabin_inside')
    save(cabin_inside(window=True), 'cabin_inside_window')
    save(nose_cone(), 'nose_cone')
    save(brass_tip(), 'brass')
    save(fin_texture(), 'fin')
    save(fin_edge(), 'fin_edge')
    save(pipe_texture(), 'pipe')
    save(insulation(), 'insulation')
    save(decoupler_plate(), 'decoupler')
    save(bulkhead(44), 'bulkhead_44')
    save(bell(), 'bell')
    for heat in range(len(HEAT_RINGS)):
        save(bell(heat), f'bell_lit_{heat}')
    save(pad_top(), 'pad_top')
    save(pad_side(), 'pad_side')
    save(pad_vent(), 'pad_vent')
    save(pad_bottom(), 'pad_bottom')
    for w, _, _ in BELL:
        save(bell_cap(w), f'bell_{w}')
        for heat in range(len(HEAT_RINGS)):
            save(bell_cap(w, heat), f'bell_{w}_lit_{heat}')


# ------------------------------------------------------------------------------------------------ geometry

C = 8  # the middle of a section, in its core's frame
# the nose's cone, from the top of its cabin, 24 pixels up the nose, to its tip at 80, 46 across its flats at its foot:
# bowed out a little, as noses are (RocketSectionBlock.coneWidth steps the same curve for its shape). Smooth since 0.54.0:
# a ring every two pixels, closer near the tip where it curves most, brass from CONE_BRASS up, seams between its courses
# of plate at CONE_SEAMS; its texture is one flat unrolled, CONE_TEXTURE in size.
def cone_apothem(y):
    return 23 * max(0.0, 1 - (y - 24) / 56) ** 0.75


NOSE_CONE = gen_obj.Revolved([(y, cone_apothem(y)) for y in list(range(24, 75, 2)) + [76, 77.5, 78.75, 79.5, 80]])
CONE_BRASS, CONE_SEAMS, CONE_TEXTURE = 74, (38, 56), (32, 64)
# the bell, ring by ring from its throat inside the engine bay down to its mouth, two pixels off the ground
BELL = [(13, 12, 14), (16, 10, 12), (19, 8, 10), (23, 6, 8), (27, 4, 6), (30, 2, 4)]
# a fin, out from the engine's flat on each side, a pixel of height at a time: how far out from the section's middle
# it reaches. Its foot stands on the pad's rim, its trailing edge sweeps up and out to its tip, and its leading edge runs
# back up the bay at 45 degrees into the body.
FIN_ROOT, FIN_THICK, FIN_TOP = 21, 2, 28


def fin_reach(y):
    if y < 7:
        return 24 + 2 * y
    if y < 12:
        return 38
    return 38 - (y - 11)


# the fin as boxes, a run of rows of one reach to each: (bottom, top, reach)
FIN = []
for _y in range(FIN_TOP):
    if FIN and FIN[-1][2] == fin_reach(_y):
        FIN[-1] = (FIN[-1][0], _y + 1, fin_reach(_y))
    else:
        FIN.append((_y, _y + 1, fin_reach(_y)))
# the fuel line up the north-east flat of the engine and the tanks: how far out its middle is, how wide it is
PIPE_OUT, PIPE_WIDE = 25, 4
# the nose's cone, drawn from the two blocks up its middle over its core: the lower one's part and the height its foot
# is at, and the same for the upper, which draws the tip
NOSE_CONE_PART, NOSE_CONE_FROM = 22, 32
NOSE_TIP_PART, NOSE_TIP_FROM = 31, 48


def face(texture, uv, cull=None):
    f = {'texture': texture, 'uv': [round(v, 4) for v in uv]}
    if cull:
        f['cullface'] = cull
    return f


# A face turned 45 degrees lies between two of the directions Minecraft shades faces by, and which of them it is shaded
# as comes down to rounding, so one step of the cone could come out darker than the next (0.47.0). Such faces are
# shaded by hand instead, halfway between a north or south face (0.8) and an east or west one (0.6), as a tint.
SLANT_SHADE = 'FFB3B3B3'


def element(frm, to, faces, angle=0, light=False, origin=(C, C)):
    e = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to], 'faces': faces}
    if angle:
        e['rotation'] = {'angle': angle, 'axis': 'y', 'origin': [round(origin[0], 4), 8, round(origin[1], 4)]}
    if light:
        e['forge_data'] = {'block_light': 15, 'sky_light': 15}
        e['shade'] = False
    elif abs(angle) == 45:
        e['forge_data'] = {'color': SLANT_SHADE}
        e['shade'] = False
    return e


def facet_uv(width, y0, y1, top, size=32):
    """A flat's UV on a texture its design is centred across: texture row 0 is top pixels up the section, and a texel
    a pixel."""
    unit = 16 / size
    return [(size / 2 - width / 2) * unit, (top - y1) * unit, (size / 2 + width / 2) * unit, (top - y0) * unit]


# the octagon's flats, by which box draws them and with which of its faces
# 0 N, 1 NE, 2 E, 3 SE, 4 S, 5 SW, 6 W, 7 NW; a box turned +45 degrees has its east end to the north-east
FLATS = {0: ('z', 'north'), 4: ('z', 'south'), 2: ('x', 'east'), 6: ('x', 'west'),
         1: (45, 'east'), 5: (45, 'west'), 3: (-45, 'east'), 7: (-45, 'west')}
INWARD = {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}


def octagon(w, y0, y1, flat, top=None, bottom=None, light=False, inward=False):
    """
    An eight-sided body w across its flats from y0 to y1: flat(i, width) gives each flat's face (texture and UV), or
    None to leave it out. top and bottom are a face for its ends (an octagon-cut texture), or None. Inward, its flats
    face in, as walls seen from inside.
    """
    s = w * T8
    a = w / 2
    boxes = {}
    for i in range(8):
        f = flat(i, s)
        if f is None:
            continue
        box, side = FLATS[i]
        if inward:
            side = INWARD[side]
        boxes.setdefault(box, {})[side] = f
    elements = []
    for box, faces in boxes.items():
        if box == 'z':
            frm, to, angle = (C - s / 2, y0, C - a), (C + s / 2, y1, C + a), 0
        else:
            frm, to, angle = (C - a, y0, C - s / 2), (C + a, y1, C + s / 2), (0 if box == 'x' else box)
        if inward:
            # walls of no thickness, at the flats, facing in
            for side, f in faces.items():
                if box == 'z':
                    z = C - a if side == 'south' else C + a
                    elements.append(element((frm[0], y0, z), (to[0], y1, z), {side: f}, angle, light))
                else:
                    x = C - a if side == 'east' else C + a
                    elements.append(element((x, y0, frm[2]), (x, y1, to[2]), {side: f}, angle, light))
            continue
        elements.append(element(frm, to, faces, angle, light))
    for y, f, side in ((y1, top, 'up'), (y0, bottom, 'down')):
        if f is not None:
            elements.append(element((C - a, y, C - a), (C + a, y, C + a), {side: f}, 0, light))
    return elements


def cap_face(texture, w):
    size = size_for(w)
    unit = 16 / size
    return face(texture, [(size / 2 - w / 2) * unit] * 2 + [(size / 2 + w / 2) * unit] * 2)


def band(y0, style=0):
    """A band three pixels tall, a pixel proud of the body, with a bulkhead at each end: one to a section, at its
    foot, so each joint has one."""
    rows = style * 4
    return octagon(48, y0, y0 + 3, lambda i, s: face('#bands', [(16 - s / 2) / 2, rows / 2, (16 + s / 2) / 2,
                                                              (rows + 3) / 2]),
                   cap_face('#bulkhead', 48), cap_face('#bulkhead', 48))


def body_section(body, door=None, piped=False):
    """A section two blocks tall: its band, then its body up to its top, its door (if any) on its north flat; a tank
    carries the fuel line up past it."""
    def flat(i, s):
        texture = door if door and i == 0 else body
        return face(texture, facet_uv(s, 3, 32, 32))
    return band(0) + octagon(46, 3, 32, flat, top=cap_face('#top', 46)) + (pipe(0, 32) if piped else [])


# the four ways a fin can point: (x, z) out, the side its texture runs out along, the side it runs back along
FIN_WAYS = {'north': ((0, -1), 'east', 'west'), 'south': ((0, 1), 'west', 'east'),
            'east': ((1, 0), 'south', 'north'), 'west': ((-1, 0), 'north', 'south')}


def fin_near(y0):
    """Where a fin's row starts, out from the section's middle: at its root under the engine bay, where its foot stands
    free; beside the band (12 to 15 up) at the band's flat, 24 out, and above it at the body's, 23 out. Inside those it
    would be hidden, and its faces would lie flush with the band's top and the body's flats, and flicker."""
    return FIN_ROOT if y0 < 12 else 24 if y0 < 15 else 23


def fin(way, centre):
    """A fin pointing that way from centre (x, z): titanium, its edge lit; its root is inside the body."""
    (dx, dz), along, back = FIN_WAYS[way]
    cx, cz = centre
    t = FIN_THICK / 2
    elements = []
    for i, (y0, y1, reach) in enumerate(FIN):
        near, far = fin_near(y0), reach
        if far <= near:
            continue
        if dx:
            xs = sorted((cx + dx * near, cx + dx * far))
            frm, to = (xs[0], y0, cz - t), (xs[1], y1, cz + t)
        else:
            zs = sorted((cz + dz * near, cz + dz * far))
            frm, to = (cx - t, y0, zs[0]), (cx + t, y1, zs[1])
        u = (far - near) / 2
        u0, u1 = (near - FIN_ROOT) / 2, (far - FIN_ROOT) / 2
        v0, v1 = (32 - y1) / 2, (32 - y0) / 2
        faces = {along: face('#fin', [u0, v0, u1, v1]), back: face('#fin', [u1, v0, u0, v1]),
                 way: face('#edge', [0, v0, FIN_THICK / 2, v1])}
        below = FIN[i - 1][2] if i else 0
        above = FIN[i + 1][2] if i + 1 < len(FIN) else 0
        if above < reach:
            faces['up'] = face('#edge', [0, 0, FIN_THICK / 2, u])
        if below < reach:
            faces['down'] = face('#edge', [0, 0, FIN_THICK / 2, u])
        if y0 < 12:
            faces[INWARD[way]] = face('#edge', [0, v0, FIN_THICK / 2, v1])
        elements.append(element(frm, to, faces))
    return elements


def pipe(y0, y1, centre=(C, C)):
    """The fuel line up the north-east flat from y0 to y1, turned to lie flat on it, with a brass clamp halfway. It
    is drawn 0.1 lower, so its ends never lie flush with a band's foot or a section's top (flush faces flicker); one
    section's meets the next's all the same, and its texture is the same all the way along."""
    r = PIPE_OUT / math.sqrt(2)
    ox, oz = centre[0] + r, centre[1] - r
    h = PIPE_WIDE / 2
    v0, v1 = (32 - y1) / 2, (32 - y0) / 2
    faces = {side: face('#pipe', [0, v0, PIPE_WIDE / 2, v1]) for side in ('east', 'north', 'south')}
    faces['up'] = face('#pipe', [0, 0, PIPE_WIDE / 2, PIPE_WIDE / 2])
    faces['down'] = face('#pipe', [0, 0, PIPE_WIDE / 2, PIPE_WIDE / 2])
    out = [element((ox - h, y0 - 0.1, oz - h), (ox + h, y1 - 0.1, oz + h), faces, 45, origin=(ox, oz))]
    mid = (y0 + y1) / 2
    clamp = {side: face('#clamp', [0, 0, 3, 1]) for side in ('east', 'north', 'south')}
    clamp['up'] = face('#clamp', [0, 0, 3, 2.5])
    clamp['down'] = face('#clamp', [0, 0, 3, 2.5])
    out.append(element((ox - h - 0.5, mid - 1, oz - h - 1), (ox + h + 0.5, mid + 1, oz + h + 1), clamp, 45,
                       origin=(ox, oz)))
    return out


def engine_core(heat=None):
    """The engine bay over the bell: drawn by the engine's core, its fins by its corners. Firing, the rings that glow
    are lit as the flame lights them, bright by night."""
    elements = []
    for i, (w, y0, y1) in enumerate(BELL):
        glows = heat is not None and HEAT_RINGS[heat][i] is not None
        mouth = w == BELL[-1][0]
        elements += octagon(w, y0, y1, lambda f, s, y0=y0, y1=y1: face('#bell', facet_uv(s, y0, y1, 16)),
                            cap_face(f'#bell_{w}', w), cap_face(f'#bell_{w}', w) if mouth else None,
                            light=glows or (mouth and heat is not None))
    elements += band(12) + octagon(46, 15, 32, lambda i, s: face('#body', facet_uv(s, 15, 32, 32)),
                                   top=cap_face('#top', 46))
    return elements + pipe(12, 32)


def crumpled(elements, way, centre, angle):
    """A fin's foot buckled (0.54.0, a landing too hard): its rows under 12 pixels up turned about the fin's own
    length, so the foot kicks out to one side."""
    (dx, dz), _, _ = FIN_WAYS[way]
    out = []
    for e in elements:
        if e['to'][1] <= 12:
            e = dict(e, rotation={'angle': angle, 'axis': 'z' if dz else 'x',
                                  'origin': [round(centre[0], 4), 12, round(centre[1], 4)]})
        out.append(e)
    return out


def decoupler_body():
    """
    The decoupler (0.54.0), a block tall: its band at its foot, then a ring a pixel in from the tanks' flats, split by
    the seam it lets go along.
    """
    return band(0) + octagon(44, 3, 16, lambda i, s: face('#body', facet_uv(s, 3, 16, 16)),
                             top=cap_face('#top', 44))


def nose_elements():
    """The nose but its cone, in its core's frame but with y from its foot: band, cabin and band."""
    elements = band(0)

    def cabin_flat(i, s):
        texture = '#hatch' if i == 0 else '#window' if i in (2, 4, 6) else '#wall'
        return face(texture, facet_uv(s, 3, 21, 24))

    def inside_flat(i, s):
        texture = '#inside_window' if i in (2, 4, 6) else '#inside'
        return face(texture, facet_uv(s, 3, 21, 24))
    elements += octagon(46, 3, 21, cabin_flat)
    elements += octagon(44, 3, 21, inside_flat, inward=True)
    elements += band(21)
    # three seats across the cabin, their backs to the south, in Create's own red seat: its quilted top for the
    # cushion and the backrest, its quilted side for their edges
    for x in (-8, 8, 24):
        elements.append(element((x - 6, 3, C - 5), (x + 6, 6, C + 5), {
            'up': face('#seat_top', [2, 3, 14, 13]), 'north': face('#seat_side', [2, 8, 14, 11]),
            'east': face('#seat_side', [3, 8, 13, 11]), 'west': face('#seat_side', [3, 8, 13, 11])}))
        elements.append(element((x - 6, 3, C + 5), (x + 6, 13, C + 7), {
            'north': face('#seat_top', [2, 3, 14, 13]), 'south': face('#seat_top', [2, 3, 14, 13]),
            'up': face('#seat_side', [2, 8, 14, 10]),
            'east': face('#seat_side', [7, 8, 9, 16]), 'west': face('#seat_side', [7, 8, 9, 16])}))
    return elements


def shifted(elements, dy):
    out = []
    for e in elements:
        e = dict(e, **{'from': [e['from'][0], round(e['from'][1] + dy, 4), e['from'][2]],
                       'to': [e['to'][0], round(e['to'][1] + dy, 4), e['to'][2]]})
        out.append(e)
    return out


def scaled(elements, k, centre):
    """Shrunk by k about centre (x, y, z), as an item draws a section too big for one model at full size."""
    out = []
    for e in elements:
        e = dict(e)
        e['from'] = [round(centre[i] + (e['from'][i] - centre[i]) * k, 4) for i in range(3)]
        e['to'] = [round(centre[i] + (e['to'][i] - centre[i]) * k, 4) for i in range(3)]
        if 'rotation' in e:
            o = e['rotation']['origin']
            e['rotation'] = dict(e['rotation'], origin=[round(centre[i] + (o[i] - centre[i]) * k, 4) for i in range(3)])
        out.append(e)
    return out


def untinted(elements):
    """The elements as an item draws them: an item in a slot is lit by its faces' own directions, slanted ones
    included, so the hand-shaded tint of a slanted face would only darken it."""
    out = []
    for e in elements:
        if e.get('forge_data') == {'color': SLANT_SHADE}:
            e = {k: v for k, v in e.items() if k not in ('forge_data', 'shade')}
        out.append(e)
    return out


def models():
    drawn = {}

    def model(name, obj):
        drawn[name] = obj
        G.write_json(G.asset('models', 'block', 'rocket', name + '.json'), obj)
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}
    textures = lambda **t: {k: tex(v) for k, v in t.items()}
    section = lambda **t: textures(bands='bands', bulkhead='bulkhead', top='bulkhead_46', **t)
    piped = lambda **t: section(pipe='pipe', clamp='brass', **t)

    # tanks and the hold
    model('kerosene_tank', {**base, 'textures': piped(particle='titanium', body='titanium'),
                            'elements': body_section('#body', piped=True)})
    model('oxygen_tank', {**base, 'textures': piped(particle='aluminium', body='aluminium'),
                          'elements': body_section('#body', piped=True)})
    model('cargo_hold', {**base, 'textures': section(particle='navy', body='navy', door='hold_door'),
                         'elements': body_section('#body', door='#door')})
    model('hydrogen_tank', {**base, 'textures': piped(particle='insulation', body='insulation'),
                            'elements': body_section('#body', piped=True)})
    model('decoupler', {**base, 'textures': textures(particle='decoupler', body='decoupler', bands='bands',
                                                     bulkhead='bulkhead', top='bulkhead_44'),
                        'elements': decoupler_body()})

    # the engine: its bay over its bell from its core, a fin from the middle of each side (the north one, turned for
    # the rest)
    engine_textures = {}
    for heat in [None] + list(range(len(HEAT_RINGS))):
        lit = heat is not None
        t = piped(particle='iron', body='iron', bell=f'bell_lit_{heat}' if lit else 'bell')
        for i, (w, _, _) in enumerate(BELL):
            glows = lit and (HEAT_RINGS[heat][i] is not None or w == BELL[-1][0])
            t[f'bell_{w}'] = tex(f'bell_{w}_lit_{heat}' if glows else f'bell_{w}')
        engine_textures[heat] = t
        model(f'engine_lit_{heat}' if lit else 'engine', {**base, 'textures': t, 'elements': engine_core(heat)})
    fin_textures = textures(particle='fin', fin='fin', edge='fin_edge')
    north = fin('north', (C, C + 16))
    model('engine_fin', {**base, 'textures': fin_textures, 'elements': north})
    for name, angle in (('a', 22.5), ('b', -22.5)):
        model(f'engine_fin_crumpled_{name}', {**base, 'textures': fin_textures,
                                              'elements': crumpled(north, 'north', (C, C + 16), angle)})

    # the nose: from its core a block up, its cabin; from the two blocks over that, its cone, as meshes
    t = section(particle='cabin', wall='cabin', window='cabin_window', hatch='cabin_hatch', inside='cabin_inside',
                inside_window='cabin_inside_window')
    t.update(seat_top='create:block/seat/top_red', seat_side='create:block/seat/side_red')
    nose = nose_elements()
    assert all(e['to'][1] <= 24 for e in nose)
    model('nose', {**base, 'textures': t, 'elements': shifted(nose, -16)})
    cone_textures = {'surface': tex('nose_cone'), 'particle': tex('cabin')}
    for name, foot, above, below in (('nose_cone', NOSE_CONE_FROM, None, NOSE_TIP_FROM),
                                     ('nose_tip', NOSE_TIP_FROM, NOSE_TIP_FROM, None)):
        NOSE_CONE.write(G.asset('models', 'block', 'rocket', name + '.obj'), CONE_TEXTURE, centre=(C, C), foot=foot,
                        above=above, below=below)
        model(name, gen_obj.obj_model(f'esoterra_core:models/block/rocket/{name}.obj', cone_textures))

    # the pad: a deck of plates, the flame trench through it north to south, its vents at each end (0.54.0)
    elements = [element((-16, 0, -16), (32, 16, 32), {
        'up': face('#top', [2, 2, 14, 14]), 'down': face('#bottom', [0, 0, 16, 16]),
        'north': face('#vent', [2, 0, 14, 4]), 'south': face('#vent', [2, 0, 14, 4]),
        'east': face('#side', [2, 0, 14, 4]), 'west': face('#side', [2, 0, 14, 4])})]
    model('launch_pad', {**base, 'textures': textures(particle='pad_top', top='pad_top', side='pad_side',
                                                      vent='pad_vent', bottom='pad_bottom'),
                         'elements': elements})

    # the parts that draw nothing, each with its section's dust
    for name, particle in (('launch_pad', 'pad_top'), ('engine', 'iron'), ('kerosene_tank', 'titanium'),
                           ('oxygen_tank', 'aluminium'), ('hydrogen_tank', 'insulation'), ('decoupler', 'decoupler'),
                           ('cargo_hold', 'navy'), ('nose', 'cabin')):
        model(name + '_part', {'textures': {'particle': tex(particle)}})

    # the items: the whole section, the engine with its fins and the nose with its tip, at half size to fit a model
    item_model = lambda name, obj: G.write_json(G.asset('models', 'item', name + '.json'), obj)
    engine = engine_core(False) + [e for way in FIN_WAYS for e in fin(way, (C, C))]
    item_model('rocket_engine', {**base, 'textures': {**engine_textures[None], 'fin': tex('fin'), 'edge': tex('fin_edge')},
                                 'elements': untinted(scaled(engine, 0.5, (C, 16, C))),
                                 'display': display(0.5, 16, 0.17, 45)})
    NOSE_CONE.write(G.asset('models', 'item', 'rocket_nose_cone.obj'), CONE_TEXTURE, colours=False,
                    transform=lambda p: (C + (p[0] - C) * 0.5, 8 + (p[1] - 32 - 8) * 0.5, C + (p[2] - C) * 0.5))
    item_model('rocket_nose', {
        'loader': 'forge:composite', 'textures': {'particle': tex('cabin')}, 'display': display(0.5, 8, 0.16),
        'children': {
            'cabin': {**base, 'textures': t, 'elements': untinted(scaled(shifted(nose, -32), 0.5, (C, 8, C)))},
            'cone': gen_obj.obj_model('esoterra_core:models/item/rocket_nose_cone.obj', {'surface': tex('nose_cone')},
                                      item=True)}})
    for block, name, middle, turn in (('rocket_kerosene_tank', 'kerosene_tank', 16, 45),
                                      ('rocket_oxygen_tank', 'oxygen_tank', 16, 45),
                                      ('rocket_hydrogen_tank', 'hydrogen_tank', 16, 45),
                                      ('rocket_decoupler', 'decoupler', 8, 225),
                                      ('rocket_cargo_hold', 'cargo_hold', 16, 225), ('launch_pad', 'launch_pad', 8, 225)):
        item_model(block, {**drawn[name], 'elements': untinted(drawn[name]['elements']),
                           'display': display(1, middle, 0.24, turn)})

    blockstates()


def display(k, middle, gui, turn=225):
    """
    An item's display, for a model drawn k of full size whose middle is that many pixels up: the section at gui of
    its full size in a slot (other views in a block's proportions), its middle where a block's would be. In a slot it
    is turned to show its north-east (turn 225), or its south-west (45) to keep the fuel line round the back.
    """
    out = {}
    for view, rotation, share, rise in (('gui', [30, turn, 0], 1.0, 0), ('fixed', [0, 180, 0], 0.8, 0),
                                        ('ground', [0, 0, 0], 0.4, 3),
                                        ('thirdperson_righthand', [75, 45, 0], 0.6, 2.5),
                                        ('thirdperson_lefthand', [75, 45, 0], 0.6, 2.5),
                                        ('firstperson_righthand', [0, 45, 0], 0.64, 0),
                                        ('firstperson_lefthand', [0, 225, 0], 0.64, 0)):
        scale = gui * share / k
        # the middle's offset from where the model turns, scaled and turned about x as the view turns it
        up = (middle - 8) * scale
        tilt = math.radians(rotation[0])
        translation = [0, round(rise - up * math.cos(tilt), 3), round(-up * math.sin(tilt), 3)]
        out[view] = {'rotation': rotation, 'translation': translation, 'scale': [round(scale, 4)] * 3}
    return out


SECTIONS = {
    # block: (model, part count, core part, faces a way, lit); the pad faces along its flame trench (0.54.0)
    'launch_pad': ('launch_pad', 9, 4, True, False),
    'rocket_engine': ('engine', 18, 4, False, True),
    'rocket_kerosene_tank': ('kerosene_tank', 18, 4, False, False),
    'rocket_oxygen_tank': ('oxygen_tank', 18, 4, False, False),
    'rocket_hydrogen_tank': ('hydrogen_tank', 18, 4, False, False),
    'rocket_decoupler': ('decoupler', 9, 4, False, False),
    'rocket_cargo_hold': ('cargo_hold', 18, 4, True, False),
    'rocket_nose': ('nose', 45, 13, True, False),
}
FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
# the parts in the middle of the engine's sides, which draw its fins: part and turn from the north one's; crumpled, a
# fin buckles one way or the other
FIN_PARTS = {1: 0, 5: 90, 7: 180, 3: 270}
FIN_BUCKLE = {1: 'a', 5: 'b', 7: 'b', 3: 'a'}


def blockstates():
    for block, (name, parts, core, faces, lit) in SECTIONS.items():
        drawn = {core}
        cases = []
        if block == 'rocket_engine':
            drawn |= set(FIN_PARTS)
            for part, y in FIN_PARTS.items():
                for crumpled_ in ('false', 'true'):
                    name_ = 'engine_fin' if crumpled_ == 'false' else f'engine_fin_crumpled_{FIN_BUCKLE[part]}'
                    apply = {'model': f'esoterra_core:block/rocket/{name_}'}
                    if y:
                        apply['y'] = y
                    cases.append({'when': {'part': str(part), 'crumpled': crumpled_}, 'apply': apply})
        if block == 'rocket_nose':
            drawn |= {NOSE_CONE_PART, NOSE_TIP_PART}
        others = '|'.join(str(p) for p in range(parts) if p not in drawn)
        cases.append({'when': {'part': others}, 'apply': {'model': f'esoterra_core:block/rocket/{name}_part'}})
        drawers = [(core, name)] + ([(NOSE_CONE_PART, 'nose_cone'), (NOSE_TIP_PART, 'nose_tip')]
                                    if block == 'rocket_nose' else [])
        for part, model in drawers:
            if model in ('nose_cone', 'nose_tip'):
                # never turned: a blockstate's turn moves an OBJ's corners and normals but not the shading baked into
                # its colours, so its east and west flats would be lit as north and south; the cone stands on its
                # block's middle and looks the same a quarter turn round, so it needs no turn
                cases.append({'when': {'part': str(part)}, 'apply': {'model': f'esoterra_core:block/rocket/{model}'}})
            elif faces:
                for facing, y in FACING_Y.items():
                    apply = {'model': f'esoterra_core:block/rocket/{model}'}
                    if y:
                        apply['y'] = y
                    cases.append({'when': {'part': str(part), 'facing': facing}, 'apply': apply})
            elif lit:
                cases.append({'when': {'part': str(part), 'lit': 'false'},
                              'apply': {'model': f'esoterra_core:block/rocket/{model}'}})
                for heat in range(len(HEAT_RINGS)):
                    cases.append({'when': {'part': str(part), 'lit': 'true', 'heat': str(heat)},
                                  'apply': {'model': f'esoterra_core:block/rocket/{model}_lit_{heat}'}})
            else:
                cases.append({'when': {'part': str(part)}, 'apply': {'model': f'esoterra_core:block/rocket/{model}'}})
        G.write_json(G.asset('blockstates', block + '.json'), {'multipart': cases})


# ------------------------------------------------------------------------------------------------ the fusion heater

# helium-3's plasma held in its magnets (0.54.0): a pink-violet ring, white at its hottest
PLASMA = [(118, 78, 138), (164, 96, 170), (206, 126, 204), (236, 168, 230), (252, 214, 248), (255, 244, 255)]


def heater_frame(img, bolts=True):
    """A titanium casing face, framed as Create frames its casings: an outer edge, then an inner one lit along its top
    and left, bolted at its corners."""
    for y in range(16):
        for x in range(16):
            far = x == 15 or y == 15
            if x in (0, 15) or y in (0, 15):
                i = 4 if (x, y) in ((0, 15), (15, 0)) else 1 if far else 6
            elif x in (1, 14) or y in (1, 14):
                i = 2 if (x == 14 or y == 14) else 7
            else:
                i = 4
            paint(img, x, y, TITANIUM, i)
    if bolts:
        for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
            bolt(img, x, y, BRASS, 7, 1)
    return img


def porthole(img, lit=False):
    """The window into its magnets: a brass rim lit from the top left round glass, and in it the ring the plasma runs
    round, dim through the glass when cold. Lit, only the plasma is drawn, for the glowing overlay."""
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            r = math.hypot(dx, dy)
            if r > 4.7:
                continue
            if r > 3.7:
                if not lit:
                    paint(img, x, y, BRASS, 4 + round(1.5 * light(dx, dy)))
                continue
            ring = max(0.0, 1 - abs(r - 2.1) / 1.0)
            if lit:
                if ring > 0.05:
                    put(img, x, y, PLASMA[min(5, 1 + round(ring * 4))])
                elif r < 1.2:
                    put(img, x, y, PLASMA[1])
                else:
                    put(img, x, y, PLASMA[0])
            else:
                # the glass sunk behind the rim, shadowed under its top left, the ring a shade lighter behind it
                i = 1 if ring > 0.5 else 0 if light(dx, dy) > 0.3 and r > 2.8 else 1 if r > 2.8 else 0
                paint(img, x, y, GLASS, i)
    if not lit:
        put(img, 6, 5, GLASS[3])
        put(img, 5, 6, GLASS[2])
    return img


def heater_top(lit=False):
    """Its top, where the heat comes up into the boiler: three slots across the casing, glowing when it burns."""
    img = sheet(16) if lit else heater_frame(sheet(16))
    for row in (5, 8, 11):
        for x in range(4, 12):
            if lit:
                put(img, x, row, PLASMA[3 if 5 <= x <= 10 else 2])
            else:
                paint(img, x, row, STEEL, 1)
                paint(img, x, row - 1, TITANIUM, 2)
                paint(img, x, row + 1, TITANIUM, 6)
    return img


def fusion_heater():
    save(porthole(heater_frame(sheet(16), bolts=False)), 'fusion_heater_side')
    save(porthole(sheet(16), lit=True), 'fusion_heater_plasma')
    save(heater_top(), 'fusion_heater_top')
    save(heater_top(lit=True), 'fusion_heater_top_glow')
    save(heater_frame(sheet(16)), 'fusion_heater_bottom')
    textures = {'particle': tex('fusion_heater_side'), 'side': tex('fusion_heater_side'),
                'top': tex('fusion_heater_top'), 'bottom': tex('fusion_heater_bottom')}
    cube = lambda: element((0, 0, 0), (16, 16, 16), {
        **{d: face('#side', [0, 0, 16, 16], d) for d in ('north', 'south', 'east', 'west')},
        'up': face('#top', [0, 0, 16, 16], 'up'), 'down': face('#bottom', [0, 0, 16, 16], 'down')})
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout'}
    G.write_json(G.asset('models', 'block', 'fusion_heater.json'), {**base, 'textures': textures, 'elements': [cube()]})
    # lit, the plasma and the slots glow over the casing, bright by day or night: the same box drawn again after it,
    # so at every pixel the glow lies at exactly the casing's depth and, drawn second, always wins (as vanilla draws
    # grass's tinted sides); a hair outside it, the two fought for the pixel and flickered from a few blocks off
    glow = element((0, 0, 0), (16, 16, 16), {
        **{d: face('#plasma', [0, 0, 16, 16], d) for d in ('north', 'south', 'east', 'west')},
        'up': face('#glow', [0, 0, 16, 16], 'up')}, light=True)
    G.write_json(G.asset('models', 'block', 'fusion_heater_lit.json'), {
        **base, 'textures': {**textures, 'plasma': tex('fusion_heater_plasma'), 'glow': tex('fusion_heater_top_glow')},
        'elements': [cube(), glow]})
    G.write_json(G.asset('blockstates', 'fusion_heater.json'), {'variants': {
        'lit=false': {'model': 'esoterra_core:block/fusion_heater'}, 'lit=true': {'model': 'esoterra_core:block/fusion_heater_lit'}}})
    G.write_json(G.asset('models', 'item', 'fusion_heater.json'), {'parent': 'esoterra_core:block/fusion_heater'})
