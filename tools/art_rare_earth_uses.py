"""The pictures of what stage 8's rare earths are for (0.130.0, hand_drawn.py): the field magnets, the superconducting
cable and its terminations, and the Gas Lamp with its mantle. gen_rare_earth_uses.py writes their models, recipes and
text; the powders (the magnet powders, yttria, barium carbonate, copper oxide and YBCO) are gen_chem_items.py's.

The field magnets are a slab of magnet tiles on a yoke of the mod's steel (the separation cell's greys), the yoke a
stack of laminations along its sides and bolted across its back. The tiles, two by two, catch the light on their top
and left edges, with a soft streak across each: neodymium nickel-plated bright silver, its dysprosium grade in the
grey-black epoxy motor magnets are coated with, samarium-cobalt ground bare, a darker silver with a faint bronze.

The cable is aluminium's corrugated jacket, its ridges a pixel apart and shaded round in bands; its end a flange round
the vacuum port. The termination is an aluminium cryostat with a rolled rim, two stiffening bands and bolts round its
lid, two porcelain bushings on top under brass caps; cold, rime grows over it from the foot.

The lamp is brass, glazed on four sides with clear glass (cutout: only its few streaks show), a burner on its floor;
the mantle over the burner is knitted cloth until it burns off, then a pale ash mesh, which glows white in the flame.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

# ================================================================================================ the field magnets

# A slab of four magnet tiles, two by two, seen face on: each tile's top and left edges a step lit (h) with a glint
# in its corner (H), its body (p) with a soft streak (q) from its upper right to lower left, its right and bottom edges
# shaded (m), the far corner darkest (d), so the seams between them read as grooves. The model shows pixels 1 to 14
_TILE = [
    'hhhhhhm',
    'hHppqpm',
    'hppqppm',
    'hpqpppm',
    'hqppppm',
    'hppppqm',
    'mmmmmmd',
]


def _tiles():
    rows = []
    for y in range(16):
        row = []
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                row.append('m')
            else:
                row.append(_TILE[(y - 1) % 7][(x - 1) % 7])
        rows.append(''.join(row))
    return rows


MAGNET_FACE = _tiles()
# Its edges, as deep as the slab: the plating or coating running round it, a streak here and there
MAGNET_SIDE = rows_of('''
    pppppqpppppppppp
    ppppqppppppppqpp
    pppqpppppppqpppp
    ppppppppppqppppp
    pppppppppppppppp
    ppppppqppppppppp
    pppppqpppppppppp
    ppppqppppppppppq
    pppppppppppppqpp
    pppppppppppqpppp
    ppppppppppqppppp
    qppppppppppppppp
    pppppppqpppppppp
    ppppppqppppppppp
    pppppqpppppppppp
    pppppppppppppppp
''')
MAGNET_COLOURS = {
    # nickel-plated: a bright silver
    'neodymium': {'H': '#EEF0F2', 'h': '#D8DBDF', 'p': '#C4C8CD', 'q': '#D2D5D9', 'm': '#A8ACB2', 'd': '#94989F'},
    # the grey-black epoxy hot-running motor magnets are coated in
    'neodymium_dysprosium': {'H': '#80848A', 'h': '#6C7076', 'p': '#5C6066', 'q': '#666A70', 'm': '#4E5258',
                             'd': '#474A50'},
    # ground bare: a darker silver with a faint bronze
    'samarium_cobalt': {'H': '#CCC6BC', 'h': '#B2ACA2', 'p': '#9C968C', 'q': '#A8A298', 'm': '#86807A',
                        'd': '#78726C'},
}
for _kind, _palette in MAGNET_COLOURS.items():
    texture(f'block/{_kind}_field_magnet', lambda p=_palette: H.draw(MAGNET_FACE, p))
    texture(f'block/{_kind}_field_magnet_side', lambda p=_palette: H.draw(MAGNET_SIDE, p))

# The yoke's sides: laminations, each plate lit along its top (q) over its body (p), a seam (e) under it
YOKE_SIDE = rows_of('''
    qqqqqqqqqqqqqqqq
    pppppppppppppppp
    pppppppppvpppppp
    eeeeeeeeeeeeeeee
    qqqqqqqqqqqqqqqq
    ppppvppppppppppp
    pppppppppppppppp
    eeeeeeeeeeeeeeee
    qqqqqqqqqqqqqqqq
    pppppppppppppvpp
    pppppppppppppppp
    eeeeeeeeeeeeeeee
    qqqqqqqqqqqqqqqq
    pppppppppppppppp
    ppvppppppppppppp
    eeeeeeeeeeeeeeee
''')
# Its back: the stack's end plate, its frame lit on the top and left (R, r) and shaded on the right and bottom (s),
# bolted at the corners, each bolt a domed head (v lit, w its shade) casting its shadow down and right (e)
YOKE_BACK = rows_of('''
    RRRRRRRRRRRRRRRr
    RrrrrrrrrrrrrrrS
    Rrpppppppppppprs
    Rrpvwppppppvwprs
    Rrpwepppppwweprs
    Rrppeppppppeeprs
    Rrppppppppppqprs
    Rrpppppppppqpprs
    Rrppppppppqppprs
    Rrpppppppqpppprs
    Rrppppppppppppr.
    Rrpvwppppppvwprs
    Rrpwepppppwweprs
    Rrppeppppppeeprs
    RrsssssssssssssS
    rSSSSSSSSSSSSSSS
''')
YOKE_STEEL = {'R': '#8C8C90', 'r': '#78787C', 'p': '#5C5C61', 'q': '#626267', 'e': '#4E4E53', 'v': '#7C7C81',
              'w': '#56565B', 's': '#525257', 'S': '#4C4C51'}
texture('block/field_magnet_yoke', lambda: H.draw(YOKE_SIDE, YOKE_STEEL))
texture('block/field_magnet_back', lambda: H.draw(H.swap(YOKE_BACK, {'.': 's'}), YOKE_STEEL), wrap=False)

# ================================================================================================ the cable

# aluminium (art_metals' light, base and dark), and the steps between them
ALU = {'L': '#EEF2F6', 'l': '#DDE2E8', 'a': '#CCD3DA', 'b': '#BBC2CA', 'c': '#AAB2BB', 'd': '#9BA3AD',
       'e': '#8E96A1'}


def _corrugated():
    """The jacket along its length: a ridge on every even column and a groove a step darker on every odd one, each
    shaded round across the cable's eight rows (4 to 11, which the model shows); the rows outside them repeat it."""
    ridge = 'Llaabbcd'
    groove = 'labbccde'
    rows = []
    for y in range(16):
        band = (y - 4) % 8
        rows.append(''.join(ridge[band] if x % 2 == 0 else groove[band] for x in range(16)))
    return rows


texture('block/superconducting_cable', lambda: H.draw(_corrugated(), ALU))

# Its end: a flange (pixels 3 to 12 show), its rim lit top and left and shaded bottom and right, a ring of four bolts,
# and in the middle the vacuum port's nub
CABLE_END = rows_of('''
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaLLLLLLLLLlaaa
    aaaLllllllllcaaa
    aaaLlaLcaaLcdaaa
    aaaLlacaaacadaaa
    aaaLlaaaLlaacaaa
    aaaLlaaalcaacaaa
    aaaLlaLcaaLcdaaa
    aaaLlacaaacadaaa
    aaaLaaaaaaaaeaaa
    aaalcccccccceaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
''')
texture('block/superconducting_cable_end', lambda: H.draw(CABLE_END, ALU), wrap=False)

# ================================================================================================ the termination

# The cryostat's side (pixels 1 to 14 across, rows 4 to 15 show): its rolled rim (L, l), the body (a) with a weld
# seam's faint line (b), two stiffening bands (lit l over shaded c), and its foot (d)
TERMINATION_SIDE = rows_of('''
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    LLLLLLLLLLLLLLLL
    llllllllllllllll
    aaaaaaabaaaaaaaa
    aaaaaaabaaaaaaaa
    llllllllllllllll
    cccccccccccccccc
    aaaaaaabaaaaaaaa
    aaaaaaabaaaaaaaa
    llllllllllllllll
    cccccccccccccccc
    aaaaaaabaaaaaaaa
    dddddddddddddddd
''')
# Cold, rime (f, F its glint) climbs it from the foot, thickest low down and along the bands
FROST = {'f': '#E6EEF3', 'F': '#F6FAFC', 'g': '#D2DEE6'}
TERMINATION_SIDE_COLD = rows_of('''
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    aaaaaaaaaaaaaaaa
    LLLLLLLLLLLLLLLL
    llllllllllllllll
    aaaaaaabaaaaaaaa
    aaaaaaabaaaaaaaa
    lllfflllllllflll
    cccgfcccccccgfcc
    aaagaaabfaaaafaa
    afaaaaafgaaaagaa
    ffllllffflllffff
    ggfcccggfccfgggf
    fffFafffffffFfff
    gggggggggggggggg
''')
# Its lid (pixels 1 to 14 show): the rim lit top and left and shaded right and bottom, bolts round it (v, w its shade),
# the plate (a) between
TERMINATION_TOP = rows_of('''
    aaaaaaaaaaaaaaaa
    aLLLLLLLLLLLLLla
    aLaaaaaaaaaaaaca
    aLavwaavwaavwaca
    aLawdaawdaawdaca
    aLaaaaaaaaaaaaca
    aLavwaaaaaavwaca
    aLawdaaaaaawdaca
    aLaaaaaaaaaaaaca
    aLavwaaaaaavwaca
    aLawdaaaaaawdaca
    aLaaaaaaaaaaaaca
    aLavwaavwaavwaca
    aLawdaawdaawdaca
    alcccccccccccccd
    aaaaaaaaaaaaaaaa
''')
TERMINATION_TOP_COLD = rows_of('''
    aaaaaaaaaaaaaaaa
    aLLLLLLLLLLLLLla
    aLaaaaaaaaaafaca
    aLavwaavwaavwfca
    aLawdaawdaawdaca
    aLfaaaaaaaaaaaca
    aLfvwaaaaaavwaca
    aLawdaaaaaawdaca
    aLaaaaaaaaaaaaca
    aLavwaaaaaavwaca
    aLawdaaaaafwdaca
    aLaaaaaaaaffaaca
    aLavwaavwaavwaca
    aLfwdaawdaawdaca
    alcccccccccccccd
    aaaaaaaaaaaaaaaa
''')
TERMINATION_ALU = dict(ALU, v='#F2F5F8', w='#C0C7CF', **FROST)
texture('block/cable_termination_side', lambda: H.draw(TERMINATION_SIDE, ALU), wrap=False)
texture('block/cable_termination_side_cold', lambda: H.draw(TERMINATION_SIDE_COLD, dict(ALU, **FROST)), wrap=False)
texture('block/cable_termination_top', lambda: H.draw(TERMINATION_TOP, TERMINATION_ALU), wrap=False)
texture('block/cable_termination_top_cold', lambda: H.draw(TERMINATION_TOP_COLD, TERMINATION_ALU), wrap=False)

# A bushing, four pixels round and four high (the model shows a 4 x 4 corner of it on each face): its brass cap (B, b),
# then porcelain sheds, each lit along its top (P) over its body (p) and shaded under (s)
BUSHING = rows_of('''
    BBBBBBBBBBBBBBBB
    PPPPPPPPPPPPPPPP
    ssssssssssssssss
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    ssssssssssssssss
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    ssssssssssssssss
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    ssssssssssssssss
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    ssssssssssssssss
    bbbbbbbbbbbbbbbb
''')
PORCELAIN = {'B': '#D9A94E', 'b': '#B5833A', 'P': '#F4F1E8', 'p': '#E2DDD0', 's': '#C8C2B2'}
texture('block/cable_termination_bushing', lambda: H.draw(BUSHING, PORCELAIN), wrap=False)
# the cap from above: brass round a stud the wire's lug goes on (pixels 6 to 9 show on each bushing)
BUSHING_TOP = rows_of('''
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBHHhBBBBBBB
    BBBBBBHhbBBBBBBB
    BBBBBBhbbBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
    BBBBBBBBBBBBBBBB
''')
texture('block/cable_termination_bushing_top', lambda: H.draw(BUSHING_TOP, {
    'B': '#D9A94E', 'H': '#F6D98A', 'h': '#E3B451', 'b': '#A0702F'}), wrap=False)

# ================================================================================================ the gas lamp

# brass, as Create's: lit (H, h), body (p), shade (m, d)
BRASS = {'H': '#F6D98A', 'h': '#E9BF62', 'p': '#D3A04A', 'q': '#DDAE56', 'm': '#B07E36', 'd': '#8E6230'}
# The lamp's metal, on its posts, brim, roof, floor and burner: polished brass (p), soft streaks of light across it
# (q, h a brighter one) and a little shade (m), so any small part of it reads as metal
LAMP_BRASS = rows_of('''
    pppppqhppppppppp
    ppppqhpppppppqpp
    pppqppppppppqppp
    ppppppppppmppppp
    pppppppppmpppppp
    ppppppqppppppppp
    pppppqhpppppppqh
    ppppqhppppppppqp
    pppqpppppppppppp
    pppppppppppmpppp
    ppppppppppmppppp
    qppppppppppppppp
    pppppppqhppppppp
    ppppppqhpppppppp
    pppppqpppppppppp
    pppppppppppppmpp
''')
texture('block/gas_lamp_brass', lambda: H.draw(LAMP_BRASS, BRASS))
# The glass: clear, but for two streaks of light across each pane (cutout, so the rest is see-through); the panes
# show pixels 4 to 10 across and 2 to 10 down
LAMP_GLASS = rows_of('''
    ................
    ................
    ................
    .........gg.....
    ........gg......
    .......gg.......
    ................
    ................
    ..........g.....
    .........gg.....
    ........gg......
    ................
    ................
    ................
    ................
    ................
''')
texture('block/gas_lamp_glass', lambda: H.draw(LAMP_GLASS, {'g': '#E8F0F2'}), wrap=False, lone=0.5)

# The mantle, a knitted stocking over the burner: rows of stitches (a over b), gathered at its top (c). New, cotton
# soaked in thorium; burnt off, the pale ash of thoria it leaves; alight, that ash glowing white
MANTLE = rows_of('''
    cccccccccccccccc
    abababababababab
    babababababababa
    aaaaaaaaaaaaaaaa
    abababababababab
    babababababababa
    aaaaaaaaaaaaaaaa
    abababababababab
    babababababababa
    aaaaaaaaaaaaaaaa
    abababababababab
    babababababababa
    aaaaaaaaaaaaaaaa
    abababababababab
    babababababababa
    aaaaaaaaaaaaaaaa
''')
MANTLE_COLOURS = {
    'cloth': {'a': '#F0EBDF', 'b': '#DCD5C5', 'c': '#CDC5B3'},
    'ash': {'a': '#E2E2DC', 'b': '#CACAC2', 'c': '#B8B8B0'},
    'glow': {'a': '#FFFFF6', 'b': '#FFF6D8', 'c': '#F6E8BA'},
}
for _look, _palette in MANTLE_COLOURS.items():
    texture(f'block/gas_lamp_mantle_{_look}', lambda p=_palette: H.draw(MANTLE, p))

# The bare flame: blue at its root (b, B), yellow (y) going white at its heart (w) and orange at its edges (o), on a
# clear ground; two crossed panes show pixels 5 to 10 across and 4 to 10 down
FLAME = rows_of('''
    ................
    ................
    ................
    ................
    .......oo.......
    ......oyyo......
    .....oywwyo.....
    .....oywwyo.....
    ......oyyo......
    ......bBBb......
    .......bb.......
    ................
    ................
    ................
    ................
    ................
''')
texture('block/gas_lamp_flame', lambda: H.draw(FLAME, {
    'o': '#F0A040', 'y': '#FAD864', 'w': '#FFF6D0', 'b': '#6C8CE0', 'B': '#9CB4F0'}), wrap=False)

# ================================================================================================ the items


def _overlay(*parts):
    """A 16 x 16 grid with each (rows, x, y) laid over it in turn."""
    grid = ['.' * 16] * 16
    for rows, x, y in parts:
        grid = H.lay(grid, rows, x, y)
    return grid


# The magnet alloys as they come off the casting wheel: brittle flakes, each lit along its upper left (H a glint, h)
# and turned from the light below and right (m, d), outlined (o)
FLAKES = _overlay(
    (['.....oo...',
      '...ooHho..',
      '.oohhhhmo.',
      'oHhhhhmmdo',
      '.ohhhmmmdo',
      '..ohmmmdo.',
      '...ommddo.',
      '....oooo..'], 1, 1),
    (['......o',
      '....ooho',
      '..oohhmo',
      'oohHhmmo',
      'ohhhmmdo',
      '.ohmmddo',
      '..ommdo.',
      '...ooo..'], 8, 6),
    (['...oo.',
      '.oohho',
      'oHhhmo',
      '.ohmdo',
      '..ooo.'], 1, 10))
ALLOY_COLOURS = {
    'neodymium': {'H': '#F2F3F5', 'h': '#C9CCD1', 'm': '#A2A6AD', 'd': '#878B92', 'o': '#585C63'},
    'neodymium_dysprosium': {'H': '#F4F3F0', 'h': '#CDCAC4', 'm': '#A6A39C', 'd': '#8A8780', 'o': '#5C5953'},
    'samarium_cobalt': {'H': '#EEEAE2', 'h': '#BEB6AA', 'm': '#9A9286', 'd': '#7E776C', 'o': '#544E46'},
}
for _kind, _palette in ALLOY_COLOURS.items():
    texture(f'item/{_kind}_magnet_alloy', lambda p=_palette: H.draw(FLAKES, p), wrap=False)


def _compact():
    """A pressed magnet: a block of powder pressed hard, seen from above and to the left: its top (T lit along its far
    edge, t), its front (F lit down its left edge, f, d along its foot) and its right side (s), a few grains (g) in
    its faces, outlined (o)."""
    g = [['.'] * 16 for _ in range(16)]
    for y in range(7, 14):
        for x in range(2, 11):
            g[y][x] = 'F' if x == 2 else 'd' if y == 13 else 'f'
    for y in range(4, 7):
        shift = 7 - y
        for x in range(2 + shift, 11 + shift):
            g[y][x] = 'T' if y == 4 else 't'
    for x in range(11, 14):
        k = x - 10
        for y in range(7 - k, 14 - k):
            g[y][x] = 's'
    for x, y in ((5, 9), (8, 11), (4, 12), (7, 5), (12, 9)):
        g[y][x] = 'g'
    filled = {(x, y) for y in range(16) for x in range(16) if g[y][x] != '.'}
    for y in range(16):
        for x in range(16):
            if g[y][x] == '.' and any((x + dx, y + dy) in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                g[y][x] = 'o'
    return [''.join(row) for row in g]


COMPACT = _compact()
COMPACT_COLOURS = {
    'neodymium': {'T': '#B6B8BC', 't': '#A4A6AA', 'F': '#989A9E', 'f': '#8A8C90', 'd': '#7A7C80', 's': '#74767A',
                  'g': '#9EA0A4', 'o': '#505256'},
    'neodymium_dysprosium': {'T': '#B8B6B0', 't': '#A6A49E', 'F': '#9A9892', 'f': '#8C8A84', 'd': '#7C7A74',
                             's': '#76746E', 'g': '#A09E98', 'o': '#52504A'},
    'samarium_cobalt': {'T': '#AEA89E', 't': '#9C968C', 'F': '#908A80', 'f': '#827C72', 'd': '#726C64',
                        's': '#6C665E', 'g': '#968F84', 'o': '#4C4640'},
}
for _kind, _palette in COMPACT_COLOURS.items():
    texture(f'item/pressed_{_kind}_magnet', lambda p=_palette: H.draw(COMPACT, p), wrap=False)


# A spool of tape seen from the side: the tape wound on it (S lit along its top, s, z shaded along its foot) between two
# flanges (F lit, f), outlined (o)
REEL = rows_of('''
    ................
    ................
    ..oooooooooooo..
    .oFFFFFFFFFFFFo.
    .offffffffffffo.
    ..oooooooooooo..
    ...oSSSSSSSSo...
    ...osssssssso...
    ...osssssssso...
    ...osssssssso...
    ...ozzzzzzzzo...
    ..oooooooooooo..
    .oFFFFFFFFFFFFo.
    .offffffffffffo.
    ..oooooooooooo..
    ................
''')
# the spool's flanges are the mod's steel; the tape bright silver, or before its silver, the nickel it is laid on
SPOOL = {'F': '#8C8C90', 'f': '#6C6C71', 'o': '#4E4E53'}
texture('item/superconducting_tape', lambda: H.draw(REEL, dict(SPOOL, S='#F0F2F4', s='#CDD1D6', z='#A8AEB6')),
        wrap=False)
texture('item/incomplete_superconducting_tape', lambda: H.draw(REEL, dict(SPOOL, S='#E2DED4', s='#C2BDB2',
                                                                          z='#9E998E')), wrap=False)


def _core():
    """The cable's core: tapes wound in a long spiral round a copper former, lying corner to corner, its upper left
    side lit; the copper shows between the turns (C, c, k) and at its upper end, outlined (o)."""
    g = [['.'] * 16 for _ in range(16)]
    for y in range(16):
        for x in range(16):
            px, py = x + 0.5 - 8, y + 0.5 - 8
            along = (px - py) / 2 ** 0.5
            across = (px + py) / 2 ** 0.5
            if abs(across) > 2.6 or abs(along) > 6.6:
                continue
            side = 0 if across < -1.0 else 2 if across > 1.2 else 1
            if along > 5.4:
                g[y][x] = 'CCk'[side] if side else 'C'
            elif (along * 0.9 - across * 0.7) % 2.4 < 1.5:
                g[y][x] = 'Ssz'[side]
            else:
                g[y][x] = 'Cck'[side]
    filled = {(x, y) for y in range(16) for x in range(16) if g[y][x] != '.'}
    for y in range(16):
        for x in range(16):
            if g[y][x] == '.' and any((x + dx, y + dy) in filled for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                g[y][x] = 'o'
    return [''.join(row) for row in g]


texture('item/superconducting_cable_core', lambda: H.draw(_core(), {
    'S': '#EEF0F2', 's': '#C9CED3', 'z': '#A4AAB2', 'C': '#E8A472', 'c': '#C67C4A', 'k': '#A0603A',
    'o': '#5E4434'}), wrap=False, lone=0.3)

# The mantle's stocking: a knitted bag hung from a loop of thread, gathered (K) at its neck, ribbed (a, b) down its
# length, lit down its left (L) and shaded down its right (d), its open foot rolled (r); outlined (o)
STOCKING = rows_of('''
    ................
    ......oooo......
    ......o..o......
    ......oooo......
    .......oo.......
    ......oKKo......
    .....oLabdo.....
    ....oLababdo....
    ...oLabababdo...
    ...oLabababdo...
    ...oLabababdo...
    ...oLabababdo...
    ...oLabababdo...
    ...oLrrrrrrdo...
    ....orrrrrro....
    .....oooooo.....
''')
texture('item/mantle_stocking', lambda: H.draw(STOCKING, {
    'o': '#8C8678', 'L': '#FAF8F2', 'a': '#EFEADF', 'b': '#DCD5C5', 'd': '#C8C0AE', 'K': '#D2CAB8',
    'r': '#E4DED0'}), wrap=False)
# soaked in thorium and cerium nitrates and dried: a faint cream
texture('item/gas_mantle', lambda: H.draw(STOCKING, {
    'o': '#8E8462', 'L': '#FAF4DC', 'a': '#F2E8C8', 'b': '#E0D4AE', 'd': '#CCBE96', 'K': '#D6C89E',
    'r': '#E8DCB8'}), wrap=False)

# The Gas Lamp in hand: its brass roof and vent (H, h, m), the glass (g, G a streak) round the mantle glowing white
# (W, w) over the burner (p), its brass floor and foot (d), outlined (o)
LAMP_ITEM = rows_of('''
    ......oooo......
    .....ohhhmo.....
    ....ohHhhhmo....
    ...oHhhhhhhmo...
    ...ommmmmmmmo...
    ....ohgGggmo....
    ....ohgWWGmo....
    ....ohwWWwmo....
    ....ohwWWwmo....
    ....ohgwwgmo....
    ....ohgppgmo....
    ....ohgppgmo....
    ...oHhhhhhhmo...
    ...ommmmmmmmo...
    ....oddddddo....
    .....oooooo.....
''')
texture('item/gas_lamp', lambda: H.draw(LAMP_ITEM, {
    'o': '#6E4A26', 'H': '#F6D98A', 'h': '#E3B451', 'm': '#B07E36', 'd': '#8E6230', 'g': '#C6D8DE', 'G': '#E8F2F4',
    'W': '#FFFFF0', 'w': '#F6E6B6', 'p': '#D3A04A'}), wrap=False)
