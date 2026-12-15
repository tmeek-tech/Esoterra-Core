"""The pictures of the refinery leftovers (0.124.0, hand_drawn.py), the fourth stage of the goal of collecting every
element: the blocks of gallium, cadmium, indium and thallium, the vanadium button thermite leaves, the magnesium ribbon
that lights it, and the Thermite Crucible with what it holds at each step. gen_refinery.py writes their models,
recipes and text; the powders, crystals and sponges are gen_chem_items.py's.

The four metal blocks are one drawing in four palettes (hand_drawn's rule 8): a block cast and left to cool slowly,
framed by its edge, lit along its top and left and shaded along its bottom and right, its face showing the big grains
a soft metal sets in, each grain catching the light a little differently, as a galvanised sheet's spangle does. Gallium a
bluish silver; cadmium a plainer, whiter grey; indium the brightest silver; thallium a dull blue-grey, as it tarnishes
within hours of being cut.

The crucible is fire bricks laid in small courses, its rim their tops, its inside fired clay gone grey-brown with smoke.
What it holds: thermite, a grey powder flecked with the oxide's orange; burning, white-hot welling up in yellow cells;
glowing, the slag crusting over red-orange; spent, a pale glassy crust of alumina, cracked as it cooled.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the metal blocks

# h the frame's lit top and left, d its shaded bottom and right; a, b, c the grains, lit, plain and turned from the
# light; g where grains meet, drawn in the shaded grain's colour (darker lines between them read as cracks)
GRAIN_BLOCK = rows_of('''
    hhhhhhhhhhhhhhhd
    haaaaagbbbbbbbbd
    haaaaagbbbbbbbbd
    haaaaaagbbbbbbbd
    haaaaaagbbbbbbbd
    hgaaaaagggbbbbbd
    hcggaaaaacgbbbbd
    hcccgaaaaccggggd
    hccccgggccaaaaad
    hcccccbbgcaaaaad
    hccccbbbbgaaaaad
    hgcccbbbbgaaaaad
    hbgggbbbbbgaaaad
    hbbbbgbbbbbgaaad
    hbbbbbgbbbbgaaad
    dddddddddddddddd
''')

GRAIN_COLOURS = {
    # a bluish silver, as gallium sets
    'gallium': {'h': '#DCE2EA', 'a': '#CAD1DA', 'b': '#BAC2CC', 'c': '#ACB4BF', 'g': '#ACB4BF', 'd': '#929AA5'},
    # a plain, whiter grey with the faintest blue in it
    'cadmium': {'h': '#DADCDE', 'a': '#C8CBCE', 'b': '#BBBEC1', 'c': '#AEB1B5', 'g': '#AEB1B5', 'd': '#95989C'},
    # the brightest silver of the four
    'indium': {'h': '#EAECEF', 'a': '#DADDE1', 'b': '#CDD1D6', 'c': '#C1C5CB', 'g': '#C1C5CB', 'd': '#A7ACB3'},
    # a dull blue-grey, tarnished
    'thallium': {'h': '#BEC2C8', 'a': '#AAAEB5', 'b': '#9CA1A8', 'c': '#90959D', 'g': '#90959D', 'd': '#787D85'},
}

for _metal, _palette in GRAIN_COLOURS.items():
    texture(f'block/{_metal}_block', lambda p=_palette: H.draw(GRAIN_BLOCK, p))

# ================================================================================================ the vanadium button

# A button of vanadium as it comes out from under thermite's slag: a squat round of metal, its top (l) rough from the
# slag pressed on it (s pits), lit on its upper left (H h), its rounded side (m) going into shade (d) at the foot; the
# outline the fire brick's way, lighter on the upper left (p) than the lower right (o)
BUTTON = rows_of('''
    ................
    ................
    ................
    ................
    .....pppppp.....
    ...ppHHhhhhpp...
    ..pHHhhhlllllp..
    ..phhhllsllllmo.
    .phhllllllsllmo.
    .phllsllllllmmdo
    .pmllllllllmmddo
    .pmmmmllmmmmmddo
    ..ommmmmmmmmddo.
    ...oodddddddoo..
    .....oooooo.....
    ................
''')
BUTTON_COLOURS = {'H': '#E4E8EE', 'h': '#CFD5DD', 'l': '#BCC3CC', 's': '#A8AFB9', 'm': '#9DA4AE', 'd': '#878E98',
                  'p': '#61666E', 'o': '#4F535A'}
texture('item/vanadium_button', lambda: H.draw(BUTTON, BUTTON_COLOURS), wrap=False)

# ================================================================================================ magnesium ribbon

# A roll of magnesium ribbon lying on its side, as it's sold: its wound face (H h l) round the hole in the middle, the
# turns showing as fainter rings (k), its edge (m d) below, and the loose end (e f) drawn off to the lower right
RIBBON = rows_of('''
    ................
    ................
    ................
    ................
    .....pppppp.....
    ...ppHHHhhhpp...
    ..pHhkkkkkkhhp..
    ..pHkp....pklmo.
    ..phkp....pklmo.
    ..phlkoooookmmo.
    ..pmhlkkkkklmdo.
    ..pmmmmmmmmmddo.
    ...oddddddddooeo
    ....oooooooo.efo
    ..............fo
    ...............o
''')
RIBBON_COLOURS = {'H': '#F0F2F4', 'h': '#DCE0E4', 'l': '#C8CDD2', 'k': '#B4BAC0', 'm': '#A4AAB0', 'd': '#8E949A',
                  'e': '#D4D8DD', 'f': '#A2A8AE', 'p': '#666B71', 'o': '#53575D'}
texture('item/magnesium_ribbon', lambda: H.draw(RIBBON, RIBBON_COLOURS), wrap=False)

# ================================================================================================ the crucible

# its walls: the Fire Bricks block's bricks laid small, in courses two pixels high and five long, each brick in one of
# that block's three tones (h m d, k c b, r q p): its top row lighter, its right end darker, the joints (j) between,
# and laid half a brick over at each course. Until the first look in the game they were all one tone, and the walls read
# as oak planks. A course is 3 rows (2 brick, 1 joint): the body shows rows 6 to 12, two courses and the top of a
# third, the foot rows 13 to 15
CRUCIBLE_SIDE = rows_of('''
    bjrrrrpjhhhhdjkk
    bjqqqqpjmmmmdjcc
    jjjjjjjjjjjjjjjj
    hhhdjkkkkbjrrrrp
    mmmdjccccbjqqqqp
    jjjjjjjjjjjjjjjj
    pjhhhhdjkkkkbjrr
    pjmmmmdjccccbjqq
    jjjjjjjjjjjjjjjj
    kkkbjrrrrpjhhhhd
    cccbjqqqqpjmmmmd
    jjjjjjjjjjjjjjjj
    djkkkkbjrrrrpjhh
    djccccbjqqqqpjmm
    jjjjjjjjjjjjjjjj
    rrrpjhhhhdjkkkkb
''')
# the rim: the bricks' tops seen from above, a grid of them in the three tones with joints every six pixels both ways,
# so a one-pixel strip of it along any wall (rows 2 and 13, columns 2 and 13) shows bricks and joints
CRUCIBLE_TOP = rows_of('''
    HHHHHjkkkkkjrrrr
    hhhhmjccccbjqqqp
    hhhhmjccccbjqqqp
    hhhhmjccccbjqqqp
    mmmmmjbbbbbjpppp
    jjjjjojjjjjojjjj
    rrrrrjHHHHHjkkkk
    qqqqpjhhhhmjcccb
    qqqqpjhhhhmjcccb
    qqqqpjhhhhmjcccb
    pppppjmmmmmjbbbb
    jjjjjojjjjjojjjj
    kkkkkjrrrrrjHHHH
    ccccbjqqqqpjhhhm
    ccccbjqqqqpjhhhm
    bbbbbjpppppjmmmm
''')
# the bricks in the Fire Bricks block's own buff (art_workshop.FIRE_BRICK_COLOURS['buff'], copied, as importing that
# module would draw its textures again); the inside in its smoked clay
CRUCIBLE_COLOURS = {'H': '#DCC39E', 'h': '#D4B791', 'm': '#CCAC84', 'd': '#C1A17B', 'e': '#B79672',
                    'k': '#E5D1AC', 'c': '#D3B98E', 'b': '#C8AD84', 'a': '#BDA17B',
                    'r': '#D8BB9C', 'q': '#C8A486', 'p': '#BE9A7C', 'n': '#B38F73',
                    'j': '#A07E5E', 'o': '#967355'}


def _smoked(c, share=0.5, smoke=(0x3E, 0x33, 0x2C)):
    """A brick's colour smoked by the burns: a share of the way to soot's brown-black."""
    r, g, b, _ = H.colour(c)
    return '#%02X%02X%02X' % tuple(round(v + (w - v) * share) for v, w in zip((r, g, b), smoke))


# the inside: the same bricks and joints, the lining seen from within, smoked half way to soot by the burns (the walls'
# inner faces and the hollow's floor each show the part of it where they lie)
CRUCIBLE_INSIDE = CRUCIBLE_SIDE
CRUCIBLE_INSIDE_COLOURS = {k: _smoked(v) for k, v in CRUCIBLE_COLOURS.items()}
texture('block/thermite_crucible_side', lambda: H.draw(CRUCIBLE_SIDE, CRUCIBLE_COLOURS))
texture('block/thermite_crucible_top', lambda: H.draw(CRUCIBLE_TOP, CRUCIBLE_COLOURS))
texture('block/thermite_crucible_inside', lambda: H.draw(CRUCIBLE_INSIDE, CRUCIBLE_INSIDE_COLOURS))

# thermite poured in: the grey of the aluminium powder (g, lit l, shaded s) with the oxide's orange grains (o, r) in
# little clusters through it
THERMITE_CHARGE = rows_of('''
    gggllgggggsggggg
    gglllgooggssgggg
    ggglggorgggggllg
    gsggggggggglllgg
    sssgggggoogglggg
    gsgglggggrgggggs
    ggglllgggggggsss
    ggggllgggsgggggs
    googgggggssggggg
    gorggsgglggggoog
    gggggssglllgggrg
    ggllgggggllggggg
    glllggggggggsggg
    gglggoogggggsssg
    gggggrgggllggsgg
    ssgggggggllggggg
''')
THERMITE_CHARGE_COLOURS = {'l': '#BBB2A8', 'g': '#ACA398', 's': '#9C9388', 'o': '#D4893A', 'r': '#BC7230'}
texture('block/thermite_charge', lambda: H.draw(THERMITE_CHARGE, THERMITE_CHARGE_COLOURS))

# burning: white-hot (w) welling up in cells, ringed yellow (y) where they cool, orange (o) between them
THERMITE_BURNING = rows_of('''
    wwwwyoyywwwwwyoy
    wwwwyoywwwwwwyoy
    wwwyyoyywwwwyyoo
    yyyyooyyywwyyooo
    oooooooyyyyyoooy
    yyyyoooooyoooyyy
    wwwyyoyyoooyyyww
    wwwwyoywwyoywwww
    wwwwyoywwwyoywww
    wwwyyooyywyoyyww
    yyyyoooyyyyooyyy
    oooooyoooooooooo
    yyoyyyyyyoyyyyyo
    wyoywwwwyyoywwwy
    wyoywwwwwyoywwwy
    wyooywwwyyoyywwy
''')
THERMITE_BURNING_COLOURS = {'w': '#FFFBEA', 'y': '#FFE680', 'o': '#FFB648'}
texture('block/thermite_burning', lambda: H.draw(THERMITE_BURNING, THERMITE_BURNING_COLOURS))

# glowing: the slag crusting over (c) as it cools, still red-orange (r, o) in the cracks between the plates
THERMITE_GLOWING = rows_of('''
    cccccrcccccccocc
    ccccrrcccccccocc
    ccccroccccccoocc
    rrrrroocccccorrr
    ccccccorrrrrrccc
    cccccccocccccccc
    cccccccoccccccco
    occcccrroccccroo
    roorrrcccrrrrrcc
    ccccccccccccoccc
    ccccccccccccoccc
    rrcccccccccoorrr
    corrrccccccrcccc
    cccccooooorrcccc
    cccccocccccccccc
    cccccrcccccccccc
''')
THERMITE_GLOWING_COLOURS = {'c': '#C65A2C', 'r': '#E8823A', 'o': '#FFB04A'}
texture('block/thermite_glowing', lambda: H.draw(THERMITE_GLOWING, THERMITE_GLOWING_COLOURS))

# spent: the alumina slag set into a pale glassy crust (a plain, l lit), cracked (k) as it cooled, a little grey (g)
# where the burn's smoke settled on it
THERMITE_SLAG = rows_of('''
    aaaaakaaaaaaaaga
    aallakaaaaaaaaga
    aallkaaaaaaaggaa
    kkkkkaaaaaaagaak
    aaaaakkaaaaakkka
    aaaaaaakkkkkkaaa
    aagaaaakaaallaaa
    aggaaaakaaallaaa
    aaaaaakkaaaaaaaa
    kkkaakaaakkkkkaa
    aaakkaaaakaaakkk
    aaaaaaaaakaaaaaa
    aallaaaaakaaaagg
    aallaaakkkaaaaga
    aaaaakkaaakkaaaa
    aaaaakaaaaaakaaa
''')
THERMITE_SLAG_COLOURS = {'l': '#ECEAE4', 'a': '#DCD9D0', 'g': '#C6C2B8', 'k': '#ADA89E'}
texture('block/thermite_slag', lambda: H.draw(THERMITE_SLAG, THERMITE_SLAG_COLOURS))
