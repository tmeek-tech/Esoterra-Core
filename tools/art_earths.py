"""The pictures of the earths (0.122.0, hand_drawn.py), the second stage of the goal of collecting every element: the
blocks of magnesium, calcium, strontium and barium, each under its own tarnish (card 27's pick), and the sacrificial
anodes of magnesium and zinc as they're eaten away. gen_earths.py writes their models, recipes and text.

The four blocks are one drawing in four palettes, as a family is (hand_drawn's rule 8): a cast block framed by its
edge, lit along its top and left and shaded along its bottom and right, its face filmed over by what the air lays on
it, with a few darker pits, and scratched through in places to the bright metal. Magnesium's film is a dull grey;
calcium's a pale, warm grey; strontium's yellowing; barium's a darker grey over metal with a faint gold cast.

An anode's bar is cast metal, lit along its top rows and shaded along its bottom ones, with a few streaks where the
mould's surface showed. As it's eaten it pits: white crusts of its corrosion (magnesium hydroxide on magnesium, white
rust on zinc) grow in patches, each round a darker pit, until at its last look the crust covers most of it. Its bar's
faces are small and take their part of the texture by position, so the pits are spread over the whole of it.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the metal blocks

# h the frame's lit top and left, d its shaded bottom and right; t the film of tarnish over the whole face, u a few
# darker pits in it, and w scratches through it to the bright metal
EARTH_BLOCK = rows_of('''
    hhhhhhhhhhhhhhhd
    httttttttttttttd
    httwwttttttttttd
    htttwwtttttuuttd
    httttwwttttttttd
    htuttttwwtttuttd
    httttttttwtttttd
    htttuutttttttttd
    httttttttttwwttd
    httttttuttttwwtd
    httwttttttttttwd
    httwwttttuttttud
    htttwwttttttuttd
    htttttttttttttud
    httttuttttttuuud
    dddddddddddddddd
''')

EARTH_COLOURS = {
    # a dull grey film over bright, slightly cool metal
    'magnesium': {'h': '#E0E2E4', 'd': '#A0A4A8', 't': '#B8BABC', 'u': '#A8AAAC', 'w': '#E2E5E8'},
    # a pale, warm grey bloom over silver
    'calcium': {'h': '#E4E2DC', 'd': '#A8A69E', 't': '#D8D6CE', 'u': '#C8C6BE', 'w': '#F0EFEA'},
    # yellowing as its film thickens
    'strontium': {'h': '#E0DCCE', 'd': '#A29E8E', 't': '#D2CBAE', 'u': '#C2BB9E', 'w': '#EEEADC'},
    # a darker grey film over metal with a faint gold cast
    'barium': {'h': '#C8C4B8', 'd': '#86847C', 't': '#9E9C94', 'u': '#8E8C84', 'w': '#D6D2C6'},
}


for _metal, _palette in EARTH_COLOURS.items():
    texture(f'block/{_metal}_block', lambda p=_palette: H.draw(EARTH_BLOCK, p))

# ================================================================================================ the anodes

# the bar's cast metal: l lit, m plain, s shaded, with a few lighter streaks (l) where the mould's face showed
ANODE_BAR = rows_of('''
    llllllllllllllll
    lllllmmmmmmlllll
    mmmmmmmmmmmmmmmm
    mmmlllmmmmmmmmmm
    mmmmmmmmmmmllmmm
    mmmmmmmmmmmmmmmm
    mllmmmmmmmmmmmmm
    mmmmmmmmlllmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmlmm
    mmmmmllmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmsssmm
    ssssssssssssssss
    ssssssssssssssss
''')
# the white crusts (w) of its corrosion round their pits (p), as it's eaten: each look keeps the last one's and adds
# more, each crust a few pixels with its pit on its lower right
PITS = [
    [],
    [(2, 4, ['ww', 'wp']), (9, 2, ['www', 'wwp']), (12, 9, ['ww', 'wp']), (5, 11, ['ww', 'pw'])],
    [(6, 6, ['www', 'wpw', 'ww.']), (0, 9, ['ww', 'wp', 'w.']), (10, 12, ['www', 'wwp']), (13, 5, ['ww', 'pw']),
     (3, 1, ['ww'])],
    [(1, 0, ['.wwwwww', 'wwwppww', 'wwwww..']), (8, 3, ['wwwwwww', 'wwpwwpw', '.wwwww.']),
     (0, 6, ['wwwww', 'wwpww', 'wwww.']), (6, 9, ['.wwwwwwww', 'wwwpwwwpw', 'wwwwwww..']),
     (11, 6, ['wwww', 'wpww']), (0, 12, ['wwwww', 'wpwww', 'wwww.']), (12, 13, ['wwww', 'wwpw'])],
]


def anode_rows(wear):
    rows = list(ANODE_BAR)
    for look in PITS[:wear + 1]:
        for x0, y0, patch in look:
            rows = H.lay(rows, patch, x0, y0)
    return rows


ANODE_COLOURS = {
    # bright magnesium, its crust magnesium hydroxide, white
    'magnesium': {'l': '#E0E3E6', 'm': '#CDD1D5', 's': '#B6BBC1', 'w': '#EEEEEA', 'p': '#9A9EA4'},
    # Create's zinc, a greenish grey, its crust white rust
    'zinc': {'l': '#B8C2AE', 'm': '#A4AC98', 's': '#8E9584', 'w': '#E0E2D8', 'p': '#7A8072'},
}

for _metal, _palette in ANODE_COLOURS.items():
    for _wear in range(4):
        texture(f'block/{_metal}_anode_{_wear}', lambda p=_palette, w=_wear: H.draw(anode_rows(w), p))
