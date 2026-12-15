"""The worked metals' blocks drawn by hand (hand_drawn.py): steel's tread plate and its exposed looks, aluminium
polished, bronze beaten by hand, titanium faced on a lathe and its three temper colours, and the polished brass of the
clockwork parts. Until 0.146.0 gen_metal_blocks.py painted them a pixel at a time, with a random shade in each, so they
came out with 35 to 78 colours and up to half their pixels alone; these are the same designs typed as letters.

Each keeps its metal's palette from art_metals (the one its kinetic parts and casings are drawn in), so a block of
steel sits beside a steel casing in the same greys, and a tinted titanium block's patches are the next temper colour
as on titanium's parts. The letters a to l run darkest to brightest along a look's palette; A to L are the same where
a patch lies (rust on exposed steel, the next temper colour on tinted titanium). gen_assets asks image() for them.
"""
import math

import art_metals as M
import hand_drawn as H
from hand_drawn import draw, rows_of, texture

OPTIONS = {}


def image(name):
    """A drawing checked against hand_drawn's rules, for gen_assets to save."""
    return H.check(name, H.TEXTURES[name]())


def patched(rows, mask, keep=''):
    """rows with every letter under the mask's '#' turned upper case (a patch), but those in keep."""
    return [''.join(ch.upper() if m == '#' and ch not in keep else ch for ch, m in zip(row, mrow))
            for row, mrow in zip(rows, mask)]


def mask(patches):
    """A 16 x 16 mask from patches laid at (x, y), wrapping round the edges as the block tiles."""
    out = [['.'] * 16 for _ in range(16)]
    for x0, y0, shape in patches:
        for dy, line in enumerate(shape):
            for dx, ch in enumerate(line):
                if ch == '#':
                    out[(y0 + dy) % 16][(x0 + dx) % 16] = '#'
    return [''.join(r) for r in out]


# ================================================================================================ steel's tread plate

def tread_plate():
    """Tread plate: four by four raised bars to a block, each turned the other way from its neighbours and a
    pixel clear of them, so a floor of it runs on unbroken. A bar is three pixels along a diagonal (i), lit, and
    casts a pixel of shadow below each of its three (d) onto the plate (g)."""
    rows = [['g'] * 16 for _ in range(16)]
    rising = (((3, 0), 'i'), ((2, 1), 'i'), ((1, 2), 'i'), ((3, 1), 'd'), ((2, 2), 'd'), ((1, 3), 'd'))
    falling = (((1, 0), 'i'), ((2, 1), 'i'), ((3, 2), 'i'), ((1, 1), 'd'), ((2, 2), 'd'), ((3, 3), 'd'))
    for j in range(4):
        for i in range(4):
            for (u, v), ch in (falling if (i + j) % 2 else rising):
                rows[j * 4 + v][i * 4 + u] = ch
    return [''.join(r) for r in rows]


TREAD = tread_plate()
texture('block/steel_block', lambda: draw(TREAD, M.palette('steel')))

# Exposed steel's rust lies where water stands: in the bars' shadows and over the plate between them, never on the
# bars' worn tops. Each of its four looks (picked at random per block, gen_assets.WEATHERED_LOOKS) has about a fifth
# of the block rusted, in different places.
RUST = [
    [(1, 1, ['.##', '####', '###.', '.#']), (9, 5, ['..##', '#####', '.####', '..##']), (4, 11, ['.###', '#####', '.##']),
     (13, 13, ['###', '.##'])],
    [(5, 2, ['.###', '####', '.###', '..#']), (12, 7, ['.##', '####', '###', '#']), (1, 9, ['##', '###', '.###', '..#']),
     (8, 13, ['.####', '#####'])],
    [(10, 0, ['.###', '#####', '.##']), (2, 5, ['.##', '####', '####', '.##']), (7, 9, ['..##', '.####', '####', '.#']),
     (14, 12, ['###', '####', '.#'])],
    [(0, 14, ['####', '.###', '..##']), (6, 4, ['.###', '#####', '.###']), (11, 9, ['.##', '####', '.###', '..#']),
     (3, 9, ['##', '###'])],
]
for _n, _patches in enumerate(RUST):
    texture('block/exposed_steel_block' + (f'_{_n}' if _n else ''),
            lambda p=_patches: draw(patched(TREAD, mask(p), keep='i'), M.palette('exposed_steel')))

# ================================================================================================ aluminium, polished

# No seams or bolts: a bright edge along its top and left (l) and a shaded one along its bottom and right (e, d), and
# a face brushed bright, its fine lines running across it (h and g a row apart) and the light caught across them in
# a broad band (j and i), as brushed metal shows it, brightest toward the upper left.
ALUMINIUM = rows_of('''
    llllllllllllllle
    liiijjjjiiihhhgd
    lhhhiiiihhhgggge
    liiijjjjiiihhhgd
    lhhhiiiihhhgggge
    liiijjjjiiihhhgd
    lhhhiiiihhhgggge
    lhhiijjjjiihhhgd
    lgghhiiiihhggggd
    lhhiijjjjiihhhgd
    lgghhiiiihhggggd
    lhhhiijjjjiihhge
    lgggghiiiihhgggd
    lhhhiijjjjiihhge
    lgggghiiiihhgggd
    eddddddddddddddd
''')
texture('block/aluminium_block', lambda: draw(ALUMINIUM, M.palette('aluminium')))

# ================================================================================================ bronze, beaten

BRONZE = M.shades(('#B47A40', '#7E5028', '#DAA462'))
BRONZE_PALETTE = {k: M.hexed(c) for k, c in BRONZE.items()}
# the hammer's marks: (middle x, middle y, radius), overlapping the block's edges as it tiles
HAMMER = ((4.0, 4.2, 3.0), (10.6, 3.0, 2.6), (13.4, 8.4, 2.5), (7.8, 9.0, 3.1), (2.6, 11.0, 2.4), (11.8, 13.0, 2.6),
          (5.6, 14.0, 2.2))


def beaten():
    """Bronze beaten by hand: shallow round hammer marks, each a hollow whose rim is shaded on its upper left (g, f:
    the wall there faces away from the light) and lit on its lower right (i, j), its floor the plain metal (h) as the
    face between them is; a bevelled edge lit along its top and left (j) and shaded along its bottom and right (d)."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if (x == 0 or y == 0) and x != 15 and y != 15:
                row += 'j'
                continue
            if x == 15 or y == 15:
                row += 'd'
                continue
            ch = 'h'
            for cx, cy, r in HAMMER:
                dx, dy = x + 0.5 - cx, y + 0.5 - cy
                dist = math.hypot(dx, dy)
                if dist < r:
                    if dist > 0.4 * r:
                        way = (dx * 0.6 + dy * 0.8) / dist
                        ch = ('j' if way > 0.8 and dist > 0.65 * r else 'i' if way > 0.3 else
                              'f' if way < -0.8 and dist > 0.65 * r else 'g' if way < -0.3 else 'h')
                    break
            row += ch
        rows.append(row)
    return rows


texture('block/bronze_block', lambda: draw(beaten(), BRONZE_PALETTE))

# ================================================================================================ titanium, lathe-faced


def lathe_faced():
    """Titanium faced on a lathe: fine rings about the middle of the block, every other one a step brighter, the light
    catching them along the diagonal from upper left to lower right (i, h) and missing them across it (g, f), plain
    between (h, g); a chamfered edge lit along its top and left (j) and shaded along its bottom and right (e)."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if (x == 0 or y == 0) and x != 15 and y != 15:
                row += 'j'
                continue
            if x == 15 or y == 15:
                row += 'e'
                continue
            dx, dy = x + 0.5 - 8, y + 0.5 - 8
            r = math.hypot(dx, dy)
            ring = int(r) % 2
            catch = math.cos(2 * math.atan2(dy, dx) - math.pi / 2)   # 1 along the lit diagonal, -1 across it
            if catch > 0.6:
                row += 'ih'[ring]
            elif catch < -0.6:
                row += 'gf'[ring]
            else:
                row += 'hg'[ring]
        rows.append(row)
    return rows


LATHE = lathe_faced()
texture('block/titanium_block', lambda: draw(LATHE, M.palette('titanium')))

# The temper colours run into each other: each tinted block's four looks (gen_assets.TINTED_TITANIUM_LOOKS) carry soft
# patches of the next colour over about a fifth of the block, in different places, as titanium's parts do.
TEMPER = [
    [(2, 2, ['.###', '#####', '####', '.##']), (10, 9, ['..###', '.#####', '######', '.###']), (12, 1, ['##', '###'])],
    [(8, 2, ['.####', '######', '.###']), (1, 9, ['.##', '####', '#####', '.###', '..#']), (12, 13, ['###', '.##'])],
    [(4, 6, ['..###', '.#####', '######', '.###']), (13, 2, ['.##', '###', '##']), (0, 13, ['###', '.###'])],
    [(11, 5, ['.###', '#####', '.####', '..#']), (3, 1, ['###', '.##']), (5, 11, ['.####', '#####', '.##'])],
]


def tinted(look):
    """A tinted titanium look's letters, and its patches': each the letter's own colour taken a third of the way
    toward the next temper colour at the same lightness (art_metals.PATCHES), so the rings show through a patch."""
    body = M.shades(M.SOURCES[look])
    out = {k: M.hexed(c) for k, c in body.items()}
    source = tuple(M.rgb(c) for c in M.PATCHES[look][1])
    for k, c in body.items():
        target = M.gen_casings.ramp(source, M.T[k])
        scale = M.gen_casings.luma(c) / max(1.0, M.gen_casings.luma(target))
        target = tuple(M.gen_casings.clamp(v * scale) for v in target)
        out[k.upper()] = M.hexed(M.lifted(M.gen_casings.mix(c, target, 0.4)))
    return out


for _tint in ('gold', 'purple', 'blue'):
    for _n, _patches in enumerate(TEMPER):
        texture(f'block/{_tint}_tinted_titanium_block' + (f'_{_n}' if _n else ''),
                lambda look=f'{_tint}_tinted_titanium', p=_patches: draw(patched(LATHE, mask(p)), tinted(look)))

# ================================================================================================ brass clockwork

# The polished brass of the clockwork shafts, cogs and brackets (gen_assets.clockwork_models). Its parts take their
# faces from set places: columns 0 to 2 are the arbor, lit on its left and shaded on its right so the slender rod
# reads round; 3 to 6 by 0 to 3 a hub's face, a domed boss lit on its upper left; 3 to 6 by 4 to 7 the hub's banded
# side; every other face takes a patch its own size from column 8, row 0, so a part's top row is its lit edge, a thin
# rim or spoke shows that alone, and a bridge or plate shades down from it, a sheen running across.
CLOCKWORK = rows_of('''
    lhdkiigjjjjjjjjj
    lhdihgdhhhhhhhhh
    lhdigfdhhhhhhhhh
    lhdgddchhhhhhhhh
    lhdcccchhhhhhhhh
    lhdkkkkhhhhhhhii
    lhdhhhhhhhhhhiih
    lhdccccgghhhiihh
    lhdhhhhgggiihhhh
    lhdhhhhggiihhhhg
    lhdhhhhhiihhhhgg
    lhdhhhhiihhhhggg
    lhdhhhiihhhhgggg
    lhdhhiihhhhggggg
    lhdgiihhhhgggggg
    lhdiihhhhggggggf
''')
texture('block/brass_clockwork', lambda: draw(CLOCKWORK, M.brass_palette()))
