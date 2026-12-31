"""The pictures of the crystal pockets (0.170.0): the sheets their crystals take their pixels from, vein quartz, and the
ochres the ores in them rust to. shape_pockets.py builds the crystals, gen_pockets.py writes the models, block states,
data and text round them.

A mineral's crystals are drawn from two 32 by 32 sheets of strips. For a crystal one to five pixels across the small sheet
has a strip as wide, lit on its left edge and shaded on its right, and a darker one for the faces turned away from the
light; the big sheet has six and eight. A strip's top row is the crystal's tip and it darkens toward the rock the crystal
grows from. A pixel on a sheet is a pixel of the model, so crystals are drawn at the game's own grain however long they are.
"""
from PIL import Image

import hand_drawn as H
from hand_drawn import rows_of, texture

S = 32  # a sheet's side in pixels, two to a unit of a face's uv

# ================================================================================================ crystals

# each mineral's tones, darkest first (a to g), the last its glint
TONES = {
    'stibnite': ('#333D50', '#4C5A72', '#6A7A94', '#8E9DB5', '#B4C1D4', '#D8E1EE', '#F8FCFF'),
    'calaverite': ('#6B4E16', '#94702A', '#BE9640', '#DDB95A', '#F0D27E', '#FAE8B0', '#FFFCE8'),
    'celestine': ('#3E628F', '#5681B3', '#78A3CF', '#9BC1E3', '#BCD9F1', '#DAECFA', '#F8FCFF'),
    'barite': ('#96603F', '#BA8258', '#D8A778', '#EAC79C', '#F4DDBC', '#FBEEDA', '#FFFDF6'),
    'native_bismuth': ('#5A434E', '#7C616B', '#A2858B', '#C4A8AA', '#DEC9C8', '#F0E3E1', '#FFFAF8'),
    'wolframite': ('#1F1816', '#2F2623', '#423734', '#5C4F4B', '#7F716C', '#AEA19B', '#E6DDD8'),
    'molybdenite': ('#434959', '#5C6477', '#7A839A', '#9BA4B9', '#BCC4D4', '#DBE0EA', '#FAFBFF'),
    'arsenopyrite': ('#66655F', '#8E8D85', '#B7B6AC', '#D8D7CB', '#ECEADF', '#F8F7EE', '#FFFFFC'),
    'rock_crystal': ('#9BA3B6', '#B7BECD', '#CFD5E0', '#E2E7EE', '#EFF2F7', '#F8FAFC', '#FFFFFF'),
    # the purple fluorite calaverite grows on
    'fluorite': ('#4A2C74', '#653F9A', '#8257BC', '#A077D4', '#BE9CE6', '#DCC6F4', '#F6EEFF'),
}
MINERALS = [m for m in TONES if m not in ('rock_crystal', 'fluorite')]

# the strips: a crystal's width -> its lit face's columns and its shaded face's, in tones
LIT = {1: 'f', 2: 'fd', 3: 'fed', 4: 'gfed', 5: 'gfeed', 6: 'gfeeed', 8: 'gffeeedd'}
DIM = {1: 'c', 2: 'db', 3: 'dcb', 4: 'dccb', 5: 'ddccb', 6: 'ddcccb', 8: 'dddcccbb'}
SMALL, BIG = (1, 2, 3, 4, 5), (6, 8)

# grooves along a crystal (every other inner column a tone darker), or lines across it (rows a tone darker)
ALONG = {'stibnite', 'calaverite', 'wolframite'}
ACROSS = {'rock_crystal': (8, 17), 'arsenopyrite': (6, 13), 'celestine': (12,), 'fluorite': (3, 7, 12, 18, 25)}


def layout(widths):
    """Where each strip starts on a sheet: {(lit, width): x}, the lit ones first."""
    at, x = {}, 0
    for lit in (True, False):
        for w in widths:
            at[lit, w] = x
            x += w
    assert x <= S, x
    return at


SMALL_AT, BIG_AT = layout(SMALL), layout(BIG)


def strip(w, lit):
    """The sheet a face as wide as w takes its pixels from, and the column its strip starts at."""
    return ('big', BIG_AT[lit, w]) if w in BIG else ('small', SMALL_AT[lit, w])


def sheet(mineral, widths):
    tones = [H.colour(c) for c in TONES[mineral]]
    img = Image.new('RGBA', (S, S), tones[2])
    px = img.load()
    for (lit, w), x0 in layout(widths).items():
        for i, letter in enumerate((LIT if lit else DIM)[w]):
            for y in range(S):
                t = 'abcdefg'.index(letter)
                if y < 2:
                    t += 1
                elif y >= 20:
                    t -= 1
                if mineral in ALONG and 0 < i < w - 1 and i % 2:
                    t -= 1
                if (y - i // 2) in ACROSS.get(mineral, ()) and i >= w // 3:
                    t -= 1
                px[x0 + i, y] = tones[max(0, min(6, t))]
    return img


for _m in TONES:
    texture(f'block/crystal/{_m}', lambda m=_m: sheet(m, SMALL), wrap=False)
    texture(f'block/crystal/{_m}_big', lambda m=_m: sheet(m, BIG), wrap=False)


# native bismuth's tarnish: gold, blue, violet and green, a lit half and a shaded one of each
def tarnish():
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for i, (lit, dim) in enumerate((('#E2BE58', '#B08A30'), ('#6C9CE0', '#3E6CB4'), ('#A878D2', '#7848A6'),
                                    ('#74C4B4', '#46948A'))):
        for x in range(4 * i, 4 * i + 4):
            for y in range(16):
                px[x, y] = H.colour(lit if y < 8 else dim)
    return img


texture('block/crystal/tarnish', tarnish, wrap=False)


# ================================================================================================ ochres

# What the ores in a pocket's outcrop and thread rust to: a film of powder over the rock, thick in its hollows (H h),
# thin and broken at its edges (d), the bare rock ('.') between. Two drawings, each also turned over its diagonal.
OCHRE_A = rows_of('''
    mm..........dmmm
    hmm...dd.....mhh
    hhmd.mmmd...dmhh
    hhhmmmhhm....mmh
    mhhhhhhhmmd...dm
    .mmhhHHhhhmm....
    ..dmhhHhhhmd..mm
    ...mmhhhmm...mmh
    .dmm.mmmd...mmhh
    mmhmm.......dmhm
    hhhhmd...dd..mmd
    mhHHhmmmmmm.....
    dmhhhhhhhhhmd...
    .mmmhhhHhhmm..dm
    ...d.mmhhmd...mm
    m......dmd....mm
''')
OCHRE_B = rows_of('''
    .dmmhhmd.....dmm
    ..mmhhhmmd....dd
    ...dmhHhhmm.....
    dd...mhHHhhmmd..
    mmm..dmhhhhhhmm.
    hhmd..mmhhmmhhmd
    hhhmm..dmmd.mmhm
    mhhhmd...d...dmm
    dmmhhmm.........
    ..dmhhhm...dmmd.
    ...mmhhhmmmmhhmm
    .....mhHhhhhHhhm
    .dm..dmmhhhhhmm.
    dmmm...dmmhmmd..
    mhhm.....dmm....
    mmhmd....mm....d
''')
OCHRES = {
    # a pale straw powder, once stibnite
    'antimony_ochre': {'H': '#F4EBC8', 'h': '#E9DCAC', 'm': '#D9C88F', 'd': '#BDA973'},
    # native bismuth's, greenish yellow
    'bismuth_ochre': {'H': '#E6E89C', 'h': '#D6D87C', 'm': '#C0C264', 'd': '#A0A250'},
    # wolframite's: the brightest yellow of them
    'tungstic_ochre': {'H': '#FCE670', 'h': '#F4D34C', 'm': '#E2BA38', 'd': '#C09A30'},
    # molybdenite's, canary
    'molybdic_ochre': {'H': '#FAF4A0', 'h': '#EFE778', 'm': '#DCD160', 'd': '#BCB050'},
    # arsenopyrite's scorodite, a grey sea green
    'scorodite': {'H': '#C8E2CE', 'h': '#AED0B8', 'm': '#94B9A2', 'd': '#789C88'},
    # calaverite's: gold gone to a dull brown sponge as its tellurium washed out
    'mustard_gold': {'H': '#E0B858', 'h': '#C99C42', 'm': '#AE8236', 'd': '#8C6830'},
}


def turned(rows):
    """A drawing turned over its diagonal from the top left to the bottom right."""
    return [''.join(row[i] for row in rows) for i in range(16)]


OCHRE_LOOKS = [OCHRE_A, OCHRE_B, turned(OCHRE_A), turned(OCHRE_B)]
for _name, _palette in OCHRES.items():
    for _k, _rows in enumerate(OCHRE_LOOKS):
        texture(f'block/{_name}' + (f'_{_k}' if _k else ''), lambda r=_rows, p=_palette: H.draw(r, p))


# ================================================================================================ the glint

# a small star of light opening on a crystal's face, white as the game colours it (client/GlintParticle.java)
GLINTS = ['''
    ........
    ........
    ........
    ...e....
    ..eWe...
    ...e....
    ........
    ........
''', '''
    ........
    ........
    ...e....
    ...w....
    .ewWwe..
    ...w....
    ...e....
    ........
''', '''
    ...e....
    ...w....
    ..ewe...
    .ewWwe..
    ewWWWwe.
    .ewWwe..
    ..ewe...
    ...w....
''']
CLEAR = {'W': 255, 'w': 190, 'e': 90}  # how solid each letter is, all of them white


def glint(rows):
    img = Image.new('RGBA', (8, 8), (255, 255, 255, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != '.':
                img.putpixel((x, y), (255, 255, 255, CLEAR[ch]))
    return img


for _k, _text in enumerate(GLINTS):
    texture(f'particle/crystal_glint_{_k}', lambda t=_text: glint(rows_of(t)), lone=1, wrap=False)
