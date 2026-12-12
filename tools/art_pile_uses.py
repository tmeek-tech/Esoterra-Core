"""The pictures of the graphite pile's uses (0.133.0, hand_drawn.py): the neptunium target and its irradiated can, the
plutonium-238 pellets and heat source, lead telluride's thermocouple legs and the couple, and the faces of the
Radioisotope Generator and the polonium heater. gen_pile_uses.py writes their models, recipes and text; plutonium-238's
oxide and lead telluride are gen_chem_items.py's, the liquors gen_fluids'.

A neptunium target is art_pile's banded can, its band the green of neptunium's salts. A plutonium-238 pellet is a short
round of oxide stood on end: pressed, a dull olive with its grains showing; sintered, glowing orange from its own heat,
as NASA's pellets do in the dark. The heat source is a brick of graphite, as a GPHS module's aeroshell is, with the
bright end of its iridium capsule set in its face.

A thermocouple leg is a little square bar of lead telluride, a grey with a metal's shine, its top banded in Power Grid's
colours: blue for the N leg, red for the P, since a P leg's cool end is the positive one. A couple is the two side by
side, joined across their tops by a copper strap.

The Radioisotope Generator is slate grey, painted as Curiosity's is so it sheds its heat: a square core between two
steel end rings, eight fins standing out of it, the terminals' collars on its top beside a sight port that glows orange
while a heat source is in. The polonium heater is a steel drum, ribbed top and bottom between corner posts, with a
round window in each side: the capsule inside glows from dull red to orange as it heats, in the faint blue polonium's
rays light the air with, and the window goes dark once it is spent.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture
from art_pile import ALUMINIUM, BANDED, SPENT

# ================================================================================================ the neptunium target

# art_pile's banded can, the band a muted green, as neptunium's fluoride and liquor are
NEPTUNIUM_BAND = {'K': '#8EAE8A', 'k': '#6E8E6A'}
texture('item/neptunium_target', lambda: H.draw(BANDED, dict(ALUMINIUM, **NEPTUNIUM_BAND)), wrap=False)
texture('item/irradiated_neptunium_target', lambda: H.draw(BANDED, dict(SPENT, **NEPTUNIUM_BAND)), wrap=False)

# ================================================================================================ plutonium-238

# A pellet stood on end, as tall as it is wide, seen from a little above: its top (T lit, t shaded toward the right) an
# ellipse whose near edge catches the light (e), its round side lit down the left (h), shaded down the right (m d),
# outlined (o). Pressed, grains (g) show in it
PELLET = rows_of('''
    ................
    ................
    ................
    .....oooooo.....
    ...ooTTTTTToo...
    ..oTTTTTTTTtto..
    ..oeTTTTTTttmo..
    ..ohheeeeeemmo..
    ..ohhSSSSSSmmo..
    ..ohhSSSSSSmmo..
    ..ohhSSSSSSmmo..
    ..ohhSSSSSSmdo..
    ..ohhSSSSSSmdo..
    ...ohhSSSSmdo...
    ....oommmmdo....
    ......oooo......
''')
PRESSED_PELLET = H.lay(PELLET, rows_of('''
    ................
    ................
    ................
    ................
    ......g.........
    .....g....g.....
    ........g.......
    ................
    ................
    ......g.........
    ................
    .........g......
    ................
    ................
    ................
    ................
'''))
texture('item/pressed_plutonium_238_pellet', lambda: H.draw(PRESSED_PELLET, {
    'T': '#8A8462', 't': '#7A7456', 'g': '#9E9874', 'e': '#948E6C', 'h': '#7C7656', 'S': '#6C6649', 'm': '#5E583E',
    'd': '#524D36', 'o': '#48432F'}), wrap=False)
# sintered, its own heat lights it: yellow-orange on top, orange down its side, red in its shade, the outline a deep
# red-brown rather than black
texture('item/plutonium_238_pellet', lambda: H.draw(PELLET, {
    'T': '#FFD47A', 't': '#FFBC5C', 'e': '#FFC866', 'h': '#F49A44', 'S': '#E27C36', 'm': '#C85E2C', 'd': '#AE4A26',
    'o': '#7A3220'}), wrap=False)

# The heat source: a brick of graphite (its top T lit, its front F, its end E in shade, outlined o), the end of the
# iridium capsule inside set into its front (I lit, i)
HEAT_SOURCE = rows_of('''
    ................
    ................
    ................
    ....oooooooooo..
    ...oTTTTTTTTTEo.
    ..oTTTTTTTTTEEo.
    .oFFFFFFFFFFEEo.
    .oFFFFIIiFFFEEo.
    .oFFFIIIiiFFEEo.
    .oFFFIIiiiFFEEo.
    .oFFFFiiiFFFEEo.
    .oFFFFFFFFFFEo..
    .oFFFFFFFFFFo...
    ..oooooooooo....
    ................
    ................
''')
texture('item/plutonium_238_heat_source', lambda: H.draw(HEAT_SOURCE, {
    'T': '#7E8288', 'F': '#666A70', 'E': '#565A60', 'o': '#44484E', 'I': '#F2F2EE', 'i': '#C8C8C2'}), wrap=False)

# ================================================================================================ thermocouples

# A leg: a short square bar of lead telluride stood on end, its top (T) a parallelogram, its front lit down its left
# (L) and plain (F), its right side in shade (s); a band of colour round its top (B b, its side c)
LEG = rows_of('''
    ................
    ................
    ................
    ......ooooooo...
    .....oTTTTTTso..
    ....oTTTTTTsso..
    ....oBBBBBBcco..
    ....obbbbbbcco..
    ....oLFFFFFsso..
    ....oLFFFFFsso..
    ....oLFFFFFsso..
    ....oLFFFFFsso..
    ....oLFFFFFso...
    ....oLFFFFFo....
    .....oooooo.....
    ................
''')
TELLURIDE = {'T': '#BCBEC0', 'L': '#A4A6A8', 'F': '#909296', 's': '#74767A', 'o': '#4C4E52'}
# Power Grid's terminal colours: blue negative, red positive
N_BAND = {'B': '#6A90CC', 'b': '#5478B4', 'c': '#466498'}
P_BAND = {'B': '#D06A5C', 'b': '#B85648', 'c': '#9A463C'}
texture('item/n_type_lead_telluride_leg', lambda: H.draw(LEG, dict(TELLURIDE, **N_BAND)), wrap=False)
texture('item/p_type_lead_telluride_leg', lambda: H.draw(LEG, dict(TELLURIDE, **P_BAND)), wrap=False)

# The couple: the two legs side by side, N on the left and P on the right, their bands under a copper strap (K lit,
# C, c its lower edge) joining their tops
COUPLE = rows_of('''
    ................
    ................
    ................
    ..oooooooooooo..
    ..oKKKKKKKKKKo..
    ..oCCCCCCCCCCo..
    ..occcccccccco..
    ..oNNNnooPPPpo..
    ..oLFFsooLFFso..
    ..oLFFsooLFFso..
    ..oLFFsooLFFso..
    ..oLFFsooLFFso..
    ..oLFFsooLFFso..
    ..oLFFsooLFFso..
    ...ooo....ooo...
    ................
''')
texture('item/thermoelectric_couple', lambda: H.draw(COUPLE, dict(TELLURIDE, **{
    'K': '#E8A67C', 'C': '#C8865C', 'c': '#A86A44', 'N': '#6A90CC', 'n': '#5478B4', 'P': '#D06A5C',
    'p': '#B85648'})), wrap=False)

# ================================================================================================ the generator

# Slate grey paint, dark enough to shed heat and never black. The core's sides (the model shows columns 5 to 10, rows
# 3 to 14): lit down its left edge (l), shaded down its right (d), two seams (k) where its sections are welded, each
# lit along its lower lip (h)
_BODY_ROW = 'bbbbblbbbbdbbbbb'
GEN_BODY = [_BODY_ROW] * 5 + ['kkkkkkkkkkkkkkkk', 'hhhhhhhhhhhhhhhh'] + [_BODY_ROW] * 4 + [
    'kkkkkkkkkkkkkkkk', 'hhhhhhhhhhhhhhhh'] + [_BODY_ROW] * 3
SLATE = {'b': '#5E636C', 'l': '#6E747E', 'd': '#525760', 'k': '#4A4E56', 'h': '#767C86'}
texture('block/radioisotope_generator_body', lambda: H.draw(GEN_BODY, SLATE), wrap=False)

# A fin's face (rows 1 to 12 the fin's height; a straight fin shows columns 1 to 14, a diagonal one 0 to 15): its outer
# edges lit (e), the slate between (f) lit along its top (g) and shaded along its foot (u); its root, where it meets the
# core, a shade darker (r). Row 0 is the fin's top edge, row 15 its foot, column 0 its outer end
_FIN_ROW = 'eeffrrrrrrrrffee'
GEN_FIN = (['eeeeeeeeeeeeeeee', 'eeggggggggggggee'] + [_FIN_ROW] * 10
           + ['eeuuuuuuuuuuuuee', 'uuuuuuuuuuuuuuuu', 'uuuuuuuuuuuuuuuu', 'uuuuuuuuuuuuuuuu'])
FIN = {'e': '#7A808A', 'f': '#626770', 'g': '#6C727C', 'u': '#545961', 'r': '#565B63'}
texture('block/radioisotope_generator_fin', lambda: H.draw(GEN_FIN, FIN), wrap=False)

# The end rings' steel: row 0 is a ring's side, a pixel tall (R lit, r, its bolts B every few pixels)
GEN_RING = rows_of('''
    RRRRBRRRRRRBRRRR
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
    rrrrrrrrrrrrrrrr
''')
texture('block/radioisotope_generator_ring', lambda: H.draw(GEN_RING, {
    'R': '#9EA2A8', 'r': '#868A90', 'B': '#B8BCC2'}), wrap=False)

# The top ring's face (columns and rows 3 to 12): steel lit along its top and left (L), shaded along its bottom and
# right (D), a bolt at each corner (B), the core's outline (c) under the sight port, which covers columns and rows 6 to 9
GEN_TOP = rows_of('''
    ................
    ................
    ................
    ...LLLLLLLLLL...
    ...LBppppppBD...
    ...Lppccccppd...
    ...LpcppppcpD...
    ...LpcppppcpD...
    ...LpcppppcpD...
    ...LpcppppcpD...
    ...Lppccccppd...
    ...LBppppppBD...
    ...DDDDDDDDDD...
    ................
    ................
    ................
''')
texture('block/radioisotope_generator_top', lambda: H.draw(GEN_TOP, {
    'L': '#AEB2B8', 'p': '#94989E', 'D': '#7C8086', 'd': '#868A90', 'B': '#C4C8CE', 'c': '#7A7E84'}), wrap=False)

# The sight port on top (columns and rows 6 to 9): a steel collar (q) round a dark glass (g) when empty; with a heat
# source in, the glass glows from its middle (G) out (y, r)
GEN_PORT = rows_of('''
    ................
    ................
    ................
    ................
    ................
    ................
    ......qqqq......
    ......qggq......
    ......qggq......
    ......qqqq......
    ................
    ................
    ................
    ................
    ................
    ................
''')
GEN_PORT_LIT = H.swap(GEN_PORT, {'g': 'G'})
GEN_PORT_LIT[7] = '......qGyq......'
GEN_PORT_LIT[8] = '......qyrq......'
texture('block/radioisotope_generator_port', lambda: H.draw(GEN_PORT, {'q': '#A4A8AE', 'g': '#4E5560'}),
        wrap=False, lone=0.5)
texture('block/radioisotope_generator_port_lit', lambda: H.draw(GEN_PORT_LIT, {
    'q': '#A4A8AE', 'G': '#FFD890', 'y': '#FFAC4E', 'r': '#E8743A'}), wrap=False, lone=0.5)

# ================================================================================================ the polonium heater

# Its side: steel corner posts (P lit, p; q, Q in shade), ribs across its top and foot (T its lit rim, R lit, r in
# shade, U its foot), and a frame (F lit along its top and left, f in shade) round the window, whose recess (w) the
# window's own model covers
HEATER_SIDE = rows_of('''
    PpTTTTTTTTTTTTqQ
    PpRRRRRRRRRRRRqQ
    PprrrrrrrrrrrrqQ
    PpsFFFFFFFFFFsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFwwwwwwwwfsqQ
    PpsFfffffffffsqQ
    PpRRRRRRRRRRRRqQ
    PprrrrrrrrrrrrqQ
    PpUUUUUUUUUUUUqQ
''')
HEATER_STEEL = {'P': '#B4B6B8', 'p': '#A2A4A6', 'T': '#BCBEC0', 'R': '#A6A8AA', 'r': '#8A8C8E', 's': '#9A9C9E',
                'F': '#B0B2B4', 'f': '#7A7C7E', 'w': '#5E6064', 'q': '#828486', 'Q': '#727476', 'U': '#6E7072'}
texture('block/polonium_heater_side', lambda: H.draw(HEATER_SIDE, HEATER_STEEL), wrap=False)

# Its top: a steel plate lit along its top and left (L), shaded along its bottom and right (D), bolted at its corners
# (B), with the round filler plug the beads go in by (K its ring, k its face, c the hex in its middle)
HEATER_TOP = rows_of('''
    LLLLLLLLLLLLLLLL
    LssssssssssssssD
    LsBssssssssssBsD
    LssssssssssssssD
    LssssssssssssssD
    LssssssKKKKssssD
    LsssssKkkkkKsssD
    LssssKkkcckkKssD
    LssssKkkcckkKssD
    LsssssKkkkkKsssD
    LssssssKKKKssssD
    LssssssssssssssD
    LssssssssssssssD
    LsBssssssssssBsD
    LssssssssssssssD
    DDDDDDDDDDDDDDDD
''')
HEATER_TOP_COLOURS = {'L': '#B6B8BA', 's': '#9C9EA0', 'D': '#7C7E80', 'B': '#C8CACC', 'K': '#B0B2B4',
                      'k': '#888A8C', 'c': '#6E7072'}
texture('block/polonium_heater_top', lambda: H.draw(HEATER_TOP, HEATER_TOP_COLOURS), wrap=False)
texture('block/polonium_heater_bottom', lambda: H.draw(H.swap(HEATER_TOP, {'K': 's', 'k': 's', 'c': 's'}),
                                                       HEATER_TOP_COLOURS), wrap=False)

# The window (columns and rows 4 to 11, its corners open onto the frame behind): the glass (H at its rim, h inside),
# the capsule behind it (C round its edge, c its middle). Cold, a dark glass and a grey capsule; as it heats, the blue
# polonium's rays light the air with fills the glass, and the capsule glows dull red, then red, then orange
WINDOW = rows_of('''
    ................
    ................
    ................
    ................
    ......HHHH......
    .....HhhhhH.....
    ....HhhCChhH....
    ....HhCccChH....
    ....HhCccChH....
    ....HhhCChhH....
    .....HhhhhH.....
    ......HHHH......
    ................
    ................
    ................
    ................
''')
WINDOWS = {
    'cold': {'H': '#5A626E', 'h': '#4E5662', 'C': '#767A80', 'c': '#686C72'},
    'warm': {'H': '#5C78A6', 'h': '#6C8AB8', 'C': '#7E5E56', 'c': '#8E6A5A'},
    'hot': {'H': '#6A88C0', 'h': '#7E9ED2', 'C': '#A44C3C', 'c': '#C2603E'},
    'searing': {'H': '#7E9CD6', 'h': '#98B6EA', 'C': '#E2803E', 'c': '#FFC266'},
}
for _heat, _colours in WINDOWS.items():
    texture(f'block/polonium_heater_window_{_heat}', lambda c=_colours: H.draw(WINDOW, c), wrap=False)
