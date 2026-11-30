"""
The off-roader's items (0.66.0, Taran: "Can you make high quality textures for all the items related to off-roaders?"),
each drawn pixel by pixel as the ore items are (gen_ore_items.py): the chassis, the wheel and the body side on, as the
car shows them, a tyre, the raw rubber and rubber its tyres are made of, and the tree tap. Each is sixteen rows of
letters, one per pixel ('.' empty), and its palette, 'O' its outline; light comes from the top left. Their colours are
the car's own and Create's: the frame's steel, its cream rims and red springs, brass, brass casing's dark planks
(andesite casing until 0.74.0), copper, a chest's oak and the awning's red (OffRoaderPaint's FACTORY). Each outline
pixel takes the colour beside it, darkened as the ore items' are since 0.65.0 (gen_ore_items.SHADE): to 0.45 of its
lightness on the top and left, 0.36 on the bottom and right and 0.5 in a crevice inside, never near-black. gen_car.py
writes them.
"""
from PIL import Image

ART = {
    # a tyre two blocks tall, its knobbly tread round the edge, on a cream rim with four nuts round a steel hub
    'offroader_wheel': ((
        '.....OO..OO.....',
        '...OOhlOOmlOO...',
        '...OhllllmmlO...',
        '.OOhlhlllmmmmOO.',
        '.OllhlddddmmmDO.',
        'OllhldWWCCdmmDDO',
        'OhlldWWnCncdDDmO',
        '.OhldWCSsCcdDmO.',
        '.OhldCCssckdDmO.',
        'OhmmdCncnckdddmO',
        'OmmmmdckkkddddDO',
        '.OmmmmdddddddDO.',
        '.OOmmmDDDdddmOO.',
        '...OlDDDDddmO...',
        '...OOmDOODmOO...',
        '.....OO..OO.....',
    ), {'O': '#232327', 'd': '#2F2F34', 'D': '#3B3B41', 'm': '#4A4A51', 'l': '#5D5D65', 'h': '#74747C',
        'k': '#9C998C', 'c': '#C9C6B9', 'C': '#E2DFD3', 'W': '#F5F3EA', 'n': '#A8A598', 's': '#8E9096',
        'S': '#C9CACF'}),
    # the tyre alone, as it comes off the press
    'tyre': ((
        '.....OO..OO.....',
        '...OOhlOOmlOO...',
        '...OhllllmmlO...',
        '.OOhlhlllmmmmOO.',
        '.OllhlOOOOmmmDO.',
        'OllhlO....OmmDDO',
        'OhllO......ODDmO',
        '.OhlO......ODmO.',
        '.OhlO......ODmO.',
        'OhmmO......OddmO',
        'OmmmmO....OdddDO',
        '.OmmmmOOOOdddDO.',
        '.OOmmmDDDdddmOO.',
        '...OlDDDDddmO...',
        '...OOmDOODmOO...',
        '.....OO..OO.....',
    ), {'O': '#232327', 'd': '#2F2F34', 'D': '#3B3B41', 'm': '#4A4A51', 'l': '#5D5D65', 'h': '#74747C'}),
    # the ladder frame side on: the near rail and the far one behind it, a red tow hook on its nose, a coil spring
    # over each axle's hub and the andesite transfer case hung between them
    'offroader_chassis': ((
        '................',
        '................',
        '...OOOOOOOOOOOO.',
        '.OOhhhhhhhhhhhhO',
        'OHHHHHHHHHHHHmmO',
        'OhhhhhhhhhhhhmdO',
        'TmmmmmmmmmmmmddO',
        'OORqOOgbbgOOqROO',
        '.OqRO.OAnAO.ORqO',
        '.ORqO.OggO..OqRO',
        '.OOSOO.OO..OOSOO',
        'OSSsSO....OSSsSO',
        'OSxxsO....OSxxsO',
        'OsxxkO....OsxxkO',
        '.OkkO......OkkO.',
        '..OO........OO..',
    ), {'O': '#26272D', 'd': '#3E3F46', 'm': '#5E5F67', 'h': '#8E8F97', 'H': '#B9BAC1', 'k': '#6E7076',
        's': '#A4A6AC', 'S': '#D2D3D8', 'x': '#44454C', 'q': '#8E3A28', 'R': '#E8805E', 'g': '#5E6963',
        'A': '#829789', 'b': '#A9AFA1', 'n': '#374141', 'T': '#D8483A'}),
    # the rover side on, its nose to the left: the brass hood with its lamp and the cog on top, brass casing sides
    # round dark plank panels under brass trim (andesite until 0.74.0), two seats and the chest behind them with its
    # latch (0.74.0, where the back pole stood), and the striped awning on a brass pole with the copper stack behind
    'offroader_body': ((
        '............OKO.',
        '............OcO.',
        '...OOOOOOOOOOcO.',
        '..OeeffeeffeeffO',
        '..ORRWWRRWWRRWWO',
        '..OqqvvqqvvqqvvO',
        '...OOzOOOOOOOzO.',
        '.OO.OzOssOOhhhhO',
        'OwwOOzOsSOOkkxkO',
        'OYYYYzOSSOOJJJjO',
        'OLyyzYYYYYYYYYYO',
        'OYyyzbpppbppppTO',
        'OYyyzbPPPbPPPPbO',
        'OZZZZggggggggggO',
        '.OOOOOOOOOOOOOO.',
        '................',
    ), {'O': '#2C2621', 'e': '#E45A50', 'R': '#C8322C', 'q': '#972A24', 'f': '#FFFFF6', 'W': '#ECE8DE',
        'v': '#C2BDB0', 'Y': '#FFEB94', 'y': '#FBCC68', 'z': '#D3A155', 'Z': '#B57849', 'b': '#D3A155',
        'g': '#B57849', 'p': '#7E5B3B', 'P': '#654630', 's': '#B0704A', 'S': '#86502F', 'c': '#E77C56',
        'K': '#8E3F26', 'w': '#9C7444', 'L': '#FFF6C8', 'T': '#E25A44', 'h': '#C4893F', 'J': '#A06A2C',
        'j': '#7E5222', 'k': '#5C3A17', 'x': '#E2E2E2'}),
    # a pale slab of set latex, ribbed across its top where the rollers pressed it
    'raw_rubber': ((
        '................',
        '................',
        '................',
        '.....OOOOOOOOOO.',
        '....OabbbbbbbbbO',
        '...OacbbcbbcbbdO',
        '..OabcbbcbbcbddO',
        '.OabcbbcbbcbdddO',
        '.OddddddddddeddO',
        '.OddddddddddeedO',
        '.OeeeeeeeeeeeefO',
        '..OOOOOOOOOOOOO.',
        '................',
        '................',
        '................',
        '................',
    ), {'O': '#76684C', 'a': '#FFFCEC', 'b': '#F6EDCF', 'c': '#E2D4AA', 'd': '#D3C296', 'e': '#BBA878',
        'f': '#A08E62'}),
    # a roll of the cured sheet, its spiral end toward you and its tail unrolled under it
    'rubber': ((
        '................',
        '................',
        '.....OOOOOOOO...',
        '...OONNMMMMMMOO.',
        '..ONMmmmmmmmmmMO',
        '.ONmkkkmMmmmmmmO',
        '.OMkKnkkmMmmmmmO',
        '.OMkNMKkmMmmmmmO',
        '.OmkkkKkmKmmmmmO',
        '..OmkkkmKKKKKKKO',
        '...OOmmKkkkkkkkO',
        '..OKKKKKKKkkkOO.',
        '.OMMMMMMMMMkkO..',
        '.OOOOOOOOOOOO...',
        '................',
        '................',
    ), {'O': '#26262B', 'k': '#36363C', 'K': '#46464D', 'm': '#57575F', 'M': '#6C6C75', 'N': '#82828B',
        'n': '#2E2E33'}),
    # a copper spile with a brass collar where it goes into the bark, and a drop of latex at its lip
    'tree_tap': ((
        '................',
        '................',
        '.OOO............',
        'OtrsOO..........',
        'OusYzOOO........',
        'OuzyZCrrOOO.....',
        'OuzyZssrrrrOO...',
        'OuzZZtsssssrrOO.',
        'OOuZZuttttttssrO',
        '.OOOOOuuuuuutwtO',
        '......OOOOOOOwO.',
        '.............LO.',
        '............LlO.',
        '............lO..',
        '.............O..',
        '................',
    ), {'O': '#6D3421', 'C': '#FCB59F', 'r': '#FC9982', 's': '#E77C56', 't': '#C15A36', 'u': '#9C4529',
        'w': '#6A3322', 'L': '#FFFFFA', 'l': '#E2DED2', 'y': '#FBCC68', 'Y': '#FFEB94', 'z': '#B57849',
        'Z': '#8A5638'}),
}


# how dark an outline pixel is against the colours beside it: on the lit top and left, the shadowed bottom and right,
# a corner open both ways, and a crevice inside the drawing; and the darkest it goes, as luma
OUTLINE_LIT, OUTLINE_SHADOW, OUTLINE_CORNER, OUTLINE_CREVICE, OUTLINE_FLOOR = 0.45, 0.36, 0.405, 0.5, 22
NEXT = ((1, 0), (-1, 0), (0, 1), (0, -1))


def luma(rgb):
    return 0.299 * rgb[0] + 0.587 * rgb[1] + 0.114 * rgb[2]


def texture(name, art=None):
    """
    The item's 16x16 texture from its rows in ART, or `art` (rows and palette) drawn by another file the same way, its
    outline tinted from the colours beside it.
    """
    rows, palette = art or ART[name]
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), name
    colour = {k: tuple(int(v[i:i + 2], 16) for i in (1, 3, 5)) for k, v in palette.items()}

    def at(x, y):
        return rows[y][x] if 0 <= x < 16 and 0 <= y < 16 else '.'

    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            ch = at(x, y)
            if ch == '.':
                continue
            rgb = colour[ch]
            if ch == 'O':
                beside = [colour[at(x + dx, y + dy)] for dx, dy in NEXT if at(x + dx, y + dy) not in '.O']
                if not beside:
                    beside = [colour[at(x + dx, y + dy)] for dx in (-1, 0, 1) for dy in (-1, 0, 1)
                              if at(x + dx, y + dy) not in '.O']
                if beside:
                    lit = at(x - 1, y) == '.' or at(x, y - 1) == '.'
                    shadow = at(x + 1, y) == '.' or at(x, y + 1) == '.'
                    k = (OUTLINE_CORNER if lit and shadow else OUTLINE_LIT if lit else OUTLINE_SHADOW if shadow
                         else OUTLINE_CREVICE)
                    mean = [sum(c[i] for c in beside) / len(beside) * k for i in range(3)]
                    lift = max(1.0, OUTLINE_FLOOR / max(luma(mean), 1))
                    rgb = tuple(min(255, round(v * lift)) for v in mean)
            px[x, y] = rgb + (255,)
    return img
