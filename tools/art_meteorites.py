"""The pictures of the moon's meteorites (0.160.0, hand_drawn.py): the torn metal of an iron meteorite in four looks,
the skin of the pieces of it lying loose, and the dark glass its impact left, in four. gen_meteorites.py writes their
models, recipes and text; the pieces' item is gen_ore_items.py's and the residue's gen_chem_items.py's.

An iron meteorite on Earth is smooth and thumbprinted, because the air melted it on the way down. The moon has no air,
so these are drawn as what a slow impact leaves: metal torn along its crystals into flat, sharp-edged faces, each turned
its own way and so its own grey. On the loose pieces a torn edge shines and the side under it is dark. The lumps are
walls of the same metal several blocks across, where that much contrast was static: their greys are closer together,
and most of a lump is the two plain looks, with a fresh tear or a broken edge here and there (gen_meteorites.WEIGHTS).
Two drafts went before: a net of crossing bars, the pattern acid brings out of a cut face, which read as letters and
waits for a cut and etched block, and bronze nodules of troilite, iron sulfide, which on a whole lump read as gold ore
and are kept for the pieces' item.

The glass is dust the impact melted: a dark blue-grey, broken in the wide shell-shaped scoops glass breaks in, one of
them with a lit lip, and in one look a crumb of pale rock that never quite melted, as the Apollo samples have.
"""
import hand_drawn as H
from hand_drawn import texture

# ================================================================================================ the metal

METAL = {'k': '#383C43', 'd': '#454950', 'b': '#53575D', 'm': '#62666B', 'l': '#757A7D', 'h': '#8F9292', 'H': '#B6B5B0',
         'u': '#A08C68', 'T': '#857352', 't': '#675A43'}
# the same metal in a wall of it, its greys closer together
LUMP = {'d': '#4C5057', 'b': '#585C62', 'm': '#62666B', 'l': '#6C7175', 'h': '#7F8486', 'H': '#A9AAA6'}

METEORITE = [
    [   # a broad lit face standing over a darker one
        'mmmmmmmmmlllllll',
        'mmmmmmmmhlllllll',
        'bmmmmmmhllllllll',
        'bbmmmmhllllllllm',
        'bbbmmhllllllllmm',
        'bbbmhllllllllmmm',
        'bbbmdllllllllmmm',
        'bbmmddbbllllmmmm',
        'bmmmdbbbbbllmmmm',
        'mmmmbbbbbbbbmmmm',
        'mmmmbbbbbbbbbbmm',
        'mmmbbbbbbbbbbbbm',
        'mmmmmbbbbbbbbbmm',
        'mmmmmmmbbbbbbmmm',
        'mmmmmmmmmbbbmmmm',
        'mmmmmmmmmmmmmmml',
    ],
    [   # a tear running up to the right, fresh along its edge
        'lllllmmmmmmmmmmm',
        'llllllmmmmmmmmmm',
        'lllllllmmmmmmmHh',
        'llllllllmmmmmhdd',
        'mlllllllmmmmhddb',
        'mmmlllllmmmhddbb',
        'mmmmmlllmmhddbbb',
        'mmmmmmmlmhddbbbb',
        'mmmmmmmmhddbbbbb',
        'bmmmmmmmmdbbbbbb',
        'bbmmmmmmmmbbbbbb',
        'bbbbmmmmmmmbbbbb',
        'bbbbbmmmmmmmbbbm',
        'bbbbbbmmmmmmmbmm',
        'bbbbmmmmmmmmmmmm',
        'bbmmmmmmmmmmmmmm',
    ],
    [   # an edge where a plate has come away
        'bbbbbmmmmmmmmmmm',
        'bbbbbbmmmmmmmmmm',
        'bbbbbbbmmmmmmmml',
        'mbbbbbbmmmmmmmll',
        'mmmbbbmmmmmmmlll',
        'mmmmmmmmmmmmmlll',
        'lmmmmmmmmmmmmmll',
        'llmmmmmmmmmmmmml',
        'lllmmmmmmmmmmmmm',
        'llllhhhhhmmmmmmm',
        'lllddddddhhhhmmm',
        'llmmbbbbbdddddhh',
        'lmmmbbbbbbbbbbdd',
        'mmmmmbbbbbbbbbbb',
        'mmmmmmbbbbbbbbbm',
        'mmmmmmmmbbbbbmmm',
    ],
    [   # two quiet faces
        'mmmmmmmmmmmbbbbb',
        'mmmmmmmmmmmmbbbb',
        'lmmmmmmmmmmmmbbb',
        'lllmmmmmmmmmmmbb',
        'lllllmmmmmmmmmmb',
        'lllllllmmmmmmmmm',
        'llllllllmmmmmmmm',
        'lllllllmmmmmmmmm',
        'llllllmmmmmmmmmm',
        'lllllmmmmmmbbmmm',
        'llllmmmmmbbbbbmm',
        'lllmmmmbbbbbbbbm',
        'llmmmmmmbbbbbbbb',
        'lmmmmmmmmbbbbbbm',
        'mmmmmmmmmmbbbmmm',
        'mmmmmmmmmmmbbbmm',
    ],
]
for _n, _rows in enumerate(METEORITE):
    texture(f'block/iron_meteorite_{_n}', lambda r=_rows: H.draw(r, LUMP))

# The loose pieces' skin: a lit top (the upper left patch), a side with a torn bright edge along its top (the upper
# right), and a duller top and side under them for the piece's smaller half. gen_meteorites.PATCHES says where each is.
PIECES = [
    'lhhhlmmb' 'HhllhhHl',
    'hllmmmbb' 'lmmbmmbm',
    'lmmmmhmb' 'mbbbbbbb',
    'lmmbhlmb' 'bbdbbdbb',
    'mmbhlmbb' 'bddbbddd',
    'mbbllbbd' 'dddddddk',
    'mbbmbbdd' 'dkkddkkk',
    'bbbbbddd' 'kkkkkkkk',
    'hllmmbbd' 'hHllhhlm',
    'lmmmbbbd' 'mlmbmmbb',
    'mmmbbubd' 'bbbbbbbb',
    'mmbbbbbd' 'bddbbbdd',
    'mbbbbbdd' 'ddddddkd',
    'bbbbbddd' 'dkddkkkk',
    'bbbbdddd' 'kkkkkkkk',
    'bbdddddd' 'kkkkkkkk',
]
texture('block/meteoritic_iron', lambda: H.draw(PIECES, METAL))

# ================================================================================================ the glass

GLASS = {'0': '#2E3235', '1': '#363B3F', '2': '#3F454A', '3': '#4C555A', '4': '#6E7B80', 'c': '#5F5E5A', 'C': '#7A7771'}

IMPACT_GLASS = [
    [   # one wide scoop, its far lip lit
        '1111111100000000',
        '1111111110000000',
        '1111111111000000',
        '2111111111110000',
        '2211111111111100',
        '3221111111111111',
        '4332211111111111',
        '1443322211111111',
        '1111433322221111',
        '0111111443332222',
        '0001111111144333',
        '0000111111111111',
        '0000011111111111',
        '0000000111111111',
        '1000000001111111',
        '1110000000111111',
    ],
    [   # two smaller ones, one inside the other
        '1111111111112222',
        '1111111111122222',
        '0011111111222211',
        '0000111112222111',
        '0000011122221110',
        '0000011222211100',
        '0000112223111000',
        '1001122231110000',
        '1111222311100000',
        '1112223411000011',
        '1122231110001111',
        '1222311100011111',
        '1223111000111111',
        '1111110001111111',
        '1111100001111122',
        '1111100011111222',
    ],
    [   # smooth, with a crumb of rock that never melted
        '0011111111111000',
        '0111111111111100',
        '1111111111111110',
        '1111111111111111',
        '1111111111111111',
        '1111111111111111',
        '1111111111111111',
        '1111Cc1111111222',
        '1111cc1111122222',
        '1111101111222222',
        '1111111112222221',
        '1111111122222111',
        '1111111122221111',
        '1111111111111111',
        '0111111111111110',
        '0011111111111100',
    ],
    [   # smooth, with a flat face in it
        '1111111111111111',
        '1111111111111111',
        '1111100001111111',
        '1111000000011111',
        '1110000000000111',
        '1100000000000011',
        '1110000000000001',
        '1111100000000011',
        '1111111000000111',
        '2111111110001111',
        '2211111111111111',
        '2221111111111111',
        '2222111111111111',
        '2222211111111111',
        '1222221111111111',
        '1112211111111111',
    ],
]
for _n, _rows in enumerate(IMPACT_GLASS):
    texture(f'block/impact_glass_{_n}', lambda r=_rows: H.draw(r, GLASS))
