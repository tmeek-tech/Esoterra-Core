"""The picture of the graphite pile's use (0.133.0, hand_drawn.py): the faces of the polonium heater.
gen_pile_uses.py writes its models, recipes and text. (The Radioisotope Generator, its plutonium-238 pellets and heat
source and its lead telluride couples were drawn here too, until they were taken out in 0.139.0.)

The polonium heater is a steel drum, ribbed top and bottom between corner posts, with a round window in each side: the
capsule inside glows from dull red to orange as it heats, in the faint blue polonium's rays light the air with, and the
window goes dark once it is spent.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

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
