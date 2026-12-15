"""
Resources for the gasoline engine (0.55.0, Taran: "Can you add gasoline engines and have one visible on the hood of the
off-roader?"; registry/ModOil.java): gasoline itself, naphtha reformed over alumina in a Steel Furnace at Hot with
hydrogen given off (Taran's card: "Naphtha reformed in a Steel Furnace"), the engine's models and textures, its recipe,
the fuels' tags, its Ponder structure and its text. The off-roader's V6 is gen_car_model.py's. gen_assets.py calls run()
after gen_blast_furnace, passing itself; gasoline's fluid is in gen_assets' CHEMICALS, and this file adds to the lang
and tag files written before it rather than owning any shared file.

The engine is a V6 as Create would build one (0.61.0, Taran: "Can you make the gasoline engine a v6 in Create style"),
facing north with its crank across it: an andesite crankcase on the diesel engine's steel base, two banks of three
cylinders leaning out to its front and back in a 90 degree V, the back bank a pixel along as a real V6's is, the intake
between them with its brass filler on top, copper headers down each side into a muffler under its left end, a belt
round the crank's pulley and the two cams' at its left end, and a brass flywheel at its right. What moves is drawn as
parts (FuelEngineRenderer, FuelEngineVisual, EngineParts): the shaft with its pulley and flywheel, a brass piston
pumping in and out of each cylinder's sleeve, and the cam pulleys turning at half the crank's speed. The off-roader's
V6 is this one, smaller (gen_car_model.py).
"""
import math

import gen_decor as D
import hand_drawn as H
from hand_drawn import rows_of

G = None  # gen_assets, set by run()

# Create's andesite alloy, copper and brass, and the belt's rubber, each darkest first
ANDESITE = [(80, 83, 81), (90, 94, 91), (101, 105, 102), (113, 118, 113), (125, 130, 126), (138, 143, 138),
            (152, 158, 152), (168, 173, 165)]
COPPER = [(144, 73, 49), (156, 82, 57), (170, 92, 65), (184, 102, 73), (198, 112, 81), (212, 123, 91),
          (226, 138, 106)]
BRASS = [(140, 92, 56), (172, 124, 70), (196, 150, 84), (212, 168, 94), (226, 186, 104), (240, 204, 120),
         (250, 222, 142)]
RUBBER = [(60, 58, 55), (67, 65, 62), (75, 73, 69), (84, 82, 77), (95, 92, 86)]
STEEL = D.STEEL

# The V6's shape, in pixels, facing north with the crank along x at y 8, z 8 (as EngineParts.java has it). A bank's
# parts are drawn upright, out along y from the crank, and leaned to its side; along a bank, "out" is how far up from
# the crank and "across" how far toward the bank's outside.
BANKS = {'front': -45, 'back': 45}  # each bank's lean about x: the front one to the north, the back one to the south
CYLINDERS = {'front': (3.25, 7.0, 10.75), 'back': (4.25, 8.0, 11.75)}  # each cylinder's middle along the crank
DECK = 6.0  # how far out a bank's deck is, where the sleeves stand
SLEEVE = 1.5  # how tall a sleeve stands on it
BORE = 1.25  # half a bore, and a piston's half width
WALL = 0.5  # a sleeve's wall
CAM = 6.55  # how far out each cam pulley is: far enough that no two octagonal pulleys ever reach each other
PULLEY = 3.0  # each pulley's apothem, to its rim's flats
BELT = 0.5  # the belt's thickness
BELT_X = (0.25, 1.25)  # the belt's plane, at the engine's left end, where the pulleys turn
WIDEN = 0.1  # the belt a tenth of a pixel wider than the pulleys each side
LIFT = round(PULLEY / math.cos(math.pi / 8) - PULLEY + 0.1, 2)  # and proud of their octagons' corners
FLYWHEEL_X = (13.75, 15.75)  # the flywheel's, at its right


def run(gen):
    global G
    G = gen
    textures()
    engine()
    recipes()
    tags()
    ponder_schematics()
    lang()


# ------------------------------------------------------------------------------------------------ textures

def hexes(pal, **picks):
    """A palette for hand_drawn.draw: each letter the colour at its index in pal (a list darkest first)."""
    return {k: '#%02X%02X%02X' % pal[i] for k, i in picks.items()}


# A cast surface, calm as Create's: a few low ripples from the casting, each lit along its top (b) with its shadow
# under its far end (d), on a plain body (c). It wraps, as the model maps every face onto it where it lies. The block,
# the sleeves, the copper and the brass are this one drawing in their own metals (hand_drawn's rule 8)
CAST = rows_of('''
    cccccccccccccccc
    ccbbbbcccccccccc
    cccccdddcccccccc
    cccccccccccccccc
    cccccccccccbbbbc
    ccccccccccccccdd
    dccccccccccccccc
    cccccccccccccccc
    cccccbbbbccccccc
    ccccccccdddccccc
    cccccccccccccccc
    cccccccccccccccc
    cbbbcccccccbbbcc
    ccccdddccccccddd
    cccccccccccccccc
    cccccccccccccccc
''')


def block():
    """The crankcase, banks and intake: cast andesite alloy as Create's casing, framed (lit along its top and left,
    shaded along its right and foot) round the cast drawing, so each box that reaches the block's edge shows its rim."""
    rows = ['L' + 'l' * 14 + 'b'] + ['l' + r[1:15] + 'd' for r in CAST[1:15]] + ['b' + 'd' * 14 + 'k']
    return H.draw(rows, hexes(ANDESITE, L=6, l=5, b=4, c=3, d=2, k=1))


def sleeve():
    """A cylinder's sleeve: andesite a shade lighter than the block, its rim machined bright along the top two rows,
    where its walls take it (small() maps each face from the texture's top left)."""
    rows = ['W' * 16, 'l' * 16] + [r.replace('l', 'b') for r in CAST[2:]]
    return H.draw(rows, dict(hexes(ANDESITE, l=7, b=6, c=4, d=2), W='#BCC0B8'))


def piston():
    """A piston: polished brass, a bright crown edge over a dark ring groove and a lit land (its sides take the top
    three rows), its crown seen from above (columns and rows 6 to 9) lit to its upper left with a glint."""
    rows = [list('L' * 16), list('d' * 16), list('l' * 16)] + [list('b' * 16) for _ in range(13)]
    for y, row in enumerate(('WLLl', 'Lllb', 'Llbm', 'lbmm')):
        for x, ch in enumerate(row):
            rows[6 + y][6 + x] = ch
    return H.draw([''.join(r) for r in rows], hexes(BRASS, W=6, L=5, l=4, b=3, m=2, d=1))


def copper():
    """Copper pipe, as Create's: the cast drawing in copper, lit along its top row and shaded along its last."""
    rows = ['l' * 16] + CAST[1:15] + ['k' * 16]
    return H.draw(rows, hexes(COPPER, l=6, b=5, c=3, d=1, k=0))


def belt():
    """The belt's rubber, toothed across every fourth pixel: a tooth's face lit (l), the rubber (b), the tooth's
    shadow (d)."""
    return H.draw(['lbbd' * 4] * 16, hexes(RUBBER, l=3, b=1, d=0))


def flywheel():
    """The flywheel's brass, its rim's machined tread bright along the texture's top two rows, as the diesel's, with
    the tread's edge shading the face under it, then the face cast smooth."""
    rows = ['W' * 16, 'L' * 16, 'm' * 16] + CAST[3:]
    return H.draw(rows, hexes(BRASS, W=6, L=5, l=5, b=4, c=3, m=1, d=1))


def brass():
    """Create's brass, polished: the cast drawing lit along its top and shaded along its foot."""
    rows = ['L' * 16] + CAST[1:15] + ['m' * 16]
    return H.draw(rows, hexes(BRASS, L=6, l=6, b=5, c=3, d=1, m=1))


def filler():
    """The filler neck's brass seen from above: its collar's rim (columns and rows 6 to 9, which its top shows) lit to
    the upper left and shaded to the lower right, round the bore a pipe from above feeds."""
    rows = [list(r) for r in ['L' * 16] + CAST[1:15] + ['m' * 16]]
    for y, row in enumerate(('WLLl', 'Lxxm', 'Lxxm', 'lmmm')):
        for x, ch in enumerate(row):
            rows[6 + y][6 + x] = ch
    return H.draw([''.join(r) for r in rows], dict(hexes(BRASS, W=6, L=6, l=6, b=5, c=3, d=1, m=1), x='#6E4824'))


def muffler():
    """The muffler: dark steel, lit along its near end (column 0) and sooted toward its tailpipe's (columns 13-15),
    its two halves seamed across (row 7 the seam, row 8 its lit lip), its sides (rows 12-14) lit along their top and
    shaded under."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            row += ('d' if y == 7 else 'l' if y == 8 else 'l' if x == 0 else 'k' if x >= 14 else 'd' if x == 13
                    else 'm' if y == 12 else 'd' if y == 14 else 'b')
        rows.append(row)
    return H.draw(rows, hexes(STEEL, l=6, m=5, b=4, d=3, k=2))


TEXTURES = {'block': block, 'sleeve': sleeve, 'piston': piston, 'copper': copper, 'belt': belt,
            'flywheel': flywheel, 'brass': brass, 'filler': filler, 'muffler': muffler}


def textures():
    for name in TEXTURES:
        D.png(texture(name), f'gasoline_engine_{name}')


def texture(name):
    """One of the engine's textures as it is drawn, here and for the off-roader's V6 (gen_car_model.py)."""
    return H.check(f'block/gasoline_engine_{name}', TEXTURES[name]())


# ------------------------------------------------------------------------------------------------ the engine

def r3(e):
    e['from'] = [round(v, 3) for v in e['from']]
    e['to'] = [round(v, 3) for v in e['to']]
    if 'rotation' in e:
        e['rotation']['origin'] = [round(v, 3) for v in e['rotation']['origin']]
    return e


def box(tex, frm, to, skip=()):
    return D.el(frm, to, D.box_faces(tex, frm, to, skip=skip))


def small(tex, frm, to, skip=()):
    """A small part's box, each face taking the texture from its top left corner, so a sleeve's rim and a piston's
    groove fall along its top whatever it stands on."""
    x0, y0, z0 = frm
    x1, y1, z1 = to
    w, h, d = x1 - x0, y1 - y0, z1 - z0
    size = {'north': (w, h), 'south': (w, h), 'east': (d, h), 'west': (d, h), 'up': (w, d), 'down': (w, d)}
    return D.el(frm, to, {f: D.face(tex, [0, 0, size[f][0], size[f][1]])
                          for f in ('north', 'south', 'east', 'west', 'up', 'down') if f not in skip})


def leaned(e, side):
    """A part drawn upright, out along y from the crank, leaned to its bank."""
    e['rotation'] = {'origin': [8, 8, 8], 'axis': 'x', 'angle': BANKS[side]}
    return e


def bank_point(side, out, across=0.0):
    """Where a point `out` along a bank and `across` toward its outside lies, as y and z."""
    a = math.radians(BANKS[side])
    across = -across if side == 'front' else across
    return 8 + out * math.cos(a) - across * math.sin(a), 8 + out * math.sin(a) + across * math.cos(a)


def piston_base(phase):
    """How far out a piston's foot is, as EngineParts.pistonOut has it, its crankpin `phase` radians past its bank."""
    r, rod = 1.1, 3.5
    return 2.35 + r * math.cos(phase) + math.sqrt(rod * rod - (r * math.sin(phase)) ** 2)


def engine_elements(car=False):
    """The V6 facing north (see the module's doc), but for what moves; in the off-roader (`car`), without the base it is
    bolted down on or the muffler, as the car has its own exhaust."""
    els = []
    # the diesel engine's steel base, bolted down, its ring under the block's middle where a pipe below meets it
    if not car:
        plate = box('#plate', (1, 0, 1.5), (15, 1.5, 14.5))
        plate['faces']['down'] = D.face('#base', [1, 1.5, 15, 14.5])
        els.append(plate)
        els += [box('#fitting', (x, 1.5, z), (x + 1, 2.25, z + 1), skip=('down',)) for x in (5, 11) for z in (2, 13)]
    # the sump and the crankcase over it
    els += [box('#block', (3, 1.5, 4.5), (13.5, 4, 11.5)),
            box('#block', (1.275, 4, 3.5), (13.725, 9.5, 12.5))]
    for side, cylinders in CYLINDERS.items():
        x0, x1 = cylinders[0] - 1.875, cylinders[-1] + 1.875
        sign = -1 if side == 'front' else 1
        # the bank, out to its deck
        els.append(leaned(box('#block', (x0, 10, 5), (x1, 8 + DECK, 11)), side))
        for cx in cylinders:
            # the sleeve, four walls round the bore its piston pumps in
            y0, y1 = 8 + DECK, 8 + DECK + SLEEVE
            o, i = BORE + WALL, BORE
            for frm, to in (((cx - o, y0, 8 - o), (cx + o, y1, 8 - i)), ((cx - o, y0, 8 + i), (cx + o, y1, 8 + o)),
                            ((cx - o, y0, 8 - i), (cx - i, y1, 8 + i)), ((cx + i, y0, 8 - i), (cx + o, y1, 8 + i))):
                els.append(leaned(small('#sleeve', frm, to, skip=('down',)), side))
            # its header out of the bank's outside
            z0, z1 = (8 + 3, 8 + 4.25) if sign > 0 else (8 - 4.25, 8 - 3)
            els.append(leaned(box('#copper', (cx - 0.5, 11.5, z0), (cx + 0.5, 12.5, z1)), side))
        # the headers' collector along the bank's outside, to the engine's left end
        z0, z1 = (8 + 4.25, 8 + 5.75) if sign > 0 else (8 - 5.75, 8 - 4.25)
        els.append(leaned(box('#copper', (1.75, 11.25, z0), (x1 - 0.75, 12.75, z1)), side))
        # and down from its left end, and in under the crank's pulley to the muffler: the down pipe a tenth of a pixel
        # wider all round than the collector and the run, and standing on the run, so no two of their faces share a
        # plane where they meet
        y, z = bank_point(side, 4, 5)
        els.append(box('#copper', (1.65, 2 if car else 3, z - 0.6), (2.85, y, z + 0.6)))
        if not car:
            z0, z1 = (z + 0.6, 10) if sign > 0 else (6, z - 0.6)
            els.append(box('#copper', (1.75, 2, min(z0, z1)), (2.75, 3, max(z0, z1))))
    # the muffler under the left end, its tailpipe out of it to the left
    if not car:
        els.append(box('#muffler', (0.5, 1.5, 5.75), (3, 3.75, 10.25)))
        els.append(box('#muffler', (0, 2.25, 7.5), (0.5, 3.25, 8.5), skip=('east',)))
    # the intake between the banks, brass along its top, its filler flush with the block's top where a pipe from above
    # meets it
    els += [box('#block', (3, 10.5, 6.25), (12, 14, 9.75)),
            box('#brass', (2.75, 14, 6), (12.25, 14.5, 10)),
            D.el((6.5, 14.5, 6.5), (9.5, 16, 9.5), {
                'up': D.face('#filler', [6.5, 6.5, 9.5, 9.5], cull='up'),
                **{d: D.face('#brass', [6.5, 0, 9.5, 1.5]) for d in ('north', 'south', 'east', 'west')}})]
    # the belt round the crank's pulley and the cams': up each bank's outside from the crank to its cam, and across
    # over the top from cam to cam
    # (no face of the belt in one plane with a pulley's, nor a pulley's corner through it: see WIDEN and LIFT)
    bx0, bx1 = BELT_X[0] - WIDEN, BELT_X[1] + WIDEN
    for side in BANKS:
        a0, a1 = (PULLEY - BELT + LIFT, PULLEY + LIFT) if side == 'back' else (-PULLEY - LIFT, -PULLEY + BELT - LIFT)
        els.append(leaned(small('#belt', (bx0, 8, 8 + a0), (bx1, 8 + CAM, 8 + a1)), side))
    top, _ = bank_point('front', CAM)
    _, front = bank_point('front', CAM)
    _, back = bank_point('back', CAM)
    els.append(small('#belt', (bx0, top + PULLEY - BELT + LIFT, front), (bx1, top + PULLEY + LIFT, back)))
    return [r3(e) for e in els]


def wheel_faces(tex, frm, to, axis, centre=(8, 8)):
    """
    A wheel part's faces, as the diesel's flywheel's: each part takes the texture as if it stood in the block's middle
    across its axle, its place along the axle kept, so the bright rows of its tread stay along the rim's outer edge.
    `centre` is the axle's place across it, as the two coordinates other than `axis`.
    """
    across = [i for i in range(3) if i != 'xyz'.index(axis)]
    shift = [0, 0, 0]
    for i, c in zip(across, centre):
        shift[i] = 8 - c
    mid = [(f + t) / 2 for f, t in zip(frm, to)]
    for i, c in zip(across, centre):
        shift[i] += c - mid[i]
    return D.box_faces(tex, [f + d for f, d in zip(frm, shift)], [t + d for t, d in zip(to, shift)])


def wheel(rim_tex, spoke_tex, apothem, depth, span, spokes=4, spoke_half=0.5, hub=None):
    """
    A wheel drawn upright round the block's middle, from span[0] to span[1] up its axle: an octagonal rim (Taran,
    0.66.0: "Can you make the round shapes on both engines into octogons?"), its eight bars square to the axes or
    turned 45 degrees, its flats `apothem` out, every other one a hair thinner along the axle so no two faces meet in
    one plane, on two or four spokes (the second pair a hair thinner too, where they cross) and a hub (tex, half
    width). Returns (tex, from, to, turn) parts.
    """
    a, t = apothem, depth
    length = 2 * a * math.tan(math.pi / 8) + 0.05
    reach = a - t + 0.25
    y0, y1 = span
    inset = min(0.25, (y1 - y0) / 4)
    thin = min(0.1, (y1 - y0) / 8)
    parts = [(spoke_tex, (8 - reach, y0 + inset, 8 - spoke_half), (8 + reach, y1 - inset, 8 + spoke_half), None)]
    if spokes == 4:
        parts.append((spoke_tex, (8 - spoke_half, y0 + inset + thin, 8 - reach),
                      (8 + spoke_half, y1 - inset - thin, 8 + reach), None))
    if hub:
        h_tex, h = hub
        parts.append((h_tex, (8 - h, y0, 8 - h), (8 + h, y1, 8 + h), None))
    r = a - t / 2
    for k in range(8):
        theta = k * 45
        b0, b1 = (y0, y1) if k % 2 == 0 else (y0 + thin, y1 - thin)
        cx, cz = 8 + r * math.cos(math.radians(theta)), 8 + r * math.sin(math.radians(theta))
        # a box long in x turned by phi about y lies along (cos phi, -sin phi): along the rim here when phi is
        # 90 - theta, or a box long in z turned by phi - 90
        phi = (90 - theta + 90) % 180 - 90
        if abs(phi) <= 45:
            frm, to = (cx - length / 2, b0, cz - t / 2), (cx + length / 2, b1, cz + t / 2)
        else:
            phi = (phi + 180) % 180 - 90
            frm, to = (cx - t / 2, b0, cz - length / 2), (cx + t / 2, b1, cz + length / 2)
        parts.append((rim_tex, frm, to, ((cx, (b0 + b1) / 2, cz), phi) if phi else None))
    return parts


def wheel_elements(parts, axis='y', at=(8, 8), rims=('#flywheel',)):
    """
    A wheel's parts as elements, upright round the block's middle (axis 'y'), or lying along x with its axle at `at`
    (y, z), its upright bottom to the west (axis 'x'): y and x trade places, and a turn about y becomes one about x
    the other way.
    """
    els = []
    for tex, frm, to, turn in parts:
        if axis == 'x':
            dy, dz = at[0] - 8, at[1] - 8
            frm, to = (frm[1], frm[0] + dy, frm[2] + dz), (to[1], to[0] + dy, to[2] + dz)
            turn = turn and ((turn[0][1], turn[0][0] + dy, turn[0][2] + dz), -turn[1])
        if tex in rims:
            e = D.el(frm, to, wheel_faces(tex, frm, to, axis, (8, 8) if axis == 'y' else at))
        else:
            e = box(tex, frm, to)
        if turn:
            e['rotation'] = {'origin': [round(v, 3) for v in turn[0]], 'axis': axis, 'angle': turn[1]}
        els.append(r3(e))
    return els


def pulley_parts(span, crank=False):
    """A pulley, upright round the block's middle: a brass rim the belt runs on, two andesite spokes and a brass hub;
    the crank's has the shaft through it instead (rotating_elements)."""
    return wheel('#flywheel', '#block', PULLEY, 0.75, span, spokes=4, spoke_half=0.375,
                 hub=None if crank else ('#brass', 0.75))


def rotating_elements(axis='y'):
    """
    The shaft and what turns with it, modelled upright (axis 'y', the part the engine turns), the engine's left end at
    the bottom and its right at the top, or lying along x with its right end east (axis 'x', for the item): the crank's
    pulley at the bottom, the shaft's nose through it, and the brass flywheel at the top, twelve pixels across, inside
    the block, on four andesite spokes and a hub.
    """
    parts = [('#shaft', (6, 0, 6), (10, 16, 10), None)]
    # a hair under six pixels to its flats, so its corners, as it turns, pass over the base plate
    parts += wheel('#flywheel', '#block', 5.95, 1.25, FLYWHEEL_X, hub=('#block', 2.5))
    parts += pulley_parts(BELT_X, crank=True)
    els = wheel_elements(parts, axis)
    ends = ('up', 'down') if axis == 'y' else ('east', 'west')
    for e in els:
        if e['faces'][ends[0]]['texture'] == '#shaft':
            # the shaft's ends, at the block's two sides, where shafts beside it meet it
            lo, hi = (e['from'][1], e['to'][1]) if axis == 'y' else (e['from'][0], e['to'][0])
            for f, at in zip(ends, (hi, lo)):
                if at in (0, 16):
                    e['faces'][f] = D.face('#shaft_end', [6, 6, 10, 10])
    return els


def piston_elements():
    """A piston, modelled upright with its foot at the block's middle bottom: EngineParts leans it to its bank and
    slides it out along it."""
    return [r3(piston_box((8 - BORE, 0, 8 - BORE), (8 + BORE, 2.5, 8 + BORE)))]


def piston_box(frm, to):
    """A piston's box: its sides take the texture's top rows, its bright groove and band; its crown the middle."""
    e = small('#piston', frm, to)
    for f in ('up', 'down'):
        e['faces'][f] = D.face('#piston', [8 - BORE, 8 - BORE, 8 + BORE, 8 + BORE])
    return e


def cam_pulley_elements():
    """A cam's pulley, modelled upright round the block's middle, as thick as the belt's plane."""
    half = (BELT_X[1] - BELT_X[0]) / 2
    return wheel_elements(pulley_parts((8 - half, 8 + half)))


def still_parts(phase=0.0):
    """
    What moves, standing still: each piston where it is with the crank at `phase`, and the cam pulleys, as the item
    shows them and EngineParts places them.
    """
    els = []
    for side, cylinders in CYLINDERS.items():
        for k, cx in enumerate(cylinders):
            out = piston_base(phase + math.radians(120 * k) - math.radians(BANKS[side]))
            els.append(r3(leaned(piston_box((cx - BORE, 8 + out, 8 - BORE), (cx + BORE, 8 + out + 2.5, 8 + BORE)),
                                 side)))
        els += wheel_elements(pulley_parts(BELT_X), 'x', bank_point(side, CAM))
    return els


ENGINE_TEXTURES = {name: f'esoterra_core:block/gasoline_engine_{name}' for name in TEXTURES}
ENGINE_TEXTURES.update({'plate': 'esoterra_core:block/diesel_engine_body', 'base': 'esoterra_core:block/diesel_engine_base',
                        'fitting': 'esoterra_core:block/diesel_engine_fitting',
                        'particle': 'esoterra_core:block/gasoline_engine_block'})
ROTATING_TEXTURES = {'shaft': 'esoterra_core:block/steel_axis', 'shaft_end': 'esoterra_core:block/steel_axis_top',
                     'flywheel': 'esoterra_core:block/gasoline_engine_flywheel',
                     'block': 'esoterra_core:block/gasoline_engine_block', 'brass': 'esoterra_core:block/gasoline_engine_brass',
                     'particle': 'esoterra_core:block/gasoline_engine_flywheel'}
PART_TEXTURES = {'piston': 'esoterra_core:block/gasoline_engine_piston', 'flywheel': 'esoterra_core:block/gasoline_engine_flywheel',
                 'block': 'esoterra_core:block/gasoline_engine_block', 'brass': 'esoterra_core:block/gasoline_engine_brass',
                 'particle': 'esoterra_core:block/gasoline_engine_piston'}


def engine():
    D.model('gasoline_engine', {'parent': 'minecraft:block/block', 'textures': ENGINE_TEXTURES,
                                'elements': engine_elements()})
    D.model('gasoline_engine/flywheel', {'textures': ROTATING_TEXTURES, 'elements': rotating_elements('y')})
    D.model('gasoline_engine/piston', {'textures': PART_TEXTURES, 'elements': piston_elements()})
    D.model('gasoline_engine/cam_pulley', {'textures': PART_TEXTURES, 'elements': cam_pulley_elements()})
    D.item_model('gasoline_engine', {'parent': 'minecraft:block/block',
                                     'textures': {**ENGINE_TEXTURES, **ROTATING_TEXTURES, **PART_TEXTURES,
                                                  'particle': ENGINE_TEXTURES['particle']},
                                     'elements': engine_elements() + rotating_elements('x') + still_parts(0.6)})
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    variants = {}
    for facing, y in turn.items():
        v = {'model': 'esoterra_core:block/gasoline_engine'}
        if y:
            v['y'] = y
        variants[f'facing={facing}'] = v
    D.states('gasoline_engine', {'variants': variants})
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'gasoline_engine.json'), G.loot_self('gasoline_engine'))


# ------------------------------------------------------------------------------------------------ recipes and tags

def recipes():
    item = G.item
    # naphtha reformed over alumina at Hot, as a refinery's reformer makes high-octane gasoline, giving off hydrogen;
    # with no alumina in the chamber, naphtha and steam crack instead (SteelFurnaceRecipe.pick)
    G.recipe('steel_furnace/naphtha_reforming', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 16000,
        'ingredients': [item('esoterra_core:alumina'), {'fluid': 'esoterra_core:naphtha', 'amount': 250}],
        'results': [{'fluid': 'esoterra_core:gasoline', 'amount': 225}, {'fluid': 'esoterra_core:hydrogen', 'amount': 50}]})
    # the engine (0.61.0, a V6): three pistons, a belt for its cams, a tank and a dash of redstone for its spark, on
    # aluminium
    G.recipe('gasoline_engine', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['PPP', 'BTR', 'AAA'],
        'key': {'P': item('create:mechanical_piston'), 'A': {'tag': 'forge:plates/aluminium'},
                'B': item('create:belt_connector'), 'T': item('create:fluid_tank'), 'R': item('minecraft:redstone')},
        'result': item('esoterra_core:gasoline_engine')})


def tags():
    D.add_tag('esoterra_core', 'fluids', 'gasoline', ['esoterra_core:gasoline'])
    D.add_tag('esoterra_core', 'fluids', 'naphtha', ['esoterra_core:naphtha'])
    # as other mods' engines and generators know it
    D.add_tag('forge', 'fluids', 'gasoline', ['esoterra_core:gasoline'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:gasoline_engine'])


# ------------------------------------------------------------------------------------------------ structures

def pipe(*sides):
    return ('esoterra_core:steel_fluid_pipe', dict({d: 'true' if d in sides else 'false'
                                              for d in ('north', 'south', 'east', 'west', 'up', 'down')},
                                             waterlogged='false'))


def ponder_schematics():
    """
    gasoline_engine/intro, looked at from the north: a 5x5 plate, an engine in the middle facing north with a lever on
    the floor before it, a shaft out of its right (east) side into an encased fan blowing away, and a tank behind it
    piped over and down into its top.
    """
    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:gasoline_engine', {'facing': 'north'})
    b[(2, 1, 1)] = ('minecraft:lever', {'face': 'floor', 'facing': 'north', 'powered': 'false'})
    b[(3, 1, 2)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(4, 1, 2)] = ('create:encased_fan', {'facing': 'east'})
    b[(2, 1, 4)] = G.steel_tank((2, 1, 4))
    b[(2, 2, 4)] = pipe('down', 'north')
    b[(2, 2, 3)] = pipe('north', 'south')
    b[(2, 2, 2)] = pipe('south', 'down')
    G.lamp_post(b, 0, 4)
    G.save_structure('gasoline_engine/intro', (5, 3, 5), b)


# ------------------------------------------------------------------------------------------------ lang

def lang():
    text = {
        'block.esoterra_core.gasoline_engine': 'Gasoline Engine',
        'block.esoterra_core.gasoline_engine.tooltip.summary': (
            'A _V6_, its six pistons out where you can watch them. Pipe _gasoline_ or _naphtha_ into its _top_ or '
            '_bottom_, or pour it in by bucket. It gives _64 RPM_ and _8,192 su_, twice the diesel\'s speed at half '
            'its strength, burning a bucket every _50 seconds_. Naphtha gives _three quarters_ of that.'),
        'block.esoterra_core.gasoline_engine.tooltip.condition1': 'Starting',
        'block.esoterra_core.gasoline_engine.tooltip.behaviour1': (
            'No crank: a _redstone signal_ is its key. With fuel in it, its starter turns it over and it runs while '
            'the signal stays. Cut the signal and it stops.'),
        'block.esoterra_core.gasoline_engine.tooltip.condition2': 'Stalling',
        'block.esoterra_core.gasoline_engine.tooltip.behaviour2': (
            'It _stalls_ when it runs _dry_ or what it drives is _too much_ for it, and with the signal still on '
            'tries again every _3 seconds_.'),
        'block.esoterra_core.gasoline_engine.tooltip.condition3': 'On the moon',
        'block.esoterra_core.gasoline_engine.tooltip.behaviour3': (
            'There is no _air_ to burn in: pipe _oxygen_ in with the fuel, _half_ as much as the fuel it burns.'),
        # 0.66.0: the off-roader's engine is this block itself
        'block.esoterra_core.gasoline_engine.tooltip.condition4': 'In an off-roader',
        'block.esoterra_core.gasoline_engine.tooltip.behaviour4': (
            'It\'s the car\'s engine too: click it onto an _off-roader\'s chassis_ before the body goes on.'),
        'esoterra_core.goggles.gasoline_engine.running': 'Running on %s',
        'esoterra_core.goggles.gasoline_engine.running_weaker': 'Running on %s: three quarters of its power',
        'esoterra_core.goggles.gasoline_engine.stalled_dry': 'Stalled: it ran dry',
        'esoterra_core.goggles.gasoline_engine.stalled_overloaded': 'Stalled: what it drives was too much for it',
        'esoterra_core.goggles.gasoline_engine.stalled_no_oxygen': 'Stalled: it ran out of oxygen',
        'esoterra_core.goggles.gasoline_engine.no_fuel': 'Needs gasoline or naphtha',
        'esoterra_core.goggles.gasoline_engine.no_air': 'No air to burn in: pipe in oxygen with the fuel',
        'esoterra_core.goggles.gasoline_engine.starting': 'Turning over',
        'esoterra_core.goggles.gasoline_engine.switched_off': 'Off: give it a redstone signal to start it',
        'esoterra_core.goggles.gasoline_engine.retrying': 'Trying again in %s s',
        'esoterra_core.goggles.gasoline_engine.fuel': '%s %s / %s mB, %s seconds',
        'esoterra_core.goggles.gasoline_engine.oxygen': 'Oxygen %s / %s mB, %s seconds',
        'esoterra_core.jei.gasoline_engine': 'Gasoline Engine',
        'esoterra_core.jei.gasoline_engine.piped': 'Piped into its top or bottom, or poured in',
        'esoterra_core.jei.gasoline_engine.start': 'Redstone starts it',
        # the Steel Furnace's and the hot tube's text, with reforming in it, and since 0.71.0 (gen_rubber.py) ethanol
        # over the zinc catalyst into butadiene, and the butadiene cracking gives off
        'block.esoterra_core.steel_furnace.tooltip.behaviour1': (
            'Pipe or pour a fluid it works into its _front_, _sides_ or _top_ and it waits in the _feed tank_; a '
            'second fluid a job takes waits in a tank of its own. What it gives waits there for a _pipe_ to draw it '
            'off. _Ethanol_ over _alumina_ in the chamber gives _ethylene_ at _Hot_, or over the _zinc catalyst_ '
            '_butadiene_ and _hydrogen_; _ethylene dichloride_ cracks into _vinyl chloride_ and _hydrogen chloride_ at '
            '_Searing_; _naphtha_ with _steam_ cracks into _ethylene_ and _fuel gas_ at _Searing_, giving off a little '
            '_butadiene_ into the _byproduct tank_, or over _alumina_ is reformed into _gasoline_ and _hydrogen_ at '
            '_Hot_.'),
        'block.esoterra_core.hot_tube.tooltip.summary': (
            'A glass tube over a _fire_ with a _catalyst_ inside: the _Steel Furnace\'s_ catalyst jobs that need no '
            'more than _Hot_, 250 mB at a time. _Methanol_ over _copper mesh_ gives _formaldehyde_, _ethanol_ over '
            '_alumina_ gives _ethylene_ and over the _zinc catalyst_ _butadiene_, _naphtha_ over _alumina_ gives '
            '_gasoline_. Right-click with the catalyst to put it in, with an empty hand to take it out.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
