"""What this mod adds for Applied Energistics, hand-drawn (0.166.0, hand_drawn.py; Taran, 2026-12-29: "Make the presses
photo masks instead, remove the inscriber, and make the processors crafted using different semiconductor materials.
Change the energy accepter so that it takes power from Power Grid"): three photomasks, two new crystals with every stage
of a wafer and its dies, the logic chip's last layer on silicon, the processors half made, and the Energy Acceptor.

All of it is the silicon family's own drawing in other materials (art_silicon; hand_drawn's rule 8), so a wafer of gallium
arsenide or silicon carbide is told from silicon by what it is made of: gallium arsenide a dark mirror with a warm grey
cast, silicon carbide clear and bottle green, lighter again where the light comes out of it at the lower right. An etched
wafer throws back a rainbow; these throw back only the colours that mod gives the processor they end up in, so that a die
says which it is for: gold for logic, blue for calculation, sea green for engineering.
"""
import art_silicon as S
import hand_drawn as H
from hand_drawn import rows_of, texture

KINDS = ('logic', 'calculation', 'engineering')

# ================================================================================================ photomasks

# A photomask as the plain one is (art_silicon's PHOTOMASK), its film chromium instead of iron oxide and its plate quartz
# glass, which is clearer. The oxide a chromium film is backed with to stop it glaring is as thin as light is long, and
# shows a colour by how thin: the processor's own. Each has its own layer in it, 10 pixels by 9: a logic chip's wiring,
# turning in on itself; a calculation chip's gates, two combs that never touch; and the trenches of an engineering chip,
# laid like bricks. M, m and n are the film where it catches the light, in the middle and in shade.
FILMS = {
    'logic': rows_of('''
        mmmmmmmmmm
        ,,,,,,,,,m
        mmmmmmmm,m
        m,,,,,,m,m
        m,mmmm,m,m
        m,m,,,,m,m
        m,mmmmmm,m
        m,,,,,,,,m
        mmmmmmmmmm
    '''),
    'calculation': rows_of('''
        mmmmmmmmmm
        m,,,m,,,m,
        m,m,m,m,m,
        m,m,m,m,m,
        m,m,m,m,m,
        m,m,m,m,m,
        m,m,m,m,m,
        ,,m,,,m,,,
        mmmmmmmmmm
    '''),
    'engineering': rows_of('''
        mmm,mmm,mm
        mmm,mmm,mm
        ,,,,,,,,,,
        m,mmm,mmm,
        m,mmm,mmm,
        ,,,,,,,,,,
        mmm,mmm,mm
        mmm,mmm,mm
        ,,,,,,,,,,
    '''),
}
PLATE = {'w': '#FBFDFE', 'G': '#E7EFF3', 'g': '#D0DDE4', 'k': '#A9B9C3', 'p': '#565F6B', 'o': '#454D58'}
FILM_COLOURS = {'logic': {'M': '#E0B95C', 'm': '#B78833', 'n': '#93692A'},
                'calculation': {'M': '#93ACE6', 'm': '#5D77BC', 'n': '#4A5F9A'},
                'engineering': {'M': '#63C4B8', 'm': '#2C918A', 'n': '#23736F'}}


def photomask(kind):
    rows = [row.replace('m', 'g') for row in S.PHOTOMASK]
    film = [''.join('g' if ch == ',' else 'M' if 4 <= x + y <= 6 else 'm' if x + y < 12 else 'n'
                    for x, ch in enumerate(row)) for y, row in enumerate(FILMS[kind])]
    return H.lay(rows, film, 4, 4)


for name in KINDS:
    texture(f'item/{name}_photomask', lambda name=name: H.draw(photomask(name), dict(PLATE, **FILM_COLOURS[name])),
            wrap=False)

# ================================================================================================ crystals

STEEL_CHUCK = {'s': S.BOULE['s'], 'S': S.BOULE['S']}
GALLIUM_ARSENIDE = {'a': '#D3CAC6', 'b': '#A2979A', 'c': '#7D7376', 'd': '#665C60', 'e': '#554C50', 'p': '#40383C',
                    'o': '#342D31'}
# clear: past its shade the light that went in comes out again
SILICON_CARBIDE = {'a': '#EFF6D2', 'b': '#C3D594', 'c': '#99B46E', 'd': '#7E9D5A', 'e': '#A2BE79', 'p': '#4E6338',
                   'o': '#3F502E'}
texture('item/gallium_arsenide_boule', lambda: H.draw(S.boule_cells(), dict(GALLIUM_ARSENIDE, **STEEL_CHUCK)), wrap=False)
texture('item/silicon_carbide_boule', lambda: H.draw(S.boule_cells(), dict(SILICON_CARBIDE, **STEEL_CHUCK)), wrap=False)

# sawn, each is matte and flatter, as silicon is
SAWN_GALLIUM_ARSENIDE = {'b': '#938A8D', 'c': '#83797D', 'd': '#746B6F', 'e': '#665D62', 'p': '#463E43', 'o': '#393237'}
SAWN_SILICON_CARBIDE = {'b': '#BCCB98', 'c': '#ABBB87', 'd': '#9BAC78', 'e': '#8D9E6C', 'p': '#586842', 'o': '#485636'}
texture('item/sawn_gallium_arsenide_wafer', lambda: H.draw(S.sawn('p'), SAWN_GALLIUM_ARSENIDE), wrap=False)
texture('item/sawn_silicon_carbide_wafer', lambda: H.draw(S.sawn('n'), SAWN_SILICON_CARBIDE), wrap=False)

# ================================================================================================ wafers and dies

# the bare metal or crystal round each wafer's rim and between its dies: aluminium over silicon, then the crystals
ALUMINIUM = {'a': '#F2F5F8', 'b': '#DCE1E8', 'c': '#BBC1CB', 'd': '#9CA2AE', 'e': '#868C98', 'p': '#565A63',
             'o': '#43464E'}
BARE = {'logic': ALUMINIUM, 'calculation': GALLIUM_ARSENIDE, 'engineering': SILICON_CARBIDE}
# eight hues out from the processor's own and back, so that the light can run round them for ever; and the glint
SHEEN = {
    'logic': ('#E3B04C', '#EBC463', '#F2D988', '#EBC463', '#E3B04C', '#DB9A4E', '#D28556', '#DB9A4E'),
    'calculation': ('#7A94E2', '#8BA9EC', '#A5C3F5', '#8BA9EC', '#7A94E2', '#8281DA', '#9672CE', '#8281DA'),
    'engineering': ('#2FB5AE', '#4FCBBB', '#81E1CC', '#4FCBBB', '#2FB5AE', '#35A08F', '#4B8F74', '#35A08F')}
GLINT = {'logic': '#FEF9E6', 'calculation': '#F1F5FE', 'engineering': '#ECFBF5'}
# what the chip's wires are bonded to: aluminium, gold, nickel
PADS = {'logic': '#F7F9FB', 'calculation': '#F4CB52', 'engineering': '#EEF0EA'}


def sheen(kind):
    hues = dict(zip(S.RAINBOW, SHEEN[kind]))
    streets = {dark: '#%02X%02X%02X' % tuple(round(c * 0.72) for c in H.colour(hues[hue])[:3])
               for hue, dark in zip(S.RAINBOW, S.STREETS)}
    return dict(hues, w=GLINT[kind], **streets)


def wafer(kind):
    """The etched wafer's eight frames in this chip's colours, its rim its own crystal."""
    bare = BARE[kind]
    rows = [row for frame in range(S.FRAMES) for row in S.etched_frame(frame)]
    return H.draw(rows, dict(sheen(kind), r=bare['c'], R=bare['d'], p=bare['p'], o=bare['o']))


def die(kind):
    bare = BARE[kind]
    rows = [row for frame in range(S.FRAMES) for row in S.etched_die_frame(frame)]
    return H.draw(rows, dict(sheen(kind), g=bare['b'], G=bare['c'], k=PADS[kind], s=bare['d'], S=bare['e'],
                             p=bare['p'], o=bare['o']))


for name in KINDS:
    texture(f'item/{name}_wafer', lambda name=name: wafer(name), colours=20, wrap=False, lone=0.4)
    texture(f'item/{name}_die', lambda name=name: die(name), colours=20, wrap=False, lone=0.4)
    texture(f'item/incomplete_{name}_wafer', lambda name=name: H.draw(S.incomplete_etched(), BARE[name]), wrap=False)

# ================================================================================================ processors

# A processor before its lid is on, in the shape that mod draws them in, so it can be seen what it will be: the lower half
# of a Bakelite case (f, and between the leads x, y, z) with copper leads out of its four sides (L, N, M), and in its well
# (c) the die (D its lit corner, d, e in shade) with gold wires (w) from its corners out to the leads
PROCESSOR = rows_of('''
    ................
    ....LxLxLxLx....
    ....NyNyNyNy....
    ....MzMzMzMz....
    .LNMffffffffzyx.
    .xyzfwccccwfMNL.
    .LNMfcDDDdcfzyx.
    .xyzfcDdddcfMNL.
    .LNMfcDddecfzyx.
    .xyzfcddeecfMNL.
    .LNMfwccccwfzyx.
    .xyzffffffffMNL.
    ....zMzMzMzM....
    ....yNyNyNyN....
    ....xLxLxLxL....
    ................
''')
CASE = {'L': '#F2B98E', 'N': '#DE8E58', 'M': '#BA643A', 'x': '#5B4A42', 'y': '#4A3B35', 'z': '#3C302B', 'f': '#332926',
        'c': '#241E1D', 'w': '#F4CB52'}
CHIP = {'logic': {'D': '#FBEBA6', 'd': '#EBC463', 'e': '#DB9A4E'},
        'calculation': {'D': '#CFE0FB', 'd': '#8BA9EC', 'e': '#7A80D8'},
        'engineering': {'D': '#B4F1E1', 'd': '#4FCBBB', 'e': '#35A08F'}}
for name in KINDS:
    texture(f'item/incomplete_{name}_processor', lambda name=name: H.draw(PROCESSOR, dict(CASE, **CHIP[name])),
            wrap=False, lone=0.6)

# ================================================================================================ the Energy Acceptor

# What it is, is a transformer and a rectifier in a tank, so it is drawn as a transformer on a pole is: a steel tank with
# cooling fins down its sides, two porcelain bushings on its lid where the wires go (the Cable Termination's, art_rare_
# earth_uses), and a bolted window in its front with the works behind it, a ring wound with copper round a fluix crystal.
# The tank is 12 pixels high, so its sides are rows 4 to 15 here; the rows over them never show.
# a the tank's edge on its lit side and d on its shaded one, b its bevel, c and g the bevel turning into shade, i the gap
# inside it, h its plate (H lit, j in shade); v, u and t a bolt's head
TANK = {'a': '#46464B', 'b': '#B3B2B2', 'c': '#7C7A7B', 'd': '#35353A', 'g': '#676669', 'i': '#2A2A2E', 'h': '#58595E',
        'H': '#64656A', 'j': '#4C4D52', 'v': '#C9C8C8', 'u': '#8C8B8E', 't': '#3A3A3F'}
FINS = {'l': '#9C9B9E', 'm': '#727174', 'n': '#5A5A5F'}
ACCEPTOR_SIDE = rows_of('''
    aaaaaaaaaaaaaaaa
    hhhhhhhhhhhhhhhh
    hhhhhhhhhhhhhhhh
    dddddddddddddddd
    aaaaaaaaaaaaaaaa
    abbbbbbbbbbbbbcd
    abiiiiiiiiiiiigd
    ablmilmilmilmigd
    ablmilmilmilmigd
    ablmilmilmilmigd
    ablmilmilmilmigd
    ablmilmilmilmigd
    ablmilmilmilmigd
    abmnimnimnimnigd
    acgggggggggggggd
    dddddddddddddddd
''')
texture('block/energy_acceptor_side', lambda: H.draw(ACCEPTOR_SIDE, dict(TANK, **FINS)), wrap=False)
# the front: the window's frame, the window itself the pixels 4 to 11 across and 6 to 13 down
ACCEPTOR_FRONT = rows_of('''
    aaaaaaaaaaaaaaaa
    hhhhhhhhhhhhhhhh
    hhhhhhhhhhhhhhhh
    dddddddddddddddd
    aaaaaaaaaaaaaaaa
    abbbbbbbbbbbbbcd
    abvuiiiiiiiivugd
    abutiiiiiiiiutgd
    abHHiiiiiiiihhgd
    abHHiiiiiiiihhgd
    abHhiiiiiiiihjgd
    abhhiiiiiiiijjgd
    abvuiiiiiiiivugd
    abutiiiiiiiiutgd
    acgggggggggggggd
    dddddddddddddddd
''')
texture('block/energy_acceptor_front', lambda: H.draw(ACCEPTOR_FRONT, TANK), wrap=False)
# the lid: a bolt at each corner, and the bushings' shadows to the right of and below where they stand (pixels 2 to 5 and
# 10 to 13 across, 6 to 9 down)
ACCEPTOR_TOP = rows_of('''
    aaaaaaaaaaaaaaaa
    abbbbbbbbbbbbbcd
    abHHHHHHHHHHhhgd
    abHvuHHHHhhvuhgd
    abHutHHHhhhuthgd
    abHHHHHhhhhhhhgd
    abHHHHHhhhhhhhgd
    abHHHHihhhhhhhid
    abHHHHihhhhhhjid
    abHHHhihhhhhjjid
    abHiiiihhhjiiiid
    abhhhhhhhjjjjjgd
    abhvuhhhjjjvujgd
    abhuthhjjjjutjgd
    acgggggggggggggd
    dddddddddddddddd
''')
texture('block/energy_acceptor_top', lambda: H.draw(ACCEPTOR_TOP, TANK), wrap=False)


# Behind the window: the well's walls, dark, with the light of the crystal on its back when it is lit (q, Q nearest it)
WELL = rows_of('''
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
    iiiiiqqqqqqiiiii
    iiiiqqqqqqqqiiii
    iiiiqqqQQqqqiiii
    iiiiqqQQQQqqiiii
    iiiiqqQQQQqqiiii
    iiiiqqqQQqqqiiii
    iiiiqqqqqqqqiiii
    iiiiiqqqqqqiiiii
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
    iiiiiiiiiiiiiiii
''')
texture('block/energy_acceptor_well', lambda: H.draw(WELL, {'i': '#2A2A2E', 'q': '#2E2C35', 'Q': '#35313F'}), wrap=False)
texture('block/energy_acceptor_well_lit', lambda: H.draw(WELL, {'i': '#322C40', 'q': '#5A4491', 'Q': '#8C6BD0'}),
        wrap=False)
# The ring, wound with copper: turns across its limbs, standing (0 to 3 across, 0 to 7 down; its lit half the first two
# columns) and lying (4 to 11 across, 0 to 3 down; its lit half the first two rows), each turn a lit pixel, its body and
# the gap to the next (r, s, t; R, S, T in shade). The crystal at 4 and 5 across and down: fluix, its lit facet (x), body
# (y) and shaded facet (z)
RING = rows_of('''
    rrRRrstrrstr....
    ssSSrstrrstr....
    ttTTRSTRRSTR....
    rrRRRSTRRSTR....
    rrRRxy..........
    ssSSyz..........
    ttTT............
    rrRR............
    ................
    ................
    ................
    ................
    ................
    ................
    ................
    ................
''')
COPPER = {'r': '#DE8E58', 's': '#CE7846', 't': '#9A5030', 'R': '#C4703F', 'S': '#AC5E35', 'T': '#884228'}
texture('block/energy_acceptor_ring', lambda: H.draw(RING, dict(COPPER, x='#A98BDB', y='#7F60B8', z='#5F4694')),
        wrap=False)
texture('block/energy_acceptor_ring_lit', lambda: H.draw(RING, dict(COPPER, x='#F6EEFF', y='#CDAEFF', z='#A27CF0')),
        wrap=False)
# the glass, clear but for the light on its upper left corner and its lower right
GLASS = rows_of('''
    ................
    ................
    ................
    ................
    ................
    ................
    ......ww........
    .....ww.........
    ....ww..........
    ....w...........
    ................
    ................
    ..........w.....
    .........w......
    ................
    ................
''')
texture('block/energy_acceptor_glass', lambda: H.draw(GLASS, {'w': '#DCE9EE'}), wrap=False)
