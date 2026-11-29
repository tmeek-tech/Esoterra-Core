"""
The rocket's sections as Create would draw them (0.47.0, Taran's ask of 2026-11-29: "Can you make the rocket look cool
when assembled in a way that fits Create's aesthetic?"). Bodies are eight-sided, as Create's shafts and cogs are: riveted
copper kerosene tanks and polished aluminium oxygen tanks between brass bands, a cargo hold in the item vault's navy, an
engine bay of industrial iron on four brass fins round a steel bell, and a copper nose stepping up to a brass tip, with
portholes, a hatch and a cabin of three seats inside. The launch pad is a deck of andesite plates with a flame grate in
its middle and brass clamps that hold the engine's fins.

Each section is drawn by its core block alone (RocketSectionBlock), in the core's own frame: the section's middle column
is the core's, so a body is centred on x = z = 8 and spans -16 to 32. An eight-sided body is four boxes, two square and
two turned 45 degrees, each drawing only its two ends, which are the octagon's flats. A top or bottom is one square face,
cut to an octagon by its texture, so the models are cutout. Textures are 1 texel to the pixel, as vanilla's are.
"""
import math
import random

from PIL import Image

G = None  # gen_assets, set by run()

T8 = math.tan(math.pi / 8)  # an octagon's side over its width across the flats

# Create's own palettes, darkest first: copper (its fluid tank), brass (its brass block), the item vault's navy and its
# iron bands, industrial iron, andesite (its casing); aluminium from the mod's aluminium block
COPPER = [(144, 73, 49), (154, 80, 56), (167, 90, 64), (178, 98, 71), (194, 107, 76), (200, 116, 86), (214, 123, 91),
          (227, 130, 108)]
BRASS = [(114, 71, 49), (158, 105, 71), (191, 142, 85), (206, 160, 90), (215, 170, 94), (228, 183, 99),
         (238, 193, 104), (247, 203, 108), (251, 220, 125), (255, 235, 140)]
NAVY = [(49, 48, 55), (53, 52, 61), (57, 56, 66), (65, 65, 80), (68, 72, 90), (70, 78, 97), (73, 86, 105), (75, 94, 113)]
VAULT_IRON = [(105, 105, 98), (132, 130, 119), (159, 155, 147), (188, 182, 174)]
IRON = [(53, 52, 56), (63, 62, 66), (68, 68, 68), (73, 72, 72), (79, 79, 79), (89, 88, 88), (103, 97, 97),
        (117, 113, 113), (141, 139, 139)]
ANDESITE = [(80, 83, 81), (88, 91, 88), (96, 99, 95), (104, 108, 104), (112, 117, 112), (130, 135, 132),
            (143, 150, 145), (154, 164, 157), (168, 179, 171)]
ALUMINIUM = [(170, 178, 187), (197, 204, 212), (205, 212, 219), (211, 217, 223), (218, 223, 229), (225, 230, 235)]
SEAT = [(119, 36, 52), (131, 40, 54), (144, 45, 54), (156, 49, 55), (169, 53, 57), (182, 58, 58)]
# a bell glowing as it fires, from dull red at its mouth to near white in its throat
GLOW = [(150, 44, 24), (196, 64, 28), (232, 106, 40), (250, 158, 66), (255, 212, 124), (255, 242, 206)]
STEEL = [(60, 60, 65), (68, 68, 73), (77, 77, 82), (86, 86, 91), (95, 95, 99), (104, 103, 107), (114, 113, 116),
         (124, 123, 126)]

CLEAR = (0, 0, 0, 0)


def run(gen):
    global G
    G = gen
    textures()
    models()


# ------------------------------------------------------------------------------------------------ painting

def mix(a, b, k):
    return tuple(round(a[i] + (b[i] - a[i]) * k) for i in range(3))


def blend(pal, k):
    """k of the way along the palette, from its darkest (0) to its lightest (1), blended between its shades."""
    k = max(0.0, min(1.0, k)) * (len(pal) - 1)
    i = min(len(pal) - 2, int(k))
    return mix(pal[i], pal[i + 1], k - i)


def times(c, share):
    return tuple(max(0, min(255, round(v * share))) for v in c[:3])


def smooth_noise(seed, size, cells):
    """Value noise over a size by size texture, tiling, from a cells by cells grid: 0 to 1."""
    rng = random.Random(seed)
    grid = [[rng.random() for _ in range(cells)] for _ in range(cells)]

    def at(x, y):
        fx, fy = x / size * cells, y / size * cells
        x0, y0 = int(fx) % cells, int(fy) % cells
        x1, y1 = (x0 + 1) % cells, (y0 + 1) % cells
        tx, ty = fx - int(fx), fy - int(fy)
        tx, ty = tx * tx * (3 - 2 * tx), ty * ty * (3 - 2 * ty)
        top = grid[y0][x0] + (grid[y0][x1] - grid[y0][x0]) * tx
        bottom = grid[y1][x0] + (grid[y1][x1] - grid[y1][x0]) * tx
        return top + (bottom - top) * ty
    return at


def sheet(w, h=None, fill=CLEAR):
    return Image.new('RGBA', (w, h or w), fill)


def metal(pal, lo, hi, size=32, seed=0, cells=4, grain=0.0):
    """A plate of one metal: its shades lo to hi of the palette (0 to 1), wandering softly, with a little grain."""
    img = sheet(size)
    noise = smooth_noise(seed, size, cells)
    rng = random.Random(seed + 1)
    for y in range(size):
        for x in range(size):
            k = lo + (hi - lo) * noise(x, y) + (rng.random() - 0.5) * grain
            img.putpixel((x, y), blend(pal, k) + (255,))
    return img


def darken(img, x, y, share):
    if 0 <= x < img.width and 0 <= y < img.height:
        c = img.getpixel((x, y))
        if c[3]:
            img.putpixel((x, y), times(c, share) + (255,))


def put(img, x, y, colour):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), tuple(colour[:3]) + (255,))


def rivet(img, x, y, light):
    """A rivet head: a lit pixel and the shadow it casts below it, a share of the plate's own lightness."""
    put(img, x, y, light)
    darken(img, x, y + 1, 0.84)


def seam(img, row, share=0.84):
    for x in range(img.width):
        darken(img, x, row, share)


def octagon_mask(img, w, colour_at=None):
    """Clears everything outside an octagon w across its flats, centred on the texture; colours what is inside."""
    size = img.width
    a = w / 2
    for y in range(size):
        for x in range(size):
            dx, dy = abs(x + 0.5 - size / 2), abs(y + 0.5 - size / 2)
            inside = dx <= a and dy <= a and dx + dy <= a * math.sqrt(2)
            if not inside:
                img.putpixel((x, y), CLEAR)
            elif colour_at:
                c = colour_at(x, y, dx, dy, a)
                if c is not None:
                    img.putpixel((x, y), tuple(c[:3]) + (255,))
    return img


def octagon_depth(dx, dy, a):
    """How far a point is in from the edge of an octagon of apothem a, in pixels."""
    return min(a - dx, a - dy, (a * math.sqrt(2) - dx - dy) / math.sqrt(2))


def ring(img, cx, cy, r_out, r_in, colour_at):
    """Paints the pixels between two circles round (cx, cy), colour_at(dx, dy) choosing each; inside r_in is cleared
    if colour_at returns None for it."""
    for y in range(img.height):
        for x in range(img.width):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d <= r_in:
                img.putpixel((x, y), CLEAR)
            elif d <= r_out:
                put(img, x, y, colour_at(dx, dy))


def lit_round(dx, dy, pal, lo, hi):
    """A rounded brass rim, lit from the top left."""
    d = math.hypot(dx, dy) or 1
    k = 0.5 - 0.5 * (dx + dy) / d / math.sqrt(2)
    return blend(pal, lo + (hi - lo) * k)


def size_for(w):
    return 16 if w <= 16 else 32 if w <= 32 else 64


# ------------------------------------------------------------------------------------------------ textures

def tex(name):
    return f'mcremix:block/rocket/{name}'


def save(img, name):
    G.save_png(img, G.asset('textures', 'block', 'rocket', name + '.png'))


def copper_plate(seed=11, seams=(16,), rivets=True):
    img = metal(COPPER, 0.55, 0.72, seed=seed, cells=4, grain=0.05)
    for row in seams:
        seam(img, row, 0.84)
        if rivets:
            for x in (10, 16, 22):
                rivet(img, x, row + 2, COPPER[7])
    return img


def bands():
    """Every band's three rows, one style to each four rows: brass with rivets, the vault's iron."""
    img = sheet(32)
    for x in range(32):
        put(img, x, 0, BRASS[6])
        put(img, x, 1, BRASS[4])
        put(img, x, 2, BRASS[2])
        put(img, x, 4, VAULT_IRON[3])
        put(img, x, 5, VAULT_IRON[2])
        put(img, x, 6, VAULT_IRON[1])
    for x in range(1, 32, 5):
        put(img, x, 1, BRASS[8])
        put(img, x, 5, VAULT_IRON[3])
    return img


def bulkhead(w=48):
    """A section's top or bottom: a brass rim round an iron plate bolted in a ring."""
    size = size_for(w)
    img = metal(IRON, 0.45, 0.62, size=size, seed=21, cells=4, grain=0.04)

    def colour(x, y, dx, dy, a):
        depth = octagon_depth(dx, dy, a)
        if depth < 1:
            return BRASS[3]
        if depth < 2:
            return BRASS[5]
        if depth < 3:
            return times(img.getpixel((x, y)), 0.86)
        return None
    octagon_mask(img, w, colour)
    c = size / 2
    for i in range(8):
        angle = math.pi / 8 + i * math.pi / 4
        x, y = int(c + math.cos(angle) * (w / 2 - 6)), int(c + math.sin(angle) * (w / 2 - 6))
        rivet(img, x, y, IRON[8])
    return img


def cap(w, pal, lo, hi, seed, rim=None):
    """A plain top or bottom of one metal, its edge lit."""
    size = size_for(w)
    img = metal(pal, lo, hi, size=size, seed=seed, cells=2, grain=0.04)

    def colour(x, y, dx, dy, a):
        if rim and octagon_depth(dx, dy, a) < 1:
            return blend(pal, rim)
        return None
    return octagon_mask(img, w, colour)


def aluminium_plate():
    """Polished, as the aluminium columns are: no bolts or seams, brightest toward the top, a little frost low down
    where the cold settles."""
    img = metal(ALUMINIUM, 0.35, 0.6, seed=31, cells=3, grain=0.03)
    noise = smooth_noise(33, 32, 8)
    for y in range(32):
        lift = 0.06 * (16 - y) / 16
        for x in range(32):
            c = img.getpixel((x, y))
            c = times(c, 1 + lift)
            # frost along the bottom of the tank (texture rows 24 to 28, just over its lower band)
            if y >= 23:
                frost = max(0.0, (y - 22) / 6) * noise(x, y)
                c = mix(c, (236, 241, 245), min(0.55, frost))
            img.putpixel((x, y), c + (255,))
    return img


def iron_plate():
    img = metal(IRON, 0.45, 0.62, seed=41, cells=4, grain=0.04)
    for x in (10, 16, 22):
        rivet(img, x, 6, IRON[8])
        rivet(img, x, 25, IRON[8])
    return img


def navy_plate(door=False):
    img = metal(NAVY, 0.45, 0.75, seed=51, cells=4, grain=0.04)
    if not door:
        for x in (9, 23):
            for y in (6, 25):
                put(img, x, y, VAULT_IRON[3])
                put(img, x + 1, y, VAULT_IRON[2])
                put(img, x, y + 1, VAULT_IRON[1])
                put(img, x + 1, y + 1, VAULT_IRON[0])
        return img
    # a door, brass framed, its handle on the right
    x0, x1, y0, y1 = 10, 22, 6, 27
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            edge = x in (x0, x1) or y in (y0, y1)
            if edge:
                put(img, x, y, BRASS[6] if (x == x0 or y == y0) else BRASS[3])
            else:
                darken(img, x, y, 0.9)
    for y in (12, 13, 20, 21):
        put(img, x0 + 1, y, BRASS[5])
    put(img, x1 - 2, 16, BRASS[8])
    put(img, x1 - 2, 17, BRASS[5])
    darken(img, x1 - 2, 18, 0.8)
    return img


def cabin_wall(window=False, hatch=False):
    """The cabin's copper, between its bands: rows 3 to 20 of the texture are 21 to 4 pixels up the nose. A porthole
    is a brass ring with nothing in it; the hatch is a door with its own small porthole and a wheel."""
    img = metal(COPPER, 0.55, 0.72, seed=61, cells=4, grain=0.05)
    if window:
        ring(img, 16, 12, 4.6, 3.0, lambda dx, dy: lit_round(-dx, -dy, BRASS, 0.25, 0.85))
    if hatch:
        x0, x1, y0, y1 = 10, 22, 4, 20
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                corner = (x in (x0, x1)) and (y in (y0, y1))
                if corner:
                    continue
                if x in (x0, x1) or y in (y0, y1):
                    darken(img, x, y, 0.78)
                else:
                    c = img.getpixel((x, y))
                    img.putpixel((x, y), times(c, 1.04) + (255,))
        for y in (6, 7, 16, 17):
            put(img, x0, y, BRASS[6])
            put(img, x0 + 1, y, BRASS[3])
        ring(img, 16, 9, 2.6, 1.4, lambda dx, dy: lit_round(-dx, -dy, BRASS, 0.25, 0.85))
        ring(img, 16, 15.5, 2.5, 1.5, lambda dx, dy: lit_round(-dx, -dy, BRASS, 0.3, 0.9))
        # the wheel's hub and spokes
        for x, y in ((16, 15), (15, 15), (16, 16), (15, 16)):
            put(img, x, y, BRASS[4])
    return img


def cabin_inside(window=False):
    """The cabin's walls inside: the vault's navy, quilted, the portholes' brass rims."""
    img = metal(NAVY, 0.55, 0.8, seed=71, cells=3, grain=0.04)
    for x in range(1, 32, 5):
        for y in range(32):
            darken(img, x, y, 0.9)
    if window:
        ring(img, 16, 12, 4.0, 3.0, lambda dx, dy: lit_round(dx, -dy, BRASS, 0.2, 0.7))
    return img


def cone():
    """Copper shingles, a row to each 4-pixel step of the cone, their joints staggered; texture rows run down from the
    top of the part of the cone a model draws, so each step starts on a row a multiple of 4. A step's top row catches
    the light at its ledge and its bottom row sits in the shadow of the wider step under it."""
    img = metal(COPPER, 0.5, 0.7, seed=81, cells=4, grain=0.05)
    for y in range(32):
        step, row = y // CONE_STEP, y % CONE_STEP
        for x in range(32):
            if row == 0:
                c = img.getpixel((x, y))
                img.putpixel((x, y), times(c, 1.08) + (255,))
            elif row == CONE_STEP - 1:
                darken(img, x, y, 0.9)
            elif (x + 4 * (step % 2)) % 8 == 0:
                darken(img, x, y, 0.9)
    return img


def brass(seed=91):
    img = metal(BRASS, 0.42, 0.62, seed=seed, cells=4, grain=0.04)
    for y in range(32):
        for x in range(32):
            if (x + y) % 11 == 0:
                c = img.getpixel((x, y))
                img.putpixel((x, y), times(c, 1.05) + (255,))
    return img


def fin_texture():
    """
    A fin's side, a texel a pixel: column 0 at its root, 21 pixels out from the section's middle, row 0 at 32 pixels
    up the engine. Copper, a rivet line near its root, its outline lit a little as the light catches the edge.
    """
    img = metal(COPPER, 0.5, 0.68, seed=93, cells=4, grain=0.05)
    for y in range(FIN_TOP):
        row = 31 - y
        edge = fin_reach(y) - FIN_ROOT - 1
        c = img.getpixel((edge, row))
        img.putpixel((edge, row), times(c, 1.08) + (255,))
    for y in (2, 6, 10, 17, 21):
        rivet(img, 4, 31 - y - 1, COPPER[7])
    return img


def pipe_texture():
    """A pipe's face four texels across, lit down its middle as a round pipe would be, with a ring every 16 rows."""
    img = metal(COPPER, 0.55, 0.7, seed=97, cells=3, grain=0.04)
    shade = [0.86, 1.06, 1.0, 0.9]
    for y in range(32):
        for x in range(32):
            c = img.getpixel((x, y))
            img.putpixel((x, y), times(c, shade[x % 4]) + (255,))
    return img


def bell(glow):
    """The bell's rings, texture row 0 at its throat (16 pixels up) to row 14 at its mouth (2 up): steel, tinted by heat
    near the throat; firing, it glows from yellow in the throat to dull red at the mouth."""
    img = sheet(32)
    for y in range(32):
        k = max(0.0, min(1.0, y / 14))
        for x in range(32):
            if glow:
                c = blend(GLOW, 0.95 - 0.8 * k)
            else:
                c = blend(STEEL, 0.4 + 0.25 * k)
                if k < 0.4:
                    c = mix(c, (150, 120, 96), 0.18 * (1 - k / 0.4))
            img.putpixel((x, y), c + (255,))
    for y in range(0, 32, 2):
        for x in range(32):
            if not glow:
                darken(img, x, y, 0.94)
    return img


def bell_cap(w, glow):
    """A ring's ledge, or the mouth: its inside dark toward the throat, or glowing."""
    size = size_for(w)
    img = sheet(size)

    def colour(x, y, dx, dy, a):
        depth = octagon_depth(dx, dy, a)
        if glow:
            return blend(GLOW, 0.35 + 0.6 * min(1.0, depth / max(1.0, a)))
        if depth < 1.5:
            return STEEL[5]
        return blend(STEEL, max(0.0, 0.35 - 0.3 * depth / max(1.0, a)))
    for y in range(size):
        for x in range(size):
            img.putpixel((x, y), (0, 0, 0, 255))
    return octagon_mask(img, w, colour)


def seat_texture():
    img = metal(SEAT, 0.45, 0.8, seed=101, cells=3, grain=0.06)
    for x in range(32):
        darken(img, x, 0, 0.9)
    return img


def pad_top():
    """The deck, 48 texels across in the middle of 64: nine andesite plates bolted at their corners, the middle one
    an iron grate the flame plays on."""
    img = metal(ANDESITE, 0.35, 0.62, size=64, seed=111, cells=6, grain=0.05)
    o = 8
    for i in range(4):
        line = o + i * 16
        for t in range(o, o + 48):
            darken(img, line, t, 0.8)
            darken(img, t, line, 0.8)
            if i == 3:
                darken(img, line - 1, t, 0.8)
                darken(img, t, line - 1, 0.8)
    for px in range(3):
        for py in range(3):
            x0, y0 = o + px * 16, o + py * 16
            if px == 1 and py == 1:
                for y in range(y0 + 1, y0 + 16):
                    for x in range(x0 + 1, x0 + 16):
                        slot = (x - x0) % 3 == 0
                        put(img, x, y, blend(IRON, 0.25 if slot else 0.55))
                continue
            for bx, by in ((x0 + 2, y0 + 2), (x0 + 13, y0 + 2), (x0 + 2, y0 + 13), (x0 + 13, y0 + 13)):
                rivet(img, bx, by, ANDESITE[8])
    return img


def pad_side():
    """A side of the deck, 48 by 16 in the top rows of 64 by 64: andesite under an iron edge, a copper fuel port in
    its middle."""
    img = metal(ANDESITE, 0.32, 0.55, size=64, seed=121, cells=6, grain=0.05)
    for x in range(64):
        put(img, x, 0, IRON[6])
        put(img, x, 1, IRON[4])
        darken(img, x, 15, 0.86)
    for line in (8, 24, 40, 56):
        for y in range(2, 16):
            darken(img, line, y, 0.84)
    ring(img, 32, 8.5, 4.2, 0.0, lambda dx, dy: lit_round(-dx, -dy, COPPER, 0.2, 0.9))
    for y in range(64):
        for x in range(64):
            if math.hypot(x + 0.5 - 32, y + 0.5 - 8.5) <= 2.2:
                put(img, x, y, COPPER[1])
    return img


def textures():
    save(copper_plate(), 'copper')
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
    save(cone(), 'cone')
    save(brass(), 'brass')
    save(fin_texture(), 'fin')
    save(pipe_texture(), 'pipe')
    save(metal(BRASS, 0.45, 0.6, seed=95, cells=3, grain=0.03), 'fin_edge')
    save(bell(False), 'bell')
    save(bell(True), 'bell_lit')
    save(seat_texture(), 'seat')
    save(pad_top(), 'pad_top')
    save(pad_side(), 'pad_side')
    save(metal(ANDESITE, 0.3, 0.5, size=16, seed=131, cells=2, grain=0.04), 'pad_bottom')
    for w, _, _ in CONE:
        save(cap(w, BRASS if w <= BRASS_TIP else COPPER, 0.5, 0.7, 140 + w, rim=0.95), f'cone_{w}')
    for w, _, _ in BELL:
        save(bell_cap(w, False), f'bell_{w}')
        save(bell_cap(w, True), f'bell_{w}_lit')


# ------------------------------------------------------------------------------------------------ geometry

C = 8  # the middle of a section, in its core's frame
# the nose's cone, from the top of its cabin, 24 pixels up the nose, to its tip at 80, in steps (RocketSectionBlock
# draws the same for its shape): (width across its flats, bottom, top). A cone bowed out a little, as noses are. Steps
# this narrow or narrower are brass.
CONE_STEP = 4
CONE = [(math.floor(46 * max(0.0, 1 - (y - 24 + CONE_STEP / 2) / 56) ** 0.75 + 0.5), y, y + CONE_STEP)
        for y in range(24, 80, CONE_STEP)]
BRASS_TIP = 9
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
# the nose's tip, drawn from the block two over its core: the part it is, and the cone above this it draws
NOSE_TIP_PART, NOSE_TIP_FROM = 31, 48


def face(texture, uv, cull=None):
    f = {'texture': texture, 'uv': [round(v, 4) for v in uv]}
    if cull:
        f['cullface'] = cull
    return f


def element(frm, to, faces, angle=0, light=False, origin=(C, C)):
    e = {'from': [round(v, 4) for v in frm], 'to': [round(v, 4) for v in to], 'faces': faces}
    if angle:
        e['rotation'] = {'angle': angle, 'axis': 'y', 'origin': [round(origin[0], 4), 8, round(origin[1], 4)]}
    if light:
        e['forge_data'] = {'block_light': 15, 'sky_light': 15}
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


def fin(way, centre):
    """A fin pointing that way from centre (x, z): copper sides, a brass edge; its root is inside the body."""
    (dx, dz), along, back = FIN_WAYS[way]
    cx, cz = centre
    t = FIN_THICK / 2
    elements = []
    for i, (y0, y1, reach) in enumerate(FIN):
        near, far = FIN_ROOT, reach
        if dx:
            xs = sorted((cx + dx * near, cx + dx * far))
            frm, to = (xs[0], y0, cz - t), (xs[1], y1, cz + t)
        else:
            zs = sorted((cz + dz * near, cz + dz * far))
            frm, to = (cx - t, y0, zs[0]), (cx + t, y1, zs[1])
        u = (far - near) / 2
        v0, v1 = (32 - y1) / 2, (32 - y0) / 2
        faces = {along: face('#fin', [0, v0, u, v1]), back: face('#fin', [u, v0, 0, v1]),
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
    """The fuel line up the north-east flat from y0 to y1, turned to lie flat on it, with a brass clamp halfway."""
    r = PIPE_OUT / math.sqrt(2)
    ox, oz = centre[0] + r, centre[1] - r
    h = PIPE_WIDE / 2
    v0, v1 = (32 - y1) / 2, (32 - y0) / 2
    faces = {side: face('#pipe', [0, v0, PIPE_WIDE / 2, v1]) for side in ('east', 'north', 'south')}
    faces['up'] = face('#pipe', [0, 0, PIPE_WIDE / 2, PIPE_WIDE / 2])
    faces['down'] = face('#pipe', [0, 0, PIPE_WIDE / 2, PIPE_WIDE / 2])
    out = [element((ox - h, y0, oz - h), (ox + h, y1, oz + h), faces, 45, origin=(ox, oz))]
    mid = (y0 + y1) / 2
    clamp = {side: face('#clamp', [0, 0, 3, 1]) for side in ('east', 'north', 'south')}
    clamp['up'] = face('#clamp', [0, 0, 3, 2.5])
    clamp['down'] = face('#clamp', [0, 0, 3, 2.5])
    out.append(element((ox - h - 0.5, mid - 1, oz - h - 1), (ox + h + 0.5, mid + 1, oz + h + 1), clamp, 45,
                       origin=(ox, oz)))
    return out


def engine_core(lit):
    """The engine bay over the bell: drawn by the engine's core, its fins by its corners."""
    elements = []
    for w, y0, y1 in BELL:
        elements += octagon(w, y0, y1, lambda i, s, y0=y0, y1=y1: face('#bell', facet_uv(s, y0, y1, 16)),
                            cap_face(f'#bell_{w}', w), cap_face(f'#bell_{w}', w) if w == BELL[-1][0] else None,
                            light=lit)
    elements += band(12) + octagon(46, 15, 32, lambda i, s: face('#body', facet_uv(s, 15, 32, 32)),
                                   top=cap_face('#top', 46))
    return elements + pipe(12, 32)


def nose_elements():
    """The whole nose, in its core's frame but with y from its foot: band, cabin, band and cone."""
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
    for w, y0, y1 in CONE:
        texture = '#tip' if w <= BRASS_TIP else '#cone'
        top = 80 if y0 >= NOSE_TIP_FROM else NOSE_TIP_FROM
        elements += octagon(w, y0, y1, lambda i, s, y0=y0, y1=y1, texture=texture, top=top: face(
            texture, facet_uv(s, y0, y1, top)), cap_face(f'#cone_{w}', w), None)
    # three seats across the cabin, their backs to the south
    for x in (-8, 8, 24):
        elements.append(element((x - 6, 3, C - 5), (x + 6, 6, C + 5), {
            'up': face('#seat', [2, 2, 8, 7]), 'north': face('#seat', [2, 0, 8, 1.5]),
            'east': face('#seat', [2, 0, 7, 1.5]), 'west': face('#seat', [2, 0, 7, 1.5])}))
        elements.append(element((x - 6, 3, C + 5), (x + 6, 13, C + 7), {
            'north': face('#seat', [2, 0, 8, 5]), 'up': face('#seat', [2, 0, 8, 1]),
            'east': face('#seat', [2, 0, 3, 5]), 'west': face('#seat', [2, 0, 3, 5])}))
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


def models():
    model = lambda name, obj: G.write_json(G.asset('models', 'block', 'rocket', name + '.json'), obj)
    base = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}
    textures = lambda **t: {k: tex(v) for k, v in t.items()}
    section = lambda **t: textures(bands='bands', bulkhead='bulkhead', top='bulkhead_46', **t)
    piped = lambda **t: section(pipe='pipe', clamp='brass', **t)

    # tanks and the hold
    model('kerosene_tank', {**base, 'textures': piped(particle='copper', body='copper'),
                            'elements': body_section('#body', piped=True)})
    model('oxygen_tank', {**base, 'textures': piped(particle='aluminium', body='aluminium'),
                          'elements': body_section('#body', piped=True)})
    model('cargo_hold', {**base, 'textures': section(particle='navy', body='navy', door='hold_door'),
                         'elements': body_section('#body', door='#door')})

    # the engine: its bay over its bell from its core, a fin from the middle of each side (the north one, turned for
    # the rest)
    engine_textures = {}
    for lit in (False, True):
        t = piped(particle='iron', body='iron', bell='bell_lit' if lit else 'bell')
        for w, _, _ in BELL:
            t[f'bell_{w}'] = tex(f'bell_{w}_lit' if lit else f'bell_{w}')
        engine_textures[lit] = t
        model('engine_lit' if lit else 'engine', {**base, 'textures': t, 'elements': engine_core(lit)})
    model('engine_fin', {**base, 'textures': textures(particle='fin', fin='fin', edge='fin_edge'),
                         'elements': fin('north', (C, C + 16))})

    # the nose: from its core a block up, its cabin and the foot of its cone; from two blocks over that, its tip
    t = section(particle='copper', wall='cabin', window='cabin_window', hatch='cabin_hatch', inside='cabin_inside',
                inside_window='cabin_inside_window', cone='cone', tip='brass', seat='seat')
    for w, _, _ in CONE:
        t[f'cone_{w}'] = tex(f'cone_{w}')
    nose = nose_elements()
    low = [e for e in nose if e['to'][1] <= NOSE_TIP_FROM]
    high = [e for e in nose if e['to'][1] > NOSE_TIP_FROM]
    assert all(e['from'][1] >= NOSE_TIP_FROM for e in high)
    model('nose', {**base, 'textures': t, 'elements': shifted(low, -16)})
    model('nose_tip', {**base, 'textures': t, 'elements': shifted(high, -NOSE_TIP_FROM)})

    # the pad: a deck of plates
    elements = [element((-16, 0, -16), (32, 16, 32), {
        'up': face('#top', [2, 2, 14, 14]), 'down': face('#bottom', [0, 0, 16, 16]),
        'north': face('#side', [2, 0, 14, 4]), 'south': face('#side', [2, 0, 14, 4]),
        'east': face('#side', [2, 0, 14, 4]), 'west': face('#side', [2, 0, 14, 4])})]
    model('launch_pad', {**base, 'textures': textures(particle='pad_top', top='pad_top', side='pad_side',
                                                      bottom='pad_bottom'),
                         'elements': elements})

    # the parts that draw nothing, each with its section's dust
    for name, particle in (('launch_pad', 'pad_top'), ('engine', 'iron'), ('kerosene_tank', 'copper'),
                           ('oxygen_tank', 'aluminium'), ('cargo_hold', 'navy'), ('nose', 'copper')):
        model(name + '_part', {'textures': {'particle': tex(particle)}})

    # the items: the whole section, the engine with its fins and the nose with its tip, at half size to fit a model
    item_model = lambda name, obj: G.write_json(G.asset('models', 'item', name + '.json'), obj)
    engine = engine_core(False) + [e for way in FIN_WAYS for e in fin(way, (C, C))]
    item_model('rocket_engine', {**base, 'textures': {**engine_textures[False], 'fin': tex('fin'), 'edge': tex('fin_edge')},
                                 'elements': scaled(engine, 0.5, (C, 16, C)), 'display': display(0.5, 16, 0.17, 45)})
    item_model('rocket_nose', {**base, 'textures': t, 'elements': scaled(shifted(nose, -32), 0.5, (C, 8, C)),
                               'display': display(0.5, 8, 0.16)})
    for block, name, middle, turn in (('rocket_kerosene_tank', 'kerosene_tank', 16, 45),
                                      ('rocket_oxygen_tank', 'oxygen_tank', 16, 45),
                                      ('rocket_cargo_hold', 'cargo_hold', 16, 225), ('launch_pad', 'launch_pad', 8, 225)):
        item_model(block, {'parent': f'mcremix:block/rocket/{name}', 'display': display(1, middle, 0.24, turn)})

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
    # block: (model, part count, core part, faces a way, lit)
    'launch_pad': ('launch_pad', 9, 4, False, False),
    'rocket_engine': ('engine', 18, 4, False, True),
    'rocket_kerosene_tank': ('kerosene_tank', 18, 4, False, False),
    'rocket_oxygen_tank': ('oxygen_tank', 18, 4, False, False),
    'rocket_cargo_hold': ('cargo_hold', 18, 4, True, False),
    'rocket_nose': ('nose', 45, 13, True, False),
}
FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
# the parts in the middle of the engine's sides, which draw its fins: part and turn from the north one's
FIN_PARTS = {1: 0, 5: 90, 7: 180, 3: 270}


def blockstates():
    for block, (name, parts, core, faces, lit) in SECTIONS.items():
        drawn = {core}
        cases = []
        if block == 'rocket_engine':
            drawn |= set(FIN_PARTS)
            for part, y in FIN_PARTS.items():
                apply = {'model': 'mcremix:block/rocket/engine_fin'}
                if y:
                    apply['y'] = y
                cases.append({'when': {'part': str(part)}, 'apply': apply})
        if block == 'rocket_nose':
            drawn.add(NOSE_TIP_PART)
        others = '|'.join(str(p) for p in range(parts) if p not in drawn)
        cases.append({'when': {'part': others}, 'apply': {'model': f'mcremix:block/rocket/{name}_part'}})
        drawers = [(core, name)] + ([(NOSE_TIP_PART, 'nose_tip')] if block == 'rocket_nose' else [])
        for part, model in drawers:
            if faces:
                for facing, y in FACING_Y.items():
                    apply = {'model': f'mcremix:block/rocket/{model}'}
                    if y:
                        apply['y'] = y
                    cases.append({'when': {'part': str(part), 'facing': facing}, 'apply': apply})
            elif lit:
                for on in ('false', 'true'):
                    cases.append({'when': {'part': str(part), 'lit': on},
                                  'apply': {'model': f'mcremix:block/rocket/{model}' + ('_lit' if on == 'true' else '')}})
            else:
                cases.append({'when': {'part': str(part)}, 'apply': {'model': f'mcremix:block/rocket/{model}'}})
        G.write_json(G.asset('blockstates', block + '.json'), {'multipart': cases})
