"""The pictures of the old metals (0.121.0, hand_drawn.py), the first stage of the goal of collecting every element: the
Cupel's bone ash as it soaks up litharge, a spent cupel, the block of antimony and the bismuth crystal. gen_old_metals.py
writes their models, recipes and text; the blocks of silver and bismuth are vanilla's iron and gold blocks in their
colours (gen_old_metals.RESTYLED), as tin's and lead's are vanilla's copper and netherite blocks in theirs.

A cupel is a little dish pressed from bone ash, white and chalky, with a hollow in its top for the lead. As lead soaks
into it as litharge it stains, the hollow first: one drawing in four palettes (its soak state, CupelBlock.SOAK), from
fresh white through cream and buff to the orange-brown of a spent one. Its top is lit from the upper left: the dish's
top and left edges light (R), its bottom and right ones shaded (q); inside the hollow the near walls, on its top and
left, fall into shadow (s) and the far ones catch the light (H). A few pores (p) in the pressed ash.

Antimony cast in a block shows the fern of crystals its face is known for ("star antimony"): stems of brighter metal
running up the block with barbs branching off them, lit on their upper left and shaded below, on a bluish silver.

A bismuth crystal is a hopper crystal: square terraces stepping down into a hollow middle, under a film of oxide whose
thickness shows as colour. Its texture is the colours of that film in square bands, outermost gold through rose and
violet to blue and teal at the heart, so each terrace of the model (gen_old_metals.crystal_elements) shows its own band;
each band's outer pixel, on its upper and left sides, is lit.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the cupel

CUPEL_TOP = rows_of('''
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrRRRRRRRRRrrrr
    rrrRrrrrprrrqrrr
    rrrRrssssshrqrrr
    rrrRrshhhhHrqrrr
    rrrRrshhhhHpqrrr
    rrrRrshhhhHrqrrr
    rrrRpshhhhHrqrrr
    rrrRrhHHHHHrqrrr
    rrrRrrrrrrrrqrrr
    rrrrqqqqqqqqqrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
''')
# its sides: the dish is four pixels high, rows 12 to 15 (its lip lit, its foot shaded); its rim's inner walls show rows
# 12 and 13. The rows above are the same courses again, for its particles
CUPEL_SIDE = rows_of('''
    RRRRRRRRRRRRRRRR
    rrrrrrrprrrrrrrr
    rrprrrrrrrrrrprr
    qqqqqqqqqqqqqqqq
    RRRRRRRRRRRRRRRR
    rrrrrprrrrrrrrrr
    rrrrrrrrrrprrrrr
    qqqqqqqqqqqqqqqq
    RRRRRRRRRRRRRRRR
    rrprrrrrrrrrrrrr
    rrrrrrrrprrrrrpr
    qqqqqqqqqqqqqqqq
    RRRRRRRRRRRRRRRR
    rrrrrrprrrrrrrrr
    rrrrrrrrrrrprrrr
    qqqqqqqqqqqqqqqq
''')
# white bone ash, staining as it soaks up litharge, the hollow first; the last a spent cupel's orange-brown
CUPEL_SOAK = [
    {'R': '#F6F3EA', 'r': '#E9E5DA', 'q': '#CFC9BB', 'p': '#D8D2C4',
     'H': '#EEEAE0', 'h': '#DED9CC', 's': '#CBC5B6'},
    {'R': '#F4EEDD', 'r': '#E8E0CC', 'q': '#CEC4AC', 'p': '#D6CCB4',
     'H': '#E6D49C', 'h': '#D9C489', 's': '#C4AE74'},
    {'R': '#EEE2C4', 'r': '#E2D2AE', 'q': '#C6B48E', 'p': '#CFBD96',
     'H': '#E0B868', 'h': '#D3A657', 's': '#BE8E44'},
    {'R': '#E6C893', 'r': '#D8B47C', 'q': '#B8935C', 'p': '#C49F66',
     'H': '#C88A46', 'h': '#B87838', 's': '#A2662C'},
]
for _soak, _palette in enumerate(CUPEL_SOAK):
    texture(f'block/cupel_top_{_soak}', lambda p=_palette: H.draw(CUPEL_TOP, p))
    texture(f'block/cupel_side_{_soak}', lambda p=_palette: H.draw(CUPEL_SIDE, p))

# a spent cupel as an item: the little dish seen from above and in front, its rim lit along the top left, the hollow in
# it stained deepest, its front a band of shaded ash; o its outline, the ash's own darkest
SPENT_CUPEL = rows_of('''
    ................
    ................
    ................
    ................
    .....oooooo.....
    ...ooRRRRRRoo...
    ..oRRrrrrrrrqo..
    .oRrrssssssrrqo.
    .oRrshhhhhhHrqo.
    .oRrrHHHHHHrrqo.
    .orRrrrrrrrrqqo.
    .oSrrrrrrrrrrSo.
    ..oSSSSSSSSSSo..
    ...oooooooooo...
    ................
    ................
''')


def spent_cupel():
    p = dict(CUPEL_SOAK[3])
    p.update({'S': '#A88454', 'o': '#6E5236'})
    return H.draw(SPENT_CUPEL, p)


texture('item/spent_cupel', spent_cupel, wrap=False)

# ================================================================================================ antimony

# stems (L lit, l, e their shaded right side) running up the block, two to a block, each barbed every four rows with
# branches running up and out to either side (m), shaded under (d), on bluish silver (b): a fern of crystals
def antimony_rows():
    rows = [['b'] * 16 for _ in range(16)]
    for stem, first in ((3, 2), (11, 0)):
        for y in range(16):
            rows[y][stem], rows[y][stem + 1], rows[y][(stem + 2) % 16] = 'L', 'l', 'e'
        for y0 in range(first, 16, 4):
            for t in range(3):
                for x in ((stem - 1 - t) % 16, (stem + 2 + t) % 16):
                    y = (y0 - t) % 16
                    rows[y][x] = 'm'
                    if rows[(y + 1) % 16][x] == 'b':
                        rows[(y + 1) % 16][x] = 'd'
    return [''.join(r) for r in rows]


ANTIMONY = antimony_rows()
ANTIMONY_COLOURS = {'b': '#A6AEBC', 'm': '#CDD3DD', 'd': '#8E96A6', 'L': '#D6DCE6', 'l': '#BCC3CF',
                    'e': '#8A92A2'}
texture('block/antimony_block', lambda: H.draw(ANTIMONY, ANTIMONY_COLOURS))

# ================================================================================================ the bismuth crystal

# the film's colours from the crystal's rim in: gold, amber, rose, magenta, violet, blue, teal, green-gold at its heart;
# each band a lit tone (on its upper and left sides) and its own
BISMUTH_BANDS = [('#E8C860', '#D4AE3E'), ('#E8A64E', '#D08A38'), ('#E07A9A', '#C85E82'), ('#C266C2', '#A84EAC'),
                 ('#8C74DA', '#6E5CC8'), ('#5E9AE4', '#4A80D0'), ('#4EBEC2', '#3AA4AC'), ('#92C878', '#76B062')]


def bismuth_crystal():
    letters = 'abcdefghijklmnop'
    palette = {}
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            d = min(x, y, 15 - x, 15 - y)
            band = min(d, len(BISMUTH_BANDS) - 1)
            # the band's outer pixel on its upper and left sides catches the light
            lit = (y == d and x < 15 - d) or (x == d and y < 15 - d)
            ch = letters[2 * band + (0 if lit else 1)]
            palette[ch] = BISMUTH_BANDS[band][0 if lit else 1]
            row += ch
        rows.append(row)
    return H.draw(rows, palette)


texture('block/bismuth_crystal', bismuth_crystal, colours=16, lone=0.25, wrap=False)
