"""
The off-roader (0.48.0, Taran's ask of 2026-11-29, "Can you add cars with realistic physics? They should look like
Jeeps and have big wheels and high suspension"). gen_assets.py calls run() last, passing itself; this file adds to
the lang and tag files written before it and owns the files of the car, its parts and the rubber its tyres are made of.

The car is built where it stands (OffRoader.java): a chassis set down, then four wheels, a Gasoline Engine (the block
itself since 0.66.0), a body and up to four of Create's seats fitted by hand. Since 0.52.1 the body is a rover as Create
would build one (Taran's pick of the three looks 0.52.0 offered), under an awning that dye paints and a banner can
cover. gen_car_model.py draws it, gen_car_items.py its items; gen_car_sounds.py made its engine sounds, copied in here.
Its tyres are natural rubber: latex tapped from living jungle trees, set with vinegar, cured hot with sulfur and pressed
round a steel bead.
"""
import os
import shutil

from PIL import Image

import gen_car_items
import gen_car_model
import gen_decor as D

G = None  # gen_assets, set by run()
SOUNDS = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'sounds', 'offroader')
# the car's own parts; its engine is the Gasoline Engine block itself (0.66.0)
PARTS = ['offroader_chassis', 'offroader_wheel', 'offroader_body']
RUBBER = ['raw_rubber', 'rubber', 'tyre']


def run(gen):
    global G
    G = gen
    gen_car_model.run(gen)
    item_textures()
    tree_tap()
    ponder()
    sounds()
    data()
    recipes()
    tags()
    lang()


def fluid(name, amount):
    return {'fluid': name if ':' in name else f'esoterra_core:{name}', 'amount': amount}


def item(name, count=1):
    return G.item(name if ':' in name else f'esoterra_core:{name}', count)


# ------------------------------------------------------------------------------------------------ item pictures

def shade(rgb, k):
    return tuple(max(0, min(255, round(c * k))) for c in rgb[:3]) + (255,)


def item_textures():
    # drawn pixel by pixel in gen_car_items.py (0.66.0)
    for name in ('offroader_wheel', 'tyre', 'raw_rubber', 'rubber', 'offroader_body', 'offroader_chassis'):
        G.save_png(gen_car_items.texture(name), G.asset('textures', 'item', name + '.png'))
        G.write_json(G.asset('models', 'item', name + '.json'),
                     {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'esoterra_core:item/{name}'}})


# ------------------------------------------------------------------------------------------------ the tree tap

def tree_tap():
    copper = (190, 112, 74)
    img = Image.new('RGBA', (16, 16), shade(copper, 1.0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            k = 1.0
            if y in (0, 15) or x in (0, 15):
                k = 0.86
            elif y == 1:
                k = 1.08
            px[x, y] = shade(copper, k)
    # the latex in the spout's channel, and a bead at its lip
    for x in range(6, 10):
        px[x, 7] = (236, 232, 220, 255)
    G.save_png(img, G.asset('textures', 'block', 'tree_tap.png'))
    tex = '#tap'
    G.write_json(G.asset('models', 'block', 'tree_tap.json'), {
        'parent': 'minecraft:block/block',
        'textures': {'tap': 'esoterra_core:block/tree_tap', 'particle': 'esoterra_core:block/tree_tap'},
        'elements': [
            # the plate nailed over the cut in the bark
            {'from': [5, 6, 0], 'to': [11, 11, 1],
             'faces': {d: {'texture': tex, 'uv': [0, 0, 6, 5]} for d in ('north', 'south', 'east', 'west', 'up',
                                                                       'down')}},
            # the spout, open on top, sloping out and down to its lip
            {'from': [7, 7, 1], 'to': [9, 9, 6], 'rotation': {'angle': -22.5, 'axis': 'x', 'origin': [8, 9, 1]},
             'faces': {'north': {'texture': tex, 'uv': [6, 6, 8, 8]}, 'south': {'texture': tex, 'uv': [6, 6, 8, 8]},
                       'east': {'texture': tex, 'uv': [1, 2, 6, 4]}, 'west': {'texture': tex, 'uv': [1, 2, 6, 4]},
                       'up': {'texture': tex, 'uv': [6, 2, 10, 7]}, 'down': {'texture': tex, 'uv': [6, 9, 8, 14]}}},
        ],
    })
    G.write_json(G.asset('blockstates', 'tree_tap.json'), {'variants': {
        f'facing={facing}': {'model': 'esoterra_core:block/tree_tap', **({'y': y} if y else {})}
        for facing, y in (('south', 0), ('west', 90), ('north', 180), ('east', 270))}})
    G.write_json(G.asset('models', 'item', 'tree_tap.json'),
                 {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'esoterra_core:item/tree_tap'}})
    G.save_png(gen_car_items.texture('tree_tap'), G.asset('textures', 'item', 'tree_tap.png'))


# ------------------------------------------------------------------------------------------------ ponder

def ponder():
    """
    offroader/build: a bare 7 by 7 plate, the car being an entity the scene makes (CarScenes.build).
    tree_tap/intro: a 5 by 5 plate with a jungle trunk five tall in its middle, topped with leaves that grew there, a
    tree tap on its west side, toward the viewer, already dripping, and a basin under it.
    """
    b = {}
    G.plate(b, 7, 'field')
    G.plant(b, (6, 1, 6), 'minecraft:fern')
    G.plant(b, (6, 1, 5), 'minecraft:grass')
    G.plant(b, (0, 1, 6), 'minecraft:grass')
    G.save_structure('offroader/build', (7, 4, 7), b)

    b = {}
    G.plate(b, 5, 'field')
    for y in range(1, 6):
        b[(2, y, 2)] = ('minecraft:jungle_log', {'axis': 'y'})
    leaves = lambda distance: ('minecraft:jungle_leaves', {'distance': str(distance), 'persistent': 'false',
                                                            'waterlogged': 'false'})
    for x in range(1, 4):
        for z in range(1, 4):
            if (x, z) != (2, 2):
                b[(x, 5, z)] = leaves(1 if x == 2 or z == 2 else 2)
            if x == 2 or z == 2:
                b[(x, 6, z)] = leaves(1 if (x, z) == (2, 2) else 2)
    b[(1, 2, 2)] = ('esoterra_core:tree_tap', {'facing': 'west'},
                    {'id': ('string', 'esoterra_core:tree_tap'), 'Living': ('byte', 1)})
    b[(1, 1, 2)] = ('create:basin', {'facing': 'down'})
    G.plant(b, (4, 1, 4), 'minecraft:fern')
    G.plant(b, (3, 1, 4), 'minecraft:grass')
    G.plant(b, (4, 1, 1), 'minecraft:grass')
    G.save_structure('tree_tap/intro', (5, 7, 5), b)


# ------------------------------------------------------------------------------------------------ sounds

def sounds():
    out = G.asset('sounds', 'offroader')
    os.makedirs(out, exist_ok=True)
    for name in ('gasoline_low', 'gasoline_high', 'gasoline_start'):
        shutil.copyfile(os.path.join(SOUNDS, name + '.ogg'), os.path.join(out, name + '.ogg'))
    # the gasoline engine's (0.55.0; a V6's since 0.61.0), the car's only engine since 0.66.0
    events = {
        'offroader.gasoline_low': {'sounds': [{'name': 'esoterra_core:offroader/gasoline_low'}],
                                   'subtitle': 'subtitles.esoterra_core.offroader.engine'},
        'offroader.gasoline_high': {'sounds': [{'name': 'esoterra_core:offroader/gasoline_high'}],
                                    'subtitle': 'subtitles.esoterra_core.offroader.engine'},
        'offroader.gasoline_start': {'sounds': [{'name': 'esoterra_core:offroader/gasoline_start'}],
                                     'subtitle': 'subtitles.esoterra_core.offroader.engine_start'},
    }
    def merge(obj):
        for gone in ('offroader.engine_low', 'offroader.engine_high', 'offroader.engine_start'):
            obj.pop(gone, None)
        obj.update(events)
    D.merge_json(G.asset('sounds.json'), merge)


# ------------------------------------------------------------------------------------------------ data

def data():
    for name in ('car_crash', 'run_over'):
        G.write_json(G.data('esoterra_core', 'damage_type', name + '.json'),
                     {'message_id': f'esoterra_core.{name}', 'scaling': 'never', 'exhaustion': 0.1})
    G.write_json(G.data('esoterra_core', 'loot_tables', 'blocks', 'tree_tap.json'), G.loot_self('tree_tap'))


def recipes():
    plates = lambda metal: {'tag': f'forge:plates/{metal}'}
    ingots = lambda metal: {'tag': f'forge:ingots/{metal}'}
    # a copper spout and the nail that holds it in the bark
    G.recipe('crafting/tree_tap', {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [plates('copper'), item('minecraft:iron_nugget')], 'result': item('tree_tap', 2)})
    # latex set with a dash of vinegar, as acid sets it on a plantation
    G.recipe('mixing/raw_rubber', {
        'type': 'create:mixing',
        'ingredients': [fluid('latex', 250), {'fluidTag': 'esoterra_core:vinegar', 'amount': 25}],
        'results': [item('raw_rubber')]})
    # cured hot with sulfur, as Goodyear did
    G.recipe('mixing/rubber', {
        'type': 'create:mixing', 'heatRequirement': 'heated',
        'ingredients': [item('raw_rubber'), item('raw_rubber'), item('raw_rubber'), item('raw_rubber'),
                        {'tag': 'forge:dusts/sulfur'}],
        'results': [item('rubber', 4)]})
    # pressed hot round a steel bead
    G.recipe('compacting/tyre', {
        'type': 'create:compacting', 'heatRequirement': 'heated',
        'ingredients': [item('rubber')] * 6 + [item('steel_nugget'), item('steel_nugget')],
        'results': [item('tyre')]})
    crafted = lambda name, pattern, key: G.recipe(f'mechanical_crafting/{name}', {
        'type': 'create:mechanical_crafting', 'acceptMirrored': True, 'key': key, 'pattern': pattern,
        'result': item(name)})
    # a tyre on a steel rim
    crafted('offroader_wheel', [' S ', 'STS', ' S '], {'S': plates('steel'), 'T': item('tyre')})
    # a ladder frame of steel, its axles and the transfer case between them
    crafted('offroader_chassis', ['IIIII', 'S G S', 'IIIII'],
            {'I': ingots('steel'), 'S': item('create:shaft'), 'G': item('create:gearbox')})
    # no engine of its own (0.66.0): a Gasoline Engine goes in as it is
    # the rover: an awning, brass casing for the hood, a windscreen, a cog for it and the stack, and brass casing
    # between its lamps (andesite casing before 0.74.0). A copper tank stood beside the cog until 0.74.0, then a chest;
    # since 0.81.0 its chests go in the trunk by hand
    crafted('offroader_body', [' WWW ', 'BGK P', 'LBBBL'],
            {'W': {'tag': 'minecraft:wool'}, 'B': item('create:brass_casing'), 'G': item('minecraft:glass_pane'),
             'K': item('create:cogwheel'), 'P': item('create:fluid_pipe'), 'L': item('minecraft:redstone_lamp')})


def tags():
    D.add_tag('esoterra_core', 'blocks', 'latex_logs', ['minecraft:jungle_log', 'minecraft:jungle_wood'])
    D.add_tag('minecraft', 'blocks', 'mineable/pickaxe', ['esoterra_core:tree_tap'])
    D.add_tag('forge', 'items', 'rubber', ['esoterra_core:rubber'])


# ------------------------------------------------------------------------------------------------ text

def lang():
    text = {
        'entity.esoterra_core.offroader': 'Off-Roader',
        'item.esoterra_core.offroader_chassis': 'Off-Roader Chassis',
        'item.esoterra_core.offroader_chassis.tooltip.summary': (
            'The frame an _off-roader_ is built on. Set it down where there\'s room, then fit _four wheels_, a '
            '_Gasoline Engine_, a _body_, up to _four of Create\'s seats_ and _two chests_ by hand. A _wrench_ '
            'takes parts back off.'),
        'item.esoterra_core.offroader_chassis.tooltip.condition1': 'Driving',
        'item.esoterra_core.offroader_chassis.tooltip.behaviour1': (
            '_W_ and _S_ drive and brake, _A_ and _D_ steer, _Space_ is the handbrake. Sneak to get out. Use the '
            '_chest_ in the trunk, or sneak and use the car anywhere, to open it.'),
        'item.esoterra_core.offroader_wheel': 'Off-Roader Wheel',
        'item.esoterra_core.offroader_wheel.tooltip.summary': (
            'A _tyre two blocks tall_ on a steel rim: big enough to roll up a block without a bump. A chassis takes '
            '_four_, each on its own spring.'),
        'item.esoterra_core.offroader_body': 'Off-Roader Body',
        'item.esoterra_core.offroader_body.tooltip.summary': (
            '_Brass casing_ round a plank deck under a striped _awning_, with a _trunk_ at the back for _two '
            'chests_ of any one wood. Covers the engine and takes up to _four seats_. _Dye_ colours the awning, or '
            'lay a _banner_ over it.'),
        'item.esoterra_core.raw_rubber': 'Raw Rubber',
        'item.esoterra_core.raw_rubber.tooltip.summary': (
            'Latex set with a dash of _vinegar_. Still soft and sticky: cure it hot with _sulfur_.'),
        'item.esoterra_core.rubber': 'Rubber',
        'item.esoterra_core.rubber.tooltip.summary': 'Cured with sulfur: tough, springy and fit for a _tyre_.',
        'item.esoterra_core.tyre': 'Tyre',
        'item.esoterra_core.tyre.tooltip.summary': 'Rubber pressed hot round a _steel bead_.',
        'block.esoterra_core.tree_tap': 'Tree Tap',
        'block.esoterra_core.tree_tap.tooltip.summary': (
            'Goes into the side of a _jungle log_. While its tree is _alive_, with its own leaves still on top, '
            '_latex_ drips out at _1 mB a second_ into a basin or tank under it.'),
        'esoterra_core.jei.info.latex': (
            'Drips from a Tree Tap in a living jungle tree, a mB a second, into a basin or tank under it. Vinegar '
            'sets it into raw rubber.'),
        'esoterra_core.offroader.no_seat': 'No free seat',
        'esoterra_core.offroader.no_body': 'Fit a body first',
        'esoterra_core.offroader.body_in_way': 'Take the body off to get at the engine',
        'esoterra_core.offroader.tank_full': 'The tank is full',
        'esoterra_core.offroader.fuel': 'Fuel: %s / %s mB',
        'esoterra_core.offroader.chest': 'Off-Roader Chest',
        'esoterra_core.offroader.no_engine': 'It has no engine',
        'esoterra_core.offroader.no_wheels': 'It\'s missing a wheel',
        # its engine is a Gasoline Engine (0.66.0): it runs on gasoline or naphtha, and turns a diesel away
        'esoterra_core.offroader.no_fuel': 'The tank is empty: pour in gasoline or naphtha',
        'esoterra_core.offroader.wrong_fuel': 'Its V6 runs on gasoline or naphtha',
        'esoterra_core.offroader.not_diesel': 'A diesel won\'t fit: it takes a Gasoline Engine',
        'esoterra_core.offroader.dial.speed': '%s km/h',
        'esoterra_core.offroader.dial.gear': 'Gear %s',
        'esoterra_core.offroader.dial.fuel': 'Fuel',
        'esoterra_core.offroader.dial.empty': 'Out of fuel',
        'subtitles.esoterra_core.offroader.engine': 'Engine runs',
        'subtitles.esoterra_core.offroader.engine_start': 'Engine starts',
        'death.attack.esoterra_core.car_crash': '%1$s crashed',
        'death.attack.esoterra_core.car_crash.player': '%1$s crashed while fighting %2$s',
        'death.attack.esoterra_core.run_over': '%1$s was run over by %2$s',
        'death.attack.esoterra_core.run_over.item': '%1$s was run over by %2$s using %3$s',
        'stat.esoterra_core.offroader_one_cm': 'Distance by Off-Roader',
    }
    D.merge_json(G.asset('lang', 'en_us.json'), lambda obj: obj.update(text))
