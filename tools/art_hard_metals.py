"""The pictures of the hard metals (0.127.0, hand_drawn.py), the sixth stage of the goal of collecting every element:
the chromium and manganese buttons thermite leaves, nickel's pellets and block, nichrome wire and the coil wound of it,
the molybdenum and tungsten bars before and after sintering, the tungsten filament, the nickel cylinder fluorine is kept
in, the manganese nodules off the deep sea floor, and the two heaters and the Sintering Clamp. gen_hard_metals.py writes
their models, recipes and text; the ores' minerals, salts, oxides and powders are gen_chem_items.py's.

The buttons are vanadium's drawing (art_refinery's BUTTON) in two palettes: chromium a bright, bluish white, as chrome
plate is; manganese a duller grey with a warm cast, as it tarnishes. Nickel comes out of its carbonyl as pellets, round
as peas and layered like onions, and its block is cast in squares, as nickel is still sold, a faintly warm silver.

The bars are one drawing in four palettes: pressed powder, matte and grainy, and the same bar sintered, smooth and
bright along its lit face; molybdenum the paler and bluer, tungsten the darker steel grey. The filament is fine tungsten
wire wound in a tight coil, with straight leads at its ends. The cylinder is a small upright bottle of nickel with its
valve on top; fluorine's has a band of fluorine's pale yellow round it.

The heaters are Power Grid's basin heater's sheets in its layout (its models are used as they are, these sheets swapped
in): a steel body with vents, two white ceramic posts, and the element on a ring former. Nichrome's wire is wound on a
buff fire clay former and glows orange; tungsten's fine filament is wound on white alumina, glows yellow at Searing
and white at Blazing, and burnt out shows its broken coil, sooted. The Sintering Clamp is a steel bed with two copper
jaws, a terminal on each, and the bar between them: grey pressed, bright sintered, white-hot while the current runs.
"""
import math

import hand_drawn as H
from hand_drawn import rows_of, texture
from art_platinum import COIL
from art_refinery import BUTTON

OPTIONS = {}

# ================================================================================================ the buttons

BUTTON_COLOURS = {
    # a bright, bluish white, as chrome plate
    'chromium': {'H': '#F0F4FA', 'h': '#DCE3EC', 'l': '#C9D1DD', 's': '#B5BECB', 'm': '#A9B2C0', 'd': '#8F98A7',
                 'p': '#636A77', 'o': '#515762'},
    # a duller grey with a warm cast, as it tarnishes
    'manganese': {'H': '#E2DDD8', 'h': '#CCC6C0', 'l': '#B8B1AB', 's': '#A49D97', 'm': '#98918B', 'd': '#817A74',
                  'p': '#605A55', 'o': '#4F4A46'},
}
for _metal, _palette in BUTTON_COLOURS.items():
    texture(f'item/{_metal}_button', lambda p=_palette: H.draw(BUTTON, p), wrap=False)


# ================================================================================================ round things

_LIGHT = (-0.52, -0.62, 0.59)
_LIGHT = tuple(c / math.sqrt(sum(v * v for v in _LIGHT)) for c in _LIGHT)


def balls(spheres, size=16, letters='Hhlmd', rim=('p', 'o'), bumps=0.0):
    """
    Letters for round things lying in a heap, back to front, each (cx, cy, r) lit from the upper left: of letters, the
    glint, lit, plain, turned away and in shade; its rim the first of rim on the lit side and the second on the other.
    bumps roughens the shading into knobs, as a nodule's skin is (the same for the same balls).
    """
    grid = [['.'] * size for _ in range(size)]
    for n, (cx, cy, r) in enumerate(spheres):
        for y in range(size):
            for x in range(size):
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                d2 = dx * dx + dy * dy
                if d2 > r * r:
                    continue
                if d2 > (r - 1) ** 2:
                    grid[y][x] = rim[0] if dx + dy < -0.5 else rim[1]
                    continue
                nz = math.sqrt(max(0.0, r * r - d2)) / r
                k = (dx / r) * _LIGHT[0] + (dy / r) * _LIGHT[1] + nz * _LIGHT[2]
                if bumps:
                    k += bumps * math.sin(2.3 * x + 1.7 * y + n) * math.cos(1.9 * y - 1.3 * x)
                grid[y][x] = (letters[0] if k > 0.93 else letters[1] if k > 0.76 else letters[2] if k > 0.5
                              else letters[3] if k > 0.24 else letters[4])
    return [''.join(row) for row in grid]


# Nickel pellets, three in a heap, as the Mond process lays them down: smooth and bright, a faintly warm silver
NICKEL_PELLETS = balls([(4.5, 5.5, 3.5), (10.5, 4.5, 3.5), (7.5, 10.5, 3.5)])
NICKEL_PELLET_COLOURS = {'H': '#F6F4EE', 'h': '#E0DCD2', 'l': '#C9C4B8', 'm': '#B1AB9F', 'd': '#999286',
                         'p': '#7A7468', 'o': '#625D54'}
texture('item/nickel_pellet', lambda: H.draw(NICKEL_PELLETS, NICKEL_PELLET_COLOURS), wrap=False)

# A manganese nodule, knobbly and black-brown, as the sea floor grows them a few millimetres in a million years: a big
# one with two smaller grown onto it
NODULE_ITEM = balls([(10.5, 5.5, 3.5), (4.5, 10.5, 3.5), (8.0, 9.0, 5.0)], bumps=0.16)
NODULE_COLOURS = {'H': '#8A7D70', 'h': '#74685D', 'l': '#62584F', 'm': '#544B43', 'd': '#483F39',
                  'p': '#5A5047', 'o': '#3C3530'}
texture('item/manganese_nodule', lambda: H.draw(NODULE_ITEM, NODULE_COLOURS), wrap=False)


def nodule_skin():
    """The nodules' skin for their model's lumps: knobs a couple of pixels across, lit on their upper left and shaded
    on their lower right, close-packed in staggered rows, so that it tiles whichever part of it a lump's face takes."""
    rows = [['b'] * 16 for _ in range(16)]
    for j in range(4):
        for i in range(4):
            x0, y0 = (i * 4 + (j % 2) * 2) % 16, j * 4
            for (dx, dy), ch in (((0, 0), 'h'), ((1, 0), 'l'), ((0, 1), 'l'), ((1, 1), 'b'), ((2, 1), 'd'),
                                 ((1, 2), 'd'), ((2, 2), 'k')):
                rows[(y0 + dy) % 16][(x0 + dx) % 16] = ch
    return [''.join(r) for r in rows]


NODULE_SKIN = nodule_skin()
texture('block/manganese_nodule', lambda: H.draw(NODULE_SKIN, {'h': '#7C7064', 'l': '#685D53', 'b': '#574E46',
                                                                'd': '#4A423B', 'k': '#423A34'}))

# ================================================================================================ the nickel block


def nickel_squares():
    """Four squares a block, each lit along its top and left (h) and shaded along its bottom and right (d), its face
    lighter toward the light (a), plain (b) and away from it (c), with a thin sheen (s) across it."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            u, v = x % 8, y % 8
            if u == 7 or v == 7:
                row += 'd'
            elif u == 0 or v == 0:
                row += 'h'
            else:
                t = u + v
                row += 's' if t == 6 else 'a' if t < 6 else 'b' if t < 10 else 'c'
        rows.append(row)
    return rows


NICKEL_BLOCK = nickel_squares()
NICKEL_BLOCK_COLOURS = {'h': '#E8E4DA', 'a': '#D8D3C8', 's': '#E2DED4', 'b': '#CAC5B9', 'c': '#BDB7AB',
                        'd': '#A09A8E'}
texture('block/nickel_block', lambda: H.draw(NICKEL_BLOCK, NICKEL_BLOCK_COLOURS))

# ================================================================================================ nichrome

# nichrome wire: platinum's coil of wire (art_platinum's COIL) in nichrome's duller, faintly warm grey
NICHROME_WIRE_COLOURS = {'H': '#E8E6E1', 'h': '#CFCCC5', 'k': '#AAA69F', 'm': '#95918A', 'p': '#6E6A65',
                         'o': '#5E5A56', 'e': '#C4C0B9', 'f': '#8A867F'}
texture('item/nichrome_wire', lambda: H.draw(COIL, NICHROME_WIRE_COLOURS), wrap=False)

# A nichrome coil: the wire wound in close turns round a fire brick, as an old heater's element is, a lead out at
# either end. The brick's top (T) lit, its front (F) and foot (d) darker, its end (S) in shade; the turns lit over its
# top (W) and plainer down its front (w)
NICHROME_COIL = rows_of('''
    ................
    ................
    ................
    .e..............
    ..e.............
    ..ppppppppppppp.
    ..pWTWTWTWTWTSo.
    ..pWTWTWTWTWTSo.
    ..pwFwFwFwFwFSo.
    ..pwFwFwFwFwFSo.
    ..pwFwFwFwFwFSo.
    ..pwdwdwdwdwdSo.
    ..oooooooooooooe
    ...............e
    ................
    ................
''')
NICHROME_COIL_COLOURS = {'T': '#DCC39E', 'F': '#C6A982', 'd': '#AA8B68', 'S': '#A3835F', 'p': '#6E5E48',
                         'o': '#55493A', 'W': '#E6E4DF', 'w': '#B4B0A9', 'e': '#BDB9B2'}
texture('item/nichrome_coil', lambda: H.draw(NICHROME_COIL, NICHROME_COIL_COLOURS), wrap=False)

# ================================================================================================ the bars

# A bar lying corner to corner: its lit face (h), its side (m), its outline lighter on the upper left (p); pressed, a
# few grains (g) show in its face; sintered, a bright line (H) runs along it where it catches the light
BAR = rows_of('''
    ................
    ............pp..
    ...........phho.
    ..........phhmo.
    .........phhmo..
    ........phhmo...
    .......phhmo....
    ......phhmo.....
    .....phhmo......
    ....phhmo.......
    ...phhmo........
    ..phhmo.........
    .phhmo..........
    .phmo...........
    ..oo............
    ................
''')
PRESSED_BAR = H.swap(BAR, {})
for _y, _x in ((3, 11), (6, 8), (9, 5), (12, 2), (4, 11), (10, 5)):
    PRESSED_BAR[_y] = PRESSED_BAR[_y][:_x] + 'g' + PRESSED_BAR[_y][_x + 1:]
SINTERED_BAR = [row.replace('phh', 'pHh', 1) if 2 < y < 13 else row for y, row in enumerate(BAR)]
BAR_COLOURS = {
    'pressed_molybdenum_bar': {'p': '#70747A', 'h': '#A8ACB2', 'g': '#BABEC4', 'm': '#8E9298', 'o': '#5A5E64'},
    'molybdenum_bar': {'p': '#686C74', 'H': '#E6E8EC', 'h': '#C4C8CE', 'm': '#9A9EA6', 'o': '#555960'},
    'pressed_tungsten_bar': {'p': '#5C6066', 'h': '#8E9298', 'g': '#A0A4AA', 'm': '#767A80', 'o': '#4A4E54'},
    'tungsten_bar': {'p': '#5A5E64', 'H': '#D6D8DC', 'h': '#AEB2B8', 'm': '#868A92', 'o': '#4A4E54'},
}
for _name, _palette in BAR_COLOURS.items():
    _rows = PRESSED_BAR if _name.startswith('pressed') else SINTERED_BAR
    texture(f'item/{_name}', lambda r=_rows, p=_palette: H.draw(r, p), wrap=False)


def filament():
    """A coiled tungsten filament lying corner to corner: its turns, the near side of each lit (W) and the far side
    plainer (w), in a band three pixels wide; straight leads (e) out of both ends; its outline (o)."""
    rows = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            across = x + y - 15           # -1, 0 or 1 inside the band
            along = x - y                 # -9 at its lower left end, 9 at its upper right
            if abs(across) <= 1 and -7 <= along <= 7:
                # a turn every pixel and a half along the coil, so each crosses the band as a short stroke
                rows[y][x] = 'W' if ((along + 20) // 3) % 2 == 0 else 'w'
    for y in range(16):
        for x in range(16):
            if rows[y][x] != '.':
                continue
            near = [rows[y + dy][x + dx] for dx, dy in H.N8 if 0 <= x + dx < 16 and 0 <= y + dy < 16]
            if 'W' in near or 'w' in near:
                rows[y][x] = 'o'
    # the leads, straight on along the coil's line
    for x, y in ((3, 12), (2, 13), (1, 14), (12, 3), (13, 2), (14, 1)):
        rows[y][x] = 'e'
    return [''.join(r) for r in rows]


FILAMENT = filament()
texture('item/tungsten_filament', lambda: H.draw(FILAMENT, {'W': '#D8DADE', 'w': '#9A9EA4', 'o': '#5C6066',
                                                             'e': '#B8BCC2'}), wrap=False)

# ================================================================================================ the cylinders

# A small nickel gas bottle standing up, as fluorine is still sold in: its handwheel (k), the valve (v) and its neck
# (n), the shoulder, and the body lit along its left (H h), plain (l) and in shade on its right (m), on a foot (o)
CYLINDER = rows_of('''
    ................
    .....pkkkko.....
    .......vv.......
    ......pnno......
    .....phhlmo.....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    ....pHhllmmo....
    .....ommmmo.....
    ......oooo......
''')
CYLINDER_COLOURS = {'k': '#8E887E', 'v': '#A49E94', 'n': '#B8B2A6', 'H': '#EEEAE2', 'h': '#D8D3C8', 'l': '#C2BCB0',
                    'm': '#A69F93', 'p': '#7A7468', 'o': '#625D54'}
texture('item/nickel_cylinder', lambda: H.draw(CYLINDER, CYLINDER_COLOURS), wrap=False)
# fluorine's: a band of its pale yellow painted round it
FLUORINE_CYLINDER = [H.swap([row], {'H': 'Y', 'h': 'Y', 'l': 'y', 'm': 'z'})[0] if 7 <= y <= 9 else row
                     for y, row in enumerate(CYLINDER)]
texture('item/fluorine_cylinder', lambda: H.draw(FLUORINE_CYLINDER, dict(
    CYLINDER_COLOURS, Y='#F2EDB0', y='#DCD592', z='#BEB774')), wrap=False)

# ================================================================================================ the heaters

# Power Grid's basin heater's sheets are 32 by 32: the body's side at 0-16 x 0-9 and its top at 16-32 x 0-16; the
# element's ring, its side at 0-14 x 9-12 and its top and underside at 0-14 x 12-26; the posts' sides at 16-19 x 16-20
# and their tops at 19-22 x 16-19. The lit sheet holds the ring glowing, its side at 0-14 x 0-3 and its top at
# 0-14 x 3-17, and white hot at 18-32 x 0-3 and 18-32 x 3-17.


def blank(w=32, h=32):
    return [['.'] * w for _ in range(h)]


def put(sheet, x0, y0, rows):
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch != '.':
                sheet[y0 + dy][x0 + dx] = ch


def body_side(port):
    """The body's side, 16 by 9: plate lit along its top (h) and shaded at its foot (d), a row of vents (v) with lit
    lips (l), and, on the tungsten heater, the brass argon port (b B) a pipe meets."""
    rows = []
    for y in range(9):
        row = ''
        for x in range(16):
            if y == 0:
                row += 'h'
            elif y == 8:
                row += 'd'
            elif x in (0, 15):
                row += 'e'
            elif y in (3, 4) and 2 <= x <= 13 and x % 3 != 1:
                row += 'v' if y == 3 else 'l'
            else:
                row += 'a'
        rows.append(row)
    if port:
        rows = H.lay(rows, ['.bb.', 'bBBb', '.bb.'], 6, 5)
    return rows


def body_top():
    """The body's top, 16 by 16, under the element: plate lit along its top and left, a bolt (n) in each corner."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
                row += 'n'
            elif x == 15 or y == 15:
                row += 'd'
            elif x == 0 or y == 0:
                row += 'h'
            else:
                row += 'a'
        rows.append(row)
    return rows


def ring_top(former, wire, far, gap=None):
    """The element's ring from above, 14 by 14, three pixels wide round an open middle: its former (the first of
    former, the second on its far sides) with the wire's turns (wire, far) across it every other pixel. gap, where
    given, is the letter of the burnt-out wire's broken turns, every third one missing."""
    rows = []
    for y in range(14):
        row = ''
        for x in range(14):
            inner = 3 <= x <= 10 and 3 <= y <= 10
            if inner:
                row += '.'
                continue
            far_side = x > 10 or y > 10
            # turns run across the band: up and down on the top and bottom runs, across on the sides
            k = x if (y < 3 or y > 10) and 2 < x < 11 else y if 2 < y < 11 else None
            if k is not None and k % 2 == 0:
                if gap and k % 6 == 0:
                    row += former[1] if far_side else former[0]
                else:
                    row += (far if far_side else wire) if not gap else gap
            else:
                row += former[1] if far_side else former[0]
        rows.append(row)
    return rows


def ring_side(former, wire, far):
    """The ring's side, 14 by 3: the turns down it every other pixel, plainer at its foot."""
    return [''.join(wire if x % 2 == 0 else former[0] for x in range(14)),
            ''.join(wire if x % 2 == 0 else former[0] for x in range(14)),
            ''.join(far if x % 2 == 0 else former[1] for x in range(14))]


# the posts: their sides (3 by 4, lit on the left) and their tops (3 by 3, lit on the upper left)
POSTS = ['iiIiiI', 'iiIiII', 'iIIIII', 'III...']


def heater_sheet(port, former, wire, far, gap=None):
    sheet = blank()
    put(sheet, 0, 0, body_side(port))
    put(sheet, 16, 0, body_top())
    put(sheet, 0, 9, ring_side(former, wire, far))
    put(sheet, 0, 12, ring_top(former, wire, far, gap))
    put(sheet, 16, 16, POSTS)
    return [''.join(r) for r in sheet]


def lit_sheet(cool, hot):
    """The glowing ring: at 0-14 x 0-17 as Power Grid's heater shows it kindled, at 18-32 x 0-17 seething. cool and
    hot are each (former, wire, far) letters."""
    sheet = blank()
    for x0, (former, wire, far) in ((0, cool), (18, hot)):
        put(sheet, x0, 0, ring_side(former, wire, far))
        put(sheet, x0, 3, ring_top(former, wire, far))
    return [''.join(r) for r in sheet]


HEATER_BODY = {'h': '#B4B8BE', 'a': '#A0A4AA', 'd': '#7E8288', 'e': '#92969C', 'v': '#62666C', 'l': '#B8BCC2',
               'n': '#868A90', 'i': '#E8E6E0', 'I': '#C8C6C0'}
# nichrome on fire clay: the wire grey on buff, cold; kindled, the wire orange and the clay red-hot round it
NICHROME_COLD = {'c': '#D4BC98', 'C': '#BEA27E', 'w': '#B2AEA7', 'W': '#948F88'}
texture('block/nichrome_heater', lambda: H.draw(heater_sheet(False, 'cC', 'w', 'W'),
                                                dict(HEATER_BODY, **NICHROME_COLD)), wrap=False)
NICHROME_GLOW = {'r': '#C8582E', 'R': '#A8462A', 'g': '#FFB25A', 'G': '#F0943E', 's': '#E2703A', 'S': '#C85A30',
                 'y': '#FFD488', 'Y': '#FFBC64'}
texture('block/nichrome_heater_on', lambda: H.draw(lit_sheet(('rR', 'g', 'G'), ('sS', 'y', 'Y')), NICHROME_GLOW),
        wrap=False)
# tungsten on alumina: a fine dark filament on white, cold; at Searing yellow, at Blazing white
TUNGSTEN_COLD = {'c': '#E6E4DE', 'C': '#CCCAC4', 'w': '#6E7278', 'W': '#5E6268', 'b': '#C8A45A', 'B': '#A6843E'}
texture('block/tungsten_heater', lambda: H.draw(heater_sheet(True, 'cC', 'w', 'W'),
                                                dict(HEATER_BODY, **TUNGSTEN_COLD)), wrap=False)
TUNGSTEN_GLOW = {'r': '#F2A24A', 'R': '#DA8A3A', 'g': '#FFDC86', 'G': '#FFC866', 's': '#FFE8B4', 'S': '#FFDA9A',
                 'y': '#FFFCF0', 'Y': '#FFF4D6'}
texture('block/tungsten_heater_on', lambda: H.draw(lit_sheet(('rR', 'g', 'G'), ('sS', 'y', 'Y')), TUNGSTEN_GLOW),
        wrap=False)
# burnt out: the filament broken, every third turn gone, and what's left sooted dark on smoke-stained alumina
texture('block/tungsten_heater_burnt', lambda: H.draw(heater_sheet(True, 'cC', 'w', 'W', gap='x'), {
    **HEATER_BODY, **TUNGSTEN_COLD, 'c': '#B8B2A8', 'C': '#A29C92', 'x': '#57524C'}), wrap=False)

# ================================================================================================ the Sintering Clamp

# The steel bed (gen_hard_metals' clamp_elements): its top at 0-16 x 0-12, lit along its back and left (h) and shaded
# along its right and front (m, d), a domed bolt at each front corner (n glint, o, u shade); between the jaws an
# alumina strip (c lit, C, V shaded) the bar lies over, set into the steel, its top and left in the steel's shadow (e)
# and the steel's lip lit under it (l); the jaws stand on columns 1-4 and 11-14, rows 2-9. Its sides at 0-16 x 12-15,
# lit along their top and shaded at their foot
CLAMP_BED = rows_of('''
    hhhhhhhhhhhhhhhm
    haaaaaaaaaaaaaam
    haaaaaaaaaaaaaam
    haaaaeeeeeeaaaam
    haaaaecccccaaaam
    haaaaeCCCCVaaaam
    haaaaeCCCCVaaaam
    haaaaeCCCCVaaaam
    haaaaeVVVVVaaaam
    haaaallllllaaaam
    hnoaaaaaaaaaanom
    mouddddddddddoum
    hhhhhhhhhhhhhhhh
    aaaaaaaaaaaaaaaa
    dddddddddddddddd
    ................
''')
texture('block/sintering_clamp_bed', lambda: H.draw(CLAMP_BED, {
    'h': '#C0C4CA', 'a': '#9EA2A8', 'l': '#B0B4BA', 'm': '#8A8E94', 'd': '#767A80', 'e': '#6A6E74',
    'n': '#DCDFE3', 'o': '#8E9298', 'u': '#6E7278', 'c': '#F2F0EA', 'C': '#DEDBD3', 'V': '#C2BFB7'}), wrap=False)

# A copper jaw, water-cooled: its sides at 0-8 x 0-7 (its ends show columns 0-3), lit along their top (L) and left (l),
# shaded at their foot (d) and far end (m), the water channels' two brass plugs (P lit, p, q shaded) casting their
# shadows (m) down and right; its top at 0-4 x 8-16, lit along its left and back, the terminal's collar standing on rows
# 11-12
CLAMP_JAW = rows_of('''
    LLLLLLLm........
    lccccccm........
    lPpccPpm........
    lpqmcpqm........
    lcmmccmm........
    lccccccm........
    dddddddd........
    ................
    LLLm............
    Lccm............
    Lccm............
    Lccm............
    Lccm............
    Lccm............
    Lccm............
    mddd............
''')
texture('block/sintering_clamp_jaw', lambda: H.draw(CLAMP_JAW, {
    'L': '#F4A680', 'l': '#EA9068', 'c': '#E07952', 'm': '#C4643F', 'd': '#A44C2F',
    'P': '#F6D87C', 'p': '#D9A94C', 'q': '#9C6B26'}), wrap=False)

# The terminals, in the Flow Cell's layout (gen_refinery_uses): a steel collar's side at 0-2 x 0-2 (lit along its upper
# row, shaded under) and its top at 2-4 x 0-2 (lit to the upper left), the copper stud's side at 0-1 x 8-9 and its top
# at 1-2 x 8-9
CLAMP_TERMINAL = rows_of('''
    KKKk............
    mmkm............
    ................
    ................
    ................
    ................
    ................
    ................
    sS..............
    ................
    ................
    ................
    ................
    ................
    ................
    ................
''')
texture('block/sintering_clamp_terminal', lambda: H.draw(CLAMP_TERMINAL, {
    'K': '#8C9096', 'k': '#72767C', 'm': '#5C6066', 's': '#D88A5E', 'S': '#F4B88E'}), colours=16, wrap=False,
    lone=0.5)

# The bar in the jaws, its faces two pixels across: lit above (h) and shaded below (m), every face the same pair of rows
# down the texture. Pressed, a grey with its grains; sintered, bright; glowing, white hot with yellow beneath
for _name, _palette, _grains in (('pressed', {'h': '#A6AAB0', 'm': '#8A8E94', 'g': '#B8BCC2'}, True),
                                 ('sintered', {'h': '#CDD0D6', 'm': '#A4A8B0'}, False),
                                 ('glowing', {'h': '#FFFBEC', 'm': '#FFE8A8'}, False)):
    _rows = []
    for _y in range(16):
        _row = ''.join('h' if _y % 2 == 0 else 'm' for _ in range(16))
        if _grains and _y % 2 == 0:
            _row = ''.join('g' if (_x + 3 * (_y // 2)) % 5 == 0 else c for _x, c in enumerate(_row))
        _rows.append(_row)
    texture(f'block/sintering_bar_{_name}', lambda r=_rows, p=_palette: H.draw(r, p), lone=0.5, wrap=False)
