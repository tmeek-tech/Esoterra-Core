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

GRAPHITE = {'H': '#8E9298', 'h': '#7C8086', 'g': '#80848A', 'b': '#6C7076', 'c': '#666A70', 'm': '#5A5E64',
            'd': '#4E5258'}

# Along the block: four bars side by side (each lit down its left, shaded down its right), alternately a shade apart,
# each joined end to end once in the block's length (d the joint's shadow, H h the next bar's lit end), the joints
# staggered; a faint sheen (g) down three of them. The texture's up is the block's axis
GRAPHITE_SIDE = rows_of('''
    hbbmhccmhbbmhccm
    hbbmhccmhbbmhccm
    hbbmhccmhbbmhccm
    hbbmddddhbbmhccm
    hbbmHhhchbbmhccm
    hgbmhccmhbbmhccm
    hgbmhccmhbbmhccm
    hgbmhccmhbbmdddd
    hbbmhccmhbbmHhhc
    hbbmhccmhgbmhccm
    hbbmhccmhgbmhccm
    ddddhccmhgbmhccm
    Hhhbhgcmhbbmhccm
    hbbmhgcmhbbmhccm
    hbbmhccmddddhccm
    hbbmhccmHhhbhccm
''')
texture('block/graphite_block', lambda: H.draw(GRAPHITE_SIDE, GRAPHITE))

# At its ends: the bars' square ends, four by four, each lit along its top and left and shaded along its bottom and
# right, alternately a shade apart
GRAPHITE_END = rows_of('''
    hhhmhhhmhhhmhhhm
    hbbmhccmhbbmhccm
    hbbmhccmhbbmhccm
    mmmdmmmdmmmdmmmd
    hhhmhhhmhhhmhhhm
    hccmhbbmhccmhbbm
    hccmhbbmhccmhbbm
    mmmdmmmdmmmdmmmd
    hhhmhhhmhhhmhhhm
    hbbmhccmhbbmhccm
    hbbmhccmhbbmhccm
    mmmdmmmdmmmdmmmd
    hhhmhhhmhhhmhhhm
    hccmhbbmhccmhbbm
    hccmhbbmhccmhbbm
    mmmdmmmdmmmdmmmd
''')
texture('block/graphite_block_end', lambda: H.draw(GRAPHITE_END, GRAPHITE))

# ================================================================================================ the fuel channel

# The bore through the middle four bars: its aluminium lining's lip (R lit, r, q shaded), and inside it (1 upper left,
# 2, 3 lower right, 4 the middle) what the line holds there. Its corners keep the bars' ends
BORE = rows_of('''
    ..RRrr..
    .R1112q.
    R111222q
    R114423q
    r124433q
    r222333q
    .q2233q.
    ..qqqq..
''')
CHANNEL_END = H.lay(GRAPHITE_END, BORE, 4, 4)
LINING = {'R': '#C8CCD0', 'r': '#A8ACB0', 'q': '#8A8E92'}
# a target's can has a blue band round its end
TARGET_BORE = rows_of('''
    ..RRrr..
    .R1kk2q.
    R1k22k2q
    Rk2442kq
    rk2443kq
    r2k33k3q
    .q2kk3q.
    ..qqqq..
''')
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
    # the fire: the slug burning white-yellow at its heart, orange to red at its edge, the lining glowing
    'burning': {'1': '#FFD46A', '2': '#FFA040', '3': '#E2662C', '4': '#FFF0B8',
                'R': '#E8864A', 'r': '#D06A38', 'q': '#B2522E'},
}
for _load, _inside in INSIDE.items():
    _rows = H.lay(GRAPHITE_END, TARGET_BORE, 4, 4) if _load == 'target' else CHANNEL_END
    texture(f'block/fuel_channel_end_{_load}', lambda r=_rows, i=_inside: H.draw(r, dict(GRAPHITE, **dict(LINING, **i))))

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
