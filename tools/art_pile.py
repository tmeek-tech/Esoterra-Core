"""The pictures of the graphite pile (0.132.0, hand_drawn.py), the tenth stage of the goal of collecting every element:
the graphite and the fuel channel's faces, the control rods, the vitrified waste, the carbon blanks, the slugs, targets
and sources, technetium's bars, polonium's bead, the platinum disc and its films, and the buttons. gen_pile.py writes
their models, recipes and text; the fluorides, charges, salts and powders are gen_chem_items.py's, the zirconium sheet
and the silver-indium-cadmium ingot Create's own drawing (gen_pile), the liquors gen_fluids'.

Graphite is a dark steel grey with a faint sheen, never black. A pile was stacked of machined bars, so a block of it is
four bars across, laid like a log: along its sides the bars run the way the block lies, their joints staggered, and at
its ends their square ends show. A fuel channel is the same block bored through its middle and lined with an aluminium
tube, whose bore shows what the line holds there: dark and empty, the bright end of a slug's aluminium can, a spent
slug's can dulled brown by its heat, a target's can with its blue band, a source's steel capsule with its yellow mark,
or the fire, orange and yellow.

A control rod is a steel sheath with the absorber showing through a window in each length of it: boron carbide a dark
grey, cadmium a bluish silver, silver-indium-cadmium a bright warm silver, hafnium a steel grey a little lighter than
the sheath. Vitrified waste is a dark amber glass, glossy, with darker streaks where it flowed.

The slugs, targets and their irradiated cans are one drawing (a can lying corner to corner) in different palettes:
aluminium bright, zirconium a cooler, darker silver, spent cans dulled to a brown grey with a blue heat tint. The
sources are small steel capsules stood upright, their caps the colour of what is inside. Polonium's bead is radium's,
silver, in a halo of the blue its rays light the air with; einsteinium's film glows the same blue on its disc.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture
from art_refinery import BUTTON
from art_uranium import BEAD, _VANADIUM, _cast
from art_hard_metals import PRESSED_BAR, SINTERED_BAR

# ================================================================================================ graphite

# Dark and satin, as reactor graphite is (0.139.0, for Taran's "the pile is still just a big grey box"): a dark grey
# with lit edges and a sheen, never near-black (VISUAL_STYLE's black materials)
GRAPHITE = {'H': '#767A80', 'e': '#6C7076', 'h': '#62666C', 'g': '#686C72', 'b': '#515559', 'c': '#4C5054',
            'm': '#414448', 'd': '#36393D'}

# Along the block: four bars side by side (each lit down its left, shaded down its right), alternately a shade apart,
# each joined end to end once in the block's length (d the joint's shadow, H h the next bar's lit end), the joints
# staggered; a faint sheen (g) down some of them. The texture's up is the block's axis. Four looks, so a pile's face
# doesn't read as a grid (VISUAL_STYLE's surfaces): each look its bars' shades, joints and sheen of its own


def _bars(bodies, joints, sheen):
    """A side of four bars: their bodies (b or c), the row each is joined at, and (bar, first row, last row) of
    sheen."""
    rows = []
    for y in range(16):
        row = ''
        for i, body in enumerate(bodies):
            if y == joints[i]:
                row += 'dddd'
            elif y == (joints[i] + 1) % 16:
                row += 'Hhh' + body
            else:
                lit = any(bar == i and a <= y <= b for bar, a, b in sheen)
                row += 'h' + ('g' if lit else body) + body + 'm'
        rows.append(row)
    return rows


GRAPHITE_SIDES = [
    _bars('bcbc', (11, 3, 14, 7), ((1, 5, 7), (2, 9, 13))),
    _bars('cbcb', (6, 13, 1, 9), ((3, 2, 6),)),
    _bars('bccb', (4, 9, 15, 2), ((0, 8, 11), (2, 4, 7))),
    _bars('cbbc', (14, 5, 10, 0), ((1, 9, 12),)),
]
GRAPHITE_SIDE = GRAPHITE_SIDES[0]

# At its ends: the bars' square ends, four by four, each lit along its top and left and shaded along its bottom and
# right (e its lit corner, d where four meet), each a shade or the other with no pattern to it, so a face of them
# doesn't read as a chequerboard; in each look one or two ends catch the light (g) where the saw left them smoother


def _ends(bodies, smooth):
    """The ends of sixteen bars: their bodies, b or c, row by row, and the ends that catch the light."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(4):
            j = y % 4
            body = bodies[(y // 4) * 4 + x]
            if (x, y // 4) in smooth and j in (1, 2):
                body = 'g'
            row += ('ehhm', 'h' + body + body + 'm', 'h' + body + body + 'm', 'mmm' + ('d' if x % 2 == y // 4 % 2 else 'm'))[j]
        rows.append(row)
    return rows


GRAPHITE_ENDS = [_ends('bbcbcbbccbcbbccb', ((1, 2),)), _ends('cbbcbccbbcbcbbcc', ((2, 1),)),
                 _ends('bcbbccbcbbccbcbb', ((0, 3), (3, 0))), _ends('cbcbbbccbccbcbbc', ((2, 3),))]
GRAPHITE_END = GRAPHITE_ENDS[0]
for _look in range(4):
    _tail = '' if _look == 0 else f'_{_look + 1}'
    texture(f'block/graphite_block{_tail}', lambda look=_look: H.draw(GRAPHITE_SIDES[look], GRAPHITE))
    texture(f'block/graphite_block_end{_tail}', lambda look=_look: H.draw(GRAPHITE_ENDS[look], GRAPHITE))

# ================================================================================================ the fuel channel

# The bore through the middle four bars: its aluminium lining's lip (R lit, r, q shaded) round the opening (o), which
# is open (0.139.0): the model sets the bore three pixels deep behind it, its far end showing what the line holds there
# and its lining down its sides. Its corners keep the bars' ends
BORE = rows_of('''
    ..RRrr..
    .Rooooq.
    Rooooooq
    Rooooooq
    rooooooq
    rooooooq
    .qooooq.
    ..qqqq..
''')
LINING = {'R': '#C8CCD0', 'r': '#A8ACB0', 'q': '#8A8E92'}


def _halo():
    """The graphite just round the lip, beside it and not diagonally: (x, y) on the end."""
    lip = {(x + 4, y + 4) for y, row in enumerate(BORE) for x, ch in enumerate(row) if ch != '.'}
    out = set()
    for x, y in lip:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (x + dx, y + dy) not in lip:
                out.add((x + dx, y + dy))
    return out


def channel_end(lit):
    """The end of a channel, its bore open: lit, the graphite round the lip catches the bore's light (G its lit
    tones, F its shaded ones)."""
    rows = [list(r) for r in H.swap(H.lay(GRAPHITE_END, BORE, 4, 4), {'o': '.'})]
    if lit:
        for x, y in _halo():
            rows[y][x] = 'G' if rows[y][x] in 'Hhgb' else 'F'
    return [''.join(r) for r in rows]


# Inside the bore (the model takes the far end from columns and rows 5 to 10, the walls from rows 0 to 2 of the same
# columns): the far end (1 upper left, 2, 3 lower right, 4 the middle) shows what the line holds there; the lining
# down the walls is lit at the lip (A) and shaded deeper in (a, z). A target's can has a blue band (k) round its end
FAR_END = rows_of('''
    111122
    111222
    114423
    124433
    222333
    223333
''')
TARGET_END = rows_of('''
    1kkkk2
    1k22k2
    k2442k
    k2443k
    2k33k3
    2kkkk3
''')
WALLS = ['AAAAAA', 'aaaaaa', 'zzzzzz']


def inside(far):
    return H.lay(H.lay(['.' * 16] * 16, WALLS, 5, 0), far, 5, 5)


INSIDE = {
    # a deep hole: its far wall (lower right) catches the light
    'empty': {'1': '#3E4145', '2': '#45484C', '3': '#55585D', '4': '#45484C'},
    # a slug's can: aluminium, lit at its upper left, its end cap welded in the middle
    'slug': {'1': '#C2C6CA', '2': '#ADB1B5', '3': '#989CA0', '4': '#8A8E92'},
    # a spent slug's: dulled brown by its heat, a blue tint at its middle
    'spent': {'1': '#948A7E', '2': '#82786C', '3': '#6E665C', '4': '#6E7482'},
    # a target's: aluminium with its blue band
    'target': {'1': '#C2C6CA', '2': '#ADB1B5', '3': '#989CA0', '4': '#8A8E92', 'k': '#6A8CB4'},
    # a source's steel capsule, its yellow mark in the middle
    'source': {'1': '#A6A8AA', '2': '#929496', '3': '#7E8082', '4': '#E2C04A'},
}
# the lining down the bore, in its shade
WALL = {'A': '#7E8286', 'a': '#62666A', 'z': '#4E5256'}

# A running pile lights its bores (0.139.0, as Taran asked for a pile more fun to watch): blue, the blue the polonium
# heater's rays light the air with, faint where the flux is low and filling the bore where it is high, brightest deep
# in; and a can past 525 C glows in the colours of heat, dull red, cherry, then orange (VISUAL_STYLE's Heat and light),
# hottest at its middle. A pile's graphite runs a few hundred degrees, so only a hot zirconium can, or a pile running
# away, glows. The heat glow is the can's own and outshines the blue on it; the walls take both
GLOW_BLUE = {1: '#4C6AAE', 2: '#5C84D6', 3: '#7AA6F2'}
GLOW_SHARE = {1: 0.5, 2: 0.68, 3: 0.82}
HEAT_RED = {1: ('#8A3A28', '#A4503A'), 2: ('#B8482E', '#D8643A'), 3: ('#E2803E', '#FFC266')}
HEAT_SHARE = {1: 0.7, 2: 0.82, 3: 0.92}
# the walls, by depth: the lip, then deeper in
DEPTH = {'A': 0.6, 'a': 0.8, 'z': 1.0}


def mix(a, b, t):
    ca, cb = H.colour(a), H.colour(b)
    return '#%02X%02X%02X' % tuple(round(x + (y - x) * t) for x, y in zip(ca[:3], cb[:3]))


def inside_colours(load, glow, heat):
    """The bore's palette with the line holding load, its flux at glow (0 to 3) and its can at heat (0 to 3)."""
    out = {}
    for letter, c in INSIDE[load].items():
        if heat:
            c = mix(c, HEAT_RED[heat][1 if letter == '4' else 0], HEAT_SHARE[heat])
        if glow:
            c = mix(c, GLOW_BLUE[glow], GLOW_SHARE[glow] * (0.1 if heat else 1))
        out[letter] = c
    for letter, c in WALL.items():
        if heat:
            c = mix(c, HEAT_RED[heat][0], 0.35 * HEAT_SHARE[heat] * DEPTH[letter])
        if glow:
            c = mix(c, GLOW_BLUE[glow], GLOW_SHARE[glow] * DEPTH[letter])
        out[letter] = c
    return out


def end_colours(glow, heat):
    """The end's palette: the lip and the graphite round it lit by the bore; a hot can's graphite glows as the pile's
    does (its can is never much hotter than the graphite round it)."""
    out = dict(graphite_colours(heat) if heat else GRAPHITE, **LINING, G=GRAPHITE['h'], F=GRAPHITE['m'])
    for letter in 'RrqGF':
        c = out[letter]
        lip = letter in 'Rrq'
        if heat:
            c = mix(c, HEAT_RED[heat][0], (0.3 if lip else 0.18) * HEAT_SHARE[heat])
        if glow:
            c = mix(c, GLOW_BLUE[glow], (0.55 if lip else 0.35) * GLOW_SHARE[glow])
        out[letter] = c
    return out


for _glow in range(4):
    for _heat in range(4):
        texture(f'block/fuel_channel_end_glow{_glow}_heat{_heat}',
                lambda g=_glow, h=_heat: H.draw(channel_end(g or h), end_colours(g, h)))
        for _load in INSIDE:
            texture(f'block/fuel_channel_inside_{_load}_glow{_glow}_heat{_heat}',
                    lambda l=_load, g=_glow, h=_heat: H.draw(inside(TARGET_END if l == 'target' else FAR_END),
                                                             inside_colours(l, g, h)), wrap=False)
# the fire: the slug burning white-yellow at its heart, orange to red at its edge, the lining glowing, hottest deep in,
# and the graphite round the lip lit orange
texture('block/fuel_channel_inside_burning', lambda: H.draw(inside(FAR_END), {
    '1': '#FFD46A', '2': '#FFA040', '3': '#E2662C', '4': '#FFF0B8', 'A': '#B2522E', 'a': '#D06A38', 'z': '#E8864A'}),
        wrap=False)
texture('block/fuel_channel_end_burning', lambda: H.draw(channel_end(True), dict(
    GRAPHITE, R='#E8864A', r='#D06A38', q='#B2522E', G=mix(GRAPHITE['h'], '#FF963C', 0.33),
    F=mix(GRAPHITE['m'], '#FF963C', 0.25))))

# ================================================================================================ hot graphite

# A pile run hot glows on its outside (0.139.0, GraphiteBlock): past 525 C dull red, past 700 cherry, past 900 orange,
# the colours of heat as a can's. One shade of bar (b) glows brightest, toward the heat's bright colour, and the
# joints as much toward its dull one; the other shade (c) and the bars' lit edges only a little, so the glow comes out
# patchy, as embers, and not as a grid of bright joints (which read as a waffle, or brick, across a whole face). The
# block (GraphiteBlock.glowAt) glows a step less toward a face's edges, so a face glows from its middle out
GRAPHITE_GLOWS = {1: 0.35, 2: 0.5, 3: 0.7}  # the b bars, toward the heat's bright colour, and the joints (m d)
GRAPHITE_WARMS = {1: 0.08, 2: 0.15, 3: 0.25}  # the c bars
GRAPHITE_EDGES = {1: 0.12, 2: 0.2, 3: 0.32}  # the bars' lit edges and ends (H e h g)


def graphite_colours(heat):
    glow, warm, edge = GRAPHITE_GLOWS[heat], GRAPHITE_WARMS[heat], GRAPHITE_EDGES[heat]
    dull, bright = HEAT_RED[heat]
    return {k: mix(c, dull, glow) if k in 'md' else mix(c, bright, glow) if k == 'b' else
            mix(c, dull, warm) if k == 'c' else mix(c, dull, edge) for k, c in GRAPHITE.items()}


for _look in range(4):
    _tail = '' if _look == 0 else f'_{_look + 1}'
    for _heat in (1, 2, 3):
        texture(f'block/graphite_block{_tail}_heat{_heat}',
                lambda look=_look, h=_heat: H.draw(GRAPHITE_SIDES[look], graphite_colours(h)))
        texture(f'block/graphite_block_end{_tail}_heat{_heat}',
                lambda look=_look, h=_heat: H.draw(GRAPHITE_ENDS[look], graphite_colours(h)))

# ================================================================================================ the nozzles

# A line's open end wears a flanged nozzle (0.139.0, for Taran's "the pile is still just a big grey box"), drawn as
# VISUAL_STYLE's heavy simple hardware: a steel plate twelve pixels across bolted to the face at its four corners, an
# aluminium tube four pixels long, and a steel ring round its mouth. The model (gen_pile.nozzle_model) takes each
# piece's front where it lies, drawn as seen from in front of it, and its sides from a strip by how deep they are,
# along a row where the strip runs across the face and down a column where it runs up it. Steel is dark and cool, as
# Create's girder; its bolts are domed heads lit at the upper left, their shadows down and to the right
STEEL_PLATE = {'L': '#8E8C8E', 'l': '#7C7A7B', 'S': '#626367', 's': '#55565A', 'd': '#46474B', 'D': '#38383D',
               'B': '#B0AEAE', 'k': '#2F2F34'}
# the flange: its front (2 to 13), its edge along row 0 and down column 0
FLANGE = rows_of('''
    ssssssssssssssss
    ................
    s.BlLLLLLLLLBl..
    s.lkdlllllllld..
    s.LdSSSSSSSSSd..
    s.LS........Sd..
    s.LS........Sd..
    s.LS........Sd..
    s.LS........Sd..
    s.LS........Sd..
    s.LS........Sd..
    s.LSSSSSSSSSSd..
    s.BlssssssssBl..
    s.lkDdddddddlk..
    ................
    ................
''')
# the ring round the mouth: its front where it lies (rows 3 and 4, 11 and 12; columns 3 and 4, 11 and 12), its
# corners cut, lit at its outer edge above and to the left and at its inner edge below and to the right; its edge
# along row 15 and down column 0, its back (in the shadow of itself) along row 14
RING = rows_of('''
    ................
    ................
    ................
    s...LLLLLLLL....
    s...SSSSSSSS....
    s..LS......ld...
    s..LS......ld...
    s..LS......ld...
    s..LS......ld...
    s..LS......ld...
    s..LS......ld...
    s...llllllll....
    s...dddddddd....
    s...............
    DDDDDDDDDDDDDDDD
    ssssssssssssssss
''')
# the tube, bright aluminium in bands across it, lit left of its middle, the band just under the ring in its shadow:
# rows 0 to 3 from the ring to the flange, and the same down columns 0 to 3 (its width down rows 4 to 11)
TUBE = {'A': '#EEF2F6', 'a': '#CCD3DA', 'm': '#AEB6C0', 'n': '#929BA6', 'o': '#7E8792'}
_TUBE_ACROSS = 'oooonmaAamnnoooo'
_TUBE_SHADE = {'A': 'a', 'a': 'm', 'm': 'n', 'n': 'o', 'o': 'o'}


def _tube():
    rows = [[_TUBE_SHADE[c] if depth == 0 else c for c in _TUBE_ACROSS] for depth in range(4)]
    rows += [['.'] * 16 for _ in range(12)]
    for depth in range(4):
        for across in range(4, 12):
            c = _TUBE_ACROSS[across]
            rows[across][depth] = _TUBE_SHADE[c] if depth == 0 else c
    return [''.join(r) for r in rows]


texture('block/fuel_channel_flange', lambda: H.draw(FLANGE, STEEL_PLATE), wrap=False)
texture('block/fuel_channel_nozzle', lambda: H.draw(RING, STEEL_PLATE), wrap=False)
texture('block/fuel_channel_tube', lambda: H.draw(_tube(), TUBE), wrap=False)

# Down the nozzle's bore, the mouth to the face (rows 0 to 5 across columns 5 to 10, and the same down columns 0 to 5):
# the ring, the tube, the flange; in the shade of the tube when the line is cold, and lit by the bore's blue when it
# runs, the more the deeper, though less than the bore itself, or by the fire
_LINED = 'RTTttF'


def _lining():
    rows = [['.'] * 16 for _ in range(16)]
    for depth, c in enumerate(_LINED):
        for across in range(5, 11):
            rows[depth][across] = rows[across][depth] = c
    return [''.join(r) for r in rows]


NOZZLE_LINING = {'R': '#4E4F53', 'T': '#7A818A', 't': '#69707A', 'F': '#45464A'}
NOZZLE_DEPTH = {'R': 0.3, 'T': 0.4, 't': 0.48, 'F': 0.56}
for _glow in range(4):
    texture(f'block/fuel_channel_nozzle_glow{_glow}', lambda g=_glow: H.draw(_lining(), {
        k: mix(c, GLOW_BLUE[g], GLOW_SHARE[g] * NOZZLE_DEPTH[k]) if g else c for k, c in NOZZLE_LINING.items()}),
        wrap=False)
texture('block/fuel_channel_nozzle_burning', lambda: H.draw(_lining(), {
    'R': '#8E4A30', 'T': '#B45A34', 't': '#C2643A', 'F': '#CC6E3C'}), wrap=False)

# ================================================================================================ control rods

# A length of rod (the model shows columns 2 to 13): the steel sheath (L lit down its left, S, D shaded down its
# right), a lit band (B) and a seam (K) where each length of sheath meets the next, and between them a window the
# absorber shows through (A lit along its top, a, z shaded along its bottom and right). Two lengths a block
ROD_SIDE = rows_of('''
    SSBBBBBBBBBBBBSS
    SSLSSSSSSSSSSDSS
    SSLSAAAAAAAAzDSS
    SSLSAaaaaaaazDSS
    SSLSAaaaaaaazDSS
    SSLSAaaaaaaazDSS
    SSLSzzzzzzzzzDSS
    SSKKKKKKKKKKKKSS
    SSBBBBBBBBBBBBSS
    SSLSSSSSSSSSSDSS
    SSLSAAAAAAAAzDSS
    SSLSAaaaaaaazDSS
    SSLSAaaaaaaazDSS
    SSLSAaaaaaaazDSS
    SSLSzzzzzzzzzDSS
    SSKKKKKKKKKKKKSS
''')
# Its end (the model shows columns and rows 2 to 13): the sheath's ring round the absorber's core
ROD_END = rows_of('''
    SSSSSSSSSSSSSSSS
    SSSSSSSSSSSSSSSS
    SSBBBBBBBBBBBBSS
    SSBLLLLLLLLLLDSS
    SSBLAAAAAAAazDSS
    SSBLAaaaaaaazDSS
    SSBLAaaaaaaazDSS
    SSBLAaaaaaaazDSS
    SSBLAaaaaaaazDSS
    SSBLAaaaaaaazDSS
    SSBLAaaaaaaazDSS
    SSBLzzzzzzzzzDSS
    SSBDDDDDDDDDDDSS
    SSKKKKKKKKKKKKSS
    SSSSSSSSSSSSSSSS
    SSSSSSSSSSSSSSSS
''')
SHEATH = {'B': '#9EA2A8', 'L': '#8E9298', 'S': '#7E8288', 'D': '#6A6E74', 'K': '#5A5E64'}
ABSORBERS = {
    'boron_carbide': {'A': '#6A6E76', 'a': '#5A5E66', 'z': '#4E5258'},
    'cadmium': {'A': '#C2CAD6', 'a': '#A8B0BC', 'z': '#8E96A2'},
    'silver_indium_cadmium': {'A': '#E8E6E0', 'a': '#CECCC6', 'z': '#B0AEA8'},
    'hafnium': {'A': '#A4A8AE', 'a': '#94989E', 'z': '#82868C'},
}
for _kind, _absorber in ABSORBERS.items():
    texture(f'block/{_kind}_control_rod_side', lambda a=_absorber: H.draw(ROD_SIDE, dict(SHEATH, **a)))
    texture(f'block/{_kind}_control_rod_end', lambda a=_absorber: H.draw(ROD_END, dict(SHEATH, **a)))

# ================================================================================================ vitrified waste

# Glass as dark as real vitrified waste is, a brown so deep it reads black at a glance but never is, cast as a block:
# its edge lit along the top and left (F) and shaded along the bottom and right (f), its body (b) with the flow it set
# in a shade lighter (c) and darker (d), and the long glints vanilla's glass has on the slant (G g)
_VITRIFIED_BODY = [
    'bbbbbbbbbccbbb',
    'bbbbbgbbbcccbb',
    'bbbbGgbbbbccbb',
    'bbbGgbbbbbbccb',
    'bbGgbbbbbbbbcc',
    'bggbbbbbddbbbc',
    'bbbbbbbdddbbbb',
    'cbbbbbddbbbbbb',
    'ccbbbddbbbbbbb',
    'bccbbdbbbbbbbg',
    'bbccbbbbbbbbGg',
    'bbbccbbbbbbGgb',
    'bbbbccbbbbggbb',
    'bbbbbccbbbbbbb',
]
VITRIFIED = ['F' * 15 + 'f'] + ['F' + row + 'f' for row in _VITRIFIED_BODY] + ['F' + 'f' * 15]
texture('block/vitrified_waste', lambda: H.draw(VITRIFIED, {
    'F': '#5A4E40', 'f': '#3A3229', 'b': '#463C32', 'c': '#4E4336', 'd': '#3F362D', 'g': '#8A785E',
    'G': '#B8A482'}))

# ================================================================================================ the carbon blanks

# A blank: a short square bar seen from above and in front, its top (T) lit, its front (F) and its end (E) shaded
BLANK = rows_of('''
    ................
    ................
    ................
    ................
    .....ooooooooo..
    ....oTTTTTTTTEo.
    ...oTTTTTTTTEEo.
    ..oFFFFFFFFFEEo.
    ..oFFFFFFFFFEEo.
    ..oFfFFFFFFFEEo.
    ..oFFFFFFfFFEo..
    ..oFFFFFFFFFo...
    ...ooooooooo....
    ................
    ................
    ................
''')
texture('item/green_carbon_blank', lambda: H.draw(BLANK, {
    'T': '#6E6A66', 'F': '#5A5652', 'f': '#666260', 'E': '#4E4A48', 'o': '#3E3B39'}), wrap=False)
texture('item/baked_carbon_blank', lambda: H.draw(BLANK, {
    'T': '#8A8886', 'F': '#747270', 'f': '#7E7C7A', 'E': '#62605E', 'o': '#4A4846'}), wrap=False)

# ================================================================================================ slugs and targets


def can(band=False, broken=False):
    """
    A can lying corner to corner, lower left to upper right as vanilla's tools lie: five pixels across, lit along its
    upper left side (h l), shaded along its lower right (m d), its upper right end a cap (e E), outlined (o). A target's
    has a band (K k) round its middle. A burnt slug's has swollen as its uranium burnt to oxide, split down its length
    and lost its cap: the oxide (x, y lit grains, z) shows in the split, spills from its open end and lies in a heap
    below it.
    """
    rows = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            across = x + y - 15
            along = x - y
            width = 4 if broken and 0 <= along <= 8 else 3
            # its ends rounded: no corner standing out past its sides
            if abs(across) > width or abs(along) > 10 or abs(along) + abs(across) > 12:
                continue
            if broken and along >= 9:
                # the open end: oxide where the cap was, ragged
                if abs(across) <= 1 or (across == 2 and along == 9):
                    rows[y][x] = 'x' if (x + y) % 2 else 'y'
                continue
            edge = abs(across) == width or abs(along) >= 9
            if edge:
                rows[y][x] = 'o'
                continue
            if broken and along >= 2 and -1 <= across <= 0:
                ch = 'x' if (x * 3 + y) % 4 else 'y'
            elif broken and along >= 2 and across == -2:
                ch = 'h'
            elif along >= 7 and not broken:
                ch = 'e' if across < 1 else 'E'
            elif band and abs(along) <= 1:
                ch = 'K' if across < 0 else 'k'
            else:
                ch = {-3: 'h', -2: 'h', -1: 'l', 0: 'b', 1: 'm', 2: 'd', 3: 'd'}[across]
            rows[y][x] = ch
    if broken:
        for x, y in ((12, 9), (13, 9), (13, 8), (11, 10), (14, 8)):
            rows[y][x] = 'z' if (x + y) % 2 else 'x'
    return [''.join(r) for r in rows]


CAN = can()
BANDED = can(band=True)
BURST = can(broken=True)
ALUMINIUM = {'h': '#E2E5E8', 'l': '#CDD1D5', 'b': '#B8BCC0', 'm': '#A2A6AA', 'd': '#8C9094', 'e': '#D6DADE',
             'E': '#BCC0C4', 'o': '#5C6064'}
ZIRCONIUM = {'h': '#D4D6D8', 'l': '#BEC1C4', 'b': '#A8ABAF', 'm': '#93969A', 'd': '#7E8185', 'e': '#C8CACC',
             'E': '#AEB1B4', 'o': '#54575A'}
SPENT = {'h': '#A89E92', 'l': '#968C80', 'b': '#847A70', 'm': '#72695F', 'd': '#625A52', 'e': '#8C909C',
         'E': '#767A86', 'o': '#4E4844'}
OXIDE = {'x': '#56553F', 'y': '#74725A', 'z': '#646349'}
texture('item/fuel_slug', lambda: H.draw(CAN, ALUMINIUM), wrap=False)
texture('item/zirconium_fuel_slug', lambda: H.draw(CAN, ZIRCONIUM), wrap=False)
texture('item/spent_fuel_slug', lambda: H.draw(CAN, SPENT), wrap=False)
texture('item/burnt_fuel_slug', lambda: H.draw(BURST, dict(SPENT, **OXIDE)), wrap=False)
# each target's band the colour of what is inside: bismuth's iridescent pink, plutonium's olive, curium's pale
BANDS = {'bismuth': ('#D8A8C8', '#B48AA6'), 'plutonium': ('#9C9060', '#807448'), 'curium': ('#E6E4D2', '#C6C4B0')}
for _target, (_lit, _shade) in BANDS.items():
    texture(f'item/{_target}_target', lambda a=_lit, b=_shade: H.draw(BANDED, dict(ALUMINIUM, K=a, k=b)),
            wrap=False)
    texture(f'item/irradiated_{_target}_target', lambda a=_lit, b=_shade: H.draw(BANDED, dict(SPENT, K=a, k=b)),
            wrap=False)

# ================================================================================================ the sources

# A steel capsule stood on end: its cap (C lit, c) and the band below it (k) the colour of what is sealed inside, its
# side lit down the left (H h), shaded down the right (m d)
CAPSULE = rows_of('''
    ................
    ................
    .....oooooo.....
    ....oCCCCcco....
    ....okkkkkko....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....oHhhlmmo....
    ....ohhllmdo....
    .....oooooo.....
    ................
    ................
''')
STEEL = {'H': '#C8CACC', 'h': '#B0B2B4', 'l': '#9A9C9E', 'm': '#848688', 'd': '#6E7072', 'o': '#4E5052'}
CAPS = {'radium_beryllium_source': ('#DCE8F6', '#B8C8DC', '#9AAAC0'),
        'americium_beryllium_source': ('#ECD4D0', '#D0B4B0', '#B49894'),
        'californium_source': ('#A8DCB4', '#84BC92', '#6A9E78')}
for _source, (_top, _shade, _band) in CAPS.items():
    texture(f'item/{_source}', lambda t=_top, s=_shade, b=_band: H.draw(CAPSULE, dict(STEEL, C=t, c=s, k=b)),
            wrap=False)

# ================================================================================================ technetium

# art_hard_metals' bars in technetium's silver grey: pressed powder matte with its grains, sintered bright
texture('item/pressed_technetium_bar', lambda: H.draw(PRESSED_BAR, {
    'p': '#62666C', 'h': '#9A9EA4', 'g': '#ACB0B6', 'm': '#80848A', 'o': '#50545A'}), wrap=False)
texture('item/technetium_bar', lambda: H.draw(SINTERED_BAR, {
    'p': '#5E6268', 'H': '#E0E2E6', 'h': '#BABEC4', 'm': '#90949C', 'o': '#4E5258'}), wrap=False)

# ================================================================================================ polonium

# radium's bead, a cooler silver, in a ring of the faint blue its rays light the air round it with (g)
_GLOW = rows_of('''
    ................
    ................
    ................
    ......gggg......
    ....gg....gg....
    ...g........g...
    ..g..........g..
    ..g..........g..
    ..g..........g..
    ..g..........g..
    ..g..........g..
    ...g........g...
    ....gg....gg....
    ......gggg......
    ................
    ................
''')
texture('item/polonium_bead', lambda: H.draw(H.lay(_GLOW, BEAD), {
    'H': '#F4F6F8', 'h': '#DCE0E4', 'l': '#C2C6CC', 'm': '#9A9EA6', 'd': '#7C8088', 'o': '#62666C',
    'g': '#A8C6F0'}), wrap=False)

# ================================================================================================ the platinum disc and its films

# A disc lying flat, seen from a little above: its face (H h l m) lit at its upper left, its rim (e) along its near
# edge, outlined (o); a film (f F) on the middle of its face
DISC = rows_of('''
    ................
    ................
    ................
    ................
    .....oooooo.....
    ...ooHHhhhhoo...
    ..oHHhhhhhhllo..
    .oHhhhhhhhhllmo.
    .ohhhhhhhhllmmo.
    .ollhhhhhllmmmo.
    .oellllllmmmmeo.
    ..oeeeeeeeeeeo..
    ...ooeeeeeeoo...
    .....oooooo.....
    ................
    ................
''')
FILM = rows_of('''
    ................
    ................
    ................
    ................
    ................
    ................
    .....FFff.......
    ....FFffff......
    ....fffffF......
    .....ffFF.......
    ................
    ................
    ................
    ................
    ................
    ................
''')
PLATINUM = {'H': '#F6F6F4', 'h': '#E2E2DE', 'l': '#CCCCC8', 'm': '#B4B4B0', 'e': '#9E9E9A', 'o': '#62625E'}
texture('item/platinum_disc', lambda: H.draw(DISC, PLATINUM), wrap=False)
# einsteinium's film a dull silver glowing blue, the disc in its glow; fermium's a duller grey
_DISC_GLOW = rows_of('''
    ................
    ................
    ....gggggg......
    ..gg......gg....
    .g..........g...
    g............g..
    g.............g.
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
texture('item/einsteinium_film', lambda: H.draw(H.lay(H.lay(_DISC_GLOW, DISC), FILM), dict(
    PLATINUM, F='#B8C4D4', f='#9AA6B8', g='#A8C6F0')), wrap=False)
texture('item/fermium_film', lambda: H.draw(H.lay(DISC, FILM), dict(PLATINUM, F='#A8A8A6', f='#8E8E8C')),
        wrap=False)

# ================================================================================================ the buttons

# vanadium's (art_refinery's BUTTON), each a little off its silver: neptunium cool, plutonium tarnished olive,
# americium whiter, curium faintly violet, promethium faintly warm, berkelium plain, californium faintly green
BUTTON_TINTS = {
    'neptunium': ((-2, 2, 8), 2),
    'plutonium': ((10, 6, -10), -12),
    'americium': ((4, 4, 2), 14),
    'curium': ((6, 0, 10), 6),
    'promethium': ((6, 2, -2), 6),
    'berkelium': ((0, 2, 2), 0),
    'californium': ((-2, 8, 2), 8),
}
for _metal, (_shift, _lighter) in BUTTON_TINTS.items():
    texture(f'item/{_metal}_button', lambda s=_shift, l=_lighter: H.draw(BUTTON, {
        k: _cast(v, s, l) for k, v in _VANADIUM.items()}), wrap=False)
