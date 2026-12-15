"""The picture of the graphite pile's use (0.133.0, hand_drawn.py): the faces of the polonium heater.
gen_pile_uses.py writes its models, recipes and text. (The Radioisotope Generator, its plutonium-238 pellets and heat
source and its lead telluride couples were drawn here too, until they were taken out in 0.139.0.)

The polonium heater (redrawn in 0.146.0 with Create's depth) is a stainless box framed as a casing is: a lit bevel round
a dark gap and a sunken plate, a domed bolt in each corner, and a round window in each side, set in a bezel. The capsule
inside glows from dull red to orange as it heats, in the faint blue polonium's rays light the air with, and the window
goes dark once it is spent. The top carries the filler plug the beads go in by; the bottom is plain plate.
"""
import hand_drawn as H
from hand_drawn import rows_of, texture

# ================================================================================================ the polonium heater

import math

# Stainless steel, lightest first (art_accelerator.STAINLESS's range, its shadows a little bluer): a glint (G), the lit
# bevel (i), the frame (h), the plate's light band (f), the plate (e), its shaded band (d), the shaded bevel (c), the
# dark gap round the plate (b) and the deepest shadow, a socket's (a)
STAINLESS = {'G': '#E6E8EB', 'i': '#CDD1D7', 'h': '#B9BEC5', 'f': '#A8ADB5', 'e': '#999EA7', 'd': '#8A8F99',
             'c': '#7A7F8A', 'b': '#686D79', 'a': '#585D6A'}


def heater_frame():
    """The face as a casing frames it (art_metals' steel casing, line for line): the outline (c, b at the bottom and
    right), the lit bevel (i) along the top and left, the dark gap inside it (b), the frame's lower and right face (f)
    and the sunken plate, in three bands: shaded under the frame's top edge (d), the plate (e), lighter toward its foot
    (f). A domed bolt in each corner of the plate, lit on its upper left, its shadow down and to the right."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if y == 15 or x == 15:
                ch = 'b'
            elif y == 0 or x == 0:
                ch = 'c'
            elif y == 1 or x == 1:
                ch = 'i'
            elif y == 14 or x == 14:
                ch = 'f'
            elif y == 2 or x == 2 or y == 13 or x == 13:
                ch = 'b'
            elif y == 3 or x == 3:
                ch = 'd'
            elif y >= 11:
                ch = 'f'
            else:
                ch = 'e'
            row += ch
        rows.append(row)
    for bx, by in ((3, 3), (11, 3), (3, 11), (11, 11)):
        rows = H.lay(rows, ['ih', 'hc'], bx, by)
        rows = H.lay(rows, ['', '  b', ' bb'], bx, by)
    return rows


# Its side: the frame round the window, whose bezel and glass (the window's own model, columns and rows 4 to 11) cover
# the middle of the plate; the bolts show through the window's open corners. Row 3 and column 12 give the window's
# edges where it stands proud of the face.
texture('block/polonium_heater_side', lambda: H.draw(heater_frame(), STAINLESS), wrap=False)


def heater_top(plug=True):
    """Its top: the frame, and the round filler plug the beads go in by, a boss lit on its upper left and shaded on
    its lower right, a socket in its middle (a), its near wall in shadow (b) and its far wall lit (d)."""
    rows = [list(r) for r in heater_frame()]
    if plug:
        for y in range(4, 12):
            for x in range(4, 12):
                dx, dy = x + .5 - 8, y + .5 - 8
                d = math.hypot(dx, dy)
                toward = dx + dy
                if d < 1.0:
                    rows[y][x] = 'a'
                elif d < 1.6:
                    rows[y][x] = 'b' if toward < 0 else 'd'
                elif d < 2.4:
                    rows[y][x] = 'f'
                elif d < 3.3:
                    rows[y][x] = 'i' if toward < -1 else 'c' if toward > 1 else 'h'
                elif d < 4.1 and toward > 1.5:
                    rows[y][x] = 'd'
    return [''.join(r) for r in rows]


texture('block/polonium_heater_top', lambda: H.draw(heater_top(), STAINLESS), wrap=False)
texture('block/polonium_heater_bottom', lambda: H.draw(heater_top(False), STAINLESS), wrap=False)


# The window (columns and rows 4 to 11, its corners open onto the plate behind): a stainless bezel (R lit on its upper
# left, M, r shaded on its lower right), the glass inside it (h), in the bezel's shadow along its upper left (H) and
# catching a glint there (W), and the capsule behind it (C round its edge, c its middle). Cold, a dark glass and a grey
# capsule; as it heats, the blue polonium's rays light the air with fills the glass, and the capsule glows dull red,
# then red, then orange.
def window_rows():
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            dx, dy = x + .5 - 8, y + .5 - 8
            d = math.hypot(dx, dy)
            toward = dx + dy
            if not (4 <= x <= 11 and 4 <= y <= 11) or d >= 4.1:
                row += '.'
            elif d >= 3.0:
                row += 'R' if toward < -1 else 'r' if toward > 1 else 'M'
            elif (x, y) == (6, 6):
                row += 'W'
            elif d < 1.0:
                row += 'c'
            elif d < 1.6:
                row += 'C'
            elif toward < -2.4:
                row += 'H'
            else:
                row += 'h'
        rows.append(row)
    return rows


BEZEL = {'R': STAINLESS['i'], 'M': STAINLESS['f'], 'r': STAINLESS['c']}
WINDOWS = {
    'cold': {'H': '#434A57', 'h': '#4E5664', 'W': '#8E98A6', 'C': '#7C8086', 'c': '#6C7076'},
    'warm': {'H': '#5C78A6', 'h': '#6C8AB8', 'W': '#B6CAE8', 'C': '#7E5E56', 'c': '#8E6A5A'},
    'hot': {'H': '#6A88C0', 'h': '#7E9ED2', 'W': '#C6D8F2', 'C': '#A44C3C', 'c': '#C2603E'},
    'searing': {'H': '#7E9CD6', 'h': '#98B6EA', 'W': '#DAE6F8', 'C': '#E2803E', 'c': '#FFC266'},
}
for _heat, _colours in WINDOWS.items():
    texture(f'block/polonium_heater_window_{_heat}', lambda c=_colours: H.draw(window_rows(), dict(BEZEL, **c)),
            wrap=False)
