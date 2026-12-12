"""The pictures of the goal of collecting every element (0.120.0, hand_drawn.py; Taran, 2026-12-10: the modpack's goal
is to collect every element on the periodic table): the Sealed Ampoules gases are kept in, the squares of the quest
book's Periodic Table chapter, and that chapter's icon. gen_elements.py writes the ampoules' models, recipes and text,
and gen_quests.py the chapter.

An ampoule is a glass tube with a rounded foot, drawn in at the shoulder to a neck and melted shut in a bead at the
top, upright as vanilla's bottles are. Gases have no colour (but chlorine), so the gas inside is tinted the colour it
glows in a discharge tube, as collections of the elements show them (the ampoule look card's pick): hydrogen pink,
helium peach, nitrogen rose, oxygen lilac, neon red-orange, argon lavender, krypton smoky white, xenon blue; chlorine
is its own yellow-green. Letters
in its grid: w the glass's glint, h the gas lit, g the gas, d the gas in shade; n the glass of the neck and bead, empty
of colour; p and o the outline on its lit and shaded sides, the slate of the mod's other glassware.

A square of the chapter is the element's symbol in the game's own font, dark on a tile in its family's colour, as a
printed table colours them (the squares card's pick): its top and left edges lit, its bottom and right in shade, its
corners rounded off by a pixel. The game's font is read from Minecraft's client jar, so a symbol is drawn exactly as
the game writes it.
"""
import colorsys
import os
import sys

import hand_drawn as H
from hand_drawn import rows_of, texture

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import elements as E  # noqa: E402

OPTIONS = {}


def scale(hex_colour, f):
    """A colour with its lightness scaled by f (as a share of its own), keeping its hue."""
    r, g, b = (int(hex_colour[i:i + 2], 16) / 255 for i in (1, 3, 5))
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    r, g, b = colorsys.hls_to_rgb(h, max(0, min(1, l * f)), s)
    return '#%02X%02X%02X' % tuple(round(c * 255) for c in (r, g, b))


def mix(a, b, t):
    """a mixed toward b by t."""
    ca = [int(a[i:i + 2], 16) for i in (1, 3, 5)]
    cb = [int(b[i:i + 2], 16) for i in (1, 3, 5)]
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(ca, cb))


# ================================================================================================ ampoules

AMPOULE = rows_of('''
    ................
    .......p........
    ......pno.......
    ......pno.......
    ......pno.......
    .....pwhdo......
    ....pwhggdo.....
    ....pwhggdo.....
    ....pwhggdo.....
    ....pwhggdo.....
    ....pwhggdo.....
    ....pwhggdo.....
    ....pwhggdo.....
    ....phhggdo.....
    .....phgdo......
    ......ooo.......
''')
# glass, as the photomask's and lab glass's outlines
GLASS = {'w': '#F6FBFA', 'n': '#DCE8EA', 'p': '#57656A', 'o': '#47545A'}
# the colour each gas glows in a discharge tube; chlorine the colour it is
GLOW = {
    'hydrogen': '#D883E6',
    'helium_3': '#F6B98E',
    'nitrogen': '#EE8FA3',
    'oxygen': '#CDBDF6',
    'neon': '#FF7A47',
    'chlorine': '#C3DE58',
    'argon': '#A497FF',
    # (0.123.0) krypton a smoky grey-white; xenon a clear blue
    'krypton': '#B7B7C2',
    'xenon': '#7C9CFF',
    # (0.131.0) helium the peach of helium-3, the same gas; radon the yellow it glows frozen
    'helium': '#F6B98E',
    'radon': '#F2CF4E',
}


def ampoule_colours(gas):
    glow = GLOW[gas]
    # the gas seen through glass: its glow softened toward the glass's own white, lit on the left, shaded on the right
    body = mix(glow, '#FFFFFF', 0.25)
    return dict(GLASS, h=mix(glow, '#FFFFFF', 0.55), g=body, d=scale(body, 0.8))


for _gas in GLOW:
    texture(f'item/{_gas}_ampoule', lambda gas=_gas: H.draw(AMPOULE, ampoule_colours(gas)), wrap=False)


# ================================================================================================ the table's squares

# Each family's tile, by Java's PeriodicTable categories: hues round the wheel in the order the families sit on the
# table, soft enough for dark letters to read on
FAMILY = {
    'ALKALI_METAL': '#E8897A',
    'ALKALINE_EARTH_METAL': '#EDB06A',
    'TRANSITION_METAL': '#94BEE0',
    'POST_TRANSITION_METAL': '#8FCBBD',
    'METALLOID': '#BCD07E',
    'NONMETAL': '#8DD49A',
    'HALOGEN': '#E6DB72',
    'NOBLE_GAS': '#B7A3EC',
    'LANTHANIDE': '#E7A2D0',
    'ACTINIDE': '#EBA0AE',
}


_GLYPHS = {}


def glyph(ch):
    """A character of the game's font as (width, set pixels as (x, y)), read from Minecraft's ascii.png."""
    if not _GLYPHS:
        import gen_colours
        sheet = gen_colours.jar_png(gen_colours.MC, 'assets/minecraft/textures/font/ascii.png')
        cell = sheet.size[0] // 16
        px = sheet.load()
        for code in range(32, 127):
            x0, y0 = (code % 16) * cell, (code // 16) * cell
            on = {(x, y) for y in range(cell) for x in range(cell) if px[x0 + x, y0 + y][3] > 127}
            _GLYPHS[chr(code)] = (max(x for x, _ in on) + 1 if on else 3, on)
    return _GLYPHS[ch]


def tile_rows(symbol):
    """The 16 x 16 square of an element: b its tile, l its lit edges, d its shaded ones, t the symbol."""
    rows = [['b'] * 16 for _ in range(16)]
    for i in range(16):
        rows[0][i] = rows[i][0] = 'l'
        rows[15][i] = rows[i][15] = 'd'
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        rows[y][x] = '.'
    rows[0][15] = rows[15][0] = '.'
    width = sum(glyph(c)[0] for c in symbol) + len(symbol) - 1
    x0 = (16 - width) // 2
    top = 4  # the capitals' seven rows from here, a descender's eighth under them
    for c in symbol:
        w, on = glyph(c)
        for x, y in on:
            rows[top + y][x0 + x] = 't'
        x0 += w + 1
    return [''.join(r) for r in rows]


def tile_colours(family):
    base = FAMILY[family]
    return {'b': base, 'l': mix(base, '#FFFFFF', 0.35), 'd': scale(base, 0.78), 't': scale(base, 0.36)}


def tile(name):
    number, symbol = E.BY_NAME[name]
    return H.draw(tile_rows(symbol), tile_colours(E.families()[name]))


for _number, _symbol, _name in E.ELEMENTS:
    texture(f'gui/periodic_table/{_name}', lambda name=_name: tile(name), wrap=False)


def table_icon():
    """
    The chapter's icon: the table in miniature, each element a pixel wide and two high in its family's colour, its top
    pixel lit so the table reads as rows of squares (lit only along the top of each column, the transition metals read
    as a beaker of blue), the ten transition columns pressed into eight so it fits sixteen pixels.
    """
    fam = E.families()
    cells = {}
    for number, _, name in E.ELEMENTS:
        if E.f_block(number):
            continue
        col, row = E.grid(number)
        if 2 <= col <= 11:
            col = 2 + (col - 2) * 8 // 10
        elif col > 11:
            col -= 2
        cells.setdefault((col, row), fam[name])
    letters, palette = {}, {}
    for f in FAMILY:
        k = 'abcdefghij'[list(FAMILY).index(f)]
        palette[k] = FAMILY[f]
        palette[k.upper()] = mix(FAMILY[f], '#FFFFFF', 0.35)
        letters[f] = k
    rows = [['.'] * 16 for _ in range(16)]
    for (col, row), f in cells.items():
        y = 1 + row * 2
        rows[y][col], rows[y + 1][col] = letters[f].upper(), letters[f]
    return H.draw([''.join(r) for r in rows], palette)


texture('gui/periodic_table/table', table_icon, colours=20, lone=1.0, wrap=False)


GOLD = '#E8B84A'


def every_icon():
    """
    Every Element's icon (0.134.0): the chapter's table in miniature, every square gone gold, each family's hue still
    showing through a little, as the table looks with every square ticked.
    """
    fam = E.families()
    cells = {}
    for number, _, name in E.ELEMENTS:
        if E.f_block(number):
            continue
        col, row = E.grid(number)
        if 2 <= col <= 11:
            col = 2 + (col - 2) * 8 // 10
        elif col > 11:
            col -= 2
        cells.setdefault((col, row), fam[name])
    letters, palette = {}, {}
    for f in FAMILY:
        k = 'abcdefghij'[list(FAMILY).index(f)]
        base = mix(FAMILY[f], GOLD, 0.7)
        palette[k] = base
        palette[k.upper()] = mix(base, '#FFF6D8', 0.45)
        letters[f] = k
    rows = [['.'] * 16 for _ in range(16)]
    for (col, row), f in cells.items():
        y = 1 + row * 2
        rows[y][col], rows[y + 1][col] = letters[f].upper(), letters[f]
    return H.draw([''.join(r) for r in rows], palette)


texture('gui/periodic_table/every', every_icon, colours=20, lone=1.0, wrap=False)
