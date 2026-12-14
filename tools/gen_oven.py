"""
The beehive oven (0.112.0, Taran: "Can you add a beehive oven for smelting anything above hot?" and "Can you also make
it a multiblock?"): thirty-two Fire Bricks laid round a hollow chamber form one oven three blocks across and four tall
(com.mcremix.oven.BeehiveOven). gen_assets.py calls run() after gen_blast_furnace, passing itself; this file owns the
oven's textures, models, blockstate, item model and Ponder schematic, and adds to the lang and tag files written before
it. Since 0.113.0 (Taran's card: "Fire bricks, a new block") it also owns what the oven is built of: Fire Clay, its
balls, the Fire Brick and Fire Bricks with their stairs, slab and wall (fire_bricks()), drawn in art_workshop.py.

Its shape, from Claude's recommended picks while Taran's cards wait: an eight-sided brick body on a footing course, its
walls straight up to the height of the chamber's roof and then narrowing in a cone two blocks high to a square chimney
collar (Taran, 2026-12-10: "change the model back to a two block high slanted roof"; 0.113.0 to 0.116.0 had the cone in
the top block alone), as a beehive kiln is built but with no dome (Taran, 2026-12-09: no domes, spheres or large
flat-textured surfaces); a low firebox in the front of its footing under an iron lintel, an arched door into the chamber above it, and the chimney mouth in its top.
Everything is drawn here facing north (the door to the north) in pixels from the oven's lowest north-west corner, 48
across and 64 tall, to the same numbers as BeehiveOven.java.

The body is smooth (tools/gen_obj.py): footing, walls and cone turned about the oven's axis, eight flats round, their
textures unrolled a flat at a time (FACET), one drawing every flat shows. An OBJ model loses its baked shading when a
blockstate turns it, so each course's body is drawn unturned by the block at that course's north-west corner in the
world, whichever part that is (as the hot blast stove's body is); the walls' front flat, which the door and firebox go
through, is left out of the smooth body for the way the oven faces, and drawn as boxes with its openings in, turned
with the oven. The door's tunnel, the chamber's lining, the firebox and the chimney's flue are boxes too, their brick
glowing as hot as the chamber is (HEAT, 0 to 4; full bright from Hot) and, since 0.115.0, sooted by the smoke of its
charges, thickest up the flue and burning off as the brick glows (SOOT_*).

Every texture is the Fire Bricks it is built of (Taran of the blast furnace, 0.70.0: "look more like the blocks it's made
of"; vanilla's Bricks until 0.112.0): the block's own hand-drawn grid of letters (art_workshop.FIRE_BRICK), laid course
for course up the flats, the front and the cone, and inside, its courses under the soot, recoloured letter for letter by
heat (hand_drawn.py rule 8), so no pixel is placed at random.
"""
import math

import art_workshop as W
import gen_arc_furnace as A
import gen_blast_furnace as BF
import gen_obj as O
import gen_rocket_looks as R
import hand_drawn as H

G = None  # gen_assets, set by run()

# ------------------------------------------------------------------------------------------------ the oven's numbers

# BeehiveOven.java's, in pixels across the oven as drawn facing north
FOOTING, FOOTING_TOP = 24, 4
# the walls stop part way up the third block and the cone takes the rest of it and most of the fourth, a slanted roof two
# blocks high (Taran, 2026-12-10: "change the model back to a two block high slanted roof", after 0.113.0 to 0.116.0
# had it in the top block alone)
WALL, WALL_TOP = 22, 36
CONE_TOP_R, CONE_TOP = 7, 57
COLLAR_OUT, COLLAR_IN, TOP = 7, 4, 64
DOOR_LEFT, DOOR_RIGHT, DOOR_SPRING, DOOR_TOP = 19, 29, 26, 30
FIREBOX_LEFT, FIREBOX_RIGHT, FIREBOX_BOTTOM, FIREBOX_TOP, FIREBOX_DEPTH = 20, 28, 4, 10, 10
MIDDLE = (24, 24)
FRONT_Z = 24 - WALL  # the walls' front flat
K8 = math.tan(math.pi / 8)
FRONT_X0, FRONT_X1 = 24 - WALL * K8, 24 + WALL * K8

# its parts (x + 3z + 9y) and each one's corner in the oven's pixels
FIREBOX, HEARTH, DOOR, CHAMBER, VAULT, CROWN = 1, 4, 10, 13, 22, 31
PARTS = 36


def corner(part):
    return (part % 3 * 16, part // 9 * 16, part // 3 % 3 * 16)


# the door's opening, a row band at a time from its sill up: (y0, y1, left, right); the top four rows step in as a
# segmental arch springing at DOOR_SPRING and rising four pixels to its crown
DOOR_ROWS = [(16, 27, 19, 29), (27, 28, 20, 28), (28, 29, 21, 27), (29, 30, 22, 26)]

FACING_Y = BF.FACING_Y
# which of the octagon's flats faces each way (gen_obj: 0 north, round clockwise from above)
FRONT_FLAT = {'north': 0, 'east': 2, 'south': 4, 'west': 6}
# the part at each course's north-west corner in the world, by the way the oven faces (BeehiveOven.northWest)
NORTH_WEST = {'north': 0, 'east': 6, 'south': 8, 'west': 2}

# ------------------------------------------------------------------------------------------------ brick

# the Fire Bricks it is built of, as the block draws them (art_workshop.FIRE_BRICK): rows from the top, a course three
# rows of brick on a joint, every brick eight long, the courses half a brick apart; in the colour on Taran's card
BRICKS = W.FIRE_BRICK
BRICK = W.FIRE_BRICK_COLOURS[W.FIRE_BRICK_COLOUR]
# the iron lintel over the firebox's mouth, vanilla's iron bars' greys: its lit top edge, its face and its shadowed foot
IRON = {'L': '#8C8C8C', 'M': '#6B6B6B', 'N': '#555555'}


def luma(c):
    r, g, b, _ = H.colour(c)
    return .299 * r + .587 * g + .114 * b


def heat_palette(body):
    """The bricks' letters as the lining shows them at one heat: each letter as light against `body` as it is against
    the bricks' own body (m) by day, so the courses and joints still show through soot or glow."""
    r, g, b, _ = H.colour(body)
    out = {}
    for letter, c in BRICK.items():
        k = luma(c) / luma(BRICK['m'])
        out[letter] = '#%02X%02X%02X' % tuple(min(255, round(v * k)) for v in (r, g, b))
    return out


# how hot the chamber is (HEAT): cold, then its brick glowing dull red, orange, yellow and nearly white
HEATS = range(5)
GLOWS_FROM = 2  # Hot and hotter draw full bright

# ------------------------------------------------------------------------------------------------ soot

# The oven's inside, sooted (Taran, 2026-12-09: "texture the inside of the beehive oven so there's soot"). The smoke a
# charge gives off rises through the chamber and out of the flue, staining the brick it passes: a crust over the flue,
# the ceiling and the top of the vault, a coat streaked down the vault's walls, a film halfway down the chamber's and
# none at their feet, the hearth under the charge only smudged, and the firebox sooted by its own fire. Each is a grid
# laid over the bricks' courses, rows from the top: '.' clean, 1 a film, 2 a coat, 3 a crust. The joints show through
# all three, so no wall goes flat (Taran, 2026-12-09: no large flat-textured surfaces). The soot burns off as the brick
# glows: at Hot the film is gone, at Searing the coat, at Blazing the last of the crust.
SOOT_FLUE = H.rows_of('''
    2333333333333333
    2233333333333333
    3333333333333333
    3333333332233333
    3333333322223333
    3333333332223333
    3333333333233333
    3333333333333333
    3333333333333333
    3333333333333333
    3333333333333333
    3333332223333333
    3333332222333333
    3333332223333333
    3333332233333333
    3333332333333333
''')  # the flue up through the crown, the ceiling round it and the firebox's roof
SOOT_VAULT = H.rows_of('''
    3333322333332233
    3333222333322223
    3332223333322223
    3322223333222223
    3322223333223223
    2222223333223322
    2222223333333222
    2222223333333222
    2222223333332222
    2222223333322222
    2222222333322222
    2222222222222222
    3332222222222223
    3332222222222223
    3322222111122222
    3222221111112122
''')  # the vault's walls, and the firebox's sides and back
SOOT_LINING = H.rows_of('''
    2222221111111112
    2211111111111112
    2111111121111111
    1111111222111111
    1111111211111111
    11..1111111111..
    1...111111111...
    ....111111.11...
    ....11......1...
    ....1.......1...
    ....1...........
    ................
    ................
    ................
    ................
    ................
''')  # the chamber's walls under the vault's (their top row meets its bottom one), and the door's tunnel
SOOT_HEARTH = H.rows_of('''
    ..11111.....1...
    ..1111....11....
    ..11...11111....
    ......11111.....
    .....111111.....
    .....11111......
    ....111111..1...
    1111111111..1111
    1111111111...111
    111111111...1111
    ..1111..1.......
    ..11111.........
    ..11111.........
    ..11111.........
    ..11......111...
    .........11111..
''')  # the chamber's floor and the door's sill
# each zone's texture name and its soot
LINING_ZONES = {'flue_lining': SOOT_FLUE, 'vault_lining': SOOT_VAULT, 'lining': SOOT_LINING, 'hearth': SOOT_HEARTH}
# the lining's bricks are the block's courses, their faces (m) and joints (j) only: soot and glow lie over the shading
FACES = {letter: 'j' if letter in 'jo' else 'm' for letter in BRICK}
# the letters of a film, a coat and a crust of soot over a face and over a joint
SOOTED = {'m': 'ABC', 'j': 'XYZ'}
# the brick at each heat: cold, buff darkened by the smoke of every firing; then glowing
BODIES = ('#76604F', '#7B3522', '#B9451A', '#E68724', '#F5D383')
# the share of the brick's lightness a film, a coat and a crust of soot leave it at each heat: burning off as the brick
# glows (Claude's pick, built while Taran's card waits), or left on it at every heat, glowing duller than the clean
# brick round it
SOOT_LEFTS = {'burns_off': ((0.7, 0.55, 0.44), (0.72, 0.58, 0.47), (1, 0.75, 0.58), (1, 1, 0.8), (1, 1, 1)),
              'stays': ((0.7, 0.55, 0.44), (0.72, 0.58, 0.47), (0.8, 0.68, 0.58), (0.84, 0.74, 0.64), (0.88, 0.8, 0.72))}
SOOT_LOOK = 'burns_off'
SOOT_LEFT = SOOT_LEFTS[SOOT_LOOK]
# soot itself: the charcoal the Furnace's lining is blackened with
CHAR = W.LINING_COLD['o']


def sooted(mask):
    """The lining's courses with soot laid over them as `mask` lays it."""
    return [''.join(b if s == '.' else SOOTED[b][int(s) - 1] for b, s in zip(bricks, soots))
            for bricks, soots in zip(H.swap(BRICKS, FACES), mask)]


def darkened(c, k):
    """c at k of its lightness, its hue drawn toward soot's charcoal as it darkens."""
    if k >= 1:
        return c
    to = k * luma(c)
    if to <= luma(CHAR):
        return CHAR
    t = (luma(c) - to) / (luma(c) - luma(CHAR))
    return '#%02X%02X%02X' % tuple(round(a + (b - a) * t) for a, b in zip(H.colour(c)[:3], H.colour(CHAR)[:3]))


def lining_palette(heat):
    """The lining's letters at one heat: its faces and joints as the brick glows, and the soot left over them."""
    brick_at_heat = heat_palette(BODIES[heat])
    out = {under: brick_at_heat[under] for under in SOOTED}
    for under, letters in SOOTED.items():
        for letter, k in zip(letters, SOOT_LEFT[heat]):
            out[letter] = darkened(brick_at_heat[under], k)
    return out


def brick(x, y):
    """The letter of the fire bricks at a pixel x across and y up from the oven's foot (y in whole pixels)."""
    return BRICKS[15 - int(y) % 16][int(x) % 16]


def brick_at(x, y, pal=None):
    """Its colour, as a painter takes one."""
    return H.colour((pal or BRICK)[brick(x, y)])


# ------------------------------------------------------------------------------------------------ textures

def tex(name):
    return f'esoterra_core:block/beehive_oven/{name}'


FIRE_BRICKS = 'esoterra_core:block/fire_bricks'


def facet_column(t):
    """A FACET texel column's place across the oven, counted as the front flat's x (gen_obj centres a flat's drawing
    across the 32 texels and draws it as seen from outside: column 16 is the flat's middle, its left the flat's left)."""
    return 39 - t


def footing_texture():
    """The footing: its underside (24 rows from the axis out), its side four bricks' rows tall, and its ledge."""
    shape = footing_shape(None)

    def paint(i, j, along, inset, x):
        if i == 0:  # the underside, seen only from below: brick
            return brick_at(facet_column(x), along)
        if i == 1:  # the side, its rows by height
            return brick_at(facet_column(x), along)
        return H.colour(BRICK['m' if j == 0 else 'd'])  # the ledge's top: the bricks' upper faces, lit as a top
    return BF.facet(shape, (32, 32), paint)


def wall_rows(x, y):
    """A pixel of the walls at a FACET column x and height y: the fire bricks, course for course."""
    return brick_at(facet_column(x), y)


def wall_texture():
    shape = wall_shape(None)

    def paint(i, j, along, inset, x):
        return wall_rows(x, FOOTING_TOP + shape.slant[i] + along)
    return BF.facet(shape, (32, 32), paint)


def cone_texture():
    """The cone: the courses go on up its slant from the walls'."""
    shape = cone_shape()

    def paint(i, j, along, inset, x):
        return wall_rows(x, WALL_TOP + shape.slant[i] + along)
    return BF.facet(shape, (32, 32), paint)


def in_door(x, y):
    return any(y0 <= y < y1 and l <= x < r for y0, y1, l, r in DOOR_ROWS)


def front_texture():
    """
    The walls' front flat, the walls' own drawing with its openings framed: over the door an arch of header bricks two
    rows deep following its curve, lit along their upper edge; over the firebox an iron lintel a little wider than its
    mouth. Columns as the FACET texture's (x = 39 - column), rows from the top of the walls down (y = 35 - row).
    """
    def at(c, r):
        x, y = 39 - c, 35 - r
        if FIREBOX_LEFT - 1 <= x < FIREBOX_RIGHT + 1 and y == FIREBOX_TOP:
            return H.colour(IRON['M'])
        if FIREBOX_LEFT - 1 <= x < FIREBOX_RIGHT + 1 and y == FIREBOX_TOP + 1:
            return H.colour(IRON['L'])
        if in_door(x, y) or FIREBOX_LEFT <= x < FIREBOX_RIGHT and FIREBOX_BOTTOM <= y < FIREBOX_TOP:
            return H.colour(BRICK['o'])  # the openings: never drawn, cut out of the flat
        # the arch: the two rows round the opening above its spring, headers with a joint every third pixel round
        if y >= DOOR_SPRING:
            ring = ring_depth(x, y)
            if ring == 1:
                return H.colour(BRICK['j'] if (x + y) % 3 == 0 else BRICK['h'])
            if ring == 2:
                return H.colour(BRICK['j'] if (x + y) % 3 == 0 else BRICK['m'])
        return brick_at(x, y)
    return A.painted(32, 32, lambda c, r: at(c, r))


def ring_depth(x, y):
    """How far a pixel above the door's spring is from the opening, 1 or 2 for the arch's two rows, else 0."""
    for d in (1, 2):
        for dx in range(-d, d + 1):
            for dy in range(-d, 1):
                if in_door(x + dx, y + dy) and max(abs(dx), abs(dy)) == d:
                    return d
    return 0


def lining_texture(zone, heat):
    """A zone of the oven's inside at one heat: its courses, sooted as LINING_ZONES lays it."""
    return H.draw(sooted(LINING_ZONES[zone]), lining_palette(heat))


def grate_texture():
    """The firebox's floor: iron bars from front to back, each lit on its left and shadowed on its right, over the ash
    pit's dark gaps."""
    return H.draw(['LMNa' * 4] * 16, {**IRON, 'a': '#3B3230'})


def coals_texture():
    """A bed of glowing coals on the grate, and the fire's glow up the firebox's back, drawn for a lit fire."""
    rows = H.rows_of('''
        abcbaabccbabcbaa
        bcdcbbcddcbcdcbb
        cdedccdeedcdedcc
        bcdcbbcddcbcdcbb
        abcbaabccbabcbaa
        bbcbbabcbbabccba
        ccdcbbcddcbbcddc
        cdeedccdedccdeed
        ccdcbbcddcbbcddc
        bbcbbabcbbabccba
        abcbaabccbabcbaa
        bcdcbbcddcbcdcbb
        cdedccdeedcdedcc
        bcdcbbcddcbcdcbb
        abcbaabccbabcbaa
        bbcbbabcbbabccba
    ''')
    return H.draw(rows, {'a': '#8C2C12', 'b': '#C8501C', 'c': '#E8802A', 'd': '#F6B23E', 'e': '#FCE08A'})


def register_textures():
    H.texture('block/beehive_oven/footing', footing_texture, wrap=False)
    H.texture('block/beehive_oven/wall', wall_texture, wrap=False)
    H.texture('block/beehive_oven/cone', cone_texture, wrap=False)
    H.texture('block/beehive_oven/front', front_texture, wrap=False)
    for heat in HEATS:
        for zone in LINING_ZONES:
            H.texture(f'block/beehive_oven/{zone}_{heat}', lambda zone=zone, heat=heat: lining_texture(zone, heat))
    H.texture('block/beehive_oven/grate', grate_texture)
    H.texture('block/beehive_oven/coals', coals_texture)


def textures():
    names = [n for n in H.TEXTURES if n.startswith('block/beehive_oven/')]
    if not names:
        register_textures()
        names = [n for n in H.TEXTURES if n.startswith('block/beehive_oven/')]
    H.save(G, names)


# ------------------------------------------------------------------------------------------------ smooth shapes

def footing_shape(flats):
    """Its underside, the footing course's side and the ledge it leaves round the foot of the walls."""
    return O.Revolved([(0, 0), (0, FOOTING), (FOOTING_TOP, FOOTING), (FOOTING_TOP, WALL)], 8, flats=flats)


def wall_shape(flats):
    """The walls, straight up from the footing to the cone, with a pair at each block's height to cut them by."""
    return O.Revolved([(FOOTING_TOP, WALL), (16, WALL), (32, WALL), (WALL_TOP, WALL)], 8, flats=flats)


# how far the cone's flats stand from the axis where it crosses into the top block
R48 = WALL + (CONE_TOP_R - WALL) * (48 - WALL_TOP) / (CONE_TOP - WALL_TOP)


def cone_shape():
    """The cone, from the walls up to the collar, two blocks high, a pair where it crosses into the top block."""
    return O.Revolved([(WALL_TOP, WALL), (48, R48), (CONE_TOP, CONE_TOP_R)], 8)


SHAPE_TEXTURES = {'footing': tex('footing'), 'wall': tex('wall'), 'cone': tex('cone'), 'particle': FIRE_BRICKS}


def body_shapes(course, facing):
    """The smooth shapes of one course, cut to it; the walls' front flat left out for the way it faces (None: kept)."""
    at = (MIDDLE[0], 0, MIDDLE[1])
    flats = None if facing is None else [s for s in range(8) if s != FRONT_FLAT[facing]]
    lo, hi = 16 * course, 16 * course + 16
    out = []
    if course == 0:
        out.append((footing_shape(None), at, 'footing', (32, 32), None))
    if course <= 2:
        out.append((wall_shape(flats), at, 'wall', (32, 32), None, (max(lo, FOOTING_TOP), min(hi, WALL_TOP))))
    if course >= 2:
        out.append((cone_shape(), at, 'cone', (32, 32), None, (max(lo, WALL_TOP), min(hi, CONE_TOP))))
    return out


# ------------------------------------------------------------------------------------------------ boxes

UV_FACES = {'north', 'south', 'east', 'west', 'up', 'down'}


def plane(way, a0, a1, b0, b1, at, texture, uv=None, light=False):
    """
    A face with nothing behind it, facing `way`, at `at` along its axis: for north and south a0..a1 across x and b0..b1
    up y; for east and west a0..a1 across z and b0..b1 up y; for up and down a0..a1 across x and b0..b1 across z. Its
    UV, unless given, is where the face lies on a 16-pixel tile, as Minecraft maps a face by where it is.
    """
    if way in ('north', 'south'):
        frm, to = (a0, b0, at), (a1, b1, at)
    elif way in ('east', 'west'):
        frm, to = (at, b0, a0), (at, b1, a1)
    else:
        frm, to = (a0, at, b0), (a1, at, b1)
    if uv is None:
        uv = tile_uv(way, frm, to)
    return R.element(frm, to, {way: R.face(texture, uv)}, light=light)


def tile_uv(way, frm, to):
    """A face's UV where it lies on the 16-pixel tile its lowest corner is in."""
    t = [math.floor(min(frm[k], to[k]) / 16 + 1e-6) * 16 for k in range(3)]
    x0, y0, z0 = (frm[k] - t[k] for k in range(3))
    x1, y1, z1 = (to[k] - t[k] for k in range(3))
    return {'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': (x0, 16 - y1, x1, 16 - y0),
            'west': (z0, 16 - y1, z1, 16 - y0), 'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0),
            'up': (x0, z0, x1, z1), 'down': (x0, 16 - z1, x1, 16 - z0)}[way]


def front_uv(x0, x1, y0, y1):
    """Where a piece of the walls' front flat lies on the front texture (as the FACET texture's columns and rows)."""
    return ((40 - x1) / 2, (36 - y1) / 2, (40 - x0) / 2, (36 - y0) / 2)


def front():
    """The walls' front flat, from the footing's ledge to the cone, round the firebox's mouth and the door's arch."""
    x0, x1 = FRONT_X0, FRONT_X1
    bands = [(FOOTING_TOP, FIREBOX_TOP, [(x0, FIREBOX_LEFT), (FIREBOX_RIGHT, x1)]),
             (FIREBOX_TOP, 16, [(x0, x1)])]
    for y0, y1, l, r in DOOR_ROWS:
        bands.append((y0, y1, [(x0, l), (r, x1)]))
    bands.append((DOOR_TOP, WALL_TOP, [(x0, x1)]))
    out = []
    for y0, y1, spans in bands:
        for a, b in spans:
            out.append(plane('north', a, b, y0, y1, FRONT_Z, '#front', front_uv(a, b, y0, y1)))
    return out


def door_tunnel(heat):
    """The door's tunnel through the wall, from the front flat to the chamber: its jambs, the arch's steps, its sill."""
    lining = '#lining'
    light = heat >= GLOWS_FROM
    out = [plane('up', DOOR_LEFT, DOOR_RIGHT, FRONT_Z, 16, 16, '#hearth', light=light)]
    for n, (y0, y1, l, r) in enumerate(DOOR_ROWS):
        out.append(plane('east', FRONT_Z, 16, y0, y1, l, lining, light=light))
        out.append(plane('west', FRONT_Z, 16, y0, y1, r, lining, light=light))
        nl, nr = (DOOR_ROWS[n + 1][2], DOOR_ROWS[n + 1][3]) if n + 1 < len(DOOR_ROWS) else ((l + r) / 2, (l + r) / 2)
        # where the next row up steps in, the step's underside
        if nl > l:
            out.append(plane('down', l, nl, FRONT_Z, 16, y1, lining, light=light))
        if nr < r:
            out.append(plane('down', nr, r, FRONT_Z, 16, y1, lining, light=light))
    return out


def chamber_lining(heat, upper):
    """The chamber's lining, its lower block (the floor, and the door through its front) or its upper (the ceiling,
    with the flue up out of its middle), each sooted as its zone is."""
    lining = '#vault' if upper else '#lining'
    light = heat >= GLOWS_FROM
    y0, y1 = (32, 48) if upper else (16, 32)
    out = [plane('east', 16, 32, y0, y1, 16, lining, light=light),
           plane('west', 16, 32, y0, y1, 32, lining, light=light),
           plane('north', 16, 32, y0, y1, 32, lining, light=light)]
    if upper:
        out.append(plane('south', 16, 32, y0, y1, 16, lining, light=light))
        a, b = 24 - COLLAR_IN, 24 + COLLAR_IN
        for x0, x1, z0, z1 in ((16, 32, 16, a), (16, 32, b, 32), (16, a, a, b), (b, 32, a, b)):
            out.append(plane('down', x0, x1, z0, z1, 48, '#flue', light=light))
    else:
        out.append(plane('up', 16, 32, 16, 32, 16, '#hearth', light=light))
        # the front wall, round the door
        out.append(plane('south', 16, DOOR_LEFT, y0, y1, 16, lining, light=light))
        out.append(plane('south', DOOR_RIGHT, 32, y0, y1, 16, lining, light=light))
        for ya, yb, l, r in DOOR_ROWS[1:]:
            out.append(plane('south', DOOR_LEFT, l, ya, yb, 16, lining, light=light))
            out.append(plane('south', r, DOOR_RIGHT, ya, yb, 16, lining, light=light))
        out.append(plane('south', DOOR_LEFT, DOOR_RIGHT, DOOR_TOP, y1, 16, lining, light=light))
    return out


def crown(heat):
    """The chimney collar round its mouth, of plain Fire Bricks, and the flue down through it into the chamber."""
    lining = '#flue'
    light = heat >= GLOWS_FROM
    o0, o1, i0, i1 = 24 - COLLAR_OUT, 24 + COLLAR_OUT, 24 - COLLAR_IN, 24 + COLLAR_IN
    out = []
    out += A.tiled((o0, CONE_TOP, o0), (o1, TOP, i0), '#bricks', 'nweu')
    out += A.tiled((o0, CONE_TOP, i1), (o1, TOP, o1), '#bricks', 'sweu')
    out += A.tiled((o0, CONE_TOP, i0), (i0, TOP, i1), '#bricks', 'wu')
    out += A.tiled((i1, CONE_TOP, i0), (o1, TOP, i1), '#bricks', 'eu')
    out += [plane('east', i0, i1, 48, TOP, i0, lining, light=light),
            plane('west', i0, i1, 48, TOP, i1, lining, light=light),
            plane('south', i0, i1, 48, TOP, i0, lining, light=light),
            plane('north', i0, i1, 48, TOP, i1, lining, light=light)]
    return out


def firebox(heat):
    """The firebox's hollow in the front of the footing: its lining, sooted by its own fire, the grate it burns on and
    the back of it."""
    lining = '#vault'
    light = heat >= GLOWS_FROM
    l, r, b, t, d = FIREBOX_LEFT, FIREBOX_RIGHT, FIREBOX_BOTTOM, FIREBOX_TOP, FIREBOX_DEPTH
    return [plane('east', FRONT_Z, d, b, t, l, lining, light=light),
            plane('west', FRONT_Z, d, b, t, r, lining, light=light),
            plane('down', l, r, FRONT_Z, d, t, '#flue', light=light),
            plane('north', l, r, b, t, d, lining, light=light),
            plane('up', l, r, FRONT_Z, d, b, '#grate')]


def fire():
    """A lit fire: glowing coals on the grate and its glow up the firebox's back, full bright."""
    l, r, b, t, d = FIREBOX_LEFT, FIREBOX_RIGHT, FIREBOX_BOTTOM, FIREBOX_TOP, FIREBOX_DEPTH
    return [plane('up', l, r, FRONT_Z + 1, d, b + 0.5, '#coals', light=True),
            plane('north', l, r, b, t, d - 0.1, '#coals', light=True)]


BASE = {'parent': 'minecraft:block/block', 'render_type': 'minecraft:cutout', 'ambientocclusion': False}
BOX_TEXTURES = {'particle': FIRE_BRICKS, 'bricks': FIRE_BRICKS, 'front': tex('front'),
                'grate': tex('grate'), 'coals': tex('coals')}


def textures_for(heat):
    return {**BOX_TEXTURES, 'lining': tex(f'lining_{heat}'), 'vault': tex(f'vault_lining_{heat}'),
            'flue': tex(f'flue_lining_{heat}'), 'hearth': tex(f'hearth_{heat}')}


def model(name, elements, textures, part):
    """A block model of boxes drawn by `part`, their corners moved into its frame."""
    G.write_json(G.asset('models', 'block', 'beehive_oven', name + '.json'),
                 {**BASE, 'textures': textures, 'elements': BF.framed(elements, corner(part))})


def smooth_model(name, shapes, frame):
    G.write_json(G.asset('models', 'block', 'beehive_oven', name + '.json'),
                 O.obj_model(BF.write_obj(f'block/beehive_oven/{name}', shapes, frame), SHAPE_TEXTURES))


def models():
    for facing in FACING_Y:
        for course in range(3):
            smooth_model(f'body_{course}_{facing}', body_shapes(course, facing), (0, 16 * course, 0))
    smooth_model('body_3', body_shapes(3, None), (0, 48, 0))
    model('front', front(), BOX_TEXTURES, DOOR)
    for heat in HEATS:
        model(f'door_{heat}', door_tunnel(heat), textures_for(heat), DOOR)
        model(f'chamber_{heat}', chamber_lining(heat, False), textures_for(heat), CHAMBER)
        model(f'vault_{heat}', chamber_lining(heat, True), textures_for(heat), VAULT)
        model(f'crown_{heat}', crown(heat), textures_for(heat), CROWN)
        model(f'firebox_{heat}', firebox(heat), textures_for(heat), FIREBOX)
    model('fire', fire(), BOX_TEXTURES, FIREBOX)
    # a part that draws nothing still crumbles as fire brick does
    G.write_json(G.asset('models', 'block', 'beehive_oven', 'part.json'), {'textures': {'particle': FIRE_BRICKS}})
    # the oven as an item, for JEI, Ponder and the quests: the whole oven shrunk to a block, its door to the front
    boxes = front() + door_tunnel(0) + chamber_lining(0, False) + chamber_lining(0, True) + crown(0) + firebox(0)
    shapes = body_shapes(0, 'north') + body_shapes(1, 'north') + body_shapes(2, 'north') + body_shapes(3, None)
    BF.item_model('beehive_oven', boxes, textures_for(0), 0.25, MIDDLE, 8, 0.2, turn=200, shapes=shapes,
                  shape_textures=SHAPE_TEXTURES)


def blockstate():
    cases = []

    def turned(name, facing, when):
        a = {'model': f'esoterra_core:block/beehive_oven/{name}'}
        if FACING_Y[facing]:
            a['y'] = FACING_Y[facing]
        cases.append({'when': {**when, 'facing': facing}, 'apply': a})

    for facing in FACING_Y:
        # each course's smooth body by the block at its north-west corner in the world, unturned
        for course in range(4):
            name = 'body_3' if course == 3 else f'body_{course}_{facing}'
            cases.append({'when': {'part': str(NORTH_WEST[facing] + 9 * course), 'facing': facing},
                          'apply': {'model': f'esoterra_core:block/beehive_oven/{name}'}})
        turned('front', facing, {'part': str(DOOR)})
        for heat in HEATS:
            turned(f'door_{heat}', facing, {'part': str(DOOR), 'heat': str(heat)})
            turned(f'chamber_{heat}', facing, {'part': str(CHAMBER), 'heat': str(heat)})
            turned(f'vault_{heat}', facing, {'part': str(VAULT), 'heat': str(heat)})
            turned(f'crown_{heat}', facing, {'part': str(CROWN), 'heat': str(heat)})
            turned(f'firebox_{heat}', facing, {'part': str(FIREBOX), 'heat': str(heat)})
        turned('fire', facing, {'part': str(FIREBOX), 'lit': 'true'})
    # every part crumbles as brick does, whatever else it draws
    cases.insert(0, {'apply': {'model': 'esoterra_core:block/beehive_oven/part'}})
    G.write_json(G.asset('blockstates', 'beehive_oven.json'), {'multipart': cases})


# ------------------------------------------------------------------------------------------------ data and text

def tags():
    import gen_decor as D
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:beehive_oven'])


def lang():
    import gen_decor as D
    text = {
        'block.esoterra_core.beehive_oven': 'Beehive Oven',
        'esoterra_core.goggles.beehive_oven.bricks': 'Brickwork: %s °C',
        'esoterra_core.goggles.beehive_oven.heating': 'Brickwork: %s °C, %s in about %ss',
        'esoterra_core.goggles.beehive_oven.cooling': 'Brickwork: %s °C and cooling, %s for about %ss more',
        'esoterra_core.goggles.beehive_oven.below': 'Heat from below: %s',
        'esoterra_core.goggles.beehive_oven.fanned': 'Fanned by bellows: heating twice as fast',
        'esoterra_core.goggles.beehive_oven.fanned_hotter': 'Fanned by bellows: a level hotter, heating twice as fast',
        'esoterra_core.goggles.beehive_oven.unlit': 'Not lit: rub a stick on the firebox, or use flint and steel',
        'esoterra_core.goggles.beehive_oven.gas': 'Its charge\'s gas burns inside, keeping it %s',
        'esoterra_core.goggles.beehive_oven.done': '%s done, waiting to come out',
        'esoterra_core.goggles.bellows.oven_wall': 'Air only reaches the oven\'s fire through its footing',
        'esoterra_core.goggles.boiler.hint_oven': (
            'Searing brickwork would boil it: burn Coal Coke, or charcoal under a Bellows, and give it time'),
        'esoterra_core.goggles.basin.hint_oven': (
            'Searing brickwork would heat it: burn Coal Coke, or charcoal under a Bellows, and give it time'),
        # what its icon (a blueprint's, gen_assembly) says, as Create's tooltips go
        'block.esoterra_core.beehive_oven.tooltip.summary': (
            'Thirty-two _Fire Bricks_, three across and four tall round a hollow middle, a gap left in the front of '
            'the second course for its door. Its brickwork soaks up its fire\'s heat _slowly_ and holds it long after: '
            'the furnace for _Searing_ work, _sixteen pieces_ at a time.'),
        'block.esoterra_core.beehive_oven.tooltip.condition1': 'Heat',
        'block.esoterra_core.beehive_oven.tooltip.behaviour1': (
            'Fuel goes in its _firebox_, low in its front. Wood brings its brickwork to _Warm_, coal and charcoal to '
            '_Hot_, _Coal Coke_ to _Searing_, about a level every _half a minute_, and it cools as slowly. A _Bellows_ '
            'at its footing fans the fire a level hotter; _hot blast_ piped into its footing does too, up to '
            '_Blazing_, on no more fuel. A _Blaze Burner_ under its middle heats it through.'),
        'block.esoterra_core.beehive_oven.tooltip.condition2': 'Firing',
        'block.esoterra_core.beehive_oven.tooltip.behaviour2': (
            'In at its _door_, its _walls_ or down its _chimney_, by hand, funnel or chute: pieces spread over its '
            'floor and fire _side by side_. What is done comes out of its _footing_, or to an empty hand.'),
        'block.esoterra_core.beehive_oven.tooltip.condition3': 'Coking',
        'block.esoterra_core.beehive_oven.tooltip.behaviour3': (
            '_Coal_ charged into it once it is _Hot_ cokes on its own gas, which keeps it Hot with the fire out. The '
            'tar burns off inside.'),
        'block.esoterra_core.beehive_oven.tooltip.condition4': 'On its top',
        'block.esoterra_core.beehive_oven.tooltip.behaviour4': (
            'Heats a _crucible_ as hot as its chamber, and a _basin_ or _boiler_ on its chimney mouth as a Blaze '
            'Burner would: _Searing_ boils a boiler and heats a basin for _heated_ recipes.'),
        'esoterra_core.jei.oven_heat': '%s in a Beehive Oven',
        'esoterra_core.jei.fuel.lit_oven': (
            'Brings a lit oven\'s brickwork up to this heat, about a level every half minute'),
        **fire_bricks_lang(),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))


# ------------------------------------------------------------------------------------------------ fire bricks

def fire_bricks():
    """
    What the oven is built of (0.113.0, Taran's card: "Fire bricks, a new block"): Fire Clay, a bed of it under every coal
    seam (com.mcremix.ores.Body), which breaks into four balls as vanilla's clay does (itself to Silk Touch); a ball fired
    Hot is a Fire Brick, four of them a block of Fire Bricks, cut or crafted into stairs, slabs and walls as vanilla's
    bricks are. Its textures are drawn in art_workshop.py and written with the rest of the hand-drawn ones.
    """
    import gen_decor as D
    model = lambda name, obj: G.write_json(G.asset('models', 'block', name + '.json'), obj)
    tex = 'esoterra_core:block/fire_bricks'
    faces = {'bottom': tex, 'top': tex, 'side': tex}
    model('fire_clay', {'parent': 'minecraft:block/cube_all', 'textures': {'all': 'esoterra_core:block/fire_clay'}})
    model('fire_bricks', {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex}})
    for name, parent in (('fire_brick_stairs', 'stairs'), ('fire_brick_stairs_inner', 'inner_stairs'),
                         ('fire_brick_stairs_outer', 'outer_stairs'), ('fire_brick_slab', 'slab'),
                         ('fire_brick_slab_top', 'slab_top')):
        model(name, {'parent': f'minecraft:block/{parent}', 'textures': faces})
    for suffix, parent in (('_post', 'template_wall_post'), ('_side', 'template_wall_side'),
                           ('_side_tall', 'template_wall_side_tall'), ('_inventory', 'wall_inventory')):
        model('fire_brick_wall' + suffix, {'parent': f'minecraft:block/{parent}', 'textures': {'wall': tex}})
    for name in ('fire_clay_ball', 'fire_brick'):
        G.write_json(G.asset('models', 'item', name + '.json'),
                     {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})
    for name, block in (('fire_clay', 'fire_clay'), ('fire_bricks', 'fire_bricks'),
                        ('fire_brick_stairs', 'fire_brick_stairs'), ('fire_brick_slab', 'fire_brick_slab'),
                        ('fire_brick_wall', 'fire_brick_wall_inventory')):
        G.write_json(G.asset('models', 'item', name + '.json'), {'parent': f'esoterra_core:block/{block}'})

    for name in ('fire_clay', 'fire_bricks'):
        G.write_json(G.asset('blockstates', name + '.json'), {'variants': {'': {'model': f'esoterra_core:block/{name}'}}})
    G.write_json(G.asset('blockstates', 'fire_brick_stairs.json'), G.stairs_states('esoterra_core:block/fire_brick_stairs'))
    G.write_json(G.asset('blockstates', 'fire_brick_slab.json'), {'variants': {
        'type=bottom': {'model': 'esoterra_core:block/fire_brick_slab'},
        'type=top': {'model': 'esoterra_core:block/fire_brick_slab_top'},
        'type=double': {'model': 'esoterra_core:block/fire_bricks'}}})
    G.write_json(G.asset('blockstates', 'fire_brick_wall.json'), G.wall_states('esoterra_core:block/fire_brick_wall'))

    loot = lambda name, obj: G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', name + '.json'), obj)
    for name in ('fire_bricks', 'fire_brick_stairs', 'fire_brick_wall'):
        loot(name, G.loot_self(name))
    # a double slab drops both halves
    loot('fire_brick_slab', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:item', 'name': 'esoterra_core:fire_brick_slab',
        'functions': [{'function': 'minecraft:set_count', 'count': 2, 'add': False,
                       'conditions': [{'condition': 'minecraft:block_state_property',
                                       'block': 'esoterra_core:fire_brick_slab', 'properties': {'type': 'double'}}]},
                      {'function': 'minecraft:explosion_decay'}]}]}]})
    # four balls, as vanilla's clay; itself to Silk Touch
    silk = {'condition': 'minecraft:match_tool',
            'predicate': {'enchantments': [{'enchantment': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}
    loot('fire_clay', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'esoterra_core:fire_clay', 'conditions': [silk]},
            {'type': 'minecraft:item', 'name': 'esoterra_core:fire_clay_ball',
             'conditions': [{'condition': 'minecraft:survives_explosion'}],
             'functions': [{'function': 'minecraft:set_count', 'count': 4, 'add': False}]}]}]}]})

    for kind in ('blocks', 'items'):
        for name, family in (('stairs', 'stairs'), ('slab', 'slabs'), ('wall', 'walls')):
            D.add_tag('minecraft', kind, family, [f'esoterra_core:fire_brick_{name}'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:fire_bricks', 'esoterra_core:fire_brick_stairs',
                                                          'esoterra_core:fire_brick_slab', 'esoterra_core:fire_brick_wall'])
    D.add_tag('minecraft', 'blocks', 'mineable/shovel', ['esoterra_core:fire_clay'])

    G.firing('fire_brick', G.item('esoterra_core:fire_clay_ball'), 'esoterra_core:fire_brick', 'hot', 240)
    shaped = lambda name, pattern, key, count=1: G.recipe(name, {
        'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern, 'key': key,
        'result': G.item(f'esoterra_core:{name}', count)})
    bricks = G.item('esoterra_core:fire_bricks')
    shaped('fire_clay', ['##', '##'], {'#': G.item('esoterra_core:fire_clay_ball')})
    shaped('fire_bricks', ['##', '##'], {'#': G.item('esoterra_core:fire_brick')})
    shaped('fire_brick_stairs', ['#  ', '## ', '###'], {'#': bricks}, 4)
    shaped('fire_brick_slab', ['###'], {'#': bricks}, 6)
    shaped('fire_brick_wall', ['###', '###'], {'#': bricks}, 6)
    for name, count in (('fire_brick_stairs', 1), ('fire_brick_slab', 2), ('fire_brick_wall', 1)):
        G.recipe(f'stonecutting/{name}', {'type': 'minecraft:stonecutting', 'ingredient': bricks,
                                           'result': f'esoterra_core:{name}', 'count': count})


def fire_bricks_lang():
    return {
        'block.esoterra_core.fire_clay': 'Fire Clay',
        'block.esoterra_core.fire_clay.tooltip.summary': (
            'Lies a block thick under every _coal seam_ above y -64: the soil the coal swamps grew in, the traces of their roots '
            'still in it. Breaks into _Fire Clay Balls_.'),
        'item.esoterra_core.fire_clay_ball': 'Fire Clay Ball',
        'item.esoterra_core.fire_clay_ball.tooltip.summary': (
            'Clay that takes a fire\'s heat without slumping. Fire it _Hot_ into a _Fire Brick_.'),
        'item.esoterra_core.fire_brick': 'Fire Brick',
        'block.esoterra_core.fire_bricks': 'Fire Bricks',
        'block.esoterra_core.fire_bricks.tooltip.summary': (
            'Fire clay fired into brick, for lining what burns hottest. _Thirty-two_ of them build a _Beehive Oven_.'),
        'block.esoterra_core.fire_brick_stairs': 'Fire Brick Stairs',
        'block.esoterra_core.fire_brick_slab': 'Fire Brick Slab',
        'block.esoterra_core.fire_brick_wall': 'Fire Brick Wall',
    }


# ------------------------------------------------------------------------------------------------ Ponder

def oven_blocks(b, origin, facing='west', heat=0, lit=False):
    """A whole formed oven into a Ponder schematic, its lowest north-west corner at origin, its door to `facing`; its
    heart's block entity comes with its block, and each scene sets what it holds."""
    ox, oy, oz = origin
    for part in range(PARTS):
        x, y, z = BF.turned((part % 3, part // 9, part // 3 % 3), facing, 3)
        b[(ox + x, oy + y, oz + z)] = ('esoterra_core:beehive_oven', {
            'part': str(part), 'facing': facing, 'heat': str(heat),
            'lit': 'true' if lit and part == FIREBOX else 'false'})


def ponder():
    """
    The oven's three scenes' schematics (com.mcremix.ponder.OvenScenes), the oven faced west in each, its door and
    firebox to the front left of a Ponder scene, as the Furnace's are.

    beehive_oven/intro, 7 by 7, out of doors: an oven from (2, 1, 2), its firebox at (2, 1, 3) and door at (2, 2, 3); a
    Bellows at (3, 1, 1) blowing south into its footing, turned by a creative motor at (3, 1, 0); logs stacked along the
    east edge, and a barrel with a lantern on it in the south-east corner.

    beehive_oven/coking, 7 by 7, out of doors: the same oven; a heap of coal blocks along the east edge where the logs
    were, and the barrel and lantern.

    beehive_oven/basin, 5 by 5, on the hearth: an oven from (1, 1, 1), its chimney mouth at (2, 4, 2) with a basin on it
    at (2, 5, 2) and a mixer over that at (2, 7, 2); a cogwheel beside the mixer at (3, 7, 2) turns it, driven up out of
    a gearbox at (3, 6, 2) by a creative motor at (4, 6, 2) on a mud brick pillar standing beside the oven from
    (4, 1, 2), clear of its body; logs along the south edge.

    beehive_oven/hot_blast (0.142.0), 9 by 9, on the steel plant's floor: an oven faced north (its door to the front
    left, so its west side, front right, takes the pipe) from (4, 1, 1), its firebox at (5, 1, 1); a hot blast stove
    faced west from (1, 1, 5) to (2, 7, 6), as blast_furnace/stove has it, its fan at (1, 1, 7) blowing north into its
    plinth with a creative motor at (1, 1, 8) behind, and fuel gas pumped north into the plinth at (2, 1, 7) out of a
    steel tank two high at (2, 1, 8); hot blast out of the plinth's east side at (3, 1, 5), north through a steel pump
    at (3, 1, 4), and east into the middle of the oven's west footing from (3, 1, 2); a lamp post at (0, 1, 1), front
    right, as the back corner shows over the low oven.
    """
    b = {}
    G.plate(b, 7, 'field')
    oven_blocks(b, (2, 1, 2))
    b[(3, 1, 1)] = ('esoterra_core:bellows', {'facing': 'south'})
    b[(3, 1, 0)] = ('create:creative_motor', {'facing': 'south'})
    G.woodpile(b, [(6, 2), (6, 3), (6, 4)], 'z')
    G.prop(b, (6, 1, 6), G.barrel())
    G.prop(b, (6, 2, 6), G.lantern())
    G.save_structure('beehive_oven/intro', (7, 6, 7), b)

    b = {}
    G.plate(b, 7, 'field')
    oven_blocks(b, (2, 1, 2))
    for pos in ((6, 1, 2), (6, 1, 3), (6, 1, 4), (6, 2, 3), (5, 1, 3)):
        G.prop(b, pos, ('minecraft:coal_block', {}))
    G.prop(b, (6, 1, 6), G.barrel())
    G.prop(b, (6, 2, 6), G.lantern())
    G.save_structure('beehive_oven/coking', (7, 6, 7), b)

    b = {}
    G.plate(b, 5, 'hearth')
    oven_blocks(b, (1, 1, 1))
    b[(2, 5, 2)] = ('create:basin', {'facing': 'down'})
    b[(2, 7, 2)] = ('create:mechanical_mixer', {})
    b[(3, 7, 2)] = ('create:cogwheel', {'axis': 'y', 'waterlogged': 'false'})
    b[(3, 6, 2)] = ('create:gearbox', {'axis': 'z'})
    b[(4, 6, 2)] = ('create:creative_motor', {'facing': 'west'})
    for y in range(1, 6):
        b[(4, y, 2)] = ('minecraft:mud_bricks', {})
    G.woodpile(b, [(1, 4), (2, 4), (3, 4)], 'x')
    G.save_structure('beehive_oven/basin', (5, 8, 5), b)

    b = {}
    G.plate(b, 9, 'plant')
    oven_blocks(b, (4, 1, 1), facing='north')
    BF.stove_blocks(b, (1, 1, 5), 'west')
    b[(1, 1, 7)] = BF.fan('north')
    b[(1, 1, 8)] = ('create:creative_motor', {'facing': 'north'})
    b[(2, 1, 7)] = BF.pump('north')
    for y in (1, 2):
        b[(2, y, 8)] = ('esoterra_core:steel_fluid_tank',
                        {'top': 'true' if y == 2 else 'false', 'bottom': 'true' if y == 1 else 'false', 'shape': 'plain'},
                        G.tank_nbt((2, y, 8), (2, 1, 8), 1, 2, 'esoterra_core:fuel_gas', 12000,
                                   be='esoterra_core:steel_fluid_tank', window=False))
    b[(3, 1, 5)] = BF.pipe('west', 'north')
    b[(3, 1, 4)] = BF.pump('north')
    b[(3, 1, 3)] = BF.pipe('south', 'north')
    b[(3, 1, 2)] = BF.pipe('south', 'east')
    G.lamp_post(b, 0, 1)
    G.save_structure('beehive_oven/hot_blast', (9, 9, 9), b)


def run(gen):
    global G
    G = gen
    BF.G = BF.G or gen
    R.G = R.G or gen
    A.G = A.G or gen
    textures()
    models()
    blockstate()
    tags()
    fire_bricks()
    lang()
    ponder()
