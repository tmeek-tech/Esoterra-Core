"""The pictures of the platinum metals (0.126.0, hand_drawn.py), the fifth stage of the goal of collecting every element:
the blocks of platinum and palladium, the thermocouple's two wires and the membrane's foil, and the thermocouple and the
palladium membrane themselves. gen_platinum.py writes their models, recipes and text; the salts, sponges and powders are
gen_chem_items.py's.

The two blocks are one drawing in two palettes (hand_drawn's rule 8): sponge hot-pressed until it welds, as platinum was
first worked, so no cast grain, but a smooth face framed by its edge, lit along its top and left and shaded along its
bottom and right, with a soft sheen running across it corner to corner, as polished metal catches a window. Platinum a
faintly warm white; palladium a little cooler and greyer.

The wires are a coil of thin wire, a ring of turns round an open middle with its end trailing off: platinum a warm
white, platinum with rhodium in it the same white with the faintest rose in its shade, for rhodium's name. The foil is a
sheet with its corner curled over, showing its duller back.

The thermocouple is a sheet for its model's faces (gen_platinum's thermocouple_elements): the cast aluminium head its
wires are joined in, its lid screwed down at two corners, the brass gland its lead leaves by, and the white alumina
sheath that goes into what it reads. The membrane is a steel shell, welded along two seams, its flanged ends bolted
round a port.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the metal blocks


def pressed_block():
    """h the lit frame, d the shaded one; a the face toward the light, b the face, c the face away from it; s the sheen
    running across from the top right to the bottom left, a band two pixels wide and a thinner one beside it."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if y == 15 or x == 15:
                row += 'd'
            elif y == 0 or x == 0:
                row += 'h'
            else:
                t = x + y
                if t in (12, 13) or t == 16:
                    row += 's'
                elif t < 9:
                    row += 'a'
                elif t > 21:
                    row += 'c'
                else:
                    row += 'b'
        rows.append(row)
    return rows


PRESSED_BLOCK = pressed_block()
PRESSED_COLOURS = {
    # a faintly warm white
    'platinum': {'h': '#F0F0EE', 'a': '#E2E2DF', 'b': '#D6D6D3', 's': '#EAEAE7', 'c': '#C9C9C6', 'd': '#AFAFAC'},
    # a little cooler and greyer
    'palladium': {'h': '#ECEEF0', 'a': '#DCDFE2', 'b': '#CFD2D6', 's': '#E6E8EB', 'c': '#C2C6CB', 'd': '#A9ADB3'},
}

for _metal, _palette in PRESSED_COLOURS.items():
    texture(f'block/{_metal}_block', lambda p=_palette: H.draw(PRESSED_BLOCK, p))

# ================================================================================================ the wires and the foil

# A coil of thin wire, lying flat: its turns (H h lit, m in shade) round the open middle, the winding (k) a darker line
# along them, the outline (o) lighter on the upper left (p), and its end (e f) trailing off to the lower right
COIL = rows_of('''
    ................
    ................
    .....pppppp.....
    ...ppHHhhhhpp...
    ..pHhkkkkkkhhp..
    ..phkpp..ppkmo..
    .pHkp......pkmo.
    .phko......okmo.
    .phko......okmo.
    .phmko....okmmo.
    ..ohmkooookmmo..
    ..oommkkkkmmoo..
    ...oommmmmmooe..
    .....oooooo.efo.
    .............fo.
    ..............o.
''')
COIL_COLOURS = {
    # a warm white, as the ingot
    'platinum_wire': {'H': '#FAFAF8', 'h': '#E4E4E1', 'k': '#BDBDBA', 'm': '#A6A6A3', 'p': '#7E7E7B', 'o': '#6C6C6A',
                      'e': '#D8D8D5', 'f': '#9C9C99'},
    # the same white, the faintest rose in its shade
    'platinum_rhodium_wire': {'H': '#FAF8F8', 'h': '#E6E1E1', 'k': '#C2B8B9', 'm': '#ACA2A3', 'p': '#827A7B',
                              'o': '#70686A', 'e': '#DCD5D6', 'f': '#A29899'},
}
for _name, _palette in COIL_COLOURS.items():
    texture(f'item/{_name}', lambda p=_palette: H.draw(COIL, p), wrap=False)

# A sheet of palladium foil, its face (l) lit along its top and left edges (h) and shaded along the others (d), two
# faint creases (k) across it, and its lower right corner curled over (b its duller back, e the fold's edge)
FOIL = rows_of('''
    ................
    ................
    ..hhhhhhhhhhhh..
    ..hllllllllllld.
    ..hllllklllllld.
    ..hlllllkllllld.
    ..hllllllklllld.
    ..hlkllllllllld.
    ..hllkllllllldd.
    ..hlllkllllleb..
    ..hlllllllleb...
    ..hllllllleb....
    ..hlllllleb.....
    ..hddddddb......
    ................
    ................
''')
FOIL_COLOURS = {'h': '#F2F3F5', 'l': '#DCDFE2', 'k': '#C8CBCF', 'd': '#A3A7AC', 'e': '#ECEEF0', 'b': '#B6BABF'}
texture('item/palladium_foil', lambda: H.draw(FOIL, FOIL_COLOURS), wrap=False)

# ================================================================================================ the thermocouple

# The model's sheet (gen_platinum.thermocouple_elements): the head's side at 0-6 x 0-4 (its lid's joint a darker line, s,
# under its lit top edge), the lid at 6-12 x 0-6 (lit edges l, shaded ones k, two screws c in opposite corners), the
# gland's end at 12-14 x 0-2 (its bore o) and its side at 12-14 x 2-4, the alumina sheath at 0-2 x 10-15
THERMOCOUPLE = rows_of('''
    hhhhhhllllllbB..
    ssssssllcLLkBo..
    aaaaaalLLLLkbb..
    ddddddlLLLLkBB..
    ......lLLcLk....
    ......kkkkkk....
    ................
    ................
    ................
    ................
    ww..............
    ww..............
    wW..............
    WW..............
    WW..............
    ................
''')
THERMOCOUPLE_COLOURS = {'h': '#D4D8DC', 's': '#A6ABB0', 'a': '#BCC1C6', 'd': '#9EA3A9',
                        'l': '#DCE0E4', 'L': '#C6CBD0', 'k': '#A2A7AD', 'c': '#8A8F96',
                        'b': '#D8B868', 'B': '#B8964A', 'o': '#6E5E3C',
                        'w': '#F2F0EA', 'W': '#DAD6CC'}
texture('block/thermocouple', lambda: H.draw(THERMOCOUPLE, THERMOCOUPLE_COLOURS), colours=16, wrap=False)

# ================================================================================================ the membrane

# The shell's steel (gen_platinum.membrane_elements takes its saddles, shell, rounding and port from it): plain plate,
# lit at the top (h) and shaded toward the foot (m d), welded round at two seams (w) a third of the way in from each end
MEMBRANE_BODY = rows_of('''
    hhhhhwhhhhhwhhhh
    hhhhhwhhhhhwhhhh
    aaaaawaaaaawaaaa
    aaaaawaaaaawaaaa
    aaaaawaaaaawaaaa
    aaaaawaaaaawaaaa
    bbbbbwbbbbbwbbbb
    bbbbbwbbbbbwbbbb
    bbbbbwbbbbbwbbbb
    bbbbbwbbbbbwbbbb
    mmmmmwmmmmmwmmmm
    mmmmmwmmmmmwmmmm
    mmmmmwmmmmmwmmmm
    mmmmmwmmmmmwmmmm
    ddddddddddddwddd
    ddddddddddddwddd
''')
MEMBRANE_BODY_COLOURS = {'h': '#C2C6CA', 'a': '#B2B6BB', 'b': '#A6AAAF', 'm': '#989CA2', 'd': '#8A8E94',
                         'w': '#9EA2A7'}
texture('block/palladium_membrane_body', lambda: H.draw(MEMBRANE_BODY, MEMBRANE_BODY_COLOURS))

# A cracked one (PalladiumMembraneBlock.CRACKED): the same plate split across its middle third, between the seams, where
# the foil is: a dark crack (c) forking as it runs down, its lifted lip (l) lit where it turns
MEMBRANE_BODY_CRACKED = rows_of('''
    hhhhhwhhhhhwhhhh
    hhhhhwhhhhhwhhhh
    aaaaawaaaaawaaaa
    aaaaawaaaaawaaaa
    aaaaawaaaaawaaaa
    aaaaawaaacawaaaa
    bbbbbwbbclbwbbbb
    bbbbbwbbcbbwbbbb
    bbbbbwbccbbwbbbb
    bbbbbwbcbcbwbbbb
    mmmmmwclmmcwmmmm
    mmmmmwcmmmmwmmmm
    mmmmmwmmmmmwmmmm
    mmmmmwmmmmmwmmmm
    ddddddddddddwddd
    ddddddddddddwddd
''')
texture('block/palladium_membrane_body_cracked',
        lambda: H.draw(MEMBRANE_BODY_CRACKED, dict(MEMBRANE_BODY_COLOURS, c='#777B81', l='#CCD0D4')))

# A flanged end, as its model takes it at 2-14 x 2-12 (and the top port's flange its middle): the flange's plate (f),
# lit along its top and left (h) and shaded along its bottom and right (d), bolted round (n) its port, whose bore (o)
# a pipe meets, inside a ring (r)
MEMBRANE_END = rows_of('''
    ................
    ................
    ..hhhhhhhhhhhh..
    ..hnffffffffnd..
    ..hffrrrrrrffd..
    ..hffroooorffd..
    ..hfnroooornfd..
    ..hffroooorffd..
    ..hffroooorffd..
    ..hffrrrrrrffd..
    ..hnffffffffnd..
    ..dddddddddddd..
    ................
    ................
    ................
    ................
''')
MEMBRANE_END_COLOURS = {'h': '#C6CACE', 'f': '#AEB2B7', 'd': '#8C9096', 'n': '#7E8288', 'r': '#9A9EA4',
                        'o': '#6A6E74'}
texture('block/palladium_membrane_end', lambda: H.draw(MEMBRANE_END, MEMBRANE_END_COLOURS), wrap=False)
