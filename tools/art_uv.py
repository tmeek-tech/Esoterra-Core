"""The pictures of the UV Lamp and of autunite's crust (0.158.0, hand_drawn.py). gen_uv.py writes their models, recipes
and text and paints what glows; the minerals' items are gen_ore_items.py's and the ore blocks gen_ores.py's.

The lamp is the short-wave lamp a mineral collector carries: a case of ribbed aluminium, its front open on the working
part, a clear tube of fused quartz between white porcelain sockets in a polished aluminium trough (aluminium throws
ultraviolet back where silver and glass swallow it), louvres in its back for the heat, and a black Bakelite handle. Lit,
the vapour gives off a pale violet, brightest down the middle of the tube, and the trough throws it forward in bands; a
little of it shows through the louvres.

Autunite's crust is what the mineral makes on a rock face: square scales a finger wide, dull yellow-green by torchlight,
in clusters with the bare rock between them.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

# aluminium as the style guide has it (mid l, dark d, light W), a step between each, and the black of a slot (k)
ALUMINIUM = {'W': '#EEF2F6', 'h': '#DCE2E8', 'l': '#CCD3DA', 'm': '#B2BBC5', 'd': '#929BA6', 's': '#767F8A',
             'k': '#4A5058'}
# black Bakelite, a dark grey with lit edges
BAKELITE = {'H': '#74747A', 'B': '#4E4E54', 'b': '#3E3E44', 'n': '#303036'}

# ================================================================================================ the lamp's case

# Its back (columns 2 to 13, rows 7 to 14; the wall lamp's the same, moved): the case's outer edge (m, lit h along the
# top and left, d along the bottom and right), a dark gap (s) inside it, and a sunken panel in bands (h l m) with three
# louvres pressed out of it, each a lit lip (W) over its slot (k)
LAMP_BACK = rows_of('''
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llhhhhhhhhhhhhll
    llhsssssssssslll
    llhshWWWWWWlsdll
    llhshkkkkkklsdll
    llhslWWWWWWmsdll
    llhslkkkkkkmsdll
    llhslmmmmmmmsdll
    llmdddddddddddll
    llllllllllllllll
''')
texture('block/uv_lamp_back', lambda: H.draw(LAMP_BACK, ALUMINIUM))
# lit, the tube's light in the louvres' slots
texture('block/uv_lamp_back_lit', lambda: H.draw(LAMP_BACK, dict(ALUMINIUM, k='#8C74DC')))

# An end of it (columns 5 to 10, rows 7 to 14): an extrusion's end, ribbed across, its edge lit on the top and left
LAMP_SIDE = rows_of('''
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    lllllWWWWWWlllll
    lllllWsssshlllll
    lllllhhhhhmlllll
    lllllhddddmlllll
    lllllhllllmlllll
    lllllhddddmlllll
    lllllhmmmmmlllll
    lllllmdddddlllll
    llllllllllllllll
''')
texture('block/uv_lamp_side', lambda: H.draw(LAMP_SIDE, ALUMINIUM))

# Its top (columns 2 to 13, rows 5 to 10, row 5 over its open front): cooling ribs running its length, the handle's
# shadow (s) behind its bar and the switch's black plate (n) at the right front
LAMP_TOP = rows_of('''
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llWWWWWWWWWWWhll
    llhddddddddddmll
    llhWWWWWWWWWWmll
    llhddddddddddmll
    llhhhhhssssssmll
    llmddddddddddsll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
''')
texture('block/uv_lamp_top', lambda: H.draw(LAMP_TOP, ALUMINIUM))

# The rim round its open front (columns 2 to 13, rows 7 to 14), rolled over: lit along the top and left
LAMP_RIM = rows_of('''
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llllllllllllllll
    llWWWWWWWWWWWhll
    llWkkkkkkkkkkmll
    llWkkkkkkkkkkmll
    llWkkkkkkkkkkmll
    llWkkkkkkkkkkmll
    llWkkkkkkkkkkmll
    llWkkkkkkkkkkmll
    llhmmmmmmmmmmdll
    llllllllllllllll
''')
texture('block/uv_lamp_rim', lambda: H.draw(LAMP_RIM, ALUMINIUM))

# ================================================================================================ its working part

# The trough behind the tube, polished: rows 0 to 4 its upper wall from the front edge back, rows 5 and 6 the strip at
# its back, rows 7 to 11 its lower wall from the back to the front, rows 12 to 15 its ends. Unlit it shows the room in
# soft bands; lit, the tube in it, brightest at the back and dimming toward the front edges
TROUGH = ['dddddddddddddddd', 'ssssssssssssssss', 'dddddddddddddddd', 'mmmmmmmmmmmmmmmm', 'llllllllllllllll',
          'hhhhhhhhhhhhhhhh', 'WWWWWWWWWWWWWWWW', 'llllllllllllllll', 'hhhhhhhhhhhhhhhh', 'llllllllllllllll',
          'mmmmmmmmmmmmmmmm', 'dddddddddddddddd', 'mmmmmmmmmmmmmmmm', 'dddddddddddddddd', 'ssssssssssssssss',
          'dddddddddddddddd']
texture('block/uv_lamp_trough', lambda: H.draw(TROUGH, ALUMINIUM))
VIOLET = {'W': '#E4D8FF', 'h': '#C8B4FF', 'l': '#A98EFA', 'm': '#8C70E4', 'd': '#7459C4', 's': '#6249A8'}
LIT_TROUGH = ['ssssssssssssssss', 'dddddddddddddddd', 'mmmmmmmmmmmmmmmm', 'llllllllllllllll', 'hhhhhhhhhhhhhhhh',
              'WWWWWWWWWWWWWWWW', 'WWWWWWWWWWWWWWWW', 'hhhhhhhhhhhhhhhh', 'llllllllllllllll', 'mmmmmmmmmmmmmmmm',
              'dddddddddddddddd', 'ssssssssssssssss', 'hhhhhhhhhhhhhhhh', 'llllllllllllllll', 'mmmmmmmmmmmmmmmm',
              'dddddddddddddddd']
texture('block/uv_lamp_trough_lit', lambda: H.draw(LIT_TROUGH, VIOLET))

# The tube (columns 4 to 11, rows 0 to 2 its faces, lit along the top row): clear quartz, an electrode's coil (e) at each
# end and a bead of mercury (q, Q its glint) lying in it. Rows 4 to 7, the porcelain sockets it sits in (P p)
TUBE = rows_of('''
    ggggwwwwwwwwgggg
    ggggegggQqgegggg
    ggggegbbbbbegggg
    gggggggggggggggg
    PPPPPPPPPPPPPPPP
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    pppppppppppppppp
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
    gggggggggggggggg
''')
PORCELAIN = {'P': '#F0EEE8', 'p': '#D2CEC6'}
texture('block/uv_lamp_tube', lambda: H.draw(TUBE, dict(PORCELAIN, w='#F6FAFC', g='#DCE4EA', b='#B8C4CE',
                                                         e='#84898F', q='#A4AAB4', Q='#FFFFFF')))
# lit: the arc from end to end, near white down its middle
LIT_TUBE = rows_of('''
    vvvvuuuuuuuuvvvv
    vvvvuwwwwwwuvvvv
    vvvvuuuuuuuuvvvv
    vvvvvvvvvvvvvvvv
    PPPPPPPPPPPPPPPP
    PPPPPPPPPPPPPPPP
    pppppppppppppppp
    pppppppppppppppp
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
    vvvvvvvvvvvvvvvv
''')
texture('block/uv_lamp_tube_lit', lambda: H.draw(LIT_TUBE, {
    'w': '#FFFFFF', 'u': '#EEE4FF', 'v': '#CDB8FF', 'P': '#DCD0F8', 'p': '#B4A2E4'}))

# The handle, black Bakelite, moulded smooth: rows 0 to 5 its sides, lit along their top edge (H); rows 6 and 7 its top;
# rows 8 and 9 the feet's rubber; rows 12 to 15 the wall bracket's plate
HANDLE = ['HHHHHHHHHHHHHHHH', 'BBBBBBBBBBBBBBBB', 'bbbbbbbbbbbbbbbb', 'bbbbbbbbbbbbbbbb', 'bbbbbbbbbbbbbbbb',
          'nnnnnnnnnnnnnnnn', 'HHHHHHHHHHHHHHHH', 'BBBBBBBBBBBBBBBB', 'BBBBBBBBBBBBBBBB', 'nnnnnnnnnnnnnnnn',
          'nnnnnnnnnnnnnnnn', 'nnnnnnnnnnnnnnnn', 'HHHHHHHHHHHHHHHH', 'BBBBBBBBBBBBBBBB', 'BBBBBBBBBBBBBBBB',
          'bbbbbbbbbbbbbbbb']
texture('block/uv_lamp_handle', lambda: H.draw(HANDLE, BAKELITE))

# ================================================================================================ its parts in hand

# fused quartz as the Quartz Crucible is coloured (art_silicon's QUARTZ)
QUARTZ = {'a': '#FAFBFC', 'b': '#E3E8EC', 'h': '#F1F4F6', 'c': '#DCE1E6', 'd': '#C3CAD1', 'e': '#ADB5BE',
          'i': '#A4ADB7', 'j': '#C8CFD6', 'p': '#676D75', 'o': '#555A62'}
# A quartz tube, lying from lower left to upper right as vanilla's tools do: its open end (i j, rimmed a b) at the top, a
# streak of light down its upper side (a h) and its lower side in shade (d e)
QUARTZ_TUBE = rows_of('''
    ................
    ..........ppp...
    .........paaap..
    ........paiijbo.
    .......pahijjbo.
    ......pahcjbbo..
    .....pahccbdo...
    ....pahccbdo....
    ...pahccbdo.....
    ..pahccbdo......
    .pahccbdo.......
    .phccbdo........
    .pbcbdo.........
    ..oddo..........
    ...oo...........
    ................
''')
texture('item/quartz_tube', lambda: H.draw(QUARTZ_TUBE, QUARTZ), wrap=False)

# The tube with its vapour in it, sealed: a nickel cap (n N) with two pins (p) on each end, an electrode's coil (e) in
# front of each, and mercury (Q q) in beads along its lower side
MERCURY_TUBE = rows_of('''
    ................
    ............p.p.
    ..........oopp..
    .........oHnppp.
    ........oHnnNo..
    .......owenNo...
    ......owgbeo....
    .....owgQqo.....
    ....owgbqo......
    ...owQqbo.......
    ..oewqbo........
    .oHnebo.........
    .oHnNo..........
    pppNo...........
    ..pp............
    .p.p............
''')
texture('item/mercury_vapour_tube', lambda: H.draw(MERCURY_TUBE, {
    'w': '#F6FAFC', 'g': '#DCE4EA', 'b': '#BCC8D2', 'H': '#D8DADE', 'n': '#B4B7BD', 'N': '#888C94', 'e': '#6E7278',
    'Q': '#FFFFFF', 'q': '#98A0AC', 'p': '#C8A050', 'o': '#4E555E'}), wrap=False)

# ================================================================================================ autunite's crust

# Scales of it on the rock ('.' is the rock itself showing between them), each a square lit along its top and left (H h)
# and shaded along its bottom and right (d): two drawings, each also turned over its diagonal, which keeps their light
CRUST_A = rows_of('''
    ......hhh.......
    .hh...hmd..hh...
    .hmd..mdd..hmd..
    .mdd........dd..
    ....hhhh........
    ....hmmd...hHh..
    .hh.hmmd...HmmdD
    .md.mddd...hmmd.
    ..D..DDD..hhmdd.
    ......hh..hmdDD.
    ..hhh.hmd..dd...
    ..hmmd.dd.......
    ..hmmd....hh.hh.
    ..mddd.hh.md.hmd
    ...DDD.hmd...mdd
    ........dd......
''')
CRUST_B = rows_of('''
    ..hh......hhhh..
    ..hmd.....hmmd..
    ...dd.hh..hmmd..
    ......md..mddd..
    .hHhh......DDD..
    .Hmmmd..........
    .hmmmd.hhh..hh..
    .hmmdd.hmmd.hmd.
    .mdddD.hmmd..dd.
    ..DDD..mddd.....
    .........DD.hh..
    ...hh.......hmd.
    ...hmd..hhhh.dd.
    ....dd..hmmd....
    .hh.....hmmd..h.
    .md.....mddd....
''')


def turned(rows):
    """A drawing turned over its diagonal from the top left to the bottom right."""
    return [''.join(row[i] for row in rows) for i in range(16)]


CRUSTS = [CRUST_A, CRUST_B, turned(CRUST_A), turned(CRUST_B)]
AUTUNITE = {'H': '#DCDC8C', 'h': '#C2C464', 'm': '#A8AC4C', 'd': '#868A38', 'D': '#5E622C'}
for _i, _rows in enumerate(CRUSTS):
    texture('block/autunite_crust' + (f'_{_i}' if _i else ''), lambda r=_rows: H.draw(r, AUTUNITE))
