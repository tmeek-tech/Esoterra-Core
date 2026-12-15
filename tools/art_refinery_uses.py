"""The pictures of what stage 4's elements are for (0.125.0, hand_drawn.py): the Flow Cell of the vanadium flow
battery, and the germanium transistor from its crucible to its can. gen_refinery_uses.py writes their models, recipes
and text.

The Flow Cell is a stack of cells clamped between two steel end plates by four tie rods, set between two tanks: its
frames grey plastic, a plate a pixel each side of a seam, lit along their top and shaded along their foot; on the
front and back a sight glass over each half, steel-flanged, showing the electrolyte (card 43's pick). The glass shows
the real chemistry's colours, a fifth of the charge at a time: the negative side green (vanadium(III)), going teal and
slate to violet (vanadium(II)) as it charges; the positive side blue (vanadium(IV)), going teal and green to yellow
(vanadium(V)); smoky and dark with no electrolyte at all. The terminals on top are red for positive and blue for
negative, as Power Grid colours them.

Germanium is drawn as silicon is (art_silicon), one drawing in other colours (hand_drawn's rule 8): its boules and
dies in a warmer, darker grey than silicon's bluish one, P-type a touch warm and N-type a touch cool as silicon's are.
A dotted die has a bead of metal on its face, indium bright and lead-antimony dull; fired into a junction, the bead
has run out flat into a wider pool ringed where it wetted the germanium. The carbon crucible is the quartz one's shape
in baked carbon, and unbaked in the brown-black of coke and pitch. The transistor is the top-hat can of the 1950s: a
round nickel can on a flanged base, three legs under it, banded blue for NPN and red for PNP as Power Grid's BJTs are,
and on a circuit board the same can at a pixel to a board square, a dot of its colour on top.
"""
import art_silicon as S
import hand_drawn as H
from hand_drawn import rows_of, texture

OPTIONS = {}

# ================================================================================================ the Flow Cell

# its stack's front: six plates, each a lit column (b) and a plain one (c), lit along the top (a) and shaded along the
# foot (d e); over each half a sight glass's steel flange, a pixel wide round the glass the window part covers (g, never
# seen): lit along its top and left (L), a bolt's glint at its upper left corner (W), its top right and lower left
# corners half lit (s) and its foot and right side shaded (S), with its shadow on the plates under it (d e). From the
# front the negative half is on the left (columns 2-7) and the positive on the right (8-13); the model shows rows 3-14
STACK_FRONT = rows_of('''
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    abababababababab
    bcbcbcbcbcbcbcbc
    bcWLLLLsWLLLLsbc
    bcLggggSLggggSbc
    bcLggggSLggggSbc
    bcLggggSLggggSbc
    bcLggggSLggggSbc
    bcsSSSSSsSSSSSbc
    bcbedededededebc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    dededededededede
    dededededededede
''')
# its top: the plates' edges, lit along the front and shaded along the back
STACK_TOP = rows_of('''
    abababababababab
    abababababababab
    abababababababab
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    bcbcbcbcbcbcbcbc
    dededededededede
    dededededededede
    dededededededede
''')
STACK = {'a': '#B3B7BB', 'b': '#A1A5A9', 'c': '#8F9397', 'd': '#83878B', 'e': '#75797D', 's': '#8A939C',
         'S': '#5E666F', 'g': '#4F565E', 'L': '#AEB6BE', 'W': '#D2D8DE'}
texture('block/flow_cell_stack', lambda: H.draw(STACK_FRONT, STACK), wrap=False)
texture('block/flow_cell_stack_top', lambda: H.draw(STACK_TOP, STACK), wrap=False)

# An end plate of painted steel. Its top row is a tie rod's length (r); columns 0-1 the plate's front edge and top (L
# lit, m); columns 2-15, rows 1-14 its outer face, 14 square, in Create's depth: lit along its top and left (L) and
# shaded along its foot and right (d, k), a frame (l) with a domed nut at each corner where a tie rod comes through (W
# glint, n lit, N shade, m its shadow down and right), round a sunken panel (k) whose top and left lie in the frame's
# shadow (e) and whose foot and right catch the light (m); in its middle the electrolyte's port, a flange (L lit, l, d
# shaded) round its bore (x), casting its shadow (e) down and right. Its last row is spare
PLATE = rows_of('''
    rrrrrrrrrrrrrrrr
    LmLLLLLLLLLLLLLk
    LmLWnmlllllllWnd
    LmLnNmlllllllnNd
    LmLlmeeeeeeeelmd
    LmLllekkkkkkmlld
    LmLllekLLLlkmlld
    LmLllekLxxdemlld
    LmLllekLxxdemlld
    LmLllekldddemlld
    LmLllekkeeeemlld
    LmLllmmmmmmmmlld
    LmLWnmlllllllWnd
    LmLnNmlllllllnNd
    Lmkddddddddddddd
    mmmmmmmmmmmmmmmm
''')
PLATE_COLOURS = {'r': '#9BA3AB', 'W': '#CDD3D9', 'L': '#98A1AA', 'n': '#8C96A0', 'l': '#7A848E', 'm': '#69737D',
                 'k': '#5D6670', 'N': '#545D67', 'd': '#4F5861', 'e': '#454D56', 'x': '#373E46'}
texture('block/flow_cell_plate', lambda: H.draw(PLATE, PLATE_COLOURS), wrap=False)

# the terminals: a collar 2 pixels square, red (rows 0-1, its side then its top) and blue (rows 4-5): its side lit along
# its upper row and shaded below, its top lit to the upper left and shaded to the lower right; and the copper stud on
# it (rows 8-9, side then top)
TERMINALS = rows_of('''
    RRRr............
    qqrq............
    ................
    ................
    BBBb............
    ppbp............
    ................
    ................
    kK..............
    kK..............
    ................
    ................
    ................
    ................
    ................
    ................
''')
TERMINAL_COLOURS = {'R': '#E06A5C', 'r': '#C04E42', 'q': '#943A32', 'B': '#6A9AE0', 'b': '#4A78C4',
                    'p': '#35589A', 'K': '#F2B88E', 'k': '#C47E52'}
texture('block/flow_cell_terminals', lambda: H.draw(TERMINALS, TERMINAL_COLOURS), wrap=False, lone=0.5)

# the sight glasses: the negative half's (columns 3-6) and the positive half's (9-12), rows 6-9, each a pane of the
# electrolyte with the light across its upper left (h l) and its lower right in shade (G); the rest is the flange's
# steel, for the glass's sides
WINDOW = rows_of('''
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssshlggssHLjjsss
    ssslgggssLjjjsss
    sssggGGssjjJJsss
    sssgGGGssjJJJsss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
    ssssssssssssssss
''')
# by charge, 0 (no electrolyte) to 5 (full): the negative side's colour, then the positive side's
WINDOW_TINTS = [
    ('#59616A', '#59616A'),  # smoky glass, nothing behind it
    ('#3F8A4E', '#2E62C2'),  # flat: green vanadium(III), blue vanadium(IV)
    ('#3D7F73', '#2F86A6'),
    ('#4A6C94', '#4E9C6A'),
    ('#6357A5', '#A2AE3A'),
    ('#7A48AE', '#DDB82E'),  # full: violet vanadium(II), yellow vanadium(V)
]


def mix(a, b, t):
    ca, cb = H.colour(a), H.colour(b)
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(ca[:3], cb[:3]))


def scale(c, f):
    r, g, b, _ = H.colour(c)
    return '#%02X%02X%02X' % tuple(min(255, round(x * f)) for x in (r, g, b))


def window_colours(charge):
    negative, positive = WINDOW_TINTS[charge]
    out = {'s': STACK['s']}
    for (h, l, g, G), body in ((('h', 'l', 'g', 'G'), negative), (('H', 'L', 'j', 'J'), positive)):
        out[h] = mix(body, '#FFFFFF', .45)
        out[l] = mix(body, '#FFFFFF', .2)
        out[g] = body
        out[G] = scale(body, .78)
    return out


for _charge in range(len(WINDOW_TINTS)):
    texture(f'block/flow_cell_window_{_charge}', lambda c=_charge: H.draw(WINDOW, window_colours(c)), wrap=False,
            lone=0.5)

# ================================================================================================ germanium

# polished germanium: a plain grey, darker than silicon's and without the sky's blue in it
MIRROR = {'a': '#EDEDEC', 'b': '#C9C9C7', 'c': '#A5A5A2', 'd': '#888885', 'e': '#737370', 'p': '#58585A',
          'o': '#464648'}
EDGE = {'s': '#7C7C79', 'S': '#6C6C69'}
BOULE = {'a': '#E5E5E3', 'b': '#C3C3C0', 'c': '#A3A3A0', 'd': '#868683', 'e': '#72726F', 's': '#9A9790',
         'S': '#77746E', 'p': '#575759', 'o': '#454547'}

for _kind in ('p', 'n'):
    texture(f'item/{_kind}_type_germanium_boule',
            lambda k=_kind: H.draw(S.boule_cells(), S.wafer_colours(BOULE, k)), wrap=False)
    texture(f'item/{_kind}_type_germanium_die',
            lambda k=_kind: H.draw(S.die(k), dict(S.shift(MIRROR, *S.DIE_TINT[k]), **EDGE)), wrap=False)

# a bead of metal on the die's face, round: lit to its upper left (I i), shaded below (j), outlined (q) where it sits
BEAD = rows_of('''
    .qqqq.
    qIIiiq
    qIiijq
    qiijjq
    qijjjq
    .qqqq.
''')
# fired, the bead has run flat into a wider pool (u lit, v), ringed (w) where it wetted the germanium, and a lead (k)
# is fixed to it, running off the die
POOL = rows_of('''
    .........k
    ........k.
    .......k..
    ......k...
    .wwwwk....
    wuuuvw....
    wuuvvw....
    wuvvvw....
    wvvvvw....
    .wwww.....
''')
BEADS = {
    # indium: the brightest, whitest metal of the four
    'indium': {'I': '#F8F9FA', 'i': '#DDE0E4', 'j': '#B3B8BE', 'q': '#6E6F72', 'u': '#ECEEF1', 'v': '#CDD1D6',
               'w': '#808286', 'k': '#7F858C'},
    # lead hardened with antimony: a dull blue-grey
    'lead_antimony': {'I': '#C2C6CC', 'i': '#9DA2A9', 'j': '#7C818A', 'q': '#58595D', 'u': '#B2B7BE',
                      'v': '#959AA2', 'w': '#66686C', 'k': '#7F858C'},
}
# which die each metal goes on: indium dots an N die (a PNP junction), lead and antimony a P die (an NPN one)
DIE_FOR = {'indium': 'n', 'lead_antimony': 'p'}
JUNCTION_FOR = {'indium': 'pnp', 'lead_antimony': 'npn'}


def dotted(metal, pool=False):
    kind = DIE_FOR[metal]
    rows = H.lay(S.die(kind), POOL, 5, 1) if pool else H.lay(S.die(kind), BEAD, 5, 5)
    return H.draw(rows, dict(S.shift(MIRROR, *S.DIE_TINT[kind]), **EDGE, **BEADS[metal]))


for _metal in BEADS:
    texture(f'item/{_metal}_dotted_germanium_die', lambda m=_metal: dotted(m), wrap=False)
    texture(f'item/{JUNCTION_FOR[_metal]}_germanium_junction', lambda m=_metal: dotted(m, pool=True), wrap=False)

# the crucibles, the quartz one's drawing: baked carbon a dark grey with a faint sheen, and unbaked the brown-black of
# coke in pitch
CARBON = {'a': '#9A9DA3', 'b': '#7F8288', 'h': '#878A90', 'c': '#6D7076', 'd': '#5C5F65', 'e': '#4F5258',
          'i': '#45484E', 'j': '#5A5D63', 'p': '#3C3E43', 'o': '#323438'}
UNBAKED = {'a': '#8A8072', 'b': '#72695D', 'h': '#7C7366', 'c': '#665E53', 'd': '#574F46', 'e': '#4B443C',
           'i': '#423C35', 'j': '#544C43', 'p': '#3A352F', 'o': '#312D28'}
texture('item/carbon_crucible', lambda: H.draw(S.QUARTZ_CRUCIBLE, CARBON), wrap=False)
texture('item/unbaked_carbon_crucible', lambda: H.draw(S.QUARTZ_CRUCIBLE, UNBAKED), wrap=False)

# and as the Crystal Puller draws it inside (gen_refinery_uses' carbon_crucible partials): the quartz crucible's wall
# (art_silicon's QUARTZ_WALL) in carbon, a shade lighter than the graphite cup it stands in. Germanium melts at Hot,
# 938 C, where carbon glows a dull cherry orange, not the gold of silicon's Blazing pull, and its cup glows with it
CARBON_WALL = {'Q': '#7C7F85', 'q': '#696C72', 'k': '#5A5D63'}
CARBON_WALL_HOT = {'Q': '#F08A50', 'q': '#D9703C', 'k': '#BC5A2E'}
SUSCEPTOR_RED = {'S': '#E07C44', 's': '#C4642F', 't': '#A24D26'}
texture('block/crystal_puller_carbon', lambda: H.draw(S.QUARTZ_WALL, CARBON_WALL))
texture('block/crystal_puller_carbon_hot', lambda: H.draw(S.QUARTZ_WALL, CARBON_WALL_HOT))
texture('block/crystal_puller_susceptor_red', lambda: H.draw(S.SUSCEPTOR, SUSCEPTOR_RED))

# ------------------------------------------------------------------------------------------------ the transistor

# The can: its top an oval (T lit, t, u shaded), its side lit down the left (h), plain (m), shaded right (d), banded
# (B, b in shade) under its top, on a flanged base (F lit, f), three legs (k, K their cut ends) below; outlined p on
# its lit side and o on its shaded one
CAN = rows_of('''
    ................
    ................
    ......pppp......
    ....ppTTTTpp....
    ...pTTttttuuo...
    ...phTttttudo...
    ...pBBBBBBbbo...
    ...phmmmmmddo...
    ...phmmmmmddo...
    ...phmmmmmddo...
    ..pFFFFFFFFffo..
    ...oooooooooo...
    .....k..k..k....
    .....k..k..k....
    .....K..K..K....
    ................
''')
CAN_METAL = {'T': '#EEF0F2', 't': '#D6DADE', 'u': '#BBC0C5', 'h': '#D2D6DA', 'm': '#B6BBC0', 'd': '#969BA1',
             'F': '#C9CDD1', 'f': '#9EA3A9', 'k': '#C9875A', 'K': '#A06A44', 'p': '#5E6166', 'o': '#4B4E53'}
BANDS = {'npn': {'B': '#4A72C8', 'b': '#3A5AA0'}, 'pnp': {'B': '#C8524A', 'b': '#A0403A'}}
for _type, _band in BANDS.items():
    texture(f'item/germanium_{_type}_transistor', lambda b=_band: H.draw(CAN, dict(CAN_METAL, **b)), wrap=False,
            lone=0.3)

# On a circuit board, at a board square to a pixel (models/component/germanium_*.json): the can's side (columns 0-3,
# rows 0-3) lit to the left, banded; its top (4-7) with a dot of its colour; the flanged base (8-11 its top, rows 4 of
# 0-3 its edge) and a leg (12, rows 0-1)
BOARD = rows_of('''
    hmmdTttuFFFfk...
    BBBbtBbuFFFfk...
    hmmdtbbuFFff....
    hmmduuuuFfff....
    FFff............
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
''')
for _type, _band in BANDS.items():
    texture(f'block/component/germanium_{_type}', lambda b=_band: H.draw(BOARD, dict(CAN_METAL, **b)), wrap=False,
            lone=0.5)
