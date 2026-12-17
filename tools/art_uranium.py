"""The pictures of uranium ore and what decays out of it (0.131.0, hand_drawn.py), the ninth stage of the goal of
collecting every element: uranium's block, its derby and the reduction can it comes out of, radium's bead, the buttons
of actinium and protactinium, the counter's crystal and photomultiplier tube, the Radiation Counter, and the Lead Pig.
gen_uranium.py writes their models, recipes and text; the ores are gen_ores.py's, the minerals and salts
gen_chem_items.py's, the ingots and nuggets Create's own drawing (gen_uranium), the liquors gen_fluids', the molten
metal gen_molten's, and the haze radiation leaves over the screen gen_uranium's.

Uranium is a darker grey than iron, with the faint olive of the oxide it tarnishes with: its block is the refinery
metals' grained block (art_refinery's GRAIN_BLOCK) in that grey. The derby is the biscuit of metal a reduction can
leaves, thick and round, its top crusted where the slag lay on it. The can is a steel tin, its lid welded on round a
seam gone faintly blue with the heat.

Radium's bead is the bright white the metal is, blackening already where the air reaches it. Actinium's and
protactinium's buttons are vanadium's (art_refinery's BUTTON): protactinium a bright silver, actinium a whiter one with
the pale blue glow of the air its radiation lights round it.

The scintillation crystal is a clear, colourless cylinder of sodium iodide, a little blue in its shade. The
photomultiplier tube is a glass tube whose rounded end is mirrored inside with its photocathode's bronze, its dynodes a
ladder of nickel plates down the middle, its pins in the base.

The Radiation Counter is a brass case with a carrying handle on top, a dial in its face over a speaker's slots. The
dial is cream, its scale along the top and its last stretch red; the needle swings from the left stop to the right over
sixteen readings, drawn where it falls between pixels in a lighter shade of itself. The Lead Pig is a squat pot of
lead under a heavy lid, cast with a raised band round it.
"""
import math

import hand_drawn as H
from hand_drawn import rows_of, texture
from art_refinery import BUTTON, GRAIN_BLOCK

# ================================================================================================ uranium

texture('block/uranium_block', lambda: H.draw(GRAIN_BLOCK, {
    'h': '#B6B8B0', 'a': '#A4A69E', 'b': '#979991', 'c': '#8B8D85', 'g': '#8B8D85', 'd': '#72746C'}))

# The derby: a thick disc of metal, its top (h l) crusted where the slag lay (q, the pits' lit lips p), its rim (m d)
# a band below, outlined (o)
DERBY = rows_of('''
    ................
    ................
    ................
    ................
    .....oooooo.....
    ...oohhhhhhoo...
    ..ohhqphhhllloo.
    .ohhqhhhhpqlllmo
    .ohhhhllqllllqmo
    .ohhlllllllllmmo
    .omllllllllmmmdo
    .ommmmllmmmmmddo
    ..ommmmmmmmmddo.
    ...oodddddddoo..
    .....oooooo.....
    ................
''')
texture('item/uranium_derby', lambda: H.draw(DERBY, {
    'h': '#A6A8A0', 'p': '#B4B6AE', 'q': '#7C7E76', 'l': '#94968E', 'm': '#7E8078', 'd': '#686A64',
    'o': '#4E504C'}), wrap=False)

# The reduction can: a steel tin seen a little from above, its lid (H h l m) welded on round a seam (w) the heat has
# turned faintly blue, its side lit on the left (h l) and shaded on the right (m d)
CAN = rows_of('''
    ................
    ................
    ....oooooooo....
    ...oHhhhhllmo...
    ...owwwwwwwwo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...ohllllmmdo...
    ...oohlllmmoo...
    .....oooooo.....
    ................
''')
texture('item/reduction_can', lambda: H.draw(CAN, {
    'H': '#C2C3C7', 'h': '#A4A5AA', 'l': '#8E8F94', 'm': '#77787D', 'd': '#646569', 'w': '#8A86A0',
    'o': '#4E4F54'}), wrap=False)

# ================================================================================================ radium

# A small bead of the metal, bright white (H h l) but going dark (m d) along its lower right, where the air has had
# longest at it
BEAD = rows_of('''
    ................
    ................
    ................
    ................
    ................
    ......oooo......
    .....oHhhlo.....
    ....ohHhhllo....
    ....ohhhllmo....
    ....ohhllmdo....
    ....olllmddo....
    .....olmddo.....
    ......oooo......
    ................
    ................
    ................
''')
texture('item/radium_bead', lambda: H.draw(BEAD, {
    'H': '#FAFAF6', 'h': '#E4E4DE', 'l': '#CACAC4', 'm': '#9A9A96', 'd': '#7A7A78', 'o': '#646462'}), wrap=False)

# ================================================================================================ the buttons

# vanadium's (art_refinery's BUTTON_COLOURS): protactinium a bright, faintly cool silver; actinium whiter still, in a
# halo (g) of the pale blue its radiation lights the air round it with
_VANADIUM = {'H': (0xE4, 0xE8, 0xEE), 'h': (0xCF, 0xD5, 0xDD), 'l': (0xBC, 0xC3, 0xCC), 's': (0xA8, 0xAF, 0xB9),
             'm': (0x9D, 0xA4, 0xAE), 'd': (0x87, 0x8E, 0x98), 'p': (0x61, 0x66, 0x6E), 'o': (0x4F, 0x53, 0x5A)}


def _cast(rgb, shift, lighter):
    return '#%02X%02X%02X' % tuple(max(0, min(255, c + d + lighter)) for c, d in zip(rgb, shift))


texture('item/protactinium_button', lambda: H.draw(BUTTON, {
    k: _cast(v, (0, 2, 4), 6) for k, v in _VANADIUM.items()}), wrap=False)
# the halo: a ring of the glow round the button's outline, the button itself a little blue in its shade
_HALO = rows_of('''
    ................
    ................
    ................
    .....gggggg.....
    ...gg......gg...
    ..g..........g..
    .g............g.
    .g.............g
    g..............g
    g...............
    g...............
    g...............
    .g.............g
    ..g...........g.
    ...gg......gg...
    .....gggggg.....
''')
texture('item/actinium_button', lambda: H.draw(H.lay(_HALO, BUTTON), dict(
    {k: _cast(v, (-2, 4, 10), 10) for k, v in _VANADIUM.items()}, g='#B4CCF0')), wrap=False)

# ================================================================================================ the counter's parts

# The scintillation crystal: a short clear cylinder of sodium iodide stood on end, seen a little from above: its top
# face (t, its glints T) rimmed in light (w) along its front edge, its side clear (c) with a streak of light down it (w),
# shading blue toward its right (b), outlined in the slate of the mod's glassware (o)
CRYSTAL = rows_of('''
    ................
    ................
    ................
    ....oooooooo....
    ..oottTTttttoo..
    ..otTTttttttto..
    ..oowwwwwwwwoo..
    ..owcwcccccbbo..
    ..owcwcccccbbo..
    ..owcwcccccbbo..
    ..owcwcccccbbo..
    ..owcwcccccbbo..
    ..owcwcccccbbo..
    ...oowccccboo...
    .....oooooo.....
    ................
''')
texture('item/scintillation_crystal', lambda: H.draw(CRYSTAL, {
    'T': '#FFFFFF', 't': '#E6EEF6', 'w': '#F8FCFE', 'c': '#D4DEEA', 'b': '#BCC8D8', 'o': '#57656A'}), wrap=False)

# The photomultiplier tube, lying from lower left to upper right as vanilla's tools do: its glass (g, lit w) round a
# ladder of dynodes (n lit, N shaded), its rounded end mirrored inside with the photocathode's bronze (c, C its shade),
# and at the lower left its base (b, B) with two pins (p)
PMT = rows_of('''
    ................
    ..........oooo..
    .........occCCo.
    ........occccCCo
    .......owgcccCCo
    ......owggnNgcCo
    .....owggnNggoo.
    ....owgnNgggo...
    ...owggnNggo....
    ..obbggggwo.....
    .obbbbggwo......
    obBbbbbwo.......
    pobBbbbo........
    .ppoBBo.........
    ..p.oo..........
    ................
''')
texture('item/photomultiplier_tube', lambda: H.draw(PMT, {
    'w': '#F4F8F8', 'g': '#D6E2E4', 'n': '#B6B8BA', 'N': '#8E9094', 'c': '#C49A5C', 'C': '#9C7442',
    'b': '#8A8C90', 'B': '#6C6E72', 'p': '#C8A050', 'o': '#57656A'}), wrap=False)

# ================================================================================================ the Radiation Counter

# brass, as Create's brass parts are coloured: lit (h), its body (b), shaded (s), screws (v their lit side, w the shade)
BRASS = {'H': '#F6DC98', 'h': '#EAC676', 'b': '#D6AA58', 's': '#B88A40', 'd': '#9C7034', 'v': '#F2D488', 'w': '#8E6630'}

# Deeper shades for the case's faces (the counter in hand keeps BRASS alone): the gap under the rolled edge (D), the
# black Bakelite of the range knob (k lit, K) and the rubber feet underneath (g)
CASE = dict(BRASS, D='#7A5626', G='#FCEFC4', k='#6A625C', K='#4C4642', g='#5C5E64')

# The case's sides: brass sheet. The model takes the back from columns 2 to 13 and the ends from 5 to 10, rows 8 to
# 15, and the bottom from columns 2 to 13, rows 0 to 5. Along the top the case's rolled edge (H lit, h its face) over
# the dark gap under it (D); the back's corners turned, lit on the left (h) and shaded on the right (s); in the middle a
# riveted nameplate (columns 5 to 10, so on the ends it spans the face, a rivet in each corner) with an engraved mark,
# its shadow cast down and to the right; and the foot (d) where it stands. Underneath, rubber feet at the corners.
COUNTER_SIDE = rows_of('''
    ggggssssssssgggg
    ggggssssssssgggg
    ssssssssssssssss
    ssssssssssssssss
    ggggssssssssgggg
    ggggssssssssgggg
    dddddddddddddddd
    dddddddddddddddd
    HHHHHHHHHHHHHHHH
    hhhhhhhhhhhhhhhh
    DDhDDDDDDDDDDsDD
    bbhbbvHHHHvbbsbb
    bbhbbhbddbssbsbb
    bbhbbvssssvsbsbb
    bbhbbbssssssbsbb
    dddddddddddddddd
''')
texture('block/radiation_counter_side', lambda: H.draw(COUNTER_SIDE, CASE))
# Its top (columns 2 to 13, rows 5 to 10; row 5 its front edge, over the dial): the rolled edge all round, lit along
# the front and left (H, h) and shaded along the back and right (s, d); the speaker's slots front left (D), where the
# clicks come out; the black range knob in front of the handle's right post, a domed cap lit on its upper left; and
# the handle's shadow cast across the plate behind its bar (s).
COUNTER_TOP = rows_of('''
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbHHHHHHHHHHHHbb
    bbhDbDbDbkKbbsbb
    bbhDbDbDbKKdbsbb
    bbhbbbbbbbsdbsbb
    bbhbbsssssssssbb
    bbdddddddddddddb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
    bbbbbbbbbbbbbbbb
''')
texture('block/radiation_counter_top', lambda: H.draw(COUNTER_TOP, CASE))
# The handle: dark grey rubber. The bar's sides take rows 5.5 to 6.5 (lit along their top), the posts' sides rows 6.5
# to 8, the tops rows 7.5 to 8.5 (lit, as they face up)
texture('block/radiation_counter_handle', lambda: H.draw(['h' * 16] * 6 + ['b' * 16] + ['l' * 16] * 2 + ['b' * 16] * 6
                                                         + ['s' * 16], {
    'h': '#82848A', 'l': '#72747A', 'b': '#626469', 's': '#525459'}))

# the dial: cream (c), its scale's ticks (t) and red stretch (r), the needle (n) and where it only partly covers a pixel
# (k), its pivot (p)
DIAL = {'C': '#D6CCAE', 'c': '#ECE4CA', 't': '#A89A78', 'r': '#D06A58', 'n': '#5E4A40', 'k': '#A89282', 'p': '#7A6A5C'}
READINGS = 16
# the needle's sweep either side of upright, in degrees, its length in pixels, and the reading where the red begins:
# 12.8, where a steady dose fills whoever stays (about 770 clicks a second, Radiation's FULL against its FADE)
SWEEP, NEEDLE, RED_FROM = 52, 5.4, 12.8


def needle_angle(reading):
    """The needle's angle from upright, in radians, at a reading 0 to 15: left of upright is negative."""
    return math.radians(-SWEEP + 2 * SWEEP * reading / (READINGS - 1))


def dial_rows(reading, w=10, h=6):
    """A dial window w across and h down, as rows of letters, its needle at a reading: the needle pivots at the middle
    of its bottom edge. The scale runs along the top row, a tick at every fifth reading; from RED_FROM on it is red, two
    rows deep."""
    px, py = w / 2, h
    tip = needle_angle(reading)
    tx, ty = px + NEEDLE * math.sin(tip), py - NEEDLE * math.cos(tip)
    red = needle_angle(RED_FROM)
    rows = []
    for y in range(h):
        row = []
        for x in range(w):
            cx, cy = x + 0.5, y + 0.5
            ch = 'c'
            angle = math.atan2(cx - px, py - cy)
            if y < 2 and angle >= red:
                ch = 'r'
            elif y == 0 and any(abs(angle - needle_angle(r)) < 0.09 for r in (0, 5, 10)):
                ch = 't'
            # how near the needle's line passes the pixel's middle
            vx, vy = tx - px, ty - py
            t = max(0.0, min(1.0, ((cx - px) * vx + (cy - py) * vy) / (vx * vx + vy * vy)))
            d = math.hypot(cx - (px + t * vx), cy - (py + t * vy))
            if d < 0.5:
                ch = 'n'
            elif d < 0.78 and ch == 'c':
                ch = 'k'
            row.append(ch)
        rows.append(''.join(row))
    # the pivot, over the needle's foot
    last = list(rows[-1])
    last[w // 2 - 1] = last[w // 2] = 'p'
    rows[-1] = ''.join(last)
    return rows


# The face: the case's brass round a window (columns 3 to 12, rows 9 to 14; the model shows columns 2 to 13, rows 8 to
# 15), the rolled edge along the top (H), the turned corners lit on the left (h) and shaded on the right (s), the foot
# below (d). The dial is sunk behind the case, so its top row and left column lie in the case's shadow (C).
def counter_face(reading):
    rows = H.lay(COUNTER_SIDE, ['H' * 12] + ['h' + '.' * 10 + 's'] * 6 + ['d' * 12], 2, 8)
    dial = [list(r) for r in dial_rows(reading)]
    for y, row in enumerate(dial):
        for x, ch in enumerate(row):
            if ch == 'c' and (y == 0 or x == 0):
                row[x] = 'C'
    return H.lay(rows, [''.join(r) for r in dial], 3, 9)


for _r in range(READINGS):
    texture(f'block/radiation_counter_dial_{_r}', lambda r=_r: H.draw(counter_face(r), dict(CASE, **DIAL)))

# The counter in hand or in a slot: the case face on (b), lit along its top and left (h) and shaded on its right and
# bottom (s), its handle (g) over it, the dial in it, and under the dial the speaker's slots (d)
COUNTER_ITEM = rows_of('''
    ................
    ....gggggggg....
    ....g......g....
    .ooogoooooogooo.
    .ohhhhhhhhhhhhso
    .ohsssssssssshso
    .ohs..........so
    .ohs..........so
    .ohs..........so
    .ohs..........so
    .ohs..........so
    .ohs..........so
    .ohbhhhhhhhhhbso
    .ohbdbdbdbdbdbso
    .osssssssssssss.
    ..ooooooooooooo.
''')


def counter_item(reading):
    return H.lay(COUNTER_ITEM, dial_rows(reading), 4, 6)


for _r in range(READINGS):
    texture(f'item/radiation_counter_{_r}', lambda r=_r: H.draw(counter_item(r), dict(
        BRASS, **DIAL, g='#6A6C70', o='#7A5A2C')), wrap=False)

# ================================================================================================ the Lead Pig

# Lead's dull blue-grey (the block of lead's), lightest first: a glint (G), the lit band (h), its sides (l), the body
# (m), the shaded band (s), the dark edge (o) and the shadows under the lid and band (d). Shadows lean cooler, lights
# warmer, as the style guide has them. The trefoil on the lid is painted: yellow (Y, y in shade) with the hazard's
# black blades in a dark warm grey (K), so nothing goes near black.
LEAD = {'G': '#B2B5C0', 'h': '#989CAC', 'l': '#84899B', 'm': '#717689', 's': '#5F6377', 'o': '#4F5368', 'd': '#43465B',
        'Y': '#D8B24C', 'y': '#B48E34', 'K': '#4A4440'}
# Since 0.152.0 (Taran: "make the lead pig shaped like an actual Minecraft pig") the pot is cast as a pig, blocky as
# the game's: four legs, a body whose back is the lid, a head with a snout. gen_uranium.pig_model draws it facing north
# and lets each face take the texture's pixels where the game's own UVs would put them (a north or south face's columns
# are x, an east or west face's z, rows 16 - y), so each drawing below is laid out in the model's own coordinates.
# The surfaces are cast lead, quiet as a block face is: soft lighter patches where the mould ran, a shadow under each
# step, nothing near black.

# The body (y 3 to 8, rows 8 to 12) and the legs under it (y 0 to 3, rows 13 to 15): the lid's shadow along the top,
# two soft patches on the flank, the belly a step darker, and the legs darkening to the feet.
PIG_BODY = rows_of('''
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    ssssssssssssssss
    mmmllllmmmmmmlll
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    ssmmmmssssmmmmss
    llllllllllllllll
    mmmmmmmmmmmmmmmm
    oooooooooooooooo
''')
texture('block/lead_pig_body', lambda: H.draw(PIG_BODY, LEAD))


# The back, which is the lid: its top (columns 4 to 11, rows 6 to 14) with an edge lit on the top and left and shaded on
# the bottom and right, and the hazard trefoil painted round the knob; its sides (rows 4 and 5, lit along the top); the
# knob's top (columns 7 and 8, rows 2 and 3, lit on its upper left) and sides (rows 0 and 1).
# The trefoil (columns 5 to 10, rows 7 to 13): one blade toward the tail and two toward the head, the knob its hub.
PIG_TREFOIL = rows_of('''
    mKYYKm
    KKYYKK
    YYYYYY
    YYYYYY
    YYKKyy
    mYKKym
    mmKKmm
''')


def pig_lid():
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            if y < 6 or not 4 <= x <= 11 or y > 14:
                row += 'l'
            elif x == 4 or y == 6:
                row += 'h' if not (x == 11 or y == 14) else 'l'
            elif x == 11 or y == 14:
                row += 's'
            else:
                row += 'm'
        rows.append(row)
    rows = H.lay(rows, PIG_TREFOIL, 5, 7)
    rows[4] = 'h' * 16  # the sides' lit top row, over row 5
    rows[2] = rows[2][:7] + 'Gh' + rows[2][9:]
    rows[3] = rows[3][:7] + 'hl' + rows[3][9:]
    return rows


texture('block/lead_pig_lid', lambda: H.draw(pig_lid(), LEAD))


# The head (x 5 to 11, y 4 to 10, z 2 to 6): its face (columns 5 to 10, rows 6 to 11) with two eyes just above the
# snout at its corners, as the game's pig has them (a dark pupil outside, a glint inside, row 7), its brow lit; its
# sides (columns 0 to 3) and top (rows 2 to 5) the plain cast, a shade under the jaw.
PIG_HEAD = rows_of('''
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    llllllllllllllll
    mmmmmdGmmGdmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    ssssssssssssssss
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
    mmmmmmmmmmmmmmmm
''')
texture('block/lead_pig_head', lambda: H.draw(PIG_HEAD, LEAD))

# The snout (x 6 to 10, y 5 to 8, z 1 to 2): its end (columns 6 to 9, rows 8 to 10) lighter, standing out, with two
# nostrils; its sides and top the same light lead.
PIG_SNOUT = H.lay(['l' * 16] * 16, ['hhhh', 'slls', 'mmmm'], 6, 8)
texture('block/lead_pig_snout', lambda: H.draw(PIG_SNOUT, LEAD))

# Underneath, in shade: the belly and the soles of the feet
texture('block/lead_pig_bottom', lambda: H.draw(['s' * 16] * 16, LEAD))
