"""
Resources for the distillation build's third stage, crude oil (registry/ModOil.java, and crude oil's fluids, items and
pockets elsewhere): the diesel engine's models and textures, petroleum coke and paraffin wax, crude oil's split and
what is made from its cuts, the new tags, damage types and world generation, and their Ponder structures. gen_assets.py
calls run() after gen_column, passing itself; crude oil's fluids are in gen_assets' CHEMICALS, and this file adds to the
lang and tag files written before it rather than owning any shared file.
"""
import json
import math
import os
import random

from PIL import Image

import gen_decor as D
from gen_gasoline import r3, wheel, wheel_elements

G = None  # gen_assets, set by run()

# the engine is bare dark steel all over, as the mod's steel is (Taran, 0.36.0: no green; 0.36.1: no yellow brass), its
# moving parts polished (0.61.0)
STEEL = D.STEEL
POLISHED = [(96, 96, 100), (112, 112, 116), (128, 128, 132), (146, 146, 150), (164, 164, 168), (182, 182, 186),
            (200, 200, 204)]


def run(gen):
    global G
    G = gen
    textures()
    check_stroke()
    diesel_engine()
    steel_flywheel()
    recipes()
    tags()
    damage_types()
    worldgen()
    ponder_schematics()
    lang()


# ------------------------------------------------------------------------------------------------ textures

def mottled(seed, pal, base=3, speckle=0.25):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = D.shade(pal, base + (rng.random() < speckle) - (rng.random() < speckle * 0.8))
    return img


def body(seed):
    """Bare dark steel: a faint mottle, lit along its top and left edges, shaded along its bottom and right."""
    img = mottled(seed, STEEL, speckle=0.15)
    px = img.load()
    for x in range(16):
        px[x, 0] = D.shade(STEEL, 5)
        px[x, 15] = D.shade(STEEL, 1)
    for y in range(16):
        px[0, y] = D.shade(STEEL, 4)
        px[15, y] = D.shade(STEEL, 1)
    return img


def base(seed):
    """
    The base plate's underside: bare dark steel, and in its middle a raised steel ring round a dark bore, where a pipe
    from below feeds the engine.
    """
    img = body(seed)
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if r < 2.2:
                px[x, y] = D.shade(STEEL, 0)
            elif r < 3.6:
                px[x, y] = D.shade(STEEL, 6 if x + y < 15 else 2)
    return img


def cylinder(seed):
    """The cylinder's cooling fins: bare dark steel in horizontal ribs, each lit on top and shadowed under."""
    img = mottled(seed, STEEL, speckle=0.15)
    px = img.load()
    for y in range(16):
        rib = y % 4
        for x in range(16):
            if rib == 0:
                px[x, y] = D.shade(STEEL, 5)
            elif rib == 3:
                px[x, y] = D.shade(STEEL, 1)
    return img


def flywheel(seed):
    """The flywheel's steel: dark, the rim's machined tread bright where it turns, along the texture's top two rows."""
    img = mottled(seed, STEEL, base=2, speckle=0.15)
    px = img.load()
    for x in range(16):
        for y in (0, 1):
            px[x, y] = D.shade(STEEL, 6 - y)
    return img


def stack(seed):
    """The exhaust stack: sooty steel pipe, blacker towards its top."""
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            i = 3 - (y < 6) - (y < 3) + (rng.random() < 0.2) - (rng.random() < 0.2)
            if x in (0, 1):
                i += 1
            px[x, y] = D.shade(STEEL, i)
    return img


def tank(seed):
    """The fuel tank: dark steel, a lit seam round it where its two halves are welded."""
    img = mottled(seed, STEEL, base=4, speckle=0.15)
    px = img.load()
    for x in range(16):
        px[x, 7] = D.shade(STEEL, 1)
        px[x, 8] = D.shade(STEEL, 6)
    return img


def fitting(seed):
    """
    The fittings, the fuel inlet's neck and the line up to the tank: steel bar, lighter than the body and lit along
    its top, so the fuel's way in stands out by its shape and its light, not its colour.
    """
    img = mottled(seed, STEEL, base=5, speckle=0.1)
    px = img.load()
    for x in range(16):
        px[x, 0] = px[x, 5] = px[x, 10] = D.shade(STEEL, 6)
    return img


def inlet(seed):
    """
    The fuel inlet seen end on, in its middle six pixels: a steel flange lit along its top and left edges and shaded
    along its bottom and right, a bolt at each corner, and in its middle a dark ring round a black bore, where a pipe
    joins the engine's back.
    """
    img = mottled(seed, STEEL, base=5, speckle=0.1)
    px = img.load()
    for y in range(5, 11):
        for x in range(5, 11):
            if x == 5 or y == 5:
                px[x, y] = D.shade(STEEL, 6)
            elif x == 10 or y == 10:
                px[x, y] = D.shade(STEEL, 2)
            elif x in (7, 8) and y in (7, 8):
                px[x, y] = D.shade(STEEL, 0)
            elif x in (6, 9) and y in (6, 9):
                px[x, y] = D.shade(STEEL, 6)
            else:
                px[x, y] = D.shade(STEEL, 1)
    return img


def polished(seed):
    """Polished steel, for what moves in the open: the crank's pin, the rod, the piston and the governor's balls. A
    shade lighter than the body all over and bright along its top, so the moving parts read against the dark frame."""
    img = mottled(seed, POLISHED, 3, speckle=0.1)
    px = img.load()
    for x in range(16):
        px[x, 0] = D.shade(POLISHED, 6)
        px[x, 15] = D.shade(POLISHED, 1)
    return img


def bore(seed):
    """The cylinder's open back, end on: dark steel round the bore the piston slides out of, lit along its rim."""
    img = body(seed)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if 4 <= x <= 11 and 4 <= y <= 11:
                edge = x in (4, 11) or y in (4, 11)
                px[x, y] = D.shade(STEEL, 5 if edge and (x == 4 or y == 4) else 2 if edge else 1)
    return img


def petroleum_coke():
    """A chunk of needle coke, drawn pixel by pixel in gen_ingredient_items."""
    import gen_ingredient_items
    return gen_ingredient_items.texture('petroleum_coke')


def paraffin_wax():
    """A slab of paraffin wax: vanilla's brick in milky white, its shading softened as wax's is (0.52.2: Taran marked
    the old flat one)."""
    import gen_colours as C
    return C.restyle(C.texture('minecraft:item/brick'), (0xEE, 0xEA, 0xDA), contrast=0.7)


def textures():
    D.png(body(4601), 'diesel_engine_body')
    D.png(cylinder(4602), 'diesel_engine_cylinder')
    D.png(flywheel(4603), 'diesel_engine_flywheel')
    D.png(stack(4604), 'diesel_engine_stack')
    D.png(tank(4605), 'diesel_engine_tank')
    D.png(base(4606), 'diesel_engine_base')
    D.png(fitting(4607), 'diesel_engine_fitting')
    D.png(inlet(4608), 'diesel_engine_inlet')
    D.png(polished(4609), 'diesel_engine_polished')
    D.png(bore(4610), 'diesel_engine_bore')
    G.save_png(petroleum_coke(), G.asset('textures', 'item', 'petroleum_coke.png'))
    G.save_png(paraffin_wax(), G.asset('textures', 'item', 'paraffin_wax.png'))
    for name in ('petroleum_coke', 'paraffin_wax'):
        D.item_model(name, {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# ------------------------------------------------------------------------------------------------ the engine

def box(tex, frm, to, skip=()):
    return D.el(frm, to, D.box_faces(tex, frm, to, skip=skip))


def wheel_faces(frm, to, axis):
    """
    A flywheel part's faces. The wheel reaches past the block, where a face's place on the texture, taken from where
    it lies, would run off the texture: each part takes the texture as if it stood in the block's middle across the
    shaft, its place along the shaft kept, so the bright rows of its tread stay along the rim's outer edge.
    """
    shift = [8 - (f + t) / 2 for f, t in zip(frm, to)]
    shift['xyz'.index(axis)] = 0
    return D.box_faces('#flywheel', [f + d for f, d in zip(frm, shift)], [t + d for t, d in zip(to, shift)])


def flywheel_elements(axis='y', spokes=8):
    """
    The shaft and the one heavy flywheel on it, modelled upright with the flywheel at the top (axis 'y', the partial
    the engine turns), or lying along x with the flywheel at its east end (axis 'x', for the item). The wheel is 24
    pixels across, half again the block (Taran, 0.36.1: one flywheel bigger than the block), so it reaches a quarter
    block past the engine on every side but the shaft's; its rim is an octagon (Taran, 0.66.0: "Can you make the
    round shapes on both engines into octogons?"), eight bars square to the axes or turned 45 degrees, every other one
    a little thinner along the shaft, so where two overlap their faces never meet in one plane and flicker. Spokes, four square ones and with eight four more turned 45 degrees,
    and a hub hold it to the shaft.
    """
    a, t = 11.75, 2.25  # the rim's outer apothem and its depth
    length = 2 * a * math.tan(math.pi / 8) + 0.05  # a side of the rim's outer octagon, and a hair to close it
    reach, w = a - t + 0.25, 0.75 if spokes == 8 else 1  # how far a spoke reaches, into the rim, and its half width
    along_x = ((8 - reach, 13.5, 8 - w), (8 + reach, 15.25, 8 + w))
    along_z = ((8 - w, 13.5, 8 - reach), (8 + w, 15.25, 8 + reach))
    parts = [('#shaft', (6, 0, 6), (10, 16, 10), None),
             ('#flywheel', (5, 13, 5), (11, 15.75, 11), None),
             ('#flywheel', *along_x, None), ('#flywheel', *along_z, None)]
    if spokes == 8:
        parts += [('#flywheel', *along_x, ((8, 14.375, 8), turn)) for turn in (45, -45)]
    r = a - t / 2
    for k in range(8):
        theta = k * 45
        y0, y1 = (12.75, 15.75) if k % 2 == 0 else (12.85, 15.65)
        cx, cz = 8 + r * math.cos(math.radians(theta)), 8 + r * math.sin(math.radians(theta))
        # a box long in x turned by phi about y lies along (cos phi, -sin phi): along the rim here when phi is
        # 90 - theta, or a box long in z turned by phi - 90
        phi = (90 - theta + 90) % 180 - 90
        if abs(phi) <= 45:
            frm, to = (cx - length / 2, y0, cz - t / 2), (cx + length / 2, y1, cz + t / 2)
        else:
            phi = (phi + 180) % 180 - 90
            frm, to = (cx - t / 2, y0, cz - length / 2), (cx + t / 2, y1, cz + length / 2)
        parts.append(('#flywheel', frm, to, ((cx, (y0 + y1) / 2, cz), phi) if phi else None))
    els = []
    for tex, frm, to, turn in parts:
        if axis == 'x':
            # lying along x: y and x trade places, and a turn about y becomes one about x the other way
            frm, to = (frm[1], frm[0], frm[2]), (to[1], to[0], to[2])
            turn = turn and ((turn[0][1], turn[0][0], turn[0][2]), -turn[1])
        if tex == '#shaft':
            e = box(tex, frm, to)
            ends = ('up', 'down') if axis == 'y' else ('east', 'west')
            for f in ends:
                e['faces'][f] = D.face('#shaft_end', [6, 6, 10, 10])
        else:
            e = D.el(frm, to, wheel_faces(frm, to, axis))
        if turn:
            e['rotation'] = {'origin': [round(v, 3) for v in turn[0]], 'axis': axis, 'angle': turn[1]}
        e['from'] = [round(v, 3) for v in e['from']]
        e['to'] = [round(v, 3) for v in e['to']]
        els.append(e)
    return els


# the engine's middle line, where its piston, rod and crank run (EngineParts.DIESEL_LINE)
LINE = 7.5
# the crank's throw and the rod's length, in pixels, as EngineParts has them
THROW, ROD = 1.5, 3.0
# the governor's spindle, its foot and how far out its balls swing; the stack's top, where the rain cap hinges
GOVERNOR = (7.0, 12.25, 12.5)
STACK_TOP = 15.5


def engine_elements():
    """
    The engine's frame facing north, open so its works show (0.61.0, Taran: "Can you make the diesel engine look
    cooler?", and on the card: open it up, its parts moving): on the base plate a bed carrying the finned cylinder at
    its front, its back open where the piston slides out, and two pedestals with the main bearings either side of the
    crank, narrow so it shows round them; behind the crank the fuel tank, the governor's gearbox on it, and a fuel line
    from it over the crank to the injector on the cylinder; the exhaust stack on the head. All dark steel (Taran,
    0.36.1: no yellow). On its back, where fuel comes in, the steel inlet flange in the face's middle, flush with it;
    under it, the steel ring round the bore a pipe from below feeds. What moves is drawn as parts (EngineParts): the
    shaft and flywheel, the crank's two discs and pin, the rod, the piston, the governor and the stack's rain cap.
    """
    plate = box('#body', (1.5, 0, 1), (12.5, 2, 15))
    # the base's ring under the block's middle, where a pipe below meets it
    plate['faces']['down'] = D.face('#base', [1, 0.5, 12, 14.5])
    flange = D.el((5, 5, 15), (11, 11, 16), {
        'south': D.face('#inlet', [5, 5, 11, 11], cull='south'), 'north': D.face('#fitting', [5, 5, 11, 11]),
        **{d: D.face('#fitting', [5, 5, 11, 6]) for d in ('east', 'west', 'up', 'down')}})
    bolts = [box('#fitting', (x, 2, z), (x + 1, 2.75, z + 1), skip=('down',))
             for x in (2.25, 10.75) for z in (1.75, 13.25)]
    cylinder = box('#body', (LINE - 3.5, 4.5, 0.5), (LINE + 3.5, 11.5, 4.5))
    cylinder['faces']['south'] = D.face('#bore', [4, 4, 12, 12])
    els = [plate, *bolts,
           # the bed, the cylinder's foot on it, and the cylinder with four deep fins and its head
           box('#body', (2, 2, 0.75), (13, 4, 11.75)),
           box('#body', (LINE - 3.5, 4, 0.85), (LINE + 3.5, 4.5, 4.5), skip=('down',)),
           cylinder]
    els += [box('#cylinder', (LINE - 4.5, 4, z), (LINE + 4.5, 13, z + 0.5), skip=('down',))
            for z in (0.75, 1.75, 2.75, 3.75)]
    els += [box('#body', (LINE - 3, 5, 0), (LINE + 3, 11, 0.5)),
            # the pedestals either side of the crank, narrow so it shows round them, their bearing caps (the right
            # one stopping at the flywheel, whose top it had shared), and the bearing out of the left side
            box('#body', (2, 4, 6.5), (3.5, 10, 9.5)), box('#body', (11.5, 4, 6.5), (13, 10, 9.5)),
            box('#fitting', (1.75, 10, 6.25), (3.75, 11, 9.75)), box('#fitting', (11.25, 10, 6.25), (13, 11, 9.75)),
            box('#body', (1, 5.1, 5.1), (2, 10.9, 10.9)),
            # the tank behind the crank, the governor's gearbox on it, the inlet on its back
            box('#tank', (3.5, 2, 12), (11.5, 11, 15)),
            box('#body', (GOVERNOR[0] - 1.5, 11, GOVERNOR[2] - 1), (GOVERNOR[0] + 1.5, GOVERNOR[1], GOVERNOR[2] + 1.5)),
            box('#fitting', (6, 6, 14), (10, 10, 15), skip=('north', 'south')),
            flange,
            # the fuel line up out of the tank, forward over the crank and down into the injector on the cylinder
            box('#fitting', (9, 11, 12.5), (9.5, 13.75, 13)),
            box('#fitting', (9, 13.25, 2.25), (9.5, 13.75, 12.5), skip=('north', 'south')),
            box('#fitting', (8.75, 13, 1.75), (9.75, 14, 2.75)),
            # the exhaust stack on the head, banded, its rain cap the part on top
            box('#stack', (LINE - 1.25, 11.5, 1.15), (LINE + 0.75, STACK_TOP, 3.35), skip=('up',)),
            box('#stack', (LINE - 1.5, 13.5, 1), (LINE + 1, 14, 3.5)),
            ]
    for e in els:
        r3(e)
    return els


def check_stroke():
    """The piston's crown stays in the cylinder's bore, between its head and its open back, all the way round, the
    piston placed as EngineParts places it (0.61.0: a 2 px throw on a 4.25 px rod put the crown through the head at the
    top of the stroke)."""
    crown = min(e['from'][2] for e in piston_elements()) - 8
    for step in range(360):
        a = math.radians(step)
        pin_y, pin_z = THROW * math.sin(a), -THROW * math.cos(a)
        z = 8 + pin_z - math.sqrt(ROD * ROD - pin_y * pin_y) + crown
        assert 0.5 <= z <= 4.5, f"the diesel's piston crown is at {z:.2f} px at {step} degrees, out of its bore"


def crank_elements():
    """The crank, modelled along x round the block's middle with its pin toward the front (the piston's top dead
    centre): two spoked octagonal discs, small enough that their corners pass the cylinder's open back, a counterweight
    in each opposite the pin, and the pin between them."""
    els = []
    for x0 in (LINE - 3.5, LINE + 2.5):
        els += wheel_elements(wheel('#flywheel', '#body', 3.2, 1.0, (x0, x0 + 1), spokes=4, spoke_half=0.5), 'x')
        els.append(r3(box('#body', (x0 - 0.1, 6.5, 9.25), (x0 + 1.1, 9.5, 10.85))))
    els.append(r3(box('#polished', (LINE - 2.5, 8 - 0.75, 8 - THROW - 0.75), (LINE + 2.5, 8 + 0.75, 8 - THROW + 0.75))))
    return els


def rod_elements():
    """The connecting rod, modelled from its small end at the block's middle toward the back, its big end round the
    crank's pin a rod's length along."""
    return [r3(box('#polished', (7.5, 7.5, 8), (8.5, 8.5, 8 + ROD))),
            r3(box('#polished', (7.25, 7.25, 7.25), (8.75, 8.75, 8.75))),
            r3(box('#polished', (7, 7, 8 + ROD - 1), (9, 9, 8 + ROD + 1)))]


def piston_elements():
    """The piston, modelled with its pin at the block's middle: its crown two and a half pixels ahead, in the
    cylinder, its skirt a pixel behind, sliding out of the cylinder's open back."""
    return [r3(box('#polished', (6.5, 6.5, 5.5), (9.5, 9.5, 9)))]


def governor_elements():
    """The governor's spindle, modelled upright from the block's middle bottom, with a collar and a cap."""
    return [r3(box('#polished', (7.5, 0, 7.5), (8.5, 3.5, 8.5))),
            r3(box('#body', (7, 1, 7), (9, 1.75, 9))),
            r3(box('#polished', (7.25, 3.25, 7.25), (8.75, 4, 8.75)))]


def flyball_elements():
    """One of the governor's two balls on its arm, hanging from its pivot at the block's middle."""
    return [r3(box('#polished', (7.75, 5.5, 7.75), (8.25, 8, 8.25))),
            r3(box('#polished', (7.25, 4, 7.25), (8.75, 5.5, 8.75)))]


def rain_cap_elements():
    """The stack's rain cap, modelled closed where it sits, hinged at its back edge."""
    return [r3(box('#stack', (LINE - 1.75, STACK_TOP, 0.75), (LINE + 1.25, STACK_TOP + 0.5, 3.75)))]


def still_parts():
    """The works standing still at the piston's top dead centre, as the item shows them: the crank with its pin to
    the front, the rod straight back from the piston to it, the governor with its balls hanging out a little, and
    the rain cap closed."""
    import copy
    els = []

    def moved(elements, dx=0.0, dy=0.0, dz=0.0):
        out = []
        for e in elements:
            e = copy.deepcopy(e)
            e['from'] = [e['from'][0] + dx, e['from'][1] + dy, e['from'][2] + dz]
            e['to'] = [e['to'][0] + dx, e['to'][1] + dy, e['to'][2] + dz]
            if 'rotation' in e:
                o = e['rotation']['origin']
                e['rotation']['origin'] = [o[0] + dx, o[1] + dy, o[2] + dz]
            out.append(r3(e))
        return out
    pin = 8 - THROW - ROD
    els += crank_elements()
    els += moved(rod_elements(), LINE - 8, 0, pin - 8)
    # the piston 0.1 short of the top of its stroke, so its skirt stands just out of the cylinder's open back rather
    # than in its plane
    els += moved(piston_elements(), LINE - 8, 0, pin - 8 + 0.1)
    gx, gy, gz = GOVERNOR
    els += moved(governor_elements(), gx - 8, gy, gz - 8)
    for side in (1, -1):
        for e in moved(flyball_elements(), gx - 8, gy + 3.25 - 8, gz - 8):
            e['rotation'] = {'origin': [gx, gy + 3.25, gz], 'axis': 'z', 'angle': 22.5 * side}
            els.append(e)
    els += rain_cap_elements()
    return els


ENGINE_TEXTURES = {'body': 'esoterra_core:block/diesel_engine_body', 'cylinder': 'esoterra_core:block/diesel_engine_cylinder',
                   'stack': 'esoterra_core:block/diesel_engine_stack', 'tank': 'esoterra_core:block/diesel_engine_tank',
                   'base': 'esoterra_core:block/diesel_engine_base', 'fitting': 'esoterra_core:block/diesel_engine_fitting',
                   'inlet': 'esoterra_core:block/diesel_engine_inlet', 'bore': 'esoterra_core:block/diesel_engine_bore',
                   'particle': 'esoterra_core:block/diesel_engine_body'}
PART_TEXTURES = {'body': 'esoterra_core:block/diesel_engine_body', 'flywheel': 'esoterra_core:block/diesel_engine_flywheel',
                 'polished': 'esoterra_core:block/diesel_engine_polished', 'stack': 'esoterra_core:block/diesel_engine_stack',
                 'particle': 'esoterra_core:block/diesel_engine_polished'}
# the moving parts EngineParts places, each its own model under diesel_engine/
PARTS = {'crank': crank_elements, 'rod': rod_elements, 'piston': piston_elements, 'governor': governor_elements,
         'flyball': flyball_elements, 'rain_cap': rain_cap_elements}
# its shaft is steel, as the steel flywheel's is
FLYWHEEL_TEXTURES = {'flywheel': 'esoterra_core:block/diesel_engine_flywheel', 'shaft': 'esoterra_core:block/steel_axis',
                     'shaft_end': 'esoterra_core:block/steel_axis_top', 'particle': 'esoterra_core:block/diesel_engine_flywheel'}


def diesel_engine():
    D.model('diesel_engine', {'parent': 'minecraft:block/block', 'textures': ENGINE_TEXTURES,
                              'elements': engine_elements()})
    D.model('diesel_engine/flywheel', {'textures': FLYWHEEL_TEXTURES, 'elements': flywheel_elements('y')})
    for name, make in PARTS.items():
        D.model(f'diesel_engine/{name}', {'textures': PART_TEXTURES, 'elements': make()})
    # the item shows the flywheel on its shaft, lying across the engine, and its works standing still; smaller than a
    # block's, as the wheel is bigger
    textures = {**ENGINE_TEXTURES, **FLYWHEEL_TEXTURES, **PART_TEXTURES, 'particle': ENGINE_TEXTURES['particle']}
    D.item_model('diesel_engine', {'parent': 'minecraft:block/block', 'textures': textures,
                                   'elements': engine_elements() + flywheel_elements('x') + still_parts(),
                                   'display': {'gui': {'rotation': [30, 225, 0], 'scale': [0.5, 0.5, 0.5]},
                                               'fixed': {'rotation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]}}})
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    variants = {}
    for facing, y in turn.items():
        v = {'model': 'esoterra_core:block/diesel_engine'}
        if y:
            v['y'] = y
        variants[f'facing={facing}'] = v
    D.states('diesel_engine', {'variants': variants})
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'diesel_engine.json'), G.loot_self('diesel_engine'))


# ------------------------------------------------------------------------------------------------ the steel flywheel

# Create's flywheel texture, which the steel one is drawn from
FLYWHEEL_TEXTURE = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'create_flywheel_texture.json')
# steel's shades for it, darkest first, and a brighter one for the rim's machined face
FLYWHEEL_LOOKS = (('', D.STEEL + [(0x92, 0x90, 0x94)], 0.0), ('exposed_', D.EXPOSED + [(0x96, 0x8A, 0x84)], 0.05))
# Create's flywheel blockstate turns: its model is drawn turning about y
FLYWHEEL_AXES = {'x': {'x': 90, 'y': 90}, 'y': {}, 'z': {'x': 90, 'y': 180}}


def flywheel_texture(shades, rust, seed):
    """
    Create's flywheel in steel: each pixel takes the shade at the same place along `shades` as its brightness has among
    the texture's own, brass, iron and all, so Create's drawing and its contrast stay; rust flecks the exposed look.
    """
    with open(FLYWHEEL_TEXTURE) as f:
        drawn = json.load(f)
    palette, rows = drawn['palette'], drawn['rows']
    luma = lambda c: 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]
    seen = [luma(palette[i]) for row in rows for i in row if palette[i][3]]
    lo, hi = min(seen), max(seen)
    img = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, i in enumerate(row):
            c = palette[i]
            if c[3]:
                k = round((luma(c) - lo) / (hi - lo) * (len(shades) - 1))
                img.putpixel((x, y), tuple(shades[k]) + (c[3],))
    if rust:
        D.rusty(img, random.Random(seed), rust)
    return img


def steel_flywheel():
    """
    The steel flywheel (Taran, 0.36.0): Create's flywheel, its models and how its blockstate turns them, in steel, with
    a steel shaft through it, fresh and rusted to steel's one stage. The block's model leaves the shaft out, as
    Create's does: the renderer and visual turn it (client/SteelFlywheelVisual).
    """
    for prefix, shades, rust in FLYWHEEL_LOOKS:
        D.png(flywheel_texture(shades, rust, 4609), f'{prefix}steel_flywheel')
        D.model(f'steel_flywheel/{prefix}flywheel', {
            'parent': 'minecraft:block/block', 'ambientocclusion': False,
            'textures': {'0': f'esoterra_core:block/{prefix}steel_flywheel', '1': f'esoterra_core:block/{prefix}steel_axis',
                         '2': f'esoterra_core:block/{prefix}steel_axis_top',
                         'particle': f'esoterra_core:block/{prefix}steel_flywheel'}})
        D.model(f'steel_flywheel/{prefix}block', {
            'parent': f'esoterra_core:block/steel_flywheel/{prefix}flywheel', 'loader': 'forge:obj', 'flip_v': True,
            'model': 'create:models/block/flywheel/flywheel_shaftless.obj'})
    D.model('steel_flywheel/item', {
        'parent': 'esoterra_core:block/steel_flywheel/flywheel', 'loader': 'forge:obj', 'flip_v': True,
        'model': 'create:models/block/flywheel/flywheel.obj',
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.4, 0.4, 0.4]},
                    'fixed': {'rotation': [90, 0, 0], 'translation': [0, 0, -1],
                              'scale': [0.375, 0.375, 0.375]}}})
    D.item_model('steel_flywheel', {'parent': 'esoterra_core:block/steel_flywheel/item'})
    variants = {}
    for axis, turn in FLYWHEEL_AXES.items():
        for patina in G.PATINAS:
            prefix = '' if patina in ('none', 'waxed') else 'exposed_'
            variants[f'axis={axis},patina={patina}'] = {'model': f'esoterra_core:block/steel_flywheel/{prefix}block',
                                                         **turn}
    D.states('steel_flywheel', {'variants': variants})
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'steel_flywheel.json'), G.loot_self('steel_flywheel'))


# ------------------------------------------------------------------------------------------------ recipes

VANILLA_WAXABLE = ['copper_block', 'cut_copper', 'cut_copper_stairs', 'cut_copper_slab']


def recipes():
    item = G.item
    # crude oil split, lightest first: sour gas goes off as a gas (the still's vent, the column condenser's gas
    # outlet), bitumen is what is left; Hot, as coal tar, 30 seconds a bucket in the still
    G.recipe('distilling/crude_oil', {
        'type': 'esoterra_core:distilling', 'heat': 'hot', 'processingTime': 600,
        'ingredients': [{'fluid': 'esoterra_core:crude_oil', 'amount': 1000}],
        'results': [{'fluid': f'esoterra_core:{f}', 'amount': a} for f, a in
                    (('sour_gas', 50), ('naphtha', 250), ('kerosene', 150), ('diesel', 200), ('heavy_oil', 200),
                     ('bitumen', 150))],
        'boiling_points': [20, 100, 210, 300, 375, 400], 'close': [False] * 5})
    # naphtha cracked with steam at Searing: ethylene, and fuel gas with it; and since 0.71.0 (Taran's card: butadiene
    # both from ethanol and from cracking) a little butadiene, given off into the byproduct tank as a third fluid, a
    # sixth of the ethylene as from a real cracker, burning off at the chimney if no pipe draws it
    G.recipe('steel_furnace/naphtha_cracking', {
        'type': 'esoterra_core:steel_furnace', 'heat': 'searing', 'processingTime': 100,
        'ingredients': [{'fluid': 'esoterra_core:naphtha', 'amount': 250},
                        {'fluid': 'esoterra_core:pressurized_steam', 'amount': 100}],
        'results': [{'fluid': 'esoterra_core:ethylene', 'amount': 150}, {'fluid': 'esoterra_core:fuel_gas', 'amount': 100},
                    {'fluid': 'esoterra_core:butadiene', 'amount': 25}]})
    # heavy oil left to stand cool drops its wax; what is left is fuel oil
    G.recipe('settling/paraffin_wax', {
        'type': 'esoterra_core:settling', 'processingTime': 200,
        'ingredients': [{'fluid': 'esoterra_core:heavy_oil', 'amount': 250}],
        'results': [item('esoterra_core:paraffin_wax'), {'fluid': 'esoterra_core:fuel_oil', 'amount': 225}]})
    # bitumen boiled down over Searing heat, as a coker drum does: petroleum coke, and no gas off it
    G.recipe('boiling/petroleum_coke', {
        'type': 'esoterra_core:boiling', 'heatRequirement': 'heated', 'processingTime': 200,
        'ingredients': [{'fluid': 'esoterra_core:bitumen', 'amount': 250}], 'results': [item('esoterra_core:petroleum_coke', 2)]})
    # paraffin wax does what honeycomb does: a candle on string, and vanilla's and Create's waxed copper
    G.recipe('crafting/candle_from_paraffin_wax', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['S', 'W'],
        'key': {'S': item('minecraft:string'), 'W': item('esoterra_core:paraffin_wax')}, 'result': item('minecraft:candle')})
    for stage in ('', 'exposed_', 'weathered_', 'oxidized_'):
        for block in VANILLA_WAXABLE:
            name = stage + block
            if name == 'oxidized_copper_block':
                name = 'oxidized_copper'
            elif name in ('exposed_copper_block', 'weathered_copper_block'):
                name = name.replace('_block', '')
            G.recipe(f'waxing/waxed_{name}_from_paraffin_wax', {
                'type': 'minecraft:crafting_shapeless', 'category': 'building',
                'ingredients': [item(f'minecraft:{name}'), item('esoterra_core:paraffin_wax')],
                'result': item(f'minecraft:waxed_{name}')})
        # and Create's copper shingles and tiles, as its own honeycomb recipes wax them (0.46.1)
        for shape in ('shingles', 'shingle_slab', 'shingle_stairs', 'tiles', 'tile_slab', 'tile_stairs'):
            name = f'{stage}copper_{shape}'
            G.recipe(f'waxing/waxed_{name}_from_paraffin_wax', {
                'type': 'minecraft:crafting_shapeless', 'category': 'building',
                'ingredients': [item(f'create:{name}'), item('esoterra_core:paraffin_wax')],
                'result': item(f'create:waxed_{name}')})
    # the steel flywheel, as Create's brass one is made: eight ingots round a shaft, in steel
    G.recipe('steel_flywheel', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['CCC', 'CAC', 'CCC'],
        'key': {'C': {'tag': 'forge:ingots/steel'}, 'A': item('esoterra_core:steel_shaft')},
        'result': item('esoterra_core:steel_flywheel')})
    # the engine: a steel flywheel (Taran, 0.36.0), a piston for the cylinder, a steel tank for fuel, in steel plate
    G.recipe('diesel_engine', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['SPS', 'FTS'],
        'key': {'S': {'tag': 'forge:plates/steel'}, 'P': item('create:mechanical_piston'),
                'F': item('esoterra_core:steel_flywheel'), 'T': item('esoterra_core:steel_fluid_tank')},
        'result': item('esoterra_core:diesel_engine')})


def tags():
    m = lambda names: [f'esoterra_core:{n}' for n in names]
    D.add_tag('esoterra_core', 'items', 'coke', m(['coal_coke', 'petroleum_coke']))
    D.add_tag('esoterra_core', 'items', 'waxes', ['minecraft:honeycomb', 'esoterra_core:paraffin_wax'])
    # the engine runs on a cut drawn hot as it does on the cold one
    D.add_tag('esoterra_core', 'fluids', 'diesel', m(['diesel', 'hot_diesel']))
    D.add_tag('esoterra_core', 'fluids', 'kerosene', m(['kerosene', 'hot_kerosene']))
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:diesel_engine', 'esoterra_core:steel_flywheel'])


def damage_types():
    # the hydrogen sulfide in sour gas (SourGasCloud), and the sulfur dioxide off it burnt (SulfurDioxideCloud); armour
    # does nothing for either (gen_assets puts both in bypasses_armor)
    for name in ('sour_gas', 'sulfur_dioxide'):
        G.write_json(G.data('esoterra_core', 'damage_type', name + '.json'),
                     {'message_id': f'esoterra_core.{name}', 'scaling': 'when_caused_by_living_non_player',
                      'exhaustion': 0.0})


def worldgen():
    """
    An oil pocket in about every 6 by 6 chunks (Taran's pick), between y -40 and -16, under every Overworld biome. It
    goes in with the underground decoration, after caves and ancient cities are cut, so it can seal itself off from
    them.
    """
    G.write_json(G.data('esoterra_core', 'worldgen', 'configured_feature', 'oil_pocket.json'),
                 {'type': 'esoterra_core:oil_pocket', 'config': {}})
    G.write_json(G.data('esoterra_core', 'worldgen', 'placed_feature', 'oil_pocket.json'), {
        'feature': 'esoterra_core:oil_pocket',
        'placement': [{'type': 'minecraft:rarity_filter', 'chance': 36}, {'type': 'minecraft:in_square'},
                      {'type': 'minecraft:height_range',
                       'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -40},
                                  'max_inclusive': {'absolute': -16}}},
                      {'type': 'minecraft:biome'}]})
    G.write_json(G.data('esoterra_core', 'forge', 'biome_modifier', 'oil_pocket.json'), {
        'type': 'forge:add_features', 'biomes': '#minecraft:is_overworld', 'features': 'esoterra_core:oil_pocket',
        'step': 'underground_decoration'})


# ------------------------------------------------------------------------------------------------ structures

def pipe(*sides):
    return ('esoterra_core:steel_fluid_pipe', dict({d: 'true' if d in sides else 'false'
                                       for d in ('north', 'south', 'east', 'west', 'up', 'down')}, waterlogged='false'))


def ponder_schematics():
    """
    Ponder looks from the north, so each scene's front is its north side. oil/pocket: a 7x7 plate under four layers of
    deepslate, its front two rows left out so the pocket shows: crude oil three across and two deep in the middle of
    the lower two layers, open to the front, a shaft of air from it up to a hose pulley on top facing north (its pipe
    side west, its shaft east), a creative motor east of it, and west of it a pump turned through a cogwheel by a
    second motor, into a tank. diesel_engine/intro: a 5x5 plate, an engine in the middle facing north, a hand crank on
    its west side, a shaft out of its east side into a gearbox, and a tank behind it piped into its back.
    steel_furnace/cracking: a 5x5 plate, a Steel Furnace facing north with a tank piped into each side, and a pipe up
    out of its top and away to the back.
    """
    deep = ('minecraft:deepslate', {'axis': 'y'})
    oil = ('esoterra_core:crude_oil', {'level': '0'})
    tank = lambda pos: G.steel_tank(pos)
    b = {}
    G.plate(b, 7, 'cave')
    for y in range(1, 5):
        for x in range(7):
            for z in range(2, 7):
                b[(x, y, z)] = deep
    for y in (1, 2):
        for x in (2, 3, 4):
            for z in (2, 3, 4):
                b[(x, y, z)] = oil
    for y in (3, 4):
        b[(3, y, 3)] = ('minecraft:air', {})
    b[(3, 5, 3)] = ('create:hose_pulley', {'facing': 'north'})
    b[(4, 5, 3)] = ('create:creative_motor', {'facing': 'west'})
    b[(2, 5, 3)] = pipe('west', 'east')
    b[(1, 5, 3)] = ('esoterra_core:steel_mechanical_pump', {'facing': 'west', 'waterlogged': 'false'})
    b[(1, 5, 4)] = ('create:cogwheel', {'axis': 'x', 'waterlogged': 'false'})
    b[(2, 5, 4)] = ('create:creative_motor', {'facing': 'west'})
    b[(0, 5, 3)] = tank((0, 5, 3))
    G.save_structure('oil/pocket', (7, 7, 7), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:diesel_engine', {'facing': 'north'})
    b[(1, 1, 2)] = ('create:hand_crank', {'facing': 'west', 'waterlogged': 'false'})
    b[(3, 1, 2)] = ('create:shaft', {'axis': 'x', 'waterlogged': 'false'})
    b[(4, 1, 2)] = ('create:gearbox', {'axis': 'y'})
    b[(2, 1, 3)] = pipe('north', 'south')
    b[(2, 1, 4)] = tank((2, 1, 4))
    G.lamp_post(b, 0, 4)
    G.save_structure('diesel_engine/intro', (5, 3, 5), b)

    b = {}
    G.plate(b, 5, 'plant')
    b[(2, 1, 2)] = ('esoterra_core:steel_furnace', {'chimney': 'true', 'facing': 'north', 'heat': 0, 'lit': 'true'})
    b[(1, 1, 2)] = pipe('west', 'east')
    b[(3, 1, 2)] = pipe('west', 'east')
    for x in (0, 4):
        b[(x, 1, 2)] = tank((x, 1, 2))
    b[(2, 2, 2)] = pipe('down', 'south')
    b[(2, 2, 3)] = pipe('north', 'south')
    G.lamp_post(b, 0, 4)
    G.save_structure('steel_furnace/cracking', (5, 3, 5), b)


# ------------------------------------------------------------------------------------------------ lang

def lang():
    text = {
        # items
        'item.esoterra_core.petroleum_coke': 'Petroleum Coke',
        'item.esoterra_core.petroleum_coke.tooltip.summary': (
            'Bitumen boiled down in a _basin_ over _Searing_ heat. Works wherever _Coal Coke_ does: it burns _Searing_ '
            'in a _Beehive Oven_, makes _steel_, and goes into _cementation packs_, _Carbon Electrodes_ and _Rutile '
            'Briquettes_.'),
        'item.esoterra_core.paraffin_wax': 'Paraffin Wax',
        'item.esoterra_core.paraffin_wax.tooltip.summary': (
            'Drops out of _heavy oil_ left to stand cool. Does what _honeycomb_ does: _waxes_ copper and steel, and '
            'makes a _candle_ on string.'),
        # the engine
        'block.esoterra_core.diesel_engine': 'Diesel Engine',
        'block.esoterra_core.diesel_engine.tooltip.summary': (
            'An old stationary engine, opened up: one cylinder, its crank in plain sight, a _flywheel_ and a smoke '
            'stack. Pipe _diesel_ or _kerosene_ into its _back_ or _bottom_, or pour it in by bucket. It gives '
            '_32 RPM_ and _16,384 su_, a whole steam engine\'s worth, burning a bucket of diesel every _50 seconds_. '
            'Kerosene gives _three quarters_ of that.'),
        'block.esoterra_core.diesel_engine.tooltip.condition1': 'Starting',
        'block.esoterra_core.diesel_engine.tooltip.behaviour1': (
            'It must be _cranked_: with fuel in it, turn its shaft at _8 RPM_ or more, by a _hand crank_ or any turning '
            'shaft, for _2 seconds_, and it catches, turning the way it was cranked.'),
        'block.esoterra_core.diesel_engine.tooltip.condition2': 'Stalling',
        'block.esoterra_core.diesel_engine.tooltip.behaviour2': (
            'It _stalls_ when it runs _dry_, or when what it drives is _too much_ for it, and must be cranked again.'),
        # 0.46.1, Taran's card: there is no air on the moon to burn diesel in
        'block.esoterra_core.diesel_engine.tooltip.condition3': 'On the moon',
        'block.esoterra_core.diesel_engine.tooltip.behaviour3': (
            'There is no _air_ to burn in: pipe _oxygen_ in with the fuel, _half_ as much as the fuel it burns, or it '
            'won\'t catch, and it _stalls_ when the oxygen runs out.'),
        'esoterra_core.goggles.diesel_engine.running': 'Running on %s',
        'esoterra_core.goggles.diesel_engine.running_weaker': 'Running on %s: three quarters of its power',
        'esoterra_core.goggles.diesel_engine.stalled_dry': 'Stalled: it ran dry',
        'esoterra_core.goggles.diesel_engine.stalled_overloaded': 'Stalled: what it drives was too much for it',
        'esoterra_core.goggles.diesel_engine.no_fuel': 'Needs diesel or kerosene',
        'esoterra_core.goggles.diesel_engine.catching': 'Catching: %s%%',
        'esoterra_core.goggles.diesel_engine.crank': 'Crank it to start: its shaft at %s RPM or more for %s seconds',
        'esoterra_core.goggles.diesel_engine.fuel': '%s %s / %s mB, %s seconds',
        'esoterra_core.goggles.diesel_engine.stalled_no_oxygen': 'Stalled: it ran out of oxygen',
        'esoterra_core.goggles.diesel_engine.no_air': 'No air to burn in: pipe in oxygen with the fuel',
        'esoterra_core.goggles.diesel_engine.oxygen': 'Oxygen %s / %s mB, %s seconds',
        # gases
        'entity.esoterra_core.sour_gas_cloud': 'Sour Gas',
        'entity.esoterra_core.fuel_gas_cloud': 'Fuel Gas',
        'entity.esoterra_core.sulfur_dioxide_cloud': 'Sulfur Dioxide',
        'death.attack.esoterra_core.sour_gas': '%1$s breathed in sour gas',
        'death.attack.esoterra_core.sour_gas.player': '%1$s breathed in sour gas while fighting %2$s',
        'death.attack.esoterra_core.sulfur_dioxide': '%1$s choked on sulfur dioxide',
        'death.attack.esoterra_core.sulfur_dioxide.player': '%1$s choked on sulfur dioxide while fighting %2$s',
        # the Steel Furnace's second feed and new fuels
        'esoterra_core.goggles.steel_furnace.waiting_for': 'Needs %s mB of %s with it',
        'block.esoterra_core.steel_furnace.tooltip.behaviour1': (
            'Pipe or pour a fluid it works into its _front_, _sides_ or _top_ and it waits in the _feed tank_; a '
            'second fluid a job takes waits in a tank of its own. What it gives waits there for a _pipe_ to draw it '
            'off. _Ethanol_ over _alumina_ in the chamber gives _ethylene_ at _Hot_; _ethylene dichloride_ cracks into '
            '_vinyl chloride_ and _hydrogen chloride_ at _Searing_; _naphtha_ with _steam_ cracks into _ethylene_ and '
            '_fuel gas_ at _Searing_.'),
        'block.esoterra_core.steel_furnace.tooltip.behaviour2': (
            'Pump _wood spirit_, _ethanol_, _acetone_, _light oil_, _creosote_, _coal tar_, _fuel oil_, _sour gas_, '
            '_hydrogen_, _ethylene_ or _fuel gas_ in from _underneath_ and _light_ it: the faster the pump, the '
            '_hotter_ it burns, up to what that fuel can reach, and anything faster is _lost_. Only _hydrogen_, '
            '_ethylene_ and _fuel gas_ reach _Blazing_. _Sour gas_ puffs out _sulfur dioxide_, which chokes and kills '
            'plants. Unlit, gas fuel _escapes_ out of the front and liquid fuel _spills_ out. It takes no solid fuel, '
            'no heat from below and no bellows.'),
        # the column's gas outlet
        'esoterra_core.goggles.steel_column.gas_over': '%s: a gas, over the top to the condenser',
        'esoterra_core.goggles.steel_condenser.gas_venting': '%s mB of gas a second escaping: its gas outlet is full',
        # JEI
        'esoterra_core.jei.distilling.gas': 'A gas: it leaves the still by the cow receiver\'s vent, and a steel column '
                                      'through its condenser, to pipe off from its ends',
        'esoterra_core.jei.steel_furnace_fuel.sour': 'Puffs out a mB of sulfur dioxide for every %s mB burnt',
        'esoterra_core.jei.diesel_engine': 'Diesel Engine',
        'esoterra_core.jei.diesel_engine.piped': 'Piped into its back or bottom, or poured in',
        'esoterra_core.jei.diesel_engine.speed': '%s RPM',
        'esoterra_core.jei.diesel_engine.capacity': '%s su',
        'esoterra_core.jei.diesel_engine.burns': '%s mB/t: %ss a bucket',
        'esoterra_core.jei.diesel_engine.crank': 'Crank it to start',
        # the steel flywheel
        'block.esoterra_core.steel_flywheel': 'Steel Flywheel',
        'block.esoterra_core.steel_flywheel.tooltip.summary': (
            'Create\'s _Flywheel_ in _steel_: an imposing wheel to set on a shaft line, and what a _Diesel Engine_ is '
            'built round. Like other steel it _rusts_ where it gets wet, only to its first stage; _honeycomb_ or '
            '_paraffin wax_ keeps it as it is.'),
        'block.esoterra_core.steel_flywheel.tooltip.condition1': 'When Powered by Kinetics',
        'block.esoterra_core.steel_flywheel.tooltip.behaviour1': 'Starts spinning.',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
