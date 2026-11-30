"""
Resources for the gasoline engine (0.54.0, Taran: "Can you add gasoline engines and have one visible on the hood of the
off-roader?"; registry/ModOil.java): gasoline itself, naphtha reformed over alumina in a Steel Furnace at Hot with
hydrogen given off (Taran's card: "Naphtha reformed in a Steel Furnace"), the engine's models and textures, its recipe,
the fuels' tags, its Ponder structure and its text. The off-roader's V8 is gen_car.py's. gen_assets.py calls run() after
gen_blast_furnace, passing itself; gasoline's fluid is in gen_assets' CHEMICALS, and this file adds to the lang and tag
files written before it rather than owning any shared file.

The engine is a little air-cooled boxer twin, facing north: a cast aluminium crankcase the shaft runs through, a finned
cylinder out of its front and another out of its back with their heads and spark plugs, a red fuel tank on top with a
brass filler, an air cleaner above the shaft on its left and a muffler under it, on the diesel engine's steel base. Its
fan flywheel turns on the shaft at its right, the partial, modelled upright with the fan at the top as the diesel's is.
"""
import math
import random

from PIL import Image

import gen_decor as D

G = None  # gen_assets, set by run()

# cast aluminium, the mod's cool white (as the rocket's oxygen tanks are), a painted red for the tank, Create's brass,
# a spark plug's white ceramic and the rubber of its leads; each darkest first
ALUMINIUM = [(142, 149, 158), (156, 163, 172), (170, 177, 185), (184, 191, 199), (197, 204, 211), (209, 215, 221),
             (220, 225, 230), (232, 236, 240)]
RED = [(122, 40, 36), (142, 48, 42), (162, 58, 48), (182, 68, 54), (198, 82, 64), (212, 100, 80), (224, 122, 100)]
BRASS = [(140, 92, 56), (172, 124, 70), (196, 150, 84), (212, 168, 94), (226, 186, 104), (240, 204, 120),
         (250, 222, 142)]
CERAMIC = [(170, 166, 158), (192, 188, 180), (210, 206, 198), (226, 222, 214), (240, 238, 232)]
LEAD = [(104, 34, 32), (130, 44, 40), (154, 56, 48), (176, 70, 58)]
STEEL = D.STEEL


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

def mottled(seed, pal, base, speckle=0.12):
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = D.shade(pal, base + (rng.random() < speckle) - (rng.random() < speckle * 0.8))
    return img


def framed(img, pal, base):
    """Lit along its top and left edges, shaded along its bottom and right, as Create shades a part's face."""
    px = img.load()
    for x in range(16):
        px[x, 0] = D.shade(pal, base + 2)
        px[x, 15] = D.shade(pal, base - 2)
    for y in range(16):
        px[0, y] = D.shade(pal, base + 1)
        px[15, y] = D.shade(pal, base - 2)
    return img


def case(seed):
    """The crankcase: cast aluminium, a faint mottle, and a seam across its middle where its halves are bolted."""
    img = framed(mottled(seed, ALUMINIUM, 4), ALUMINIUM, 4)
    px = img.load()
    for x in range(1, 15):
        px[x, 7] = D.shade(ALUMINIUM, 2)
        px[x, 8] = D.shade(ALUMINIUM, 6)
    for x in (3, 12):
        px[x, 7] = D.shade(ALUMINIUM, 7)
        px[x, 8] = D.shade(ALUMINIUM, 2)
    return img


def fins(seed):
    """A cylinder's cooling fins: aluminium in ribs, each lit on top and shadowed under."""
    img = mottled(seed, ALUMINIUM, 4, speckle=0.08)
    px = img.load()
    for y in range(16):
        rib = y % 3
        for x in range(16):
            if rib == 0:
                px[x, y] = D.shade(ALUMINIUM, 6)
            elif rib == 2:
                px[x, y] = D.shade(ALUMINIUM, 2)
    return img


def head(seed):
    """A cylinder head: finned as the barrel is, a shade darker, so the cylinder reads finned end to end."""
    img = mottled(seed, ALUMINIUM, 3, speckle=0.08)
    px = img.load()
    for y in range(16):
        for x in range(16):
            if y % 3 == 0:
                px[x, y] = D.shade(ALUMINIUM, 5)
            elif y % 3 == 2:
                px[x, y] = D.shade(ALUMINIUM, 1)
    return img


def tank(seed):
    """The fuel tank: red paint over steel, a lit seam round it where its two halves are welded."""
    img = framed(mottled(seed, RED, 4, speckle=0.1), RED, 4)
    px = img.load()
    for x in range(1, 15):
        px[x, 7] = D.shade(RED, 2)
        px[x, 8] = D.shade(RED, 6)
    return img


def brass(seed):
    """Create's brass, polished: a faint grain, lit along its top."""
    img = mottled(seed, BRASS, 4, speckle=0.1)
    px = img.load()
    for x in range(16):
        px[x, 0] = D.shade(BRASS, 6)
        px[x, 15] = D.shade(BRASS, 2)
    return img


def filler(seed):
    """The filler neck's brass seen from above, with the bore a pipe from above feeds in its middle."""
    img = brass(seed)
    px = img.load()
    for y in range(16):
        for x in range(16):
            r = math.hypot(x - 7.5, y - 7.5)
            if r < 1.2:
                px[x, y] = D.shade(BRASS, 0)
            elif r < 2.2:
                px[x, y] = D.shade(BRASS, 6 if x + y < 15 else 2)
    return img


def plug(seed):
    """A spark plug's white ceramic in ribs."""
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            px[x, y] = D.shade(CERAMIC, 3 if y % 4 else 1)
    return img


def lead(seed):
    """The plug leads' red rubber, lit along its top."""
    img = mottled(seed, LEAD, 2, speckle=0.1)
    px = img.load()
    for x in range(16):
        px[x, 0] = D.shade(LEAD, 3)
    return img


def cleaner(seed):
    """The air cleaner's round can: aluminium, a pleated band of brass round its middle where the filter shows."""
    img = framed(mottled(seed, ALUMINIUM, 5), ALUMINIUM, 5)
    px = img.load()
    for y in range(5, 11):
        for x in range(1, 15):
            px[x, y] = D.shade(BRASS, 4 if x % 2 else 2)
    return img


def muffler(seed):
    """The muffler: dark steel, sooty toward its tailpipe's end, its two halves seamed."""
    rng = random.Random(seed)
    img = Image.new('RGBA', (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            i = 4 + (rng.random() < 0.15) - (rng.random() < 0.15) - (x > 12)
            px[x, y] = D.shade(STEEL, i)
        px[0, y] = D.shade(STEEL, 6)
    for x in range(16):
        px[x, 7] = D.shade(STEEL, 2)
        px[x, 8] = D.shade(STEEL, 6)
    return img


def fan(seed):
    """The fan flywheel: aluminium, its edge machined bright along the texture's top two rows."""
    img = mottled(seed, ALUMINIUM, 4, speckle=0.1)
    px = img.load()
    for x in range(16):
        for y in (0, 1):
            px[x, y] = D.shade(ALUMINIUM, 7 - y)
    return img


TEXTURES = {'case': case, 'fins': fins, 'head': head, 'tank': tank, 'brass': brass, 'filler': filler, 'plug': plug,
            'lead': lead, 'cleaner': cleaner, 'muffler': muffler, 'fan': fan}


def textures():
    for k, (name, draw) in enumerate(TEXTURES.items()):
        D.png(draw(5401 + k), f'gasoline_engine_{name}')


# ------------------------------------------------------------------------------------------------ the engine

def box(tex, frm, to, skip=()):
    return D.el(frm, to, D.box_faces(tex, frm, to, skip=skip))


def engine_elements():
    """The engine facing north (see the module's doc); the shaft and fan are the partial."""
    plate = box('#plate', (1.5, 0, 1.5), (12.5, 1.5, 14.5))
    # the diesel engine's base, its ring under the block's middle where a pipe below meets it
    plate['faces']['down'] = D.face('#base', [1.5, 1.5, 12.5, 14.5])
    els = [plate]
    els += [box('#fitting', (10.75, 1.5, z), (11.75, 2.25, z + 1), skip=('down',)) for z in (2.25, 12.75)]
    els += [box('#plate', (x, 1.5, 6.5), (x + 2, 3.5, 9.5)) for x in (5, 9)]
    els += [box('#case', (3.5, 3.5, 5), (12.5, 12.5, 11)),
            box('#case', (2, 5, 5.5), (3.5, 11, 10.5)),
            box('#case', (12.5, 5, 5.5), (13, 11, 10.5))]
    # the two cylinders, front and back, each a barrel in three fins under its head, a plug in the head's top with
    # its red lead back to the tank
    for front in (True, False):
        def z(a, b):
            return (a, b) if front else (16 - b, 16 - a)
        b0, b1 = z(1.5, 5)
        els.append(box('#fins', (5, 5, b0), (11, 11, b1)))
        for f in (2, 3, 4):
            f0, f1 = z(f, f + 0.75)
            els.append(box('#fins', (4, 4, f0), (12, 12, f1)))
        h0, h1 = z(0.5, 1.5)
        els.append(box('#head', (4.5, 4.5, h0), (11.5, 11.5, h1)))
        p0, p1 = z(0.6, 1.4)
        els.append(box('#plug', (7.5, 11.5, p0), (8.5, 12.75, p1)))
        c0, c1 = z(0.5, 1.5)
        els.append(box('#lead', (7.25, 12.75, c0), (8.75, 13.25, c1)))
        l0, l1 = z(1.5, 5)
        els.append(box('#lead', (7.75, 12.75, l0), (8.25, 13.25, l1), skip=('down',)))
        # its exhaust out of the barrel's left side and down into the muffler
        e0, e1 = z(1, 2) if front else z(2, 3)
        els.append(box('#muffler', (3, 6.5, e0), (4, 7.5, e1)))
        els.append(box('#muffler', (2, 4.5, e0), (3, 7.5, e1)))
    els += [
        # the tank, its filler neck flush with the top, where a pipe from above meets it
        box('#tank', (4.5, 12.5, 5), (11.5, 15.5, 11)),
        D.el((6.5, 15.5, 6.5), (9.5, 16, 9.5), {
            'up': D.face('#filler', [6.5, 6.5, 9.5, 9.5], cull='up'),
            **{d: D.face('#brass', [6.5, 15.5, 9.5, 16]) for d in ('north', 'south', 'east', 'west')}}),
        # the air cleaner above the shaft on its left, the muffler under it, its tailpipe out of the back
        box('#cleaner', (0.75, 11.5, 5.75), (3.75, 14.5, 10.25)),
        box('#muffler', (0.75, 1.5, 1), (3.25, 4.5, 14.5)),
        box('#muffler', (1.25, 2.5, 14.5), (2.25, 3.5, 15.75)),
    ]
    for e in els:
        e['from'] = [round(v, 3) for v in e['from']]
        e['to'] = [round(v, 3) for v in e['to']]
    return els


def flywheel_elements(axis='y'):
    """
    The shaft and its fan flywheel, modelled upright with the fan at the top (axis 'y', the partial the engine turns),
    or lying along x with the fan at its east end (axis 'x', for the item). As the diesel's flywheel is drawn: a rim of
    sixteen bars each turned to its place by Minecraft's 22.5 degree steps, every other one a little thinner along the
    shaft so no two faces meet in one plane and flicker, here 13.5 pixels across, inside the block; eight vanes across
    it, four bars through a hub, and a nut on the shaft's end.
    """
    a, t = 6.75, 1.0  # the rim's outer apothem and its depth
    length = 2 * a * math.tan(math.pi / 16) + 0.05
    reach, w = a - t + 0.25, 0.5
    along_x = ((8 - reach, 13.25, 8 - w), (8 + reach, 15.25, 8 + w))
    along_z = ((8 - w, 13.25, 8 - reach), (8 + w, 15.25, 8 + reach))
    # the shaft's fan end hidden under the nut, the other end showing where a shaft meets it
    parts = [('#shaft', (6, 0, 6), (10, 15.75, 10), None),
             ('#fan', (5.5, 13, 5.5), (10.5, 15.75, 10.5), None),
             ('#fan', (6.5, 15.75, 6.5), (9.5, 16, 9.5), None),
             ('#fan', *along_x, None), ('#fan', *along_z, None)]
    parts += [('#fan', *along_x, ((8, 14.25, 8), turn)) for turn in (45, -45)]
    r = a - t / 2
    for k in range(16):
        theta = k * 22.5
        y0, y1 = (13.0, 15.5) if k % 2 == 0 else (13.1, 15.4)
        cx, cz = 8 + r * math.cos(math.radians(theta)), 8 + r * math.sin(math.radians(theta))
        # a box long in x turned by phi about y lies along (cos phi, -sin phi): along the rim here when phi is
        # 90 - theta, or a box long in z turned by phi - 90
        phi = (90 - theta + 90) % 180 - 90
        if abs(phi) <= 45:
            frm, to = (cx - length / 2, y0, cz - t / 2), (cx + length / 2, y1, cz + t / 2)
        else:
            phi = (phi + 180) % 180 - 90
            frm, to = (cx - t / 2, y0, cz - length / 2), (cx + t / 2, y1, cz + length / 2)
        parts.append(('#fan', frm, to, ((cx, (y0 + y1) / 2, cz), phi) if phi else None))
    els = []
    for tex, frm, to, turn in parts:
        if axis == 'x':
            # lying along x: y and x trade places, and a turn about y becomes one about x the other way
            frm, to = (frm[1], frm[0], frm[2]), (to[1], to[0], to[2])
            turn = turn and ((turn[0][1], turn[0][0], turn[0][2]), -turn[1])
        e = box(tex, frm, to)
        if tex == '#shaft':
            ends = ('up', 'down') if axis == 'y' else ('east', 'west')
            del e['faces'][ends[0]]
            e['faces'][ends[1]] = D.face('#shaft_end', [6, 6, 10, 10])
        if turn:
            e['rotation'] = {'origin': [round(v, 3) for v in turn[0]], 'axis': axis, 'angle': turn[1]}
        e['from'] = [round(v, 3) for v in e['from']]
        e['to'] = [round(v, 3) for v in e['to']]
        els.append(e)
    return els


ENGINE_TEXTURES = {name: f'mcremix:block/gasoline_engine_{name}' for name in TEXTURES if name != 'fan'}
ENGINE_TEXTURES.update({'plate': 'mcremix:block/diesel_engine_body', 'base': 'mcremix:block/diesel_engine_base',
                        'fitting': 'mcremix:block/diesel_engine_fitting',
                        'particle': 'mcremix:block/gasoline_engine_case'})
FLYWHEEL_TEXTURES = {'fan': 'mcremix:block/gasoline_engine_fan', 'shaft': 'mcremix:block/steel_axis',
                     'shaft_end': 'mcremix:block/steel_axis_top', 'particle': 'mcremix:block/gasoline_engine_fan'}


def engine():
    D.model('gasoline_engine', {'parent': 'minecraft:block/block', 'textures': ENGINE_TEXTURES,
                                'elements': engine_elements()})
    D.model('gasoline_engine/flywheel', {'textures': FLYWHEEL_TEXTURES, 'elements': flywheel_elements('y')})
    D.item_model('gasoline_engine', {'parent': 'minecraft:block/block',
                                     'textures': {**ENGINE_TEXTURES, **FLYWHEEL_TEXTURES},
                                     'elements': engine_elements() + flywheel_elements('x')})
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}
    variants = {}
    for facing, y in turn.items():
        v = {'model': 'mcremix:block/gasoline_engine'}
        if y:
            v['y'] = y
        variants[f'facing={facing}'] = v
    D.states('gasoline_engine', {'variants': variants})
    G.write_json(G.data('mcremix', 'loot_tables', 'blocks', 'gasoline_engine.json'), G.loot_self('gasoline_engine'))


# ------------------------------------------------------------------------------------------------ recipes and tags

def recipes():
    item = G.item
    # naphtha reformed over alumina at Hot, as a refinery's reformer makes high-octane gasoline, giving off hydrogen;
    # with no alumina in the chamber, naphtha and steam crack instead (SteelFurnaceRecipe.pick)
    G.recipe('steel_furnace/naphtha_reforming', {
        'type': 'mcremix:steel_furnace', 'heat': 'hot', 'processingTime': 100, 'catalyst_lasts': 16000,
        'ingredients': [item('mcremix:alumina'), {'fluid': 'mcremix:naphtha', 'amount': 250}],
        'results': [{'fluid': 'mcremix:gasoline', 'amount': 225}, {'fluid': 'mcremix:hydrogen', 'amount': 50}]})
    # the engine: two pistons for its twin, a propeller for its fan, a tank and a dash of redstone for its spark, in
    # aluminium
    G.recipe('gasoline_engine', {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['PAP', 'FTR', 'AAA'],
        'key': {'P': item('create:mechanical_piston'), 'A': {'tag': 'forge:plates/aluminium'},
                'F': item('create:propeller'), 'T': item('create:fluid_tank'), 'R': item('minecraft:redstone')},
        'result': item('mcremix:gasoline_engine')})


def tags():
    D.add_tag('mcremix', 'fluids', 'gasoline', ['mcremix:gasoline'])
    D.add_tag('mcremix', 'fluids', 'naphtha', ['mcremix:naphtha'])
    # as other mods' engines and generators know it
    D.add_tag('forge', 'fluids', 'gasoline', ['mcremix:gasoline'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['mcremix:gasoline_engine'])


# ------------------------------------------------------------------------------------------------ structures

def pipe(*sides):
    return ('mcremix:steel_fluid_pipe', dict({d: 'true' if d in sides else 'false'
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
    b[(2, 1, 2)] = ('mcremix:gasoline_engine', {'facing': 'north'})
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
        'block.mcremix.gasoline_engine': 'Gasoline Engine',
        'block.mcremix.gasoline_engine.tooltip.summary': (
            'A little air-cooled _twin_ with a fan on its flywheel. Pipe _gasoline_ or _naphtha_ into its _top_ or '
            '_bottom_, or pour it in by bucket. It gives _64 RPM_ and _8,192 su_, twice the diesel\'s speed at half '
            'its strength, burning a bucket every _50 seconds_. Naphtha gives _three quarters_ of that.'),
        'block.mcremix.gasoline_engine.tooltip.condition1': 'Starting',
        'block.mcremix.gasoline_engine.tooltip.behaviour1': (
            'No crank: a _redstone signal_ is its key. With fuel in it, its starter turns it over and it runs while '
            'the signal stays. Cut the signal and it stops.'),
        'block.mcremix.gasoline_engine.tooltip.condition2': 'Stalling',
        'block.mcremix.gasoline_engine.tooltip.behaviour2': (
            'It _stalls_ when it runs _dry_ or what it drives is _too much_ for it, and with the signal still on '
            'tries again every _3 seconds_.'),
        'block.mcremix.gasoline_engine.tooltip.condition3': 'On the moon',
        'block.mcremix.gasoline_engine.tooltip.behaviour3': (
            'There is no _air_ to burn in: pipe _oxygen_ in with the fuel, _half_ as much as the fuel it burns.'),
        'mcremix.goggles.gasoline_engine.running': 'Running on %s',
        'mcremix.goggles.gasoline_engine.running_weaker': 'Running on %s: three quarters of its power',
        'mcremix.goggles.gasoline_engine.stalled_dry': 'Stalled: it ran dry',
        'mcremix.goggles.gasoline_engine.stalled_overloaded': 'Stalled: what it drives was too much for it',
        'mcremix.goggles.gasoline_engine.stalled_no_oxygen': 'Stalled: it ran out of oxygen',
        'mcremix.goggles.gasoline_engine.no_fuel': 'Needs gasoline or naphtha',
        'mcremix.goggles.gasoline_engine.no_air': 'No air to burn in: pipe in oxygen with the fuel',
        'mcremix.goggles.gasoline_engine.starting': 'Turning over',
        'mcremix.goggles.gasoline_engine.switched_off': 'Off: give it a redstone signal to start it',
        'mcremix.goggles.gasoline_engine.retrying': 'Trying again in %s s',
        'mcremix.goggles.gasoline_engine.fuel': '%s %s / %s mB, %s seconds',
        'mcremix.goggles.gasoline_engine.oxygen': 'Oxygen %s / %s mB, %s seconds',
        'mcremix.jei.gasoline_engine': 'Gasoline Engine',
        'mcremix.jei.gasoline_engine.piped': 'Piped into its top or bottom, or poured in',
        'mcremix.jei.gasoline_engine.start': 'A redstone signal starts it',
        # the Steel Furnace's and the hot tube's text, with reforming in it
        'block.mcremix.steel_furnace.tooltip.behaviour1': (
            'Pipe or pour a fluid it works into its _front_, _sides_ or _top_ and it waits in the _feed tank_; a '
            'second fluid a job takes waits in a tank of its own. What it gives waits there for a _pipe_ to draw it '
            'off. _Ethanol_ over _alumina_ in the chamber gives _ethylene_ at _Hot_; _ethylene dichloride_ cracks into '
            '_vinyl chloride_ and _hydrogen chloride_ at _Searing_; _naphtha_ with _steam_ cracks into _ethylene_ and '
            '_fuel gas_ at _Searing_, or over _alumina_ is reformed into _gasoline_ and _hydrogen_ at _Hot_.'),
        'block.mcremix.hot_tube.tooltip.summary': (
            'A glass tube over a _fire_ with a _catalyst_ inside: the _Steel Furnace\'s_ catalyst jobs that need no '
            'more than _Hot_, 250 mB at a time. _Methanol_ over _copper mesh_ gives _formaldehyde_, _ethanol_ over '
            '_alumina_ gives _ethylene_, _naphtha_ over _alumina_ gives _gasoline_. Right-click with the catalyst to '
            'put it in, with an empty hand to take it out.'),
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
