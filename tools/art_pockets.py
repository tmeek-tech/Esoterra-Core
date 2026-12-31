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

# What the ores in a pocket's outcrop and thread rust to: a film of powder over the rock, thickest where it gathers (H, h),
# worn thin (m) and thinner still at its ragged edges, where the rock shows through it (d), and the bare rock ('.') between.
# Three drawings for any face, then two that the rain has run down the rock, for upright ones alone.
OCHRE_LOOKS = [rows_of(rows) for rows in ('''
    ..hhmhhm.....dd.
    ..mhhhmd........
    ...mhm..........
    dddd..........dd
    mmmd.........dmm
    hhmd........mhmh
    hhmm.......mhhmh
    mmmmd......mhhhm
    mhhhmd......mmmm
    Hhmmmdd.......dh
    Hhmdmddd.......h
    Hhmdd.........mh
    Hhddm........dmh
    Hhddd........dmh
    mmddm........dmm
    ..mmmmmd.....dd.
''', '''
    mhHhmddddmmhHHHh
    mhhhmddddmhhHhhh
    mmd...ddmhHhhddm
    md...mmhhhhm...d
    d...mhhhhmd.....
    ....mhhhhd......
    ....dhHhhd......
    ....mhhhmd......
    ....dmmdddddd...
    ........dhhmd.d.
    dd......dhHhddmd
    dd......mhHhddmd
    ........mhHhmdd.
    ..d.....hHHhhmmd
    .ddd....hhHhhhhm
    mmhhm..dmmhhHHHh
''', '''
    Hhhd.....mhhHHHH
    Hhmm.....mhhhhhh
    hhmmd....mmmd.dm
    mmmmm....mm....d
    .dmhhm..ddd.....
    ....dmmd........
    d....mhm....dddd
    md...mhm....dddd
    md..dmmd......dm
    mmdddmdd.......d
    mmmmmmdddd.....d
    hmddmmddddd....m
    hm..dd..dmmmdddm
    hhd.....dmhmmmmh
    Hhh......mhhhhhH
    HHhd.....mhhHHHH
''', '''
    .......dmmmhhm..
    .......dmmmhhm..
    .dmd....mmdhhm..
    mmmmd...dmdmhmmm
    md.dd...dd.dmmmm
    m.......d..ddd.d
    d.....mmd...d...
    d.....dmdddddd.d
    hd.....ddmhmdddm
    hm......dhHh...m
    mmd......hHm...d
    mmd......hHhmd.d
    mmd......mhHHhdd
    dd.......hhHHhmd
    ........dhhHHh..
    ........mmmhhm..
''', '''
    mhmddmhm.......d
    hhmddmmm......mh
    Hhhhhmdd......hh
    HHHHHhmm......dh
    hhhHHHhm.......m
    .dmhhhmd........
    ..dhhmd.........
    ..dhHhd.........
    ..dhHhmm........
    ..dhHHhh........
    dddhHHhm.......d
    hmdhHHHhd....ddm
    Hhdmhhhhm....ddh
    Hh..mhhhm...dmmh
    Hh...mhhd...mhhH
    hhd..mhm.....dmh
''')]
# each one's colour, and the rock it stains, by its usual tone
QUARTZ, TUFF = '#E2E5EA', '#6C6D66'
OCHRES = {
    'antimony_ochre': ('#DCCA8C', QUARTZ),  # a pale straw powder, once stibnite
    'bismuth_ochre': ('#C3C878', QUARTZ),  # native bismuth's, greenish yellow
    'tungstic_ochre': ('#E0BE4E', QUARTZ),  # wolframite's: the brightest yellow of them
    'molybdic_ochre': ('#DDD67A', QUARTZ),  # molybdenite's, canary
    'scorodite': ('#9CC4AC', QUARTZ),  # arsenopyrite's, a grey sea green
    'mustard_gold': ('#C08F38', TUFF),  # calaverite's: gold gone to a dull brown sponge as its tellurium washed out
}


def film(colour, rock):
    """A stain's palette: itself where it is thick, darker where it gathers, and more and more of the rock as it thins."""
    colour, rock = H.colour(colour)[:3], H.colour(rock)[:3]
    over = lambda share: tuple(round(r + (c - r) * share) for c, r in zip(colour, rock))
    return {'H': tuple(round(c * .88) for c in colour), 'h': colour, 'm': over(.72), 'd': over(.42)}


for _name, (_colour, _rock) in OCHRES.items():
    for _k, _rows in enumerate(OCHRE_LOOKS):
        texture(f'block/{_name}' + (f'_{_k}' if _k else ''), lambda r=_rows, p=film(_colour, _rock): H.draw(r, p))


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
