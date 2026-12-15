"""The pictures of the earths (0.122.0, hand_drawn.py), the second stage of the goal of collecting every element: the
blocks of magnesium, calcium, strontium and barium, each under its own tarnish (card 27's pick), and the sacrificial
anodes of magnesium and zinc as they're eaten away. gen_earths.py writes their models, recipes and text.

Each block is a cast block framed by its edge, lit along its top and left and shaded along its bottom and right, and
since 0.146.0 each is drawn on its own, as the metal itself sits in air: magnesium under a dull grey film rubbed bright
along its edges; calcium silver with white blooms of lime where the air has eaten into it; strontium yellowing as its
tarnish creeps in from two corners; barium dark with tarnish, a fresh knife cut showing the bright metal under it.

An anode's bar is cast metal, lit along its top rows and shaded along its bottom ones, with a few streaks where the
mould's surface showed. As it's eaten it pits: white crusts of its corrosion (magnesium hydroxide on magnesium, white
rust on zinc) grow in patches, each round a darker pit, until at its last look the crust covers most of it. Its bar's
faces are small and take their part of the texture by position, so the pits are spread over the whole of it.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the metal blocks

# Each block is cast and framed by its edge, lit along its top and left (h) and shaded along its bottom and right (d),
# and each wears its own tarnish, as the metals do in air.

# Magnesium: a dull grey film (t) clouding over the bright metal, lighter (v) and darker (u) in soft patches, and the
# metal rubbed bright along the block's edges (g, e) where hands and tools have worn the film off.
MAGNESIUM = rows_of('''
    hhhhhhhhhhhhhhhd
    hggggggggggggged
    hgttttvvvtttuued
    hgtvvvvvttttuued
    hgtvvvtttttuuued
    hgttttttuutttted
    hgtttttuuuttvved
    hguutttuuttvvved
    hguuuttttttvvted
    hguttvvvtttttted
    hgtttvvvvttuuued
    hgttvvvvtttuuued
    hgtttvvttttuuted
    hgtttttttttttted
    heeeeeeeeeeeeeed
    dddddddddddddddd
''')

# Calcium: silver metal (m) blooming white (w) in crusty patches of lime, each lifted off the metal and shadowed (v)
# along its lower right.
CALCIUM = rows_of('''
    hhhhhhhhhhhhhhhd
    hmmmmmmmmwwwmmmd
    hmwwmmmmwwwwvmmd
    hwwwvmmmmwwvmmmd
    hmwvmmmmmmvmmmmd
    hmmmmmmmmmmmmwwd
    hmmmmmwwwmmmwwwd
    hmmmmwwwwvmmmwvd
    hmmmmwwwvvmmmmmd
    hmwwmmvvmmmmmmmd
    hwwwwmmmmmmwwmmd
    hwwwvmmmmmwwwwmd
    hmvvmmmmmmmwwvmd
    hmmmmmwwmmmmvmmd
    hmmmmwwwvmmmmmmd
    dddddddddddddddd
''')

# Strontium: yellowing as its film thickens, the tarnish creeping in from two corners where the air reached it first:
# deep yellow (y) behind a paler front (u), wavering across the bright metal (m) that still shows between, with a lit
# sheen (s) on it.
STRONTIUM = rows_of('''
    hhhhhhhhhhhhhhhd
    hmmmmmmmuuuyyyyd
    hmmmmmmuuyyyyyyd
    hmssmmmmuuuyyyyd
    hmsmmmmmmuuyyyyd
    hmmmmmmmmmuuuyyd
    hmmmmmmmmuuuyyyd
    humummmmmmmuuuyd
    huuuummmmmmmmuud
    hyyuuummmmmmmuud
    hyyyuummmmmmmmud
    hyyyyuummmmmssmd
    hyyyuuummmmmsmmd
    hyyyyyuummmmmmmd
    hyyyyyyuuummmmmd
    dddddddddddddddd
''')

# Barium: tarnished dark grey (t, mottled u), soft enough to cut with a knife: a short cut in it shows the bright metal
# with its faint gold cast (w), lit along its upper edge (x) and stepping down into the tarnish in shadow (s). The cut
# stops short of the edges, so a wall of barium reads as scored blocks, not as stripes.
BARIUM = rows_of('''
    hhhhhhhhhhhhhhhd
    httttttttttttttd
    htttuutttttttttd
    httuuutttttttttd
    htttutttttxwsttd
    httttttttxwwsttd
    htttttttxwwsttud
    httttttxwwstttud
    htttttxwwsttttud
    httttxwwsttttttd
    htttxwwsttuutttd
    httxwstttuuutttd
    httttttttuttttud
    htttttttttttttud
    htttttttttttttud
    dddddddddddddddd
''')

EARTH_BLOCKS = {
    'magnesium': (MAGNESIUM, {'h': '#E4E6E8', 'g': '#D2D5D8', 'v': '#C4C6C8', 't': '#B8BABC', 'u': '#AAACAF',
                              'e': '#A6A9AD', 'd': '#94989C'}),
    'calcium': (CALCIUM, {'h': '#E8E6E0', 'w': '#F2F1EC', 'm': '#CFCDC5', 'v': '#BAB8B0', 'd': '#A8A69E'}),
    'strontium': (STRONTIUM, {'h': '#E2DED0', 's': '#EEECE4', 'm': '#DCDAD0', 'u': '#D2CAA6', 'y': '#C2B784',
                              'd': '#A29E8E'}),
    'barium': (BARIUM, {'x': '#EAE4CE', 'w': '#D4CDB6', 'h': '#B8B4A8', 't': '#8E8C84', 'u': '#82807A',
                        's': '#6E6C66', 'd': '#76746C'}),
}

for _metal, (_rows, _palette) in EARTH_BLOCKS.items():
    texture(f'block/{_metal}_block', lambda r=_rows, p=_palette: H.draw(r, p))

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
