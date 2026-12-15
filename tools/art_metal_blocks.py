"""The worked metals' blocks drawn by hand (hand_drawn.py): steel cast with its mill scale and its exposed looks,
aluminium polished, bronze beaten by hand, and the polished brass of the clockwork parts. Until 0.146.0
gen_metal_blocks.py painted them a pixel at a time, with a random shade in each, so they came out with 35 to 78
colours and up to half their pixels alone; aluminium's, bronze's and the clockwork's are the same designs typed as
letters, and steel's is new (Taran asked for one that reads as a raw material). Titanium's lathe-faced block and its
temper colours stay in gen_metal_blocks, as Taran asked on 15 Dec 2026.

Each keeps its metal's palette from art_metals (the one its kinetic parts and casings are drawn in), so a block of
steel sits beside a steel casing in the same greys. The letters a to l run darkest to brightest along a look's
palette; on exposed steel G and I are its rust, brown and orange. gen_assets asks image() for them.
"""
import math

import art_metals as M
import hand_drawn as H
from hand_drawn import draw, rows_of, texture

OPTIONS = {}


def image(name):
    """A drawing checked against hand_drawn's rules, for gen_assets to save."""
    return H.check(name, H.TEXTURES[name]())


def mask(patches):
    """A 16 x 16 mask from patches laid at (x, y), wrapping round the edges as the block tiles."""
    out = [['.'] * 16 for _ in range(16)]
    for x0, y0, shape in patches:
        for dy, line in enumerate(shape):
            for dx, ch in enumerate(line):
                if ch == '#':
                    out[(y0 + dy) % 16][(x0 + dx) % 16] = '#'
    return [''.join(r) for r in out]


# ================================================================================================ steel, as cast
#
# Taran, 15 Dec 2026: "For the steel block, can you make a new texture that reads more as a raw material?" So no
# tread plate: a block of the metal as the mill turns it out, a cast block with a chamfered edge, lit along its top and
# left (k, j) and shaded along its bottom and right (g, f). Its face is plain steel (i) with a broad soft sheen along
# the diagonal from upper left to lower right (j), and a few short dark streaks of the mill scale left on it (h), as
# steel stock is before anyone has worked it.
STEEL_CAST = rows_of('''
    kkkkkkkkkkkkkkkj
    kjjjjjjjjjjjjjhf
    kjiiiiiiijjjiigf
    kjiiiihhiiijjigf
    kjihhiiiiiiijjgf
    kjiiiiiiiiiiijgf
    kjjiiiiiiihhiigf
    kjjjiiiiiiiiiigf
    kjijjiiiiiiiiigf
    kjiijjiiihhhiigf
    kjiiijjiiiiiiigf
    kjihhijjiiiiiigf
    kjiiiiijjiiiiigf
    kjiiiiiijjiiiigf
    khggggggggggggff
    jfffffffffffffff
''')
texture('block/steel_block', lambda: draw(STEEL_CAST, M.palette('steel')))


def rusted(rows, mask, keep):
    """rows with rust over the mask's '#': brown (G) at a patch's edge and its bright orange (I) inside, where all four
    neighbours are rusted too; letters in keep stay bare metal."""
    def inside(x, y):
        return mask[y % 16][x % 16] == '#'
    out = []
    for y, row in enumerate(rows):
        line = ''
        for x, ch in enumerate(row):
            if inside(x, y) and ch not in keep:
                core = all(inside(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
                line += 'I' if core else 'G'
            else:
                line += ch
        out.append(line)
    return out


# Exposed steel's rust lies where water stands, in patches over its face, never on its lit edge. Each of its four looks (picked at random per block, gen_assets.WEATHERED_LOOKS) has about a fifth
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
            lambda p=_patches: draw(rusted(STEEL_CAST, mask(p), 'k'), M.palette('exposed_steel')))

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
