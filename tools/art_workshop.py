"""The early game's workshop, hand-drawn (0.109.0, hand_drawn.py): the Furnace's lining and fire bed, the Bellows'
leather and nozzle, the stone anvil in its three wears, the crucible small and big, fired and unfired, its frame, and
the rough metal a spill sets into. Until 0.108.2 these were the noisiest textures in the mod, painted a random shade a
pixel.

Letters used in most grids, lit from the upper left: h highlight, l lit, m body, d shade, s deep shade, o the joints or
gaps between shapes. A grid's own letters are listed by its palette.
"""
import hand_drawn as H
from hand_drawn import rows_of, swap, texture

OPTIONS = {}


# ================================================================================================ the Furnace
#
# Its chamber is lined in stone blackened by years of fire (kiln_inside), seen through the front's openings on the
# chamber's walls, which show rows 2 to 14: rows 4 to 9 through the chamber's opening, 11 to 14 below the grate. Lit
# (kiln_inside_lit), the fire under the grate warms the lowest course of stones (its letters in capitals), lights their
# undersides (W) and glows in its joints (g, G). One drawing for both: cold, the capitals are the stones' own shades.
LINING = rows_of('''
    lmooohlmoooooohl
    mmmohmmmmohmohmm
    mdsolmmdsomsommm
    dsoomddsoooooomd
    oooooooooooooooo
    oohllmoohllmoooo
    ohmmmdohmmmmllmo
    olmmmdolmmmmmmdo
    ommmdsommmmmmdso
    oomdsooomddddsoo
    oooooooooooooooo
    MgggHLLLLMgggHLL
    MDgHMMMMMMDgHMMM
    DSgMMMMMMDSgMMMM
    WGGGWWWWWWGGGWWW
    gggggggggggggggg
''')
# sooted stone, vanilla's furnace greys taken a third darker
SOOT = {'o': '#1A1817', 's': '#272423', 'd': '#312E2C', 'm': '#3C3836', 'l': '#4B4644', 'h': '#5A5450'}
LINING_COLD = dict(SOOT, H=SOOT['h'], L=SOOT['l'], M=SOOT['m'], D=SOOT['d'], S=SOOT['s'], W=SOOT['d'],
                   g=SOOT['o'], G=SOOT['o'])
# lit: the lowest course warmed by the fire's light, its undersides brightest, the joints glowing in the fire's own
# colours (vanilla's campfire and magma), the brighter where they open on the firebox
LINING_LIT = dict(SOOT, H='#6E5446', L='#5E463A', M='#4E3A30', D='#412F28', S='#33251F', W='#8A4E2C',
                  g='#4E1E0E', G='#A0401A')


def lining(lit):
    return H.draw(LINING, LINING_LIT if lit else LINING_COLD)


texture('block/kiln_inside', lambda: lining(False))
texture('block/kiln_inside_lit', lambda: lining(True))


# The fire bed (the firebox's floor, seen through its low opening: rows 1 to 14 from above and a strip of row 13 from
# the front). Lit, a heap of coals glowing yellow on their upper left and deep red under, in the dark char between them
# (kiln_embers); cold, the same heap gone to grey ash (kiln_ash).
BED = rows_of('''
    ohlophlmohlooooo
    hlmdolmdomdohlmo
    lmdspdspoooolmdo
    odspoopohloomspo
    oopoohlomdooopoo
    hlmohlmdoohlmooo
    lmdolmdspolmdooo
    dspoodspoodspooo
    opoooopoooopohlo
    ohlmohlmoohloomd
    plmdolmdohlmdods
    odspodspolmdspop
    oopooopooodspooo
    ooohlmohlmopohlo
    ooolmdomdspohmdo
    oooospooopoooooo
''')
# p is the shadow each coal casts down and to its right. Lit: coals glowing yellow to deep red on a bed glowing red
# (vanilla's campfire embers and magma); cold: charcoal lumps in pale ash.
EMBERS = {'o': '#6A2210', 'p': '#4A180C', 's': '#9A3414', 'd': '#C8521A', 'm': '#EE8424', 'l': '#FAB446',
          'h': '#FDE69A'}
ASH = {'o': '#8C8680', 'p': '#6E6964', 's': '#1C1A19', 'd': '#262322', 'm': '#322F2D', 'l': '#46423F', 'h': '#5E5955'}

texture('block/kiln_embers', lambda: H.draw(BED, EMBERS))
texture('block/kiln_ash', lambda: H.draw(BED, ASH))

# The choices on Taran's cards, A as built.
# lining B: laid in firebrick courses, sooted as the stones are, its lowest course warmed by the fire as theirs is
LINING_BRICK = rows_of('''
    oooooooooooooooo
    hlllllmohlllllmo
    lmmmmmdolmmmmmdo
    mdddddsomdddddso
    oooooooooooooooo
    llmohlllllmohlll
    mmdolmmmmmdolmmm
    ddsomdddddsomddd
    oooooooooooooooo
    hlllllmohlllllmo
    lmmmmmdolmmmmmdo
    mdddddsomdddddso
    gggggggggggggggg
    LLMGHLLLLLMGHLLL
    MMDGLMMMMMDGLMMM
    WWWGWWWWWWWGWWWW
''')
# fire bed B: logs burnt down to charcoal lying over the coals, their char split into blocks by cracks glowing red
# (r) to orange (y); cold, the charcoal's cracks grey with ash. c is char, b its lit edges.
BED_LOGS = rows_of('''
    oommoolmmooommoo
    bbbbrbbbbbbrbbbb
    ccccrcccccccrccc
    yrrrrrrryrrrrrrr
    cccccccrcccccccr
    pppppppppppppppp
    oobbbbbrbbbbbboo
    obccccrcccccccbo
    odrrryrrrrrryrdo
    obcccccccrccccpo
    oobccrccccccccpo
    oppppppppppppppo
    lmoomlmoooolmmoo
    bbbrbbbbbbrbbbbb
    cccrccccccrccccc
    pppppppppppppppp
''')
LOGS_LIT = dict(EMBERS, c='#1E1614', b='#33282A', r='#B23A12', y='#F08A2A')
LOGS_COLD = dict(ASH, m='#9A948E', l='#A8A29C', c='#1C1A19', b='#322F2D', r='#5A5550', y='#787370')
OPTIONS['kiln_lining'] = {
    'title': "The Furnace's lining: fieldstone or firebrick",
    'cols': 2,
    'looks': {
        'A': ('fieldstones, blackened (as built)', [('kiln_inside', lambda: lining(False)),
                                                    ('kiln_inside_lit', lambda: lining(True))]),
        'B': ('firebrick courses, blackened', [('kiln_inside', lambda: H.draw(LINING_BRICK, LINING_COLD)),
                                               ('kiln_inside_lit', lambda: H.draw(LINING_BRICK, LINING_LIT))]),
    },
}
OPTIONS['kiln_fire'] = {
    'title': "The Furnace's fire bed: a heap of coals, or logs burnt down",
    'cols': 2,
    'looks': {
        'A': ('a heap of glowing coals (as built)', [('kiln_embers', lambda: H.draw(BED, EMBERS)),
                                                     ('kiln_ash', lambda: H.draw(BED, ASH))]),
        'B': ('charred logs, cracks glowing', [('kiln_embers', lambda: H.draw(BED_LOGS, LOGS_LIT)),
                                               ('kiln_ash', lambda: H.draw(BED_LOGS, LOGS_COLD))]),
    },
}


# ================================================================================================ rough metal
#
# Metal spilled from a crucible and set hard where it fell (rough_<metal>, one for each molten metal): smooth rounded
# lumps run together, each lit on its upper left with a glint (g), shadowed where they meet (o). One drawing in every
# metal's colours.
ROUGH = rows_of('''
    ohhlmohhhhlmmooo
    hglmdohgllmmmdoh
    llmmsolllmmmdsoh
    lmmdsoommmddssoh
    mmdssooomssssoom
    dssoohlooooooloo
    ooohhlllmohhhlmo
    ohhgllmmdohglmmd
    oolllmmmsohmmmds
    hoommmddsommddso
    gloolddssooddsoh
    lmmoddsoohoosohl
    mmsoosohhlmooolm
    lddsoohgmmssoooo
    dssoooldssooohmo
    ooohlooooohlooso
''')
# Each metal's (body, shade, light) as spilled metal looks: its own colours, as its ingot's are. Steel, aluminium,
# tin, lead and bronze are gen_assets' PALETTES' (their plates and blocks).
ROUGH_METAL = {
    'iron': ('#A8A8A8', '#5E5E60', '#DADADA'),
    'gold': ('#E6B42E', '#966612', '#FFE678'),
    'copper': ('#C66A40', '#7A3822', '#EC9A6E'),
    'zinc': ('#A6B0A6', '#606A64', '#D0DAD2'),
    'brass': ('#D2A24A', '#805820', '#F2D282'),
    'steel': ('#525357', '#333338', '#7C7A7B'),
    'netherite': ('#4C4246', '#241E22', '#74686C'),
    'aluminium': ('#CCD3DA', '#929BA6', '#EEF2F6'),
    'tin': ('#B8B7AC', '#807F75', '#DEDDD3'),
    'lead': ('#6E7384', '#4C505E', '#969AAC'),
    'bronze': ('#B47A40', '#7E5028', '#DAA462'),
    # solder, two parts tin to one of lead, is a little duller than tin
    'solder': ('#A6ABB0', '#70757C', '#D0D4D7'),
    # pig iron, a darker and warmer grey than iron, as a cast pig is
    'pig_iron': ('#8C8680', '#5A5550', '#BEB6AE'),
    # the old metals (0.121.0): silver brighter and warmer than tin, antimony bluer than zinc, bismuth pinkish
    'silver': ('#D4D2CC', '#929088', '#F6F5F0'),
    'antimony': ('#A8AEBA', '#6C7280', '#D2D8E2'),
    'bismuth': ('#C4B4B8', '#84747A', '#E6DADE'),
    # the light metals (0.122.0): magnesium a flat grey, duller than aluminium; calcium a warm off-white; strontium a
    # pale straw; barium darker, tarnishing grey as soon as air reaches it
    'magnesium': ('#C2C4C4', '#86888A', '#E8EAEA'),
    'calcium': ('#D2D0C8', '#94928A', '#F0EEE8'),
    'strontium': ('#D0CCB8', '#928E7C', '#EEEADA'),
    'barium': ('#A8A69C', '#6E6C64', '#CECCC2'),
    # the refinery leftovers (0.124.0): gallium a bluish silver, cadmium plainer, indium the whitest, thallium a dull
    # grey that tarnishes darker still
    'gallium': ('#C2CAD4', '#848C98', '#E8EEF4'),
    'cadmium': ('#B8BCC2', '#7C8088', '#E0E2E6'),
    'indium': ('#D2D6DC', '#949AA2', '#F2F4F6'),
    'thallium': ('#9CA0A8', '#62666E', '#C4C8CE'),
    # the hard metals (0.127.0): nickel a faintly warm silver, as its ingots are; nichrome a plainer, darker grey
    'nickel': ('#BAB5A9', '#747066', '#E6E2D8'),
    'nichrome': ('#A09E99', '#6A6966', '#D8D6D0'),
    # the pegmatites (0.128.0): lithium a soft silver dulled toward grey, as the air tarnishes it
    'lithium': ('#C0C2C0', '#828684', '#E6E8E6'),
    # the cast rare earths (0.129.0), their blocks' greys (art_rare_earths.GRAIN_COLOURS): lanthanum a soft, faintly
    # warm silver; cerium the duller iron-grey it tarnishes to; praseodymium going faintly green; neodymium the
    # faintest violet
    'lanthanum': ('#BFBEB8', '#82817D', '#E5E4DE'),
    'cerium': ('#B0ADA5', '#787670', '#D6D3CB'),
    'praseodymium': ('#B9BDAF', '#7E8177', '#DFE3D5'),
    'neodymium': ('#C1BFC7', '#838287', '#E7E5ED'),
    # the uranium ores (0.131.0): uranium a darker grey than iron, the faint olive of the oxide it tarnishes with
    'uranium': ('#8A8C86', '#545650', '#B6B8B0'),
}


def ramp(body, shade, light):
    """A metal's seven steps for its lumps, as vanilla's raw iron and gold blocks shade theirs (no step far from the
    next, so the lumps run together rather than lie apart): o the crease where they meet, s d their shaded sides, m
    their body, l h their lit sides, g a glint."""
    body, shade, light = (H.colour(c)[:3] for c in (body, shade, light))
    mix = lambda a, b, t: '#%02X%02X%02X' % tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(3))
    return {'o': mix(shade, (0, 0, 0), 0.08), 's': mix(shade, body, 0.3), 'd': mix(shade, body, 0.62),
            'm': mix(body, body, 0), 'l': mix(body, light, 0.5), 'h': mix(light, light, 0),
            'g': mix(light, (255, 255, 255), 0.4)}


for _metal, _colours in ROUGH_METAL.items():
    texture(f'block/rough_{_metal}', lambda c=_colours: H.draw(ROUGH, ramp(*c)))

OPTIONS['rough_metal'] = {
    'title': 'Rough metal: how spilled metal sets',
    'cols': 2,
    'looks': {
        'A': ('lumps run together (as built)', [(f'rough_{m}', lambda m=m: H.draw(ROUGH, ramp(*ROUGH_METAL[m])))
                                                for m in ('iron', 'copper', 'gold', 'steel')]),
        'B': ('flowed, in long lobes', [(f'rough_{m}', lambda m=m: H.draw(ROUGH_FLOWED, ramp(*ROUGH_METAL[m])))
                                        for m in ('iron', 'copper', 'gold', 'steel')]),
    },
}
# option B: metal that ran before it set, its lumps drawn out sideways into lobes
ROUGH_FLOWED = rows_of('''
    glhlmooooooohloh
    lmmmdmdsohhhldoo
    olmddssohgllmmdo
    omsssooolmdddsss
    ooooohhooooooooo
    hmoohglhllldohhh
    mmdohllmmdsohgll
    ddsolddmddsollmm
    ssooooodssooomds
    oohhhmoooohhoooo
    hhglmmdohhglhlmo
    hllmmdsohlllmmdo
    olddsssolmddmdso
    omoooooooooodsss
    ooohhlhllldooooo
    hloooomddsssoooh
''')


# ================================================================================================ the Bellows
#
# The bag's leather (bellows_leather), folded in pleats three rows deep, so squeezing the bag squeezes its folds: each
# pleat's top catching the light (l, a sheen h along the middle where it bulges most), its face turning under (m) and
# the crease beneath it (s, o deepest under the middle, d at the ends where the boards pinch it flat), one creased
# across where the leather bunches. The bag shows rows 3 to 14, four pleats. Browner than vanilla's leather item, as
# old oiled leather is, and redder than the spruce boards it is nailed between.
LEATHER = rows_of('''
    mllllhhhhhhllllm
    mmmmmmllllmmmmmd
    dssssooooooosssd
    mllllhhhhhhllllm
    mmmmmmllllmmmmmd
    dsssoooooooossdd
    mlllllhhhhhmllmm
    mmmmmmmllmmdmmmd
    dssssoooooosssdd
    mllllhhhhhhllllm
    mmmmmmllllmmmmmd
    dssssooooooosssd
    mlllhhhhhhlllllm
    mmmmmlllmmmmmmmd
    dsssoooooooosssd
    mllllllllllllllm
''')
LEATHER_COLOURS = {'o': '#341A10', 's': '#482419', 'd': '#5E301E', 'm': '#763C26', 'l': '#8C4A2F', 'h': '#A45A3A'}
texture('block/bellows_leather', lambda: H.draw(LEATHER, LEATHER_COLOURS), wrap=False)

# The nozzle (bellows_nozzle), a fired clay tuyere: its end shows the middle four pixels (6 to 9), a rim lit on its
# upper left round the blowing hole (k), sooted by the fire it blows into (j); its sides show the top row's and left
# column's first four pixels. Terracotta's own tones.
NOZZLE = rows_of('''
    hlllmmmmmlllmmmm
    lmmmmdmmmlmmmmdm
    lmmmmmmmmmmmmmmm
    dmmmlllmmmmmmldd
    mmmllmmmmmmlmmdm
    mmmmmjjjjjjmmmmm
    mmlmmjhlldjmmmmm
    mmmmmjlkkdjmlmmm
    mmmmmjlkjdjmmmmm
    mmmmmjdddsjmmmdm
    mlmmmjjjjjjmmmmm
    mmmmmmmmmmmmmmmm
    mmmdmmmmlllmmmmm
    mmmmmmmllmmmmmdm
    mlmmmmmmmmmmdddm
    mmmmmmmmmmmmmmmm
''')
NOZZLE_COLOURS = {'k': '#2E211C', 'j': '#5A3A2C', 's': '#6C4232', 'd': '#84503A', 'm': '#945B43', 'l': '#A4684C',
                  'h': '#B47656'}
texture('block/bellows_nozzle', lambda: H.draw(NOZZLE, NOZZLE_COLOURS))


# ================================================================================================ the stone anvil
#
# A slab of smooth stone on a stone waist and a cobblestone foot. Its working face (stone_anvil_top, rows 2 to 13 on
# the slab's top) in vanilla smooth stone's greys: a dark arris round its edge (b c), a lit bevel inside it along the
# top and left (h), and the strike zone in the middle darkened by hot iron (x y) and flecked with iron scale (z),
# which is blue-black, as hammer scale is.
ANVIL_TOP = rows_of('''
    bfeffggggffdeefc
    afffffefgggfgggb
    bbcbbccbbbcbbcbb
    bhhhghhhhghhhhgc
    bhffefffgffeffdc
    bgeffxxxxxfffedc
    bhfxxxyyyxxxfedb
    bgfxyyzyyyyxxfdc
    bhexyyyyzzyyxedc
    bgfxxyzyyyyyxfdb
    bhffxxyyyyzxffdc
    bgefffxxxxxffedc
    bgdddeddddedddcc
    bbccbbcbbccbcbbb
    afefeeddeefeefec
    bffffgggggffgggc
''')
# Its sides (stone_anvil_side): the slab is five pixels deep and shows rows 2 to 6, a lit upper arris (h), a dressed
# face with its chisel strokes (d) and the shadow under its lower arris (b); the rows above and below repeat them, as
# its underside and its break particles show them.
ANVIL_SIDE = rows_of('''
    dfefddfefefddede
    bbcbbbcbbcbbbcbb
    hhhghhhhghhhhghh
    fefdfgfeffdfgfef
    effdfefefdfdeffe
    dfefddfefefddede
    bbcbbbcbbcbbbcbb
    hhhghhhhghhhhghh
    fefdfgfeffdfgfef
    effdfefefdfdeffe
    dfefddfefefddede
    bbcbbbcbbcbbbcbb
    hhhghhhhghhhhghh
    fefdfgfeffdfgfef
    effdfefefdfdeffe
    dfefddfefefddede
''')
# Cracks as it wears (k, with the pale lip of the split's far side, h): chipped, one from the near edge into the
# strike zone; damaged, a second from the far edge, where its corner broke off, and a branch off the first.
TOP_CRACKS = [rows_of('''
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ......k.........
    .....kkh........
    ....k..h........
    ....kh..........
    ...k.h..........
    ...kh...........
    ....h...........
    ................
'''), rows_of('''
    ................
    ................
    ............k...
    ............kh..
    ...........k.h..
    ...........kh...
    ..........k.h...
    .........kkh....
    .k........h.....
    .hkk............
    ..hhk...........
    ................
    ................
    ................
    ................
    ................
''')]
SIDE_CRACKS = [rows_of('''
    ................
    ................
    ....kh..........
    ....kh..........
    .....kh.........
    .....kh.........
    .....k..........
'''), rows_of('''
    ................
    ................
    ...........kh...
    ...........kh...
    ..........kh....
    ..........kh....
    ...........k....
''')]
STONE = {'a': '#6E6E6E', 'b': '#7F7F7F', 'c': '#8F8F8F', 'd': '#9D9D9D', 'e': '#A3A3A3', 'f': '#A8A8A8',
         'g': '#B0B0B0', 'h': '#C1C1C1', 'k': '#4A4A4C', 'x': '#8E9093', 'y': '#7A7C80', 'z': '#54585E'}


def anvil(rows, cracks):
    for crack in cracks:
        rows = H.lay(rows, crack)
    return H.draw(rows, STONE)


for _wear, _anvil in enumerate(('stone_anvil', 'chipped_stone_anvil', 'damaged_stone_anvil')):
    texture(f'block/{_anvil}_top', lambda w=_wear: anvil(ANVIL_TOP, TOP_CRACKS[:w]))
    texture(f'block/{_anvil}_side', lambda w=_wear: anvil(ANVIL_SIDE, SIDE_CRACKS[:w]))

# Where a chipped or damaged anvil's corner has broken off (stone_anvil_broken): fresh stone, paler than the worn
# faces, in flat facets as it split, each its own shade by how it faces the light, a lit ridge along each one's upper
# edge and a crease (c) where they meet.
BROKEN = rows_of('''
    hggghccccgggcccc
    ggggghcggfffggch
    ggggggcgffffffch
    ggggggccgfffffch
    hggggcfccgffffcc
    chggcfefcccccchc
    ccccfeeeffchhhhh
    ceccfeeeeechhhhh
    ceecfeeeeechhhhh
    eddccfeeeechhhhc
    eddeccfccccchhhc
    ddddeccggggcccce
    dddddcgffffchhce
    edddcgfffffchgcc
    cccccgffffchgghc
    hhhhccgffcccchgc
''')
BROKEN_COLOURS = {'c': '#8F8F8F', 'd': '#9D9D9D', 'e': '#A8A8A8', 'f': '#B3B3B3', 'g': '#BEBEBE', 'h': '#CDCDCD'}
texture('block/stone_anvil_broken', lambda: H.draw(BROKEN, BROKEN_COLOURS))


# ================================================================================================ the crucible
#
# A pot of fired clay, darker than terracotta (Taran, 0.92.0: "Make crucibles a darker brown"), hung in its frame
# over the fire. Its walls show rows 2 to 14 of crucible (a big pot's, rows 4 to 44 of crucible_large, three times the
# size): a rim round its top, lit along its lip (h l) and casting a shadow under it (d s), the clay below it smooth
# with faint mottling (n e), and soot licked up its lower third by the fire (i j k z), deepest round its foot. Its
# walls carry no light or shade from side to side, because each side of the pot shows its corners' columns the other
# way round.
CRUCIBLE_BODY = rows_of('''
    mmmmmmmmnmmmmmmm
    mmnmmmmmmmmmemmm
    mmnnmmmmmemmeemm
    mmmmmmmmmmmmmmmm
    mmmmmmemmmmmmmnm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmnnmmmmm
    memmmmmmmmnmmmmm
    mmmmmmmmmmmmmmmm
    mmmmnmmmmmmmemmm
    mmmnnmmmmmmmmmmm
    mmmmmmmmmemmmmmm
    mmmmmmmmmeemmmmm
    mmmmmmmmmmmmmmmm
    mmnmmmmmmmmmmnmm
    mmmmmmmmmmmmmmmm
''')
# option B: thrown on a wheel, ringed with the potter's ridges, each lit on top (n) and shadowed under (e)
CRUCIBLE_RINGS = rows_of('''
    mmmmmmmmmmmmmmmm
    nnnnnnnmmnnnnnnn
    eeeeeeeemmeeeeee
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    nnnnmmnnnnnnnnnn
    eeeeemmeeeeeeeee
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    nnnnnnnnnnnnmmnn
    eeeeeeeeeeeeemme
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    nmmnnnnnnnnnnnnn
    eemmeeeeeeeeeeee
    mmmmmmmmmmmmmmmm
''')
RIM = rows_of('''
    hhhhhhhhhhhhhhhh
    llllllllllllllll
    ddddsddddddsdddd
''')
SOOT = rows_of('''
    ....i...........
    ...ij.....i.....
    ...jjj....ij....
    ..ijkj...ijkj.i.
    ijjkkkjjjjkkjjjj
    kkkkzkkkkkkzkkkk
    zzzzzzzzzzzzzzzz
    zzzzzzzzzzzzzzzz
''')
# a big pot's soot, rows 27 to 46 of its wall: licks of it leaning as the fire's draught bends them, hazed at their
# edges (i), over the band of it round the pot's foot
BIG_SOOT = rows_of('''
    .....ii.........................................
    ....iii.........................ii..............
    ....iiii.......................iii..............
    ...iijii.......................iiii.............
    ...iijii..............iii.....iijii.............
    ...ijjji..............iii.....ijjii.............
    ..ijjjji.............iiii....ijjjji....ii.......
    ..ijjjji.............ijji....jjjjji...iiii......
    ..jjjjji......ii....iijji...ijjjjji...ijji......
    .ijjjjji.....iii....ijjjj...jjjkjji..ijjji...ii.
    .jjjkjjj....ijjji...jjkjji.ijjjkjjj..ijjjj..ijji
    ijjkkjjjjjjjjkjji..ijjkjjjjjjkkkjjj.ijjkjjjjjkji
    ijjkkjjjjjjjkkkji..jjkkjjjjjjkkkjjj.ijkkkjjkkkjj
    jjkkkkjjjjjjjjkjjjjjjkkkjjjjjjkkkjjjjjkkjjjjjjkj
    jjkkkkjjkkkkkkjjjjjjkkjjkkkkkkjjkjjjjkjjkkkkkkjj
    jjjkkkkkkjjkkkkkkjjjjkkkkkkkkjjjjjkkkkkkjjjkkkkk
    kkkkkkzzzzkkkkkkkzzzzzzkkkkkkzzzkkkkkkkzzzzzkkkk
    zzkkkzzzzzzzzkkkzzzzzzzzzzkkzzzzzzkkkzzzzzzzzzzz
    zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz
    zzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzzz
''')
FIRED = {'h': '#A27456', 'l': '#94664A', 'n': '#84563C', 'm': '#7C5038', 'e': '#744A34', 'd': '#664230',
         's': '#553624', 'i': '#6C4632', 'j': '#5C3E2E', 'k': '#3E2C24', 'z': '#2C2220'}
# unfired, the grey-blue of vanilla's clay and without soot: the soot's letters become the clay's own
UNFIRED = {'h': '#BEC4D2', 'l': '#B0B6C4', 'n': '#A6ACB8', 'm': '#A0A6B2', 'e': '#9AA0AC', 'd': '#8E94A2',
           's': '#84899A'}
NO_SOOT = {'i': 'm', 'j': 'm', 'k': 'm', 'z': 'e'}


def pot(body=CRUCIBLE_BODY):
    """A small pot's wall: the clay, its rim from row 2 and its soot from row 8."""
    return H.lay(H.lay(body, RIM, 0, 2), SOOT, 0, 8)


def big_pot(body=CRUCIBLE_BODY):
    """A big pot's wall, 48 square: the clay three by three, its rim from row 4 and its soot from row 27 (its walls
    show to row 44, its foot's sides 44 to 46)."""
    rows = H.lay(H.tile(body, 3, 3), H.tile(RIM, 3, 1), 0, 4)
    return H.lay(H.lay(rows, BIG_SOOT, 0, 27), ['z' * 48], 0, 47)


texture('block/crucible', lambda: H.draw(pot(), FIRED))
texture('block/crucible_large', lambda: H.draw(big_pot(), FIRED))
texture('block/unfired_crucible', lambda: H.draw(swap(pot(), NO_SOOT), UNFIRED))

# Inside, the clay blackened by what it has melted (crucible_inside; a big pot's, crucible_large_inside): its inner lip
# lit (l) over the shadow it casts in (d), and below it dark clay faintly mottled (n e), its floor the same. One tile,
# wrapping, for both.
INSIDE = rows_of('''
    mmmmnmmmmmmmmemm
    mmmnnmmmmmmmmmmm
    mmmmmmmmemmmmmmm
    mmmmmmmeemmmmnmm
    mmnmmmmmmmmmnnmm
    mmmmmmmmmmmmmmmm
    mmmmmemmmmnmmmmm
    mmmmeemmmmmmmmem
    mmmmmmmmmmmmmmmm
    mnmmmmmmmemmmmmm
    mmmmmmmmmeemmnmm
    mmmmmmmmmmmmmmmm
    mmmmmmnmmmmmmmmm
    mmemmmnnmmmmmmmm
    mmeemmmmmmmmemmm
    mmmmmmmmmmmmmmmm
''')
INSIDE_LIP = rows_of('''
    llllllllllllllll
    dddddddddddddddd
''')
INSIDE_COLOURS = {'l': '#5C4A42', 'n': '#463832', 'm': '#3E322E', 'e': '#362A27', 'd': '#302624'}
texture('block/crucible_inside', lambda: H.draw(H.lay(INSIDE, INSIDE_LIP, 0, 2), INSIDE_COLOURS))
texture('block/crucible_large_inside',
        lambda: H.draw(H.lay(H.tile(INSIDE, 3, 3), H.tile(INSIDE_LIP, 3, 1), 0, 4), INSIDE_COLOURS))

# The frame it hangs in (crucible_frame), bars of andesite alloy as Create's casings are framed in: each column of the
# bar a shade of Create's andesite casing, lit down its left (h) and dark down its right (a), with streaks drawn along
# its length. Its posts show columns 0 to 2 and 13 to 15 on their ends and 5 to 10 on their sides.
FRAME = rows_of('''
    beghhggfffeeedca
    beghhggfffedddca
    beghhggfffedddca
    beghhgffffeeedca
    beghhgffffeeedca
    beghhgffffeeedca
    beghhggfffeeedca
    beghgggfffeeedca
    beghgggffeeeedca
    beghhggffeeeedca
    beghhggffeeeedca
    beghhggfffeeedca
    beghhggfffeeedca
    beghhggfffeeddca
    beghhggefffeddca
    beghhggefffeedca
''')
ANDESITE = {'a': '#404543', 'b': '#505351', 'c': '#60635F', 'd': '#707570', 'e': '#828784', 'f': '#8F9691',
            'g': '#9AA49D', 'h': '#A8B3AB'}
texture('block/crucible_frame', lambda: H.draw(FRAME, ANDESITE))

OPTIONS['crucible'] = {
    'title': 'Crucible: smooth clay, or thrown on a wheel',
    'cols': 2,
    'looks': {
        'A': ('smooth, with soot licking up it (as built)',
              [('crucible', lambda: H.draw(pot(), FIRED)),
               ('unfired_crucible', lambda: H.draw(swap(pot(), NO_SOOT), UNFIRED))]),
        'B': ("ringed with the potter's ridges",
              [('crucible', lambda: H.draw(pot(CRUCIBLE_RINGS), FIRED)),
               ('unfired_crucible', lambda: H.draw(swap(pot(CRUCIBLE_RINGS), NO_SOOT), UNFIRED))]),
    },
}


# ================================================================================================ fire bricks
#
# Fire Bricks (0.113.0, Taran's card on the Beehive Oven: "Fire bricks, a new block"): balls of fire clay fired Hot into
# a pale buff brick that takes the heat a Beehive Oven holds. Laid in running bond as vanilla's bricks are, four courses
# to a block and two bricks to a course, in three firings' tones, buff (H h m d e), cream (k c b a) and rosy (r q p n),
# the joints sunk between them (j, darkest where they cross, o). Drawn three times: 0.113.0's flat, with iron specks
# that read as holes; 0.114.0's (Taran: "Can you make the textures look better?") each brick bevelled out of its joints
# as vanilla's are, a spread of 0.21 of the mean; and now (Taran: "add some shadows that make the fire clay bricks look a
# little more organic? The lower contrast in the first revision might have looked a little bit better too if it didn't
# have the speckles") as vanilla's mud and stone bricks are made: each brick lit along its top, a little unevenly, its
# face mottled in small soft shadows a step darker (d, b, p), shaded unevenly along its foot, its corners darker still
# (e, a, n), no two bricks alike and no specks; a spread of 0.15 of the mean, the darkest 2% 0.75 of it (0.113.0's 0.13
# and 0.77, vanilla's mud bricks 0.16 and 0.70). One drawing for the block, its stairs, slab and wall and every face of
# the Beehive Oven (gen_oven.py draws its walls, cone and sooted lining from FIRE_BRICK, recoloured letter for letter).
FIRE_BRICK = rows_of('''
    Hhhhmhhjkkckkkcj
    hmmddmmjccccbbcj
    mdddmdejbcbbbbaj
    jjjjjjjojjjjjjjo
    rrqjhhhhhhmjrrrq
    qqqjmmmmddmjrqpp
    ppnjdmddddejqppq
    jjjojjjjjjjojjjj
    kkkkckcjHhhmhhhj
    kcbbcccjhmmmmddj
    cbbbcbajmmddddej
    jjjjjjjojjjjjjjo
    hmhjrrrqrrqjHhhh
    mmdjqqppqqpjhddm
    mdejpqppppnjmddd
    jjjojjjjjjjojjjj
''')
# a loose fire brick as an item, lying as vanilla's brick lies, long side to the front: its top (l) lit along its front
# and left edges (H), a soft hollow in it (k), its left end (e, f) and front (m, d at its foot) in shade, its outline 0.5
# of the body on the upper left (p) and 0.38 on the lower right (o)
FIRE_BRICK_ITEM = rows_of('''
    ................
    ................
    ..........pp....
    .......pppllpp..
    ....ppplllllllp.
    .pppllllkklllHHp
    peHlllllklHHHmmo
    peeHHllHHHmmmmmo
    peeeeHHmmmmmmddo
    pofeemmmmmdddooo
    ..pfemmdddooo...
    ...poddooo......
    .....po.........
    ................
    ................
    ................
''')
# The colours on Taran's card (Claude's pick, buff, built while it waits): fire clay fires pale buff, as most fire
# bricks are; or light grey, as bricks of the purest, whitest clay; or dark red-brown, as bricks of clay with more iron.
# Each tone's steps lighten toward cream and darken toward a warm brown (1.12, 1.06, 1, 0.94 and 0.88 of the face's
# lightness), the joints 0.75 and 0.69 of it.
FIRE_BRICK_COLOURS = {
    'buff': {'H': '#DCC39E', 'h': '#D4B791', 'm': '#CCAC84', 'd': '#C1A17B', 'e': '#B79672',
             'k': '#E5D1AC', 'c': '#D3B98E', 'b': '#C8AD84', 'a': '#BDA17B',
             'r': '#D8BB9C', 'q': '#C8A486', 'p': '#BE9A7C', 'n': '#B38F73',
             'j': '#A07E5E', 'o': '#967355'},
    'grey': {'H': '#CECBC4', 'h': '#C3C0B9', 'm': '#B8B5AE', 'd': '#ADAAA3', 'e': '#A29F99',
             'k': '#D8D6CF', 'c': '#C0BFB9', 'b': '#B5B3AE', 'a': '#AAA8A2',
             'r': '#D3CEC6', 'q': '#BEB8AF', 'p': '#B3ADA4', 'n': '#A7A29A',
             'j': '#8B8881', 'o': '#807D77'},
    'red_brown': {'H': '#985D42', 'h': '#92573E', 'm': '#8C5139', 'd': '#844C36', 'e': '#7B4732',
                  'k': '#A36C4B', 'c': '#955F40', 'b': '#8C593C', 'a': '#845338',
                  'r': '#9A5C48', 'q': '#8E5040', 'p': '#864B3C', 'n': '#7D4638',
                  'j': '#6A3C2B', 'o': '#613728'},
}
FIRE_BRICK_COLOUR = 'buff'
# the item in each colour: its top in the block's lit steps, its end and front darker, as vanilla's brick item is
FIRE_BRICK_ITEM_COLOURS = {
    'buff': {'H': '#E1CAA6', 'l': '#D2B68E', 'k': '#C6A982', 'e': '#B1906B', 'f': '#9C7A5A', 'm': '#9C7A5A',
             'd': '#89664A', 'p': '#64543F', 'o': '#4C4030'},
    'grey': {'H': '#D9D6CE', 'l': '#C5C2B9', 'k': '#B9B6AE', 'e': '#A09C93', 'f': '#8A867E', 'm': '#8A867E',
             'd': '#76726B', 'p': '#5D5B56', 'o': '#46453F'},
    'red_brown': {'H': '#A16547', 'l': '#955A3F', 'k': '#8A533A', 'e': '#7A4731', 'f': '#6A3D2B', 'm': '#6A3D2B',
                  'd': '#5A3425', 'p': '#472A1D', 'o': '#362016'},
}


def fire_bricks(colour=None):
    return H.draw(FIRE_BRICK, FIRE_BRICK_COLOURS[colour or FIRE_BRICK_COLOUR])


def fire_brick_item(colour=None):
    return H.draw(FIRE_BRICK_ITEM, FIRE_BRICK_ITEM_COLOURS[colour or FIRE_BRICK_COLOUR])


texture('block/fire_bricks', fire_bricks)
texture('item/fire_brick', fire_brick_item, wrap=False)
OPTIONS['fire_brick_colour'] = {
    'title': 'Fire Bricks: pale buff, light grey or dark red-brown',
    'cols': 2,
    'looks': {key: (key.replace('_', '-') + (' (as built)' if key == FIRE_BRICK_COLOUR else ''),
                    [('fire_bricks', lambda key=key: fire_bricks(key)),
                     ('fire_brick', lambda key=key: fire_brick_item(key))])
              for key in FIRE_BRICK_COLOURS},
}

# Fire clay (underclay), a block thick under every coal seam: the soil the coal swamps grew in, a soft warm grey, in low
# lumps barely lit on their upper left (e d, b their shadowed sides; a spread of 0.043 of the mean, as vanilla's clay's
# 0.041), with two fine brown traces of the roots that grew through it (r, t their ends), as fresh underclay shows them.
# Until 0.114.0 the roots were short near-black squiggles and read as scribbles.
FIRE_CLAY = rows_of('''
    cceeeccccccccccc
    ceddddccccbbcccc
    edddddbccceedccc
    cddddbcccdddddcc
    ccdbbccccdddddcc
    ccccccbcccdbbccc
    cccccbbcccccccct
    ccccceeccccctrrc
    cccedddddcctbbcc
    cccddddddcrceeed
    dccdddddbccedddd
    bccccbbccccedddd
    bcccccccccdddddd
    edrrtcbceedcdbbb
    ddddrtcedddbccce
    dddbccrcdddccccc
''')
FIRE_CLAY_COLOURS = {'e': '#C2BAA8', 'd': '#BDB5A5', 'c': '#B8B1A2', 'b': '#B3AA9B', 't': '#AE997E', 'r': '#A08A70'}
# a lump of it, as an item, about the size of vanilla's clay ball: lit on its upper left (H h), mottled where the fingers
# pressed it (h l), shaded to its lower right (m d); its outline about half the clay beside it (p, o)
FIRE_CLAY_BALL = rows_of('''
    ................
    ................
    ................
    ................
    ......pppp......
    ....pphHhlpp....
    ...phHhhllmmo...
    ...phhlhllmdo...
    ..phhllllmllmo..
    ..phlhllmmlmdo..
    ..pllllllmmmdo..
    ...olllmmmmdo...
    ....oommddoo....
    ......oooo......
    ................
    ................
''')
FIRE_CLAY_BALL_COLOURS = {'H': '#D7D2C9', 'h': '#C8C2B7', 'l': '#B9B2A5', 'm': '#A59E92', 'd': '#928B7F',
                          'p': '#635C52', 'o': '#5A5349'}
texture('block/fire_clay', lambda: H.draw(FIRE_CLAY, FIRE_CLAY_COLOURS))
texture('item/fire_clay_ball', lambda: H.draw(FIRE_CLAY_BALL, FIRE_CLAY_BALL_COLOURS), wrap=False)
