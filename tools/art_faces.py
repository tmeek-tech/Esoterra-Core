"""The machine faces gen_assets still painted from noise until 0.146.0, drawn by hand (VISUAL_STYLE's "What most needs
redoing", #3): the Electrolyser's plate, Bakelite head, poles and carbon rod, the spark plug's shell and terminals,
the Radiator's tubes, fins, header and panel and the Water Cooler's jacket and base in each of copper's looks, the
Heat Sink, the Pressurizers' vessels and sooted undersides in steel and in titanium's four temper colours, titanium
plating, and the retort stand's painted iron.

Taran, 15 Dec 2026: "Can you improve all of Esoterra: Core's weakest textures?" These were among the weakest left: each
pixel a random shade, so a face had 30 to 180 colours and most of its pixels matched none round them. Here every face
is a grid of letters (hand_drawn's rules), drawn to the UVs its model reads, in the palettes the hand-drawn metals
already use: art_metals' twelve letters for steel, iron, aluminium and titanium (a darkest to l brightest, capitals a
patch: the next temper colour on tinted titanium), art_kinetic's eight for copper in its four looks (capitals its
patina or the last of its copper), and its masks, EARLY for where patina starts (seams, round fittings, where water
sits) and LATE for the raised parts that keep their metal longest, so the Radiator and the Water Cooler weather as the
copper kinetic parts do.

gen_assets writes these from the functions that make each machine (save_faces), so they replace what those painted.
"""
from PIL import Image

import art_kinetic as K
import art_metals as M
import hand_drawn
from hand_drawn import draw, lay, rows_of, texture

COPPER_LOOKS = K.LOOKS
# a look's name suffix, as gen_assets names the copper machines' textures
SUFFIX = {'copper': '', 'exposed_copper': '_exposed', 'weathered_copper': '_weathered', 'oxidized_copper': '_oxidized'}
TITANIUM_LOOKS = M.METALS['titanium']

# black Bakelite, as electrical Bakelite mostly was: dark greys, cooler in the shadows and warmer in the light, never
# quite black, so its moulded edges read (VISUAL_STYLE: Bakelite black)
BAKELITE = {'a': '#1E1D22', 'b': '#262428', 'c': '#2E2B2E', 'd': '#373332', 'e': '#423D3B', 'f': '#524B47',
            'g': '#6E6660', 'h': '#9A918A'}
# tinned steel, the clamps the Electrolyser's collars sit in
TINNED = {'1': '#D2D4D8', '2': '#AEB0B6', '3': '#8C8E94', '4': '#6A6C72'}
# the + in Power Grid's red and the - in its blue: lit, base and shadow
RED = {'R': '#C8342C', 'r': '#962620', 'q': '#6E1C1A'}
BLUE = {'U': '#3E68C4', 'u': '#2C4C96', 'v': '#213A72'}
# baked carbon: grey-black with a dull sheen
CARBON = {'a': '#232327', 'b': '#2C2D32', 'c': '#37383E', 'd': '#43454B', 'e': '#55575E', 'f': '#6A6C74',
          'g': '#8A8C94'}
# the grey thermal pad a heat sink or cooler is bolted down on
PAD = {'P': '#565C66', 'Q': '#646A74'}
# a retort stand's black-painted cast iron
PAINT = {'a': '#25252A', 'b': '#2D2D32', 'c': '#36363B', 'd': '#424247', 'e': '#55555A'}


def pal(*parts):
    out = {}
    for p in parts:
        out.update(p)
    return out


def iron_heads():
    """A steel head's letters on another material's face: lit, mid and shadow (iron's palette)."""
    p = M.palette('iron')
    return {'S': p['k'], 'T': p['g'], 'V': p['d']}


def copper_digits(look):
    """Copper's eight shades in one of its looks as the digits 1 to 8, for copper on a face of another metal."""
    return {str(i + 1): c for i, c in enumerate(K.BODY[look])}


def checked(name, img):
    return hand_drawn.check(name, img)


# ------------------------------------------------------------------------------------------------ the Electrolyser

# The steel plate it stands on (art_metals' steel). Its top is all under the Bakelite head but a pixel round the
# edge (columns 1 and 14, rows 1 and 10), lit on the far and left edges; rows 12 and 13 are its edge, a lit chamfer
# over its side. The middle shows only from below: a plate with the sheen of rolled steel across it.
PLATE = rows_of('''
gggggggggggggggg
gjjjjjjjjjjjjjhg
gjhhhiihhhhhhhfg
gjhhiihhhhhhhhfg
gjhiihhhhhhhghfg
gjiihhhhhhhgghfg
gjihhhhhhhgghhfg
gjhhhhhhhgghhhfg
gjhhhhhhgghhhhfg
gjhhhhhgghhhhhfg
ggffffffffffffeg
gggggggggggggggg
jjjjjjjjjjjjjjjj
ffffffffffffffff
gggggggggggggggg
gggggggggggggggg
''')

# The black Bakelite head (and the spark plug's insulator, which reads columns 2 to 5 of its side and 6 to 9 of its
# top). Rows 0 to 7 its top (columns 2 to 13): a moulded rim, lit along the back and left and in shadow along the
# front and right, round a glossy panel with a soft highlight in its upper left. Rows 8 to 13 its sides: lit along the
# rounded top edge, a glint where the light catches it, then a moulded groove (dark, its lower lip lit) and the
# shadow at its foot.
BAKELITE_HEAD = rows_of('''
ddfffffffffffdbb
ddfeeddccccccbbb
ddfedccccccccbbb
ddfdcccccccccbbb
ddfccccccccccbbb
ddfccccccccccbbb
ddfccccccccccbbb
dddbbbbbbbbbbbbb
ggghgggggggggggg
dddddddddddddddd
cccccccccccccccc
aaaaaaaaaaaaaaaa
dddddddddddddddd
bbbbbbbbbbbbbbbb
cccccccccccccccc
cccccccccccccccc
''')

# The Electrolyser's poles, laid out as its model reads them: row 3 the tinned clamp's side (columns 0 to 3); the +
# collar's top in rows 4 to 7 and the -'s in rows 8 to 11 (columns 0 to 3), each a moulded ring, lit on its upper left,
# round the hole an electrode stands in (its far wall lit); each collar's side in columns 4 to 7 of its first two
# rows, a band of red or blue round its top over the black Bakelite. Rows 12 to 15 the clamp's top, under the collar.
POLES = rows_of('''
2222222222222222
2222222222222222
3333333333333333
1223122312231223
gggeRRRreeeeeeee
gzzceeedeeeeeeee
gzycdddddddddddd
eccceeeeeeeeeeee
gggeUUUueeeeeeee
gzzceeedeeeeeeee
gzycdddddddddddd
eccceeeeeeeeeeee
1112111211121112
1223122312231223
1223122312231223
2334233423342334
''')

# The spark plug's terminals (it reads them; the arc furnace once did): rows 0 to 2 the copper cap of its + terminal,
# its top a lit dome (columns 0 and 1, rows 0 and 1) and its side (row 2); rows 4 to 6 the red collar under it, a ring
# round the cap (columns 0 to 2) and its side (columns 4 to 6, row 4); rows 8 and 9 the blue collar of its - lug, its
# top and its sides (columns 4 and 5). The rest is the same copper and collars, for particles.
TERMINALS = rows_of('''
hfhfhfhfhfhfhfhf
fdfdfdfdfdfdfdfd
ecececececececec
dddddddddddddddd
RRRrRRRrRRRrRRRr
RrrqRrrqRrrqRrrq
rrqqrrqqrrqqrrqq
qqqqqqqqqqqqqqqq
UUUuUUUuUUUuUUUu
UuuvUuuvUuuvUuuv
uuvvuuvvuuvvuuvv
vvvvvvvvvvvvvvvv
eeeeeeeeeeeeeeee
dddddddddddddddd
cccccccccccccccc
cccccccccccccccc
''')

# A Carbon Electrode as it hangs: the anode reads columns 4 and 5, the cathode 10 and 11, rows 0 and 1 its cut end
# (lit on its upper left) and rows 2 to 15 its length, the even column its lit side and the odd its shadow, with a
# dull sheen down the lit side above the liquid. Low down, in the liquid, the carbon is pitted where it burns away.
CARBON_ROD = rows_of('''
fefefefefefefefe
edededededededed
dbdbdbdbdbdbdbdb
ebebebebebebebeb
ebebebebebebebeb
ebebebebebebebeb
ebebebebebebebeb
ebebebebebebebeb
ebebebebebebebeb
dbdbdbdbdbdbdbdb
dbdbdbdbdbdbdbdb
dbdbdbdbdbdbdbdb
dbdbbadbdbdbdadb
dadbdbdbdbbbdbdb
dbdbdabbdbdbbbda
bbdadbdbdadbdbdb
''')

# The spark plug's iron shell: rows 0 to 2 the sides of its hex, two flats to a side (six pixels), the left lit and
# the right in shadow, lit along the top; rows 4 to 9 its top (six pixels across), a ring round the insulator lit
# on its upper left.
SHELL = rows_of('''
jjjgggjjjgggjjjg
iiifffiiifffiiif
hhheeehhheeehhhe
eeeeeeeeeeeeeeee
kkkkkjkkkkkjkkkk
kggggdkggggdkggg
kggggdkggggdkggg
kggggdkggggdkggg
kggggdkggggdkggg
jddddejddddejddd
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
gggggggggggggggg
''')


# ------------------------------------------------------------------------------------------------ the Radiator

# A copper tube (columns 0 and 1, rows 2 to 13 on each side): its lit side and its shaded side, a shade darker where it
# goes into the plates at each end. Patina starts there, where water sits (EARLY), and its lit side keeps its copper
# longest (LATE).
TUBE = rows_of('''
fcfcfcfcfcfcfcfc
fcfcfcfcfcfcfcfc
ebebebebebebebeb
fcfcfcfcfcfcfcfc
gcgcgcgcgcgcgcgc
gcgcgcgcgcgcgcgc
gcgcgcgcgcgcgcgc
gcgcgcgcgcgcgcgc
gcgcgcgcgcgcgcgc
gcgcgcgcgcgcgcgc
fcfcfcfcfcfcfcfc
fcfcfcfcfcfcfcfc
fcfcfcfcfcfcfcfc
ebebebebebebebeb
fcfcfcfcfcfcfcfc
fcfcfcfcfcfcfcfc
''')
TUBE_EARLY = rows_of('''
................
................
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
.x.x.x.x.x.x.x.x
................
................
................
................
.x.x.x.x.x.x.x.x
.x.x.x.x.x.x.x.x
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
................
................
''')
TUBE_LATE = rows_of('''
................
................
................
................
x.x.x.x.x.x.x.x.
x.x.x.x.x.x.x.x.
x.x.x.x.x.x.x.x.
x.x.x.x.x.x.x.x.
x.x.x.x.x.x.x.x.
x.x.x.x.x.x.x.x.
................
................
................
................
................
................
''')

# A thin aluminium fin (rows 1 to 14, columns 1 to 14 its face; row 0 its edge, rippled where the louvres bend): a
# collar pressed round each of the four tubes, lit on its upper left, and louvres between, each a lit lip over a dark
# slit, that turn the air through it.
FIN = rows_of('''
khehkhehkhehkheh
hhhhhhhhhhhhhhhh
hhjjjfhkkhjjjfhh
hhjccfheehjccfhh
hhjccfhhhhjccfhh
hhjfffhkkhjfffhh
hheeeeeeeeeeeehh
hhhhhhhhhhhhhhhh
hhkkkkkkkkkkkkhh
hheeeeeeeeeeeehh
hhjjjfhhhhjjjfhh
hhjccfhkkhjccfhh
hhjccfheehjccfhh
hhjfffhhhhjfffhh
hhkkkkkkkkkkkkhh
hheeeeeeeeeeeehh
''')

# The inside and edges of a radiator's end plates, aluminium with no rim, so radiators joined into a panel run on as
# one. Rows 0 and 1 are the top plate's edge (a lit lip over a row of crimped tabs), rows 14 and 15 the bottom
# plate's (its tabs over its lip, in shadow); between them the inside of a plate, between the fins, with the sheen
# of the sheet across it.
HEADER = rows_of('''
kkkkkkkkkkkkkkkk
ejjeejjeejjeejje
hhhhhhhhhhhhhhhh
hhhhhhhhhhhhhhhh
hhhhhhhhhhhhhhhh
iiihhhhhhhhhhhhh
hiiihhhhhhhhhhhh
hhiiihhhhhhhhhhh
hhhiiihhhhhhhhhh
hhhhiiihhhhhhhhh
hhhhhiiihhhhhhhh
hhhhhhhhhhhhhhhh
gggggggggggggggg
gggggggggggggggg
dhhddhhddhhddhhd
ffffffffffffffff
''')

# The outside of a radiator's end plates: a pressed aluminium tank face with a rib across its middle each way (lit on
# its upper side, in shadow on its lower), and the ends of the four copper tubes brazed into it (digits: the tubes'
# copper in its look), each a ring lit on its upper left round a dark bore with its far wall lit. Radiators joined
# into a panel show an even grid of them.
PANEL = rows_of('''
hhhhhhhjihhhhhhh
hhhhhhhjihhhhhhh
hhh66hhjihhh66hh
hh6zz3hjihh6zz3h
hh6z23hjihh6z23h
hhh33hhjihhh33hh
hhhhhhhjihhhhhhh
jjjjjjjkjjjjjjjj
eeeeeeejeeeeeeee
hhhhhhhjehhhhhhh
hhh66hhjehhh66hh
hh6zz3hjehh6zz3h
hh6z23hjehh6z23h
hhh33hhjehhh33hh
hhhhhhhjehhhhhhh
hhhhhhhjehhhhhhh
''')


# ------------------------------------------------------------------------------------------------ the Water Cooler

# The top of its copper jacket (columns and rows 1 to 14): a lid with a bevelled rim, lit on its upper left, a domed
# steel screw in each corner, and in the middle a plate let into it, in the rim's shadow along its top and left and
# catching the light along its far edges, with the serpentine channel the water runs through pressed into it.
COOLER_TOP = rows_of('''
eeeeeeeeeeeeeeec
egggggggggggggec
egSTeeeeeeeeSTcc
egTVeeeeeeeeTVcc
egeebbbbbbbbeecc
egeebddddddfeecc
egeebbbbbbbfeecc
egeebdddddbfeecc
egeebbbbbbbfeecc
egeebbddddddfecc
egeebbbbbbbfeecc
egeebffffffffecc
egSTeeeeeeeeSTcc
egTVeeeeeeeeTVcc
edcccccccccccccc
cccccccccccccccc
''')
COOLER_TOP_EARLY = rows_of('''
................
................
................
...xx.......xx..
...xxxx..x..xx..
....x........x..
....x...........
................
.........x......
....x...........
....x.......x...
....x.......x...
...xx......xxx..
...xx......xxx..
.xxx.......xxxx.
................
''')
COOLER_TOP_LATE = rows_of('''
................
.xxxxxxx........
.x...xx.........
.x..............
.x..............
.x....xxx.......
.x.....x........
.....xxxx.......
......xx........
................
................
................
................
................
................
................
''')

# The sides of the jacket (columns 1 to 14, rows 4 to 11): the lid's lit edge, its side with a screw at each end, the
# seam in shadow under it, then the body, catching the light left of its middle, with a round pipe fitting in it, a
# ring lit on its upper left round a dark bore, where water comes in or goes out, and the shadow at its foot.
COOLER_SIDE = rows_of('''
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
eggggggggggggged
eeTeeeeeeeeeeTed
bbbbbbbbbbbbbbbb
ffffeeegeeeeeddd
ffffeegzzceeeddd
ffffeegzycceeddd
ffffeeeccceeeddd
cccccccccccccccc
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
ffffeeeeeeeeeddd
''')
COOLER_SIDE_EARLY = rows_of('''
................
................
................
................
................
..x..........x..
xxxx..xxx..xxxxx
.x....x.xx...x..
......x..x......
.....xx..xx.....
x.....xxxx.....x
xxxx.xxxxxx.xxxx
................
................
................
................
''')
COOLER_SIDE_LATE = rows_of('''
................
................
................
................
.xxxxxxxxx......
................
................
.xxx............
.xxx............
.xx.............
.x..............
................
................
................
................
................
''')

# Its aluminium base plate, as the Heat Sink's: row 0 a lit chamfer and row 1 the grey thermal pad it is bolted down
# on, as the base's sides read them; as its top, only a pixel shows round the jacket, lit on the upper left.
COOLER_BASE = rows_of('''
kkkkkkkkkkkkkkkj
QPPPPPPPPPPPPPPP
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
khhhhhhhhhhhhhhf
jfffffffffffffff
''')


# ------------------------------------------------------------------------------------------------ the Heat Sink

# Extruded aluminium fins: rows 0 to 5 a fin's side (columns 4 to 11), lit along its rounded top edge, then two ribs,
# each lit over a groove, darkening to the root where it meets the base; column 14 its sawn end and column 15 its
# edge seen from above (rows 4 to 11). Its rows repeat on down for particles.
SINK_FIN = rows_of('''
kkkkkkkkkkkkkkkj
iiiiiiiiiiiiiijj
ffffffffffffffij
hhhhhhhhhhhhhhhj
eeeeeeeeeeeeeegj
ddddddddddddddej
kkkkkkkkkkkkkkkj
iiiiiiiiiiiiiijj
ffffffffffffffij
hhhhhhhhhhhhhhhj
eeeeeeeeeeeeeegj
ddddddddddddddej
kkkkkkkkkkkkkkkk
iiiiiiiiiiiiiiii
ffffffffffffffff
hhhhhhhhhhhhhhhh
''')

# The Heat Sink's base plate as its top (columns and rows 2 to 13): a ledge in front of the fins and one behind them,
# each lit along its far edge with a domed steel bolt at each end, and between them the floor of the extrusion in
# shadow, seen only between the fins. Rows 14 and 15 its edge: a lit chamfer over the grey thermal pad.
SINK_BASE = rows_of('''
hhhhhhhhhhhhhhhh
hhhhhhhhhhhhhhhh
hhjSTjjjjjjSTjhh
hhhTVhhhhhhTVghh
hheeeeeeeeeeeehh
hhdddddddddddehh
hhdddddddddddehh
hhdddddddddddehh
hhdddddddddddehh
hhdddddddddddehh
hhdddddddddddehh
hhffffffffffffhh
hhjSTjjjjjjSTjhh
hhhTVhhhhhhTVghh
kkkkkkkkkkkkkkkk
QPPPPPPPPPPPPPPP
''')


# -------------------------------------------------------------------------------------------- the Pressurizers' vessels

# A vessel's sides, as its model reads them: row 2 the crown's side, row 3 the shoulder's, rows 4 to 15 the tank's
# (columns 2 to 13), and its nozzles read columns 4 to 11 of rows 8 and 9. The tank: plate with a lit edge where it
# turns to the top, a riveted band under it, a sheen left of its middle, a riveted band near its foot and the shadow
# at its foot. Tinted titanium's patches are the next temper colour, low down where the fire under it reaches first.
VESSEL_SIDE = rows_of('''
iiiiiiiiiiiiiiii
iiiiiiiiiiiiiiii
jjjjjjjjjjjjjjhh
hhhhhhhhhhhhhhff
kkkkkkkkkkkkkkjj
hhkehkehkehkehhh
dddddddddddddddd
gghiijhhggggfffe
gghiijhhggggfffe
gghiijhhggggfffe
gghiijhhggggfffe
gghiijhhggggfffe
iiiiiiiiiiiiiiih
hhkehkehkehkehhh
eeeeeeeeeeeeeeee
cccccccccccccccc
''')
VESSEL_SIDE_LATE = rows_of('''
................
................
................
................
................
................
................
................
................
................
.xx......xxx....
xxxx....xxxxxx..
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
xxxxxxxxxxxxxxxx
''')

# Its top, square: rings stepping in from the tank's rim (2 and 13) to the shoulder's edge (3 and 12) and face, the
# crown's edge (5 and 10) and face, and the valve's foot in the middle, each edge lit on its upper and left sides and
# in shadow on its lower and right.
STEPS = {7: 'gg', 6: 'gg', 5: 'je', 4: 'kd', 3: 'hf', 2: 'kd', 1: 'ig', 0: 'ee'}


def vessel_top_rows():
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            ring = int(max(abs(dx), abs(dy)))
            lit, dark = STEPS[ring]
            if abs(dy) >= abs(dx):
                ch = lit if dy < 0 else dark
            else:
                ch = lit if dx < 0 else dark
            if abs(dx) == abs(dy) and (dx < 0) != (dy < 0):
                ch = 'h' if ring in (4, 2) else ch    # the corner where a lit side turns into a shaded one
            row += ch
        rows.append(row)
    return rows


VESSEL_TOP = vessel_top_rows()
VESSEL_TOP_LATE = rows_of('''
................
................
..xxx......xx...
..xx........xx..
..x.............
................
.............x..
..x..........x..
..xx............
..x.............
.............x..
.............xx.
..x..........x..
..xx..x....xxx..
................
................
''')

# Soot on a Pressurizer's underside, over its casing: heaviest (#) where the fire plays on the middle of it, lighter
# (+) round that, thinning out to the frame, unevenly, as soot lies.
SOOT = rows_of('''
..+.......+.....
.++++.+++++++...
.++++++++++++++.
.+++####+++++++.
.++######+##+++.
++##########+++.
.+###########++.
.+############+.
.+###########++.
.++##########++.
.++##########+..
.+++#######++++.
.++++#####+++++.
..++++++++++++..
..+..+++++..+...
................
''')
SOOTED = {'#': 4, '+': 2}


def sooted_rows(look):
    rows = M.casing_rows(look)
    out = []
    for row, srow in zip(rows, SOOT):
        line = ''
        for ch, s in zip(row, srow):
            n = SOOTED.get(s, 0)
            low = ch.lower()
            if n and low in M.METAL_LETTERS:
                low = M.METAL_LETTERS[max(0, M.METAL_LETTERS.index(low) - n)]
                ch = low.upper() if ch.isupper() else low
            line += ch
        out.append(line)
    return out


# ------------------------------------------------------------------------------------------------ titanium plating

# One polished plate, eight pixels square, brushed across: lit along its top and left, in shadow along its bottom and
# right, the brushing in long faint streaks. A tile is four, the brushing turned on two of them so each catches the
# light its own way, and a domed rivet where the corners of four meet.
PLATE_ACROSS = rows_of('''
iiiiiiih
ihhhhggf
iggggggf
ighhhhgf
iggggggf
iggghhhf
iggggggf
hfffffee
''')


def plating_rows():
    a, b = PLATE_ACROSS, M.transposed(PLATE_ACROSS)
    rows = [ra + rb for ra, rb in zip(a, b)] + [rb + ra for ra, rb in zip(a, b)]
    rows = [list(r) for r in rows]
    for cx in (7, 15):
        for cy in (7, 15):
            for (dx, dy), ch in (((0, 0), 'k'), ((1, 0), 'i'), ((0, 1), 'h'), ((1, 1), 'e')):
                rows[(cy + dy) % 16][(cx + dx) % 16] = ch
    return [''.join(r) for r in rows]


PLATING = plating_rows()
# where a tinted plate's next temper colour creeps in: blotches reaching in from its edges, where the heat came first
PLATING_LATE = rows_of('''
................
.xx.......xxx...
.xxx.......xx...
..x.............
.............x..
....x.......xxx.
...xxx.......x..
................
................
..........xx....
.xx......xxxx...
.xxx......xx....
..x.............
.....xx.........
....xxxx.....xx.
................
''')


# ------------------------------------------------------------------------------------------------ the retort stand

# A retort stand's black-painted cast iron, as its rods and foot read it wherever they lie on it: the paint's soft sheen
# in long patches, lighter where it catches the light, and a few rubbed spots where the iron's grey shows.
STAND = rows_of('''
ccccbbbbbccccddc
cccbbbbbcccdddcc
ccbbbbbcccddccbb
cbbbbbcccdccbbbb
bbbbbcccccbbbbbb
bbbbcccdcbbbbbaa
bbbcccddcbbbbaab
bbcccdecbbbbaabb
bcccddcbbbbaabbc
cccdccbbbbaabbcc
ccccbbbbbaabbccc
cccbbbbbbabbcccc
ccbbbbaabbbcccdc
cbbbbaabbbcccddc
bbbbaabbbcccddcc
bbbbbbbbccccdccc
''')


# ------------------------------------------------------------------------------------------------ registering

def copper_face(rows, early, late, look, extra=None):
    return draw(K.look_of(rows, look, early, late), pal(K.palette(look), iron_heads(), PAD, extra or {}))


def metal_face(rows, look, late=None, extra=None, patches=True):
    if late and M.mask_of(look) == 'LATE':
        rows = M.weather(rows, late)
    return draw(rows, pal(M.palette(look, patches=patches), iron_heads(), PAD, extra or {}))


texture('block/electrolyser_plate', lambda: metal_face(PLATE, 'steel'))
texture('block/electrolyser_bakelite', lambda: draw(BAKELITE_HEAD, BAKELITE))
texture('block/electrolyser_poles', lambda: draw(POLES, pal(BAKELITE, TINNED, RED, BLUE, M.HOLE)))
texture('block/electrolyser_terminals', lambda: draw(TERMINALS, pal(K.palette('copper'), RED, BLUE)))
texture('block/carbon_electrode', lambda: draw(CARBON_ROD, CARBON))
texture('block/spark_plug_shell', lambda: metal_face(SHELL, 'iron'))

for _look in COPPER_LOOKS:
    _s = SUFFIX[_look]
    texture(f'block/radiator_tube{_s}', lambda look=_look: copper_face(TUBE, TUBE_EARLY, TUBE_LATE, look))
    texture(f'block/radiator_panel{_s}',
            lambda look=_look: draw(PANEL, pal(M.palette('aluminium'), copper_digits(look), K.HOLE)))
    texture(f'block/water_cooler_top{_s}',
            lambda look=_look: copper_face(COOLER_TOP, COOLER_TOP_EARLY, COOLER_TOP_LATE, look))
    texture(f'block/water_cooler_side{_s}',
            lambda look=_look: copper_face(COOLER_SIDE, COOLER_SIDE_EARLY, COOLER_SIDE_LATE, look))
texture('block/radiator_fin', lambda: metal_face(FIN, 'aluminium'))
texture('block/radiator_header', lambda: metal_face(HEADER, 'aluminium'))
texture('block/water_cooler_base', lambda: metal_face(COOLER_BASE, 'aluminium'))
texture('block/heat_sink_fin', lambda: metal_face(SINK_FIN, 'aluminium'))
texture('block/heat_sink_base', lambda: metal_face(SINK_BASE, 'aluminium'))

# each Pressurizer: its name, and the look its metal is drawn in
PRESSURIZERS = [('pressurizer', 'steel')] + [(look + '_pressurizer', look) for look in TITANIUM_LOOKS]
for _name, _look in PRESSURIZERS:
    texture(f'block/{_name}_vessel_side', lambda look=_look: metal_face(VESSEL_SIDE, look, VESSEL_SIDE_LATE))
    texture(f'block/{_name}_vessel_top', lambda look=_look: metal_face(VESSEL_TOP, look, VESSEL_TOP_LATE))
    texture(f'block/{_name}_bottom', lambda look=_look: M.drawn(sooted_rows(look), look))
for _look in TITANIUM_LOOKS:
    texture(f'block/{_look}_plating', lambda look=_look: metal_face(PLATING, look, PLATING_LATE))
texture('block/retort_stand', lambda: draw(STAND, PAINT))

COOLING = [n for n in hand_drawn.TEXTURES if n.split('/')[1].startswith(('radiator_', 'water_cooler_'))]
ELECTROLYSIS = ['block/electrolyser_plate', 'block/electrolyser_bakelite', 'block/electrolyser_poles',
                'block/electrolyser_terminals', 'block/carbon_electrode']
