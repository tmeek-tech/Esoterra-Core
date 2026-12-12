"""The pictures of the accelerator (0.134.0, the element goal's last stage): the cyclotron's blocks, built and formed,
the target wheels, the niobium-titanium wire and the Atom Trap's parts. gen_accelerator.py writes their models,
recipes and text and saves these, each a function of the palettes below returning a PIL image.

The cyclotron is drawn as what it is built of: its yoke is Create's industrial iron, which it is built from, so the
formed magnet still reads as those blocks; its coils copper turns banded by steel straps, or a superconducting coil's
stainless cryostat, welded and bolted; its chamber, pipes and machines steel plate with Create's depth, a lit frame
round a sunken panel and domed bolts that cast a shadow; the resonator a copper tank, riveted.

A target wheel is a titanium disc seen face on: a hub, a groove, and round its rim the element deposited on it, in
the colour that element's tooltips draw it in, so a shelf of wheels reads at a glance. The Atom Trap's glass is clear
with a glint, its electrodes gold, its magnets the dull charcoal of sintered samarium-cobalt, its die the rainbow of
an etched one.
"""
import math

from PIL import Image

CLEAR = (0, 0, 0, 0)

# ---- palettes, darkest first
IRON = [(43, 43, 46), (53, 52, 56), (63, 62, 66), (73, 72, 72), (79, 79, 79), (89, 88, 88), (103, 97, 97),
        (117, 113, 113), (141, 139, 139), (152, 151, 151)]
STEEL = [(60, 60, 65), (68, 68, 73), (77, 77, 82), (86, 86, 91), (95, 95, 99), (104, 103, 107), (114, 113, 116),
         (126, 125, 128), (140, 139, 142), (156, 155, 158)]
STAINLESS = [(104, 110, 118), (120, 126, 134), (136, 142, 150), (152, 158, 165), (168, 174, 180), (184, 189, 194),
             (198, 203, 207), (212, 216, 219), (226, 229, 231)]
COPPER = [(110, 52, 34), (136, 66, 40), (162, 82, 48), (186, 100, 58), (206, 120, 70), (222, 142, 88),
          (234, 166, 112), (244, 192, 146)]
GOLD = [(122, 82, 24), (156, 108, 30), (190, 138, 40), (218, 168, 56), (238, 198, 84), (250, 224, 132)]
SMCO = [(54, 52, 54), (64, 62, 64), (76, 74, 76), (90, 88, 90), (108, 106, 108), (130, 128, 130)]
GLASS_DARK = [(56, 64, 78), (66, 76, 92), (80, 92, 110), (100, 114, 134)]
VIOLET_GLASS = [(70, 56, 92), (86, 70, 112), (106, 88, 136)]
BAKELITE = [(26, 22, 22), (38, 33, 32), (52, 46, 44), (78, 70, 66)]
TITANIUM = [(78, 74, 74), (100, 96, 95), (124, 120, 118), (150, 146, 142), (176, 172, 168), (204, 200, 196),
            (226, 223, 220)]


def sheet(w=16, h=16):
    return Image.new('RGBA', (w, h), CLEAR)


def painted(w, h, at):
    img = sheet(w, h)
    for y in range(h):
        for x in range(w):
            c = at(x, y)
            if c is not None:
                img.putpixel((x, y), tuple(c[:3]) + ((c[3],) if len(c) > 3 else (255,)))
    return img


def pick(pal, i):
    return pal[max(0, min(len(pal) - 1, i))]


def bolt(img, x, y, pal, base):
    """A 2x2 domed bolt head at (x, y): lit top-left, shaded bottom-right, and a cast shadow below and right of it."""
    img.putpixel((x, y), pick(pal, base + 3) + (255,))
    img.putpixel((x + 1, y), pick(pal, base + 1) + (255,))
    img.putpixel((x, y + 1), pick(pal, base + 1) + (255,))
    img.putpixel((x + 1, y + 1), pick(pal, base - 1) + (255,))
    for sx, sy in ((x + 2, y + 1), (x + 1, y + 2), (x + 2, y + 2)):
        if 0 <= sx < img.size[0] and 0 <= sy < img.size[1]:
            img.putpixel((sx, sy), pick(pal, base - 2) + (255,))


def framed(pal, base=4, w=16, h=16, gap=True):
    """Create's depth: a frame a shade lighter than the panel, lit along its top and left and shaded along its bottom
    and right, a dark gap inside it, and the sunken panel."""
    def at(x, y):
        if y == 0 or x == 0:
            return pick(pal, base + 3)
        if y == h - 1 or x == w - 1:
            return pick(pal, base - 1)
        if gap and (y == 1 and 0 < x < w - 1 or x == 1 and 0 < y < h - 1):
            return pick(pal, base - 2)
        if gap and (y == h - 2 or x == w - 2):
            return pick(pal, base + 1)
        return pick(pal, base)
    return painted(w, h, at)


# ================================================================================================ the yoke and coils

def coil_side():
    """Copper turns, each a two-pixel band lit along its top, between the varnish lines of its insulation, held by a
    steel strap down the middle of every block."""
    def at(x, y):
        if x in (7, 8):
            return pick(STEEL, 6 if x == 7 else 3) if y % 4 else pick(STEEL, 8 if x == 7 else 4)
        if y % 4 == 3:
            return pick(COPPER, 1)
        return pick(COPPER, 5 if y % 4 == 0 else 4 if y % 4 == 1 else 3)
    return painted(16, 16, at)


def coil_top():
    """The turns seen end on from above: fine copper lines in varnish."""
    def at(x, y):
        return pick(COPPER, 2 if (x + y) % 3 == 0 else 3)
    return painted(16, 16, at)


def cryostat_side():
    """A superconducting coil's stainless cryostat: brushed plate in a lit frame, a weld seam down one side and a domed
    bolt in each top corner."""
    img = framed(STAINLESS, 4)
    px = img.load()
    for y in range(2, 14):
        for x in range(2, 14):
            if y in (5, 10):
                px[x, y] = pick(STAINLESS, 5) + (255,)
    for y in range(1, 15):
        px[12, y] = pick(STAINLESS, 2) + (255,)
        px[13, y] = pick(STAINLESS, 6) + (255,)
    bolt(img, 3, 2, STAINLESS, 4)
    bolt(img, 9, 2, STAINLESS, 4)
    return img


def cryostat_top():
    def at(x, y):
        return pick(STAINLESS, 5 if (x + 2 * y) % 7 == 0 else 4)
    return painted(16, 16, at)


def chamber_side():
    """The vacuum chamber's rim, steel, its two halves meeting at a seam along the middle with bolts along it."""
    img = painted(16, 16, lambda x, y: pick(STEEL, 7 if y == 4 else 3 if y == 8 else 6 if y == 9
                                             else 2 if y == 11 else 5))
    for x in (3, 11):
        bolt(img, x, 6, STEEL, 5)
    return img


def chamber_top():
    return painted(16, 16, lambda x, y: pick(STEEL, 6 if (x * 3 + y) % 11 == 0 else 5))


def target_face():
    """
    The target chamber's front, 14 pixels square (texture columns and rows 1 to 14, as the box's face maps them): Create's
    depth, a lit frame round a dark lip, and in the middle a window ten pixels square, open (clear), through which the
    wheel is seen turning inside; a rivet in each corner of the frame.
    """
    def at(x, y):
        if not (1 <= x <= 14 and 1 <= y <= 14):
            return pick(STEEL, 5)
        if 3 <= x <= 12 and 3 <= y <= 12:
            return None
        if (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
            return pick(STEEL, 9)
        if y == 1 or x == 1:
            return pick(STEEL, 8)
        if y == 14 or x == 14:
            return pick(STEEL, 3)
        # the lip round the window: shaded along its top and left, where the frame overhangs it, lit along the others
        if y == 2 or x == 2:
            return pick(STEEL, 2)
        return pick(STEEL, 7)
    return painted(16, 16, at)


def target_inside():
    """The inside of the target chamber, seen through its window: dull steel, darker deeper in."""
    return painted(16, 16, lambda x, y: pick(STEEL, 2 if (x + y) % 5 else 1))


def source_face():
    """
    The ion source's back, 12 pixels square (columns and rows 2 to 13): a lit frame, a plate with a rivet in each corner,
    and a little window of violet glass (columns and rows 5 to 10) in a dark lip, where the arc glows while it runs.
    """
    def at(x, y):
        if not (2 <= x <= 13 and 2 <= y <= 13):
            return pick(STEEL, 5)
        if y == 2 or x == 2:
            return pick(STEEL, 8)
        if y == 13 or x == 13:
            return pick(STEEL, 3)
        if (x, y) in ((3, 3), (12, 3), (3, 12), (12, 12)):
            return pick(STEEL, 9)
        if 5 <= x <= 10 and 5 <= y <= 10:
            return pick(VIOLET_GLASS, 0 if x == 5 or y == 5 else 2 if (x, y) in ((7, 6), (6, 7)) else 1)
        if 4 <= x <= 11 and 4 <= y <= 11:
            return pick(STEEL, 2 if y == 4 or x == 4 else 7)
        return pick(STEEL, 5)
    return painted(16, 16, at)


def viewport():
    """
    The viewport's flange, 8 pixels square (columns and rows 4 to 11): a lit frame, a rivet at each corner, and a round
    port of glass in a steel ring.
    """
    def at(x, y):
        if not (4 <= x <= 11 and 4 <= y <= 11):
            return pick(STEEL, 5)
        if (x, y) in ((5, 5), (10, 5), (5, 10), (10, 10)):
            return pick(STEEL, 9)
        if y == 4 or x == 4:
            return pick(STEEL, 8)
        if y == 11 or x == 11:
            return pick(STEEL, 3)
        d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        if d < 1.6:
            return pick(GLASS_DARK, 3 if (x, y) == (7, 7) else 2)
        if d < 2.3:
            return pick(GLASS_DARK, 1)
        if d < 3.0:
            return pick(STEEL, 3 if x + y < 15 else 8)
        return pick(STEEL, 5)
    return painted(16, 16, at)


def resonator_side():
    """The RF resonator's copper tank: riveted panels a block tall, lit along their tops."""
    def at(x, y):
        if y == 0:
            return pick(COPPER, 6)
        if y == 15:
            return pick(COPPER, 2)
        if x == 0:
            return pick(COPPER, 5)
        if x == 15:
            return pick(COPPER, 3)
        if (x in (2, 13)) and y % 4 == 2:
            return pick(COPPER, 7)
        if (x in (2, 13)) and y % 4 == 3:
            return pick(COPPER, 2)
        return pick(COPPER, 4)
    return painted(16, 16, at)


def yoke(top):
    """
    The side of one of the yoke's plates, ten pixels thick, in the colours and depth of Create's industrial iron, which it
    is built of: a border, a lit frame with a rivet at each end, a dark gap and a mottled panel, a block long. The lower
    plate's side takes texture rows 6 to 15, the upper's rows 0 to 9, as a face maps rows by height.
    """
    first = 0 if top else 6
    mottle = [5, 6, 5, 7, 6, 5, 6, 7, 5, 6, 6, 5, 7, 6]

    def at(x, y):
        r = y - first
        if not 0 <= r <= 9:
            r = 4
        if r == 9 or x == 15:
            return pick(IRON, 1)
        if r == 0 or x == 0:
            return pick(IRON, 2)
        if (x in (1, 14)) and r in (1, 8):
            return pick(IRON, 9 if r == 1 else 8)
        if r == 1 or x == 1:
            return pick(IRON, 6)
        if r == 8 or x == 14:
            return pick(IRON, 5)
        if r in (2, 7) or x in (2, 13):
            return pick(IRON, 2)
        return pick(IRON, mottle[(x * 3 + r * 5) % len(mottle)] - (1 if (x + r) % 4 == 0 else 0))
    return painted(16, 16, at)


def pillar():
    """
    A corner pillar of the yoke, twelve pixels across (columns 2 to 13), industrial iron running its height: a border down
    each side, a lit frame with a rivet every half block, a dark gap and a mottled panel; it tiles up and down unbroken.
    """
    mottle = [5, 6, 5, 7, 6, 5, 6, 7]

    def at(x, y):
        if x <= 2:
            return pick(IRON, 2)
        if x >= 13:
            return pick(IRON, 1)
        if x in (3, 12) and y % 8 == 3:
            return pick(IRON, 9)
        if x == 3:
            return pick(IRON, 6)
        if x == 12:
            return pick(IRON, 5)
        if x in (4, 11):
            return pick(IRON, 2)
        return pick(IRON, mottle[(x * 5 + y * 3) % len(mottle)])
    return painted(16, 16, at)


def cryostat():
    """
    A superconducting coil's cryostat, round its ring: brushed stainless, welded where each block's plate meets the next
    (a dark line and a lit one), a pair of domed bolts every half block along the weld; it tiles up and down unbroken,
    as the coils' sides cross the blocks' edges.
    """
    img = painted(16, 16, lambda x, y: pick(STAINLESS, 0 if x == 15 else 6 if x == 0 else
                                             5 if x in (4, 11) else 4))
    for y0 in (2, 10):
        bolt(img, 2, y0, STAINLESS, 4)
    return img


def steel():
    """Plain steel plate, for the boxes' sides and the pipes: a few faint brush lines, no frame, so any part of it can be
    cut for a face of any size."""
    return painted(16, 16, lambda x, y: pick(STEEL, 6 if (x * 7 + y * 3) % 13 == 0 else 5))


def resonator():
    """
    The RF resonator's copper tank, its west face a block square: Create's depth in copper, a lit frame, a dark gap, the
    panel, and a domed bolt in each corner; the two terminals are set in its face below its middle.
    """
    img = framed(COPPER, 4)
    for bx, by in ((2, 2), (12, 2), (2, 12), (12, 12)):
        bolt(img, bx, by, COPPER, 4)
    return img


def resonator_top():
    img = framed(COPPER, 4)
    return img


def wheel_rim():
    """The target wheel's rim for the renderer to tint the colour of what is on it: light greys, clear outside it and
    inside its groove."""
    def at(x, y):
        d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
        if d > 7.6 or d < 5.0:
            return None
        lit = (x + 0.5 - 8) + (y + 0.5 - 8) < 0
        if d > 6.9:
            return (150, 150, 150)
        return (236, 236, 236) if lit else (196, 196, 196)
    return painted(16, 16, at)


def wheel_hub():
    """The wheel's titanium face inside its rim: the groove, four bolt holes and the hub, so it is seen to turn."""
    def at(x, y):
        dx, dy = x + 0.5 - 8, y + 0.5 - 8
        d = math.hypot(dx, dy)
        if d >= 5.0:
            return None
        if d > 4.3:
            return pick(TITANIUM, 1)
        if d < 1.5:
            return pick(TITANIUM, 6 if dx + dy < 0 else 4)
        if abs(abs(dx) - 2.5) < 0.6 and abs(abs(dy) - 2.5) < 0.6:
            return pick(TITANIUM, 0)
        return pick(TITANIUM, 5 if dx + dy < -1 else 3)
    return painted(16, 16, at)


# ================================================================================================ the blocks as built

def copper_coil_block():
    """A copper magnet coil as built: copper turns between the iron former's flanges, a steel strap down the middle."""
    side = coil_side()
    px = side.load()
    for x in range(16):
        for y in (0, 1, 14, 15):
            px[x, y] = pick(IRON, {0: 8, 1: 5, 14: 5, 15: 2}[y]) + (255,)
    return side


def copper_coil_block_top():
    """Its end: the iron former, the copper turns showing as a ring round its iron core."""
    def at(x, y):
        dx, dy = abs(x + 0.5 - 8), abs(y + 0.5 - 8)
        r = max(dx, dy)
        if r > 7:
            return pick(IRON, 8 if x == 0 or y == 0 else 2)
        if r > 6:
            return pick(IRON, 3)
        if r > 3:
            return pick(COPPER, 4 if int(r * 2) % 2 else 3)
        if r > 2:
            return pick(IRON, 2)
        return pick(IRON, 6 if x + y < 16 else 4)
    return painted(16, 16, at)


def sc_coil_block():
    img = cryostat_side()
    px = img.load()
    # a band of the cold: the helium line's frosted fitting
    for x in range(2, 14):
        px[x, 7] = pick(STAINLESS, 8) + (255,)
        px[x, 8] = pick(STAINLESS, 7) + (255,)
    return img


def sc_coil_block_top():
    """The cryostat's lid: a fill port in the middle, a ring of bolts."""
    img = framed(STAINLESS, 4)
    px = img.load()
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = pick(STAINLESS, 7 if x == 6 or y == 6 else 2) + (255,)
    for bx, by in ((3, 3), (11, 3), (3, 11), (11, 11)):
        bolt(img, bx, by, STAINLESS, 4)
    return img


def dee_block():
    """The dee chamber as built: steel, a slot of a window along its middle showing the copper of a dee."""
    img = framed(STEEL, 5)
    px = img.load()
    for y in range(5, 11):
        for x in range(3, 13):
            if y in (5, 10):
                px[x, y] = pick(GLASS_DARK, 1) + (255,)
            else:
                px[x, y] = pick(COPPER, 5 if y == 6 else 3) + (255,)
    for x in range(3, 13):
        px[x, 11] = pick(STEEL, 8) + (255,)
    return img


def dee_block_top():
    img = framed(STEEL, 5)
    for bx, by in ((3, 3), (11, 3), (3, 11), (11, 11), (7, 3), (7, 11), (3, 7), (11, 7)):
        bolt(img, bx, by, STEEL, 5)
    return img


def resonator_block():
    """The resonator as built: its riveted copper tank, a black Bakelite tuning knob in its face, its pointer lit, and
    the dial's marks in an arc above it."""
    img = resonator_side()
    px = img.load()
    cx, cy = 8, 9
    for y in range(4, 14):
        for x in range(3, 13):
            d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
            if d < 2.9:
                px[x, y] = pick(BAKELITE, 3 if d > 2.2 and x + y < cx + cy else 2 if d > 2.2 else 1) + (255,)
    # the pointer, toward the upper left
    px[7, 8] = (226, 216, 196, 255)
    px[6, 7] = (226, 216, 196, 255)
    # the scale: five marks on an arc above the knob
    for a in (-150, -120, -90, -60, -30):
        t = math.radians(a)
        mx, my = int(round(cx - 0.5 + 4.6 * math.cos(t))), int(round(cy - 0.5 + 4.6 * math.sin(t)))
        px[mx, my] = pick(COPPER, 7) + (255,)
    return img


def resonator_block_top():
    """Its lid: framed copper, bolted at its corners."""
    img = framed(COPPER, 4)
    for bx, by in ((2, 2), (12, 2), (2, 12), (12, 12)):
        bolt(img, bx, by, COPPER, 4)
    return img


def source_block():
    """The ion source as built: steel, a window in its face where its filament shows, coiled."""
    img = framed(STEEL, 5)
    px = img.load()
    for y in range(4, 12):
        for x in range(4, 12):
            px[x, y] = pick(GLASS_DARK, 0 if x == 4 or y == 4 else 1) + (255,)
    for x in range(5, 11):
        px[x, 7] = (170, 160, 150, 255) if x % 2 else (120, 112, 106, 255)
        px[x, 8] = (120, 112, 106, 255) if x % 2 else (170, 160, 150, 255)
    for i in range(4, 13):
        px[i, 12] = pick(STEEL, 8) + (255,)
        px[12, i] = pick(STEEL, 8) + (255,)
    return img


def source_block_top():
    img = framed(STEEL, 5)
    px = img.load()
    for y in range(6, 10):
        for x in range(6, 10):
            px[x, y] = pick(STEEL, 8 if x == 6 or y == 6 else 1) + (255,)
    return img


def target_block():
    """The target chamber as built: steel, a round window showing a wheel."""
    img = framed(STEEL, 5)
    px = img.load()
    for y in range(3, 13):
        for x in range(3, 13):
            d = math.hypot(x + 0.5 - 8, y + 0.5 - 8)
            if d < 4.6:
                px[x, y] = pick(GLASS_DARK, 1) + (255,)
            if 2.4 < d < 3.8:
                px[x, y] = pick(TITANIUM, 4 if x + y < 16 else 2) + (255,)
            elif d < 1.2:
                px[x, y] = pick(TITANIUM, 5) + (255,)
            elif 4.6 <= d < 5.4:
                px[x, y] = pick(STEEL, 8 if x + y > 16 else 3) + (255,)
    return img


def target_block_top():
    return dee_block_top()


# ================================================================================================ the atom trap

# The trap's parts as AtomTrap's model maps them: its glass cell's faces six pixels square at texture columns and rows 5
# to 10, its magnets' sides two pixels tall at rows 7 and 8, the die's top eight pixels square at columns and rows 4 to
# 11, the gold rings a pixel tall, and the hook's link at columns 6 to 9, rows 0 to 2.

def trap_glass():
    """The cell: clear glass, its edges a pale line (opaque under a cutout layer) and a glint up its left."""
    def at(x, y):
        if not (5 <= x <= 10 and 5 <= y <= 10):
            return None
        if x in (5, 10) or y in (5, 10):
            return (206, 222, 232, 220)
        if x == 6 and y in (6, 7):
            return (236, 246, 252, 200)
        return None
    return painted(16, 16, at)


def trap_gold():
    """Gold plate: the rings' bands and, as the cell's floor and ceiling, the end caps, lit along their top and left."""
    def at(x, y):
        if 5 <= x <= 10 and 5 <= y <= 10:
            if y == 5 or x == 5:
                return pick(GOLD, 5)
            if y == 10 or x == 10:
                return pick(GOLD, 2)
            return pick(GOLD, 4 if (x + y) % 4 else 3)
        return pick(GOLD, 4 if y % 2 else 3)
    return painted(16, 16, at)


def trap_magnet():
    """A samarium-cobalt magnet's face, the dull charcoal of a sintered one, lit along its top and left."""
    def at(x, y):
        if y == 5 or x == 5:
            return pick(SMCO, 5)
        if y == 10 or x == 10:
            return pick(SMCO, 1)
        return pick(SMCO, 3 if (x * 5 + y) % 7 else 2)
    return painted(16, 16, at)


def trap_magnet_side():
    """Its side, two pixels tall: a lit upper edge over the shaded body."""
    return painted(16, 16, lambda x, y: pick(SMCO, 4 if y % 2 else 2))


def trap_die():
    """An etched die, as the silicon dies are drawn: the rainbow of its circuits, gold pads round its edge."""
    bands = [(110, 88, 170), (82, 118, 196), (74, 160, 176), (98, 176, 128), (176, 156, 92), (168, 100, 148)]

    def at(x, y):
        if not (4 <= x <= 11 and 4 <= y <= 11):
            return (122, 124, 132)
        if x in (4, 11) or y in (4, 11):
            return pick(GOLD, 4) if (x + y) % 2 else (128, 130, 138)
        return bands[((x + 2 * y) // 3) % len(bands)]
    return painted(16, 16, at)


def trap_die_side():
    """The die's edge: the grey of silicon, its gold pads' ends showing."""
    return painted(16, 16, lambda x, y: pick(GOLD, 3) if x % 3 == 1 else (122, 124, 132))


def trap_hook():
    """The link a hanging trap hangs by: a gold ring, open in the middle."""
    ring = {(7, 0), (8, 0), (6, 1), (9, 1), (7, 2), (8, 2)}

    def at(x, y):
        if (x, y) in ring:
            return pick(GOLD, 4 if y == 0 or x == 6 else 2)
        return None
    return painted(16, 16, at)


# ================================================================================================ items

def item_disc(colours, r_out=6.6, thick=1):
    """A disc lying tilted toward the viewer, seen from a little above: its face an ellipse lit at its upper left,
    its edge showing below, outlined."""
    face_lit, face, face_dark, edge, outline = colours

    def at(x, y):
        dx, dy = x + 0.5 - 8, (y + 0.5 - 7.5) * 1.45
        d = math.hypot(dx, dy)
        below = math.hypot(dx, (y + 0.5 - 7.5 - thick * 1.6) * 1.45)
        if d <= r_out - 0.9:
            return face_lit if dx + dy < -2.5 else face_dark if dx + dy > 3 else face
        if d <= r_out:
            return outline
        if below <= r_out - 0.6 and y + 0.5 > 7.5:
            return edge
        if below <= r_out + 0.2 and y + 0.5 > 7.5:
            return outline
        return None
    return painted(16, 16, at)


def samarium_cobalt_disc():
    return item_disc(((132, 128, 130), (104, 100, 102), (84, 80, 82), (70, 66, 68), (46, 42, 44)))


def ring_electrode():
    """Two gold-plated rings, one behind the other."""
    def ring(cx, cy):
        def at(x, y):
            dx, dy = x + 0.5 - cx, (y + 0.5 - cy) * 1.5
            d = math.hypot(dx, dy)
            if 2.2 <= d <= 4.2:
                return pick(GOLD, 5 if dx + dy < -1.5 else 2 if dx + dy > 2 else 4)
            if 4.2 < d <= 5.0 or 1.6 <= d < 2.2:
                return pick(GOLD, 0)
            return None
        return at
    back, front = ring(10, 6), ring(6, 10)

    def at(x, y):
        return front(x, y) or back(x, y)
    return painted(16, 16, at)


def target_wheel(coat=None):
    """A target wheel seen face on: its titanium face, hub and bolt holes, and its rim the coating's colour."""
    def tone(c, k):
        return tuple(max(0, min(255, int(v * k))) for v in c)

    def at(x, y):
        dx, dy = x + 0.5 - 8, y + 0.5 - 8
        d = math.hypot(dx, dy)
        lit = dx + dy < -1
        shade = dx + dy > 2
        if d > 7.4:
            return None
        if d > 6.6:
            return tone(coat, 0.55) if coat else pick(TITANIUM, 0)
        if d > 4.9:
            if coat:
                return tone(coat, 1.12 if lit else 0.78 if shade else 0.95)
            return pick(TITANIUM, 5 if lit else 2 if shade else 4)
        if d > 4.2:
            return pick(TITANIUM, 1)
        if d < 1.5:
            return pick(TITANIUM, 6 if lit else 4)
        if abs(abs(dx) - 2.5) < 0.6 and abs(abs(dy) - 2.5) < 0.6:
            return pick(TITANIUM, 0)
        return pick(TITANIUM, 5 if lit else 3)
    return painted(16, 16, at)
