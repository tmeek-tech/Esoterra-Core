"""The pictures of the rare earths (0.129.0, hand_drawn.py), the eighth stage of the goal of collecting every element:
the separation cell's steel, the blocks of the four cast metals and of zirconium and hafnium, the buttons calcium and
thermite leave, the four metals distilled off lanthanum as crystals, zircon's and hafnia's briquettes and the sponges
the Kroll process leaves, and tantalum's bars. gen_rare_earths.py writes their models, recipes and text; the minerals,
salts, oxides, fluorides and charges are gen_chem_items.py's.

The cell is the mod's steel (its casing's greys): an open trough of riveted plate, a rolled rim round its top, its
plates butted at each end, so a row of cells reads as one long trough with a seam between each. Inside, a crust of salt
marks the liquor's line, and below it the steel is a shade darker and cleaner where the liquor washes it.

The blocks are the refinery metals' grained block (art_refinery's GRAIN_BLOCK) in each metal's own grey: lanthanum a
soft, faintly warm silver; cerium the duller iron-grey it tarnishes to; praseodymium silver going faintly green, as its
oxide skin does; neodymium a bright silver with the faintest violet; zirconium a clean, cool silver; hafnium a darker
steel grey, as it is twice as dense.

The buttons are vanadium's drawing (art_refinery's BUTTON) in each metal's cast, moved a few steps from vanadium's grey:
gadolinium and lutetium plain bright silver, terbium and dysprosium a little warm, holmium a faint straw, erbium the
faintest pink, yttrium and scandium a pale yellow-grey, thorium a darker grey as it tarnishes, niobium a cool blue-grey.
The distilled crystals are what sets on a cold coil out of a metal's vapour: a crust of small bright crystals, sharp at
their tips, in each metal's tint: samarium a pale straw silver, europium a silver that is already tarnishing, thulium a
cool grey, ytterbium a bright silver with a faint warm cast.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture
from art_hard_metals import PRESSED_BAR, SINTERED_BAR
from art_refinery import BUTTON, GRAIN_BLOCK

OPTIONS = {}

# ================================================================================================ the separation cell

# The mod's steel (art_accelerator.STEEL), darkest first: the shadows (a, b), the seam and the shaded rivet (c, d), the
# plate (e, f), its lit edges (g, h) and the rolled rim's highlight (i, j)
CELL_STEEL = {'a': '#3C3C41', 'b': '#444449', 'c': '#4D4D52', 'd': '#56565B', 'e': '#5F5F63', 'f': '#68676B',
              'g': '#727174', 'h': '#7E7D80', 'i': '#8C8B8E', 'j': '#9C9B9E'}
# Its outer walls (rows 0 to 13; the floor's edge below them, rows 14 and 15): the rolled rim along the top, a round
# bar lit along its top (j, h) and shaded under it (e), its shadow on the plate (b); the plate (f), lit along its
# left end (h) where it is butted to the next cell's, the seam dark at its right (b); a domed rivet near each corner,
# its shadow down and to the right; a flake of mill scale (e); the seam where the wall meets the floor (c), and the
# floor's edge, lit along its top.
CELL_SIDE = rows_of("""
    jjjjjjjjjjjjjjjj
    hhhhhhhhhhhhhhhh
    eeeeeeeeeeeeeeee
    bbbbbbbbbbbbbbbb
    hffffffffffffffb
    hfihffffffffihfb
    hfhedfffffffhedb
    hffdeffffffffdeb
    hffffffffffffffb
    hffffffeeefffffb
    hffffffffffffffb
    hfihffffffffihfb
    hfhedfffffffhedb
    cccdccccccccccdc
    gggggggggggggggg
    dddddddddddddddd
""")
texture('block/separation_cell_side', lambda: H.draw(CELL_SIDE, CELL_STEEL), wrap=False)

# Inside (the walls' inner faces, rows 0 to 13, and the floor, all of it): the rim's inner lip lit along its edge (h)
# over its shadow (c); the plate dry above the liquor's line (f, a flake of scale, e); the line itself, a crust of pale
# salt (i) the liquor leaves as it falls, darker just under it where it is still wet (c); and below it the plate the
# liquor washes, a shade darker and cleaner (e), its wet sheen catching the light in short streaks (g).
CELL_INSIDE = rows_of("""
    hhhhhhhhhhhhhhhh
    cccccccccccccccc
    ffffffffffffffff
    fffeefffffffffff
    ffffffffffeeffff
    ffffffffffffffff
    iiiiiiiiiiiiiiii
    cccccccccccccccc
    eeeeeeeeeeeeeeee
    eeegggeeeeeeeeee
    eeeeeeeeeeeggeee
    eeeeeeeeeeeeeeee
    eeeeeeegggeeeeee
    eeeeeeeeeeeeeeee
    eeeeggeeeeeeeeee
    eeeeeeeeeeeeeeee
""")
texture('block/separation_cell_inside', lambda: H.draw(CELL_INSIDE, CELL_STEEL), wrap=False)


def cell_top():
    """The rim's top all round (a frame: only its edges show, on the walls' tops and the weirs'): each side's rim a
    round bar two pixels across, lit on the side toward the upper left (i) and shaded on the other (f), so the near and
    far rims, and the two ends, read as the same rolled edge."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if y in (0, 14) or (x in (0, 14) and 1 < y < 14):
                ch = 'i'
            elif y in (1, 15) or x in (1, 15):
                ch = 'f'
            else:
                ch = 'f'
            row += ch
        rows.append(row)
    return rows


texture('block/separation_cell_top', lambda: H.draw(cell_top(), CELL_STEEL), wrap=False)

# Underneath: the floor plate (d), two runners across it, each lit along its edge toward the light (g), its face (e)
# and its shadow on the plate (b)
CELL_BOTTOM = rows_of("""
    dddddddddddddddd
    dddddddddddddddd
    gggggggggggggggg
    eeeeeeeeeeeeeeee
    bbbbbbbbbbbbbbbb
    dddddddddddddddd
    dddddddddddddddd
    dddddddddddddddd
    dddddddddddddddd
    dddddddddddddddd
    gggggggggggggggg
    eeeeeeeeeeeeeeee
    bbbbbbbbbbbbbbbb
    dddddddddddddddd
    dddddddddddddddd
    dddddddddddddddd
""")
texture('block/separation_cell_bottom', lambda: H.draw(CELL_BOTTOM, CELL_STEEL), wrap=False)

# ================================================================================================ the metal blocks

GRAIN_COLOURS = {
    # a soft silver, faintly warm
    'lanthanum': {'h': '#DEDDD8', 'a': '#CCCBC5', 'b': '#BFBEB8', 'c': '#B2B1AB', 'g': '#B2B1AB', 'd': '#98978F'},
    # the duller iron-grey cerium tarnishes to
    'cerium': {'h': '#D0CDC6', 'a': '#BDBAB2', 'b': '#B0ADA5', 'c': '#A4A199', 'g': '#A4A199', 'd': '#8B8880'},
    # silver going faintly green
    'praseodymium': {'h': '#D8DCD0', 'a': '#C6CABD', 'b': '#B9BDAF', 'c': '#ADB1A3', 'g': '#ADB1A3', 'd': '#939789'},
    # a bright silver with the faintest violet
    'neodymium': {'h': '#E0DEE4', 'a': '#CECCD3', 'b': '#C1BFC7', 'c': '#B5B3BB', 'g': '#B5B3BB', 'd': '#9B99A1'},
    # a clean, cool silver
    'zirconium': {'h': '#E2E4E7', 'a': '#D0D3D7', 'b': '#C3C6CB', 'c': '#B7BABF', 'g': '#B7BABF', 'd': '#9DA0A6'},
    # a darker steel grey
    'hafnium': {'h': '#CDD0D4', 'a': '#BABDC2', 'b': '#ADB0B6', 'c': '#A1A4AA', 'g': '#A1A4AA', 'd': '#878A91'},
}
for _metal, _palette in GRAIN_COLOURS.items():
    texture(f'block/{_metal}_block', lambda p=_palette: H.draw(GRAIN_BLOCK, p))

# ================================================================================================ the buttons

# vanadium's button (art_refinery's BUTTON_COLOURS), each metal moved off its grey by a cast (red, green, blue) and a
# step lighter or darker
_VANADIUM = {'H': (0xE4, 0xE8, 0xEE), 'h': (0xCF, 0xD5, 0xDD), 'l': (0xBC, 0xC3, 0xCC), 's': (0xA8, 0xAF, 0xB9),
             'm': (0x9D, 0xA4, 0xAE), 'd': (0x87, 0x8E, 0x98), 'p': (0x61, 0x66, 0x6E), 'o': (0x4F, 0x53, 0x5A)}
BUTTON_CASTS = {
    'gadolinium': ((4, 2, -2), 4),
    'terbium': ((8, 4, -4), 2),
    'dysprosium': ((6, 4, -4), 6),
    'holmium': ((10, 8, -8), 2),
    'erbium': ((10, 0, 0), 2),
    'lutetium': ((2, 2, 0), 8),
    'yttrium': ((8, 8, -4), 0),
    'scandium': ((10, 8, -6), 4),
    'thorium': ((4, 2, -2), -16),
    'niobium': ((-4, 0, 6), -2),
}


def _cast(rgb, shift, lighter):
    return '#%02X%02X%02X' % tuple(max(0, min(255, c + d + lighter)) for c, d in zip(rgb, shift))


for _metal, (_shift, _lighter) in BUTTON_CASTS.items():
    _palette = {k: _cast(v, _shift, _lighter) for k, v in _VANADIUM.items()}
    texture(f'item/{_metal}_button', lambda p=_palette: H.draw(BUTTON, p), wrap=False)

# ================================================================================================ the distilled crystals

# A crust of small crystals as they set out of a metal's vapour on the condenser's cold coil: prisms standing up from a
# shared base, each lit on its left face (h, H its glint) and turned from the light on its right (m, d), outlined (o)
CRYSTAL_CRUST = rows_of('''
    ................
    ................
    ......o.........
    .....oHo....o...
    .....ohmo..oho..
    ..o..ohmo..ohmo.
    .oho.ohmdo.ohmo.
    .ohmoohmdooohmo.
    .ohmdohmdoohmdo.
    .ohmdohhmdohmdo.
    oohmdlhhmdlhmdo.
    ohllmllhmmllmdoo
    ohlllmmllmmllmdo
    .olllllmmmmmmdo.
    ..oooooooooooo..
    ................
''')
CRYSTAL_COLOURS = {
    # a pale straw silver
    'samarium': {'H': '#FAF6E8', 'h': '#E2DCC8', 'l': '#C8C2AE', 'm': '#ACA692', 'd': '#928C7A', 'o': '#6A6656'},
    # a silver already tarnishing, as europium does in moments
    'europium': {'H': '#F0EEE6', 'h': '#D2CFC4', 'l': '#B6B2A6', 'm': '#9C988C', 'd': '#848074', 'o': '#605C52'},
    # a cool grey
    'thulium': {'H': '#F2F4F6', 'h': '#D6DADE', 'l': '#BCC0C6', 'm': '#A2A6AC', 'd': '#8A8E94', 'o': '#62666C'},
    # a bright silver with a faint warm cast
    'ytterbium': {'H': '#FAF8F4', 'h': '#E2DFD8', 'l': '#C8C5BE', 'm': '#AEABA4', 'd': '#96938C', 'o': '#6C6964'},
}
for _metal, _palette in CRYSTAL_COLOURS.items():
    texture(f'item/{_metal}_crystal', lambda p=_palette: H.draw(CRYSTAL_CRUST, p), wrap=False)

# ================================================================================================ tantalum's bars

# art_hard_metals' bars in tantalum's faintly blue grey: pressed powder matte with its grains, sintered bright
BAR_COLOURS = {
    'pressed_tantalum_bar': {'p': '#5E626C', 'h': '#9095A0', 'g': '#A2A7B2', 'm': '#787D88', 'o': '#4C505A'},
    'tantalum_bar': {'p': '#5C606A', 'H': '#D8DBE2', 'h': '#B0B4BE', 'm': '#888C98', 'o': '#4C505A'},
}
for _name, _palette in BAR_COLOURS.items():
    _rows = PRESSED_BAR if _name.startswith('pressed') else SINTERED_BAR
    texture(f'item/{_name}', lambda r=_rows, p=_palette: H.draw(r, p), wrap=False)
